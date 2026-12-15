package com.gs.aibuilder.core.llm

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ChatTurn(val role: String, val content: String)

/**
 * OpenAI 兼容的 chat completions 客户端（DeepSeek 和 Ollama 都是这个协议）。
 * 只用流式，这样聊天气泡能边出字边长。
 *
 * 注意：DeepSeek 的 flash / v4-pro 都是**推理模型**，默认会先吐 reasoning_content，
 * 思考太长会把 token 预算吃光、正文为空。所以默认关掉思考（thinking disabled），
 * 需要深度思考时可以在设置里打开。thinking 是 DeepSeek 专有字段，本地模型不传。
 */
class LlmClient(
    private val baseUrl: String,
    private val apiKey: String,
    private val model: String,
    private val thinking: Boolean = false,
    private val provider: LlmProvider = LlmProvider.DEEPSEEK
) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * Ollama 的 OpenAI 兼容端点挂在 /v1 下；DeepSeek 直接就是 /chat/completions。
     * 用户在设置里填的地址不带 /v1，这里补上。
     */
    private fun endpoint(): String {
        val base = baseUrl.trimEnd('/')
        if (!provider.local) return base + "/chat/completions"
        return if (base.endsWith("/v1")) base + "/chat/completions" else base + "/v1/chat/completions"
    }

    fun stream(system: String, history: List<ChatTurn>): Flow<String> = flow {
        val messages = JSONArray()
        if (system.isNotBlank()) {
            messages.put(JSONObject().put("role", "system").put("content", system))
        }
        history.forEach { turn ->
            messages.put(JSONObject().put("role", turn.role).put("content", turn.content))
        }
        val payload = JSONObject()
            .put("model", model)
            .put("messages", messages)
            .put("stream", true)
            .put("max_tokens", 4096)
            .put("temperature", 0.8)
        if (!thinking && !provider.local) {
            payload.put("thinking", JSONObject().put("type", "disabled"))
        }

        val request = Request.Builder()
            .url(endpoint())
            .header("Authorization", "Bearer " + apiKey)
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()

        var produced = false
        var reasoning = 0
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val err = response.body?.string()?.take(300).orEmpty()
                throw IllegalStateException("模型接口返回 " + response.code + "：" + err)
            }
            val source = response.body?.source() ?: throw IllegalStateException("模型没有返回内容")
            while (!source.exhausted()) {
                val line = source.readUtf8Line() ?: break
                if (!line.startsWith("data:")) continue
                val data = line.removePrefix("data:").trim()
                if (data == "[DONE]") break
                val obj = runCatching { JSONObject(data) }.getOrNull() ?: continue
                val choice = obj.optJSONArray("choices")?.optJSONObject(0)
                val delta = choice?.optJSONObject("delta")
                val content = delta?.optString("content")
                if (!content.isNullOrBlank()) {
                    produced = true
                    emit(content)
                } else if (!delta?.optString("reasoning_content").isNullOrBlank()) {
                    reasoning++
                }
            }
        }
        if (!produced) {
            if (reasoning > 0) {
                throw IllegalStateException("模型只返回了思考内容没有正文，换个模型或关掉思考再试")
            }
            throw IllegalStateException("模型没有返回任何内容")
        }
    }.flowOn(Dispatchers.IO)
}
