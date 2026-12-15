package com.gs.aibuilder.core.store

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gs.aibuilder.core.agent.AgentRequest
import com.gs.aibuilder.core.agent.IdeationAgent
import com.gs.aibuilder.core.agent.MockAgent
import com.gs.aibuilder.core.agent.UserInput
import com.gs.aibuilder.core.model.Annotation
import com.gs.aibuilder.core.model.Block
import com.gs.aibuilder.core.model.ChoiceMode
import com.gs.aibuilder.core.model.Frame
import com.gs.aibuilder.core.model.Message
import com.gs.aibuilder.core.model.Role
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class StudioState(
    val messages: List<Message> = emptyList(),
    val blocks: List<Block> = emptyList(),
    val annotations: List<Annotation> = emptyList(),
    val thinking: Boolean = false
)

class StudioViewModel(
    private val agent: IdeationAgent = MockAgent()
) : ViewModel() {

    private val _state = MutableStateFlow(StudioState())
    val state: StateFlow<StudioState> = _state.asStateFlow()

    private var density: Float = 2f

    /** 由 UI 层注入设备像素密度，圈注坐标要换算成像素时用。 */
    fun setDensity(value: Float) {
        density = value
    }

    fun send(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val userMessage = Message(
            id = UUID.randomUUID().toString(),
            role = Role.USER,
            text = clean
        )
        _state.update { it.copy(messages = it.messages + userMessage, thinking = true) }
        callAgent(UserInput.Text(clean))
    }

    fun pick(messageId: String, label: String) {
        val current = _state.value
        val target = current.messages.firstOrNull { it.id == messageId } ?: return
        if (target.picked.contains(label)) return
        val picked = if (target.choiceMode == ChoiceMode.SINGLE) listOf(label) else target.picked + label
        _state.update {
            it.copy(
                messages = it.messages.map { m -> if (m.id == messageId) m.copy(picked = picked) else m },
                thinking = true
            )
        }
        callAgent(UserInput.ChoicePicked(messageId, picked))
    }

    fun annotate(annotation: Annotation) {
        _state.update { it.copy(annotations = it.annotations + annotation, thinking = true) }
        callAgent(UserInput.Annotated(annotation))
    }

    fun clearAnnotation(id: String) {
        _state.update { s -> s.copy(annotations = s.annotations.filterNot { it.id == id }) }
    }

    fun arrangeBlocks() {
        _state.update { s ->
            var cursor = 24f
            val arranged = s.blocks.sortedBy { it.frame.y }.map { b ->
                val f = b.frame.copy(x = 24f, y = cursor)
                cursor += b.frame.h + 28f
                b.withFrame(f)
            }
            s.copy(blocks = arranged)
        }
    }

    fun moveBlock(id: String, dx: Float, dy: Float) {
        _state.update { s ->
            s.copy(
                blocks = s.blocks.map { b ->
                    if (b.id == id) b.withFrame(b.frame.copy(x = b.frame.x + dx, y = b.frame.y + dy)) else b
                }
            )
        }
    }

    fun removeBlock(id: String) {
        _state.update { s ->
            s.copy(
                blocks = s.blocks.filterNot { it.id == id },
                annotations = s.annotations.filterNot { it.blockId == id }
            )
        }
    }

    private fun callAgent(input: UserInput) {
        viewModelScope.launch {
            delay(520)
            val snapshot = _state.value
            val request = AgentRequest(
                conversation = snapshot.messages,
                blocks = snapshot.blocks,
                annotations = snapshot.annotations,
                input = input,
                density = density
            )
            val turn = agent.handle(request)
            delay(240)
            _state.update { s ->
                val agentMessage = Message(
                    id = UUID.randomUUID().toString(),
                    role = Role.AGENT,
                    text = turn.text,
                    choices = turn.choices,
                    choiceMode = turn.choiceMode,
                    canvasNote = turn.canvasNote
                )
                val replacedIds = turn.replacedBlocks.map { it.id }.toSet()
                val blocks = s.blocks.filterNot { it.id in replacedIds } + turn.replacedBlocks + turn.newBlocks
                s.copy(
                    messages = s.messages + agentMessage,
                    blocks = blocks,
                    thinking = false
                )
            }
        }
    }
}

private fun Block.withFrame(frame: Frame): Block = when (this) {
    is com.gs.aibuilder.core.model.TextBlock -> copy(frame = frame)
    is com.gs.aibuilder.core.model.ImageBlock -> copy(frame = frame)
    is com.gs.aibuilder.core.model.SketchBlock -> copy(frame = frame)
    is com.gs.aibuilder.core.model.PaletteBlock -> copy(frame = frame)
    is com.gs.aibuilder.core.model.BulletsBlock -> copy(frame = frame)
}
