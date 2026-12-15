package com.gs.aibuilder

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class NetworkDiagTest {

    @Test
    fun sseParseWorks() {
        val key = System.getenv("DEEPSEEK_API_KEY")
        if (key.isNullOrBlank()) { println("DIAG skip"); return }
        val client = OkHttpClient()
        val payload = JSONObject()
            .put("model", "deepseek-flash")
            .put("stream", true)
            .put("max_tokens", 2000)
            .put("messages", org.json.JSONArray().put(JSONObject().put("role", "user").put("content", "用一句话回答：1+1等于几")))
            .toString()
        val request = Request.Builder()
            .url("https://api.deepseek.com/chat/completions")
            .header("Authorization", "Bearer $key")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(request).execute().use { response ->
            val source = response.body?.source()
            var content = ""
            var reason = 0
            var last = ""
            var finish = ""
            if (source != null) {
                while (!source.exhausted()) {
                    val line = source.readUtf8Line() ?: break
                    if (!line.startsWith("data:")) continue
                    val data = line.removePrefix("data:").trim()
                    if (data == "[DONE]") { finish = "DONE"; break }
                    val obj = runCatching { JSONObject(data) }.getOrNull() ?: continue
                    val choice = obj.optJSONObject("choices")
                    val delta = choice?.optJSONObject("delta")
                    val c = delta?.optString("content")
                    if (!c.isNullOrBlank()) content += c
                    if (delta?.optString("reasoning_content")?.isNotBlank() == true) reason++
                    choice?.optString("finish_reason")?.takeIf { it.isNotBlank() && it != "null" }?.let { finish = it }
                    last = line
                }
            }
            println("DIAG contentLen=" + content.length + " reasoningChunks=" + reason + " finish=" + finish)
            println("DIAG contentHead=" + content.take(150))
            println("DIAG lastLine=" + last.take(200))
        }
    }
}