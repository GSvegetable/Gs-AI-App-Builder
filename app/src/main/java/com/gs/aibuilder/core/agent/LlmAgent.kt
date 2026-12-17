package com.gs.aibuilder.core.agent

import com.gs.aibuilder.core.llm.ChatTurn
import com.gs.aibuilder.core.llm.LlmClient
import kotlinx.coroutines.flow.collect

/** 真实模型接入：把会话 + 画布 + 圈注交给模型，解析成结构化的一轮回复。 */
class LlmAgent(private val client: LlmClient) : IdeationAgent {

    override suspend fun handle(request: AgentRequest, onDelta: (String) -> Unit): AgentTurn {
        val system = Prompts.buildSystemPrompt(request) + request.extraSystem
        val history = Prompts.historyOf(request).toMutableList()
        val payload = request.annotationPayload()
        if (payload.isNotBlank()) {
            history.add(ChatTurn("user", "【画布圈注】\n" + payload))
        }
        var raw = ""
        client.stream(system, history).collect { chunk ->
            raw += chunk
            onDelta(chunk)
        }
        val first = BlockParser.parseTurn(raw)
        if (first.parsed) return first

        // 解析失败：把上一次的原始输出和错误一起带回去重试一次，
        // 让它能对着自己错的地方改；别把原始 JSON 直接甩给用户。
        var retryRaw = ""
        val retryHistory = history +
            ChatTurn("assistant", raw) +
            ChatTurn(
                "user",
                "【格式纠正】上一次输出无法解析成 JSON" +
                    (first.parseError?.let { "（错误：" + it + "）" } ?: "") +
                    "。请只输出 JSON 对象，字段：reply、choices、spec、blocks、canvasNote。"
            )
        client.stream(system, retryHistory).collect { chunk -> retryRaw += chunk }
        val second = BlockParser.parseTurn(retryRaw)
        return if (second.parsed) second else first
    }
}