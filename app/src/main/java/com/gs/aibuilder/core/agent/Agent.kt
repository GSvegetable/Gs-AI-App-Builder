package com.gs.aibuilder.core.agent

import com.gs.aibuilder.core.model.Annotation
import com.gs.aibuilder.core.model.Block
import com.gs.aibuilder.core.model.Choice
import com.gs.aibuilder.core.model.ChoiceMode
import com.gs.aibuilder.core.model.Message

sealed interface UserInput {
    data class Text(val text: String) : UserInput
    data class ChoicePicked(val messageId: String, val labels: List<String>) : UserInput
    data class Annotated(val annotation: Annotation) : UserInput
}

data class AgentRequest(
    val conversation: List<Message>,
    val blocks: List<Block>,
    val annotations: List<Annotation>,
    val input: UserInput
)

data class AgentTurn(
    val text: String,
    val choices: List<Choice> = emptyList(),
    val choiceMode: ChoiceMode = ChoiceMode.SINGLE,
    val newBlocks: List<Block> = emptyList(),
    val replacedBlocks: List<Block> = emptyList(),
    val canvasNote: String? = null
)

interface IdeationAgent {
    suspend fun handle(request: AgentRequest): AgentTurn
}
