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
    val input: UserInput,
    /** 设备像素密度，用来把画布坐标换算成像素。 */
    val density: Float = 2f
) {
    /** 圈注的文本载荷：坐标 + 用户说明，模型可直接读。 */
    fun annotationPayload(): String = AnnotationPayload.render(annotations, blocks, density)
}

data class AgentTurn(
    val text: String,
    val choices: List<Choice> = emptyList(),
    val choiceMode: ChoiceMode = ChoiceMode.SINGLE,
    val newBlocks: List<Block> = emptyList(),
    val replacedBlocks: List<Block> = emptyList(),
    val canvasNote: String? = null
)

interface IdeationAgent {
    /** onDelta 用来把模型输出实时吐给界面（流式）。 */
    suspend fun handle(request: AgentRequest, onDelta: (String) -> Unit = {}): AgentTurn
}