package com.gs.aibuilder.core.store

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gs.aibuilder.core.agent.AgentRequest
import com.gs.aibuilder.core.agent.IdeationAgent
import com.gs.aibuilder.core.agent.LlmAgent
import com.gs.aibuilder.core.agent.MockAgent
import com.gs.aibuilder.core.agent.PartialReply
import com.gs.aibuilder.core.agent.UserInput
import com.gs.aibuilder.core.llm.LlmSettings
import com.gs.aibuilder.core.model.Annotation
import com.gs.aibuilder.core.model.Block
import com.gs.aibuilder.core.model.ChoiceMode
import com.gs.aibuilder.core.model.Frame
import com.gs.aibuilder.core.model.FreehandStroke
import com.gs.aibuilder.core.model.Message
import com.gs.aibuilder.core.model.Role
import com.gs.aibuilder.core.model.Session
import com.gs.aibuilder.core.model.SessionSummary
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
    val strokes: List<FreehandStroke> = emptyList(),
    val thinking: Boolean = false,
    val modelConnected: Boolean = false,
    val sessions: List<SessionSummary> = emptyList(),
    val sessionId: String = "",
    val error: String? = null
)

class StudioViewModel(
    private val settings: LlmSettings,
    private val store: SessionStore
) : ViewModel() {

    private val _state = MutableStateFlow(StudioState(modelConnected = settings.configured))
    val state: StateFlow<StudioState> = _state.asStateFlow()

    private var density: Float = 2f

    init {
        newSession()
    }

    fun setDensity(value: Float) {
        density = value
    }

    fun setApiKey(key: String) {
        settings.apiKey = key
        _state.update { it.copy(modelConnected = settings.configured) }
    }

    fun setThinking(value: Boolean) {
        settings.thinking = value
    }

    fun setModel(model: String) {
        settings.model = model
    }

    fun setBaseUrl(url: String) {
        settings.baseUrl = url
    }

    fun newSession() {
        _state.value = StudioState(
            modelConnected = settings.configured,
            sessions = store.list(),
            sessionId = UUID.randomUUID().toString()
        )
    }

    fun openSession(id: String) {
        val session = store.load(id) ?: return
        _state.value = StudioState(
            messages = session.messages,
            blocks = session.blocks,
            annotations = session.annotations,
            modelConnected = settings.configured,
            sessions = store.list(),
            sessionId = session.id
        )
    }

    fun deleteSession(id: String) {
        store.delete(id)
        if (_state.value.sessionId == id) {
            newSession()
        } else {
            _state.update { it.copy(sessions = store.list()) }
        }
    }

    fun send(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val userMessage = Message(id = UUID.randomUUID().toString(), role = Role.USER, text = clean)
        _state.update { it.copy(messages = it.messages + userMessage, thinking = true, error = null) }
        persist()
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
                thinking = true,
                error = null
            )
        }
        persist()
        callAgent(UserInput.ChoicePicked(messageId, picked))
    }

    fun annotate(annotation: Annotation) {
        _state.update { it.copy(annotations = it.annotations + annotation, thinking = true, error = null) }
        persist()
        callAgent(UserInput.Annotated(annotation))
    }

    fun clearAnnotation(id: String) {
        _state.update { s -> s.copy(annotations = s.annotations.filterNot { it.id == id }) }
        persist()
    }

    fun addStroke(stroke: FreehandStroke) {
        _state.update { it.copy(strokes = it.strokes + stroke) }
        persist()
    }

    fun clearStrokes() {
        _state.update { it.copy(strokes = emptyList()) }
        persist()
    }

    fun addBlock(block: Block) {
        _state.update { it.copy(blocks = it.blocks + block) }
        persist()
    }

    fun moveBlock(id: String, dx: Float, dy: Float) {
        _state.update { s ->
            s.copy(
                blocks = s.blocks.map { b ->
                    if (b.id == id) b.withFrame(b.frame.copy(x = b.frame.x + dx, y = b.frame.y + dy)) else b
                }
            )
        }
        persist()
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
        persist()
    }

    fun removeBlock(id: String) {
        _state.update { s ->
            s.copy(
                blocks = s.blocks.filterNot { it.id == id },
                annotations = s.annotations.filterNot { it.blockId == id }
            )
        }
        persist()
    }

    /** MockAgent 有对话状态（提问到第几轮），必须复用同一个实例，不能每次新建。 */
    private val mockAgent = MockAgent()

    private fun currentAgent(): IdeationAgent =
        if (settings.configured) LlmAgent(settings.client()) else mockAgent

    private fun callAgent(input: UserInput) {
        viewModelScope.launch {
            val snapshot = _state.value
            val placeholderId = UUID.randomUUID().toString()
            _state.update {
                it.copy(
                    messages = it.messages + Message(placeholderId, Role.AGENT, ""),
                    thinking = true,
                    error = null
                )
            }
            val request = AgentRequest(
                conversation = snapshot.messages,
                blocks = snapshot.blocks,
                annotations = snapshot.annotations,
                input = input,
                density = density
            )
            val agent = currentAgent()
            var raw = ""
            val turn = try {
                agent.handle(request) { chunk ->
                    raw += chunk
                    val partial = PartialReply.extract(raw)
                    if (partial.isNotEmpty()) {
                        _state.update { st ->
                            st.copy(
                                messages = st.messages.map { m ->
                                    if (m.id == placeholderId) m.copy(text = partial) else m
                                }
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                _state.update { st ->
                    st.copy(
                        messages = st.messages.map { m ->
                            if (m.id == placeholderId) {
                                m.copy(text = "模型没接上：" + (e.message ?: e.javaClass.simpleName))
                            } else {
                                m
                            }
                        },
                        error = e.message
                    )
                }
                return@launch
            }
            val replacedIds = turn.replacedBlocks.map { it.id }.toSet()
            val blocks = _state.value.blocks.filterNot { it.id in replacedIds } + turn.replacedBlocks + turn.newBlocks
            _state.update { st ->
                st.copy(
                    messages = st.messages.map { m ->
                        if (m.id == placeholderId) {
                            m.copy(
                                text = turn.text,
                                choices = turn.choices,
                                choiceMode = turn.choiceMode,
                                canvasNote = turn.canvasNote
                            )
                        } else {
                            m
                        }
                    },
                    blocks = blocks,
                    thinking = false
                )
            }
            persist()
        }
    }

    private fun persist() {
        val s = _state.value
        if (s.messages.isEmpty() && s.blocks.isEmpty()) return
        val title = s.messages.firstOrNull { it.role == Role.USER }?.text?.take(24)?.ifBlank { "未命名" } ?: "未命名"
        val now = System.currentTimeMillis()
        store.save(
            Session(
                id = s.sessionId,
                title = title,
                createdAt = now,
                updatedAt = now,
                messages = s.messages,
                blocks = s.blocks,
                annotations = s.annotations
            )
        )
        _state.update { it.copy(sessions = store.list()) }
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = context.applicationContext
                StudioViewModel(LlmSettings(app), SessionStore(app))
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
    is com.gs.aibuilder.core.model.ShapeBlock -> copy(frame = frame)
}