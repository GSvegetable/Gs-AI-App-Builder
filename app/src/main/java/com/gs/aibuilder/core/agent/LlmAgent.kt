package com.gs.aibuilder.core.agent

import com.gs.aibuilder.core.llm.ChatTurn
import com.gs.aibuilder.core.llm.LlmClient
import kotlinx.coroutines.flow.collect

/** 真实模型接入：把会话 + 画布 + 圈注交给模型，解析成结构化的一轮回复。 */
class LlmAgent(private val client: LlmClient) : IdeationAgent {

    override suspend fun handle(request: AgentRequest, onDelta: (String) -> Unit): AgentTurn {
        val system = Prompts.buildSystemPrompt(request)
        val history = Prompts.historyOf(request).toMutableList()
        val payload = request.annotationPayload()
        if (payload.isNotBlank()) {
            history.add(ChatTurn("user", "【画布圈注】\n" + payload))
        }
        val builder = StringBuilder()
        client.stream(system, history).collect { chunk ->
            builder.append(chunk)
            onDelta(chunk)
        }
        return BlockParser.parseTurn(builder.toString())
    }
}