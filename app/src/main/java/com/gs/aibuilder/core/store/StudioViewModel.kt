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
import com.gs.aibuilder.core.llm.LlmProvider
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
import com.gs.aibuilder.core.model.SpecDelta
import com.gs.aibuilder.core.model.SpecItem
import com.gs.aibuilder.core.model.SpecStatus
import com.gs.aibuilder.core.model.TextBlock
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
    val spec: List<SpecItem> = emptyList(),
    val thinking: Boolean = false,
    val modelConnected: Boolean = false,
    val provider: LlmProvider = LlmProvider.DEEPSEEK,
    val apiKey: String = "",
    val baseUrl: String = "",
    val model: String = "",
    val sessions: List<SessionSummary> = emptyList(),
    val sessionId: String = "",
    val error: String? = null
)

class StudioViewModel(
    private val settings: LlmSettings,
    private val store: SessionStore
) : ViewModel() {

    private val _state = MutableStateFlow(
        StudioState(
            modelConnected = settings.configured,
            provider = settings.provider,
            apiKey = settings.apiKeyOf(settings.provider),
            baseUrl = settings.baseUrlOf(settings.provider),
            model = settings.modelOf(settings.provider),
            thinking = settings.thinking
        )
    )
    val state: StateFlow<StudioState> = _state.asStateFlow()

    private var density: Float = 2f

    init {
        newSession()
    }

    fun setDensity(value: Float) {
        density = value
    }

    fun setApiKey(key: String) {
        settings.setApiKey(settings.provider, key)
        _state.update { it.copy(modelConnected = settings.configured, apiKey = key) }
    }

    fun setThinking(value: Boolean) {
        settings.thinking = value
        _state.update { it.copy(thinking = value) }
    }

    fun setModel(model: String) {
        settings.setModel(settings.provider, model)
        _state.update { it.copy(model = model) }
    }

    fun setBaseUrl(url: String) {
        settings.setBaseUrl(settings.provider, url)
        _state.update { it.copy(baseUrl = url) }
    }

    /** 设置里选定来源：切过去就换一整套地址 / 模型 / key。 */
    fun applyProvider(provider: LlmProvider, key: String, base: String, model: String, thinking: Boolean) {
        settings.provider = provider
        settings.setApiKey(provider, key)
        settings.setBaseUrl(provider, base)
        settings.setModel(provider, model)
        settings.thinking = thinking
        _state.update {
            it.copy(
                provider = provider,
                modelConnected = settings.configured,
                apiKey = key,
                baseUrl = base,
                model = model,
                thinking = thinking,
                error = null
            )
        }
    }

    /** 一键切换：在 DeepSeek 和本地模型之间跳，保留两边各自存好的配置。 */
    fun toggleProvider() {
        val next = if (settings.provider == LlmProvider.DEEPSEEK) {
            LlmProvider.LOCAL
        } else {
            LlmProvider.DEEPSEEK
        }
        settings.provider = next
        _state.update {
            it.copy(
                provider = next,
                modelConnected = settings.configured,
                apiKey = settings.apiKeyOf(next),
                baseUrl = settings.baseUrlOf(next),
                model = settings.modelOf(next),
                error = null
            )
        }
    }

    fun newSession() {
        _state.value = StudioState(
            modelConnected = settings.configured,
            provider = settings.provider,
            apiKey = settings.apiKeyOf(settings.provider),
            baseUrl = settings.baseUrlOf(settings.provider),
            model = settings.modelOf(settings.provider),
            thinking = settings.thinking,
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
            spec = session.spec,
            modelConnected = settings.configured,
            provider = settings.provider,
            apiKey = settings.apiKeyOf(settings.provider),
            baseUrl = settings.baseUrlOf(settings.provider),
            model = settings.modelOf(settings.provider),
            thinking = settings.thinking,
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
            val userReplies = snapshot.messages.count { it.role == Role.USER }
            val extraSystem = closingSystemFor(userReplies)
            val request = AgentRequest(
                conversation = snapshot.messages,
                blocks = snapshot.blocks,
                annotations = snapshot.annotations,
                input = input,
                density = density,
                spec = snapshot.spec,
                extraSystem = extraSystem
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
                        // 出错也要收起「正在想…」，否则界面会一直卡在思考中
                        thinking = false,
                        error = e.message
                    )
                }
                return@launch
            }
            val replacedIds = turn.replacedBlocks.map { it.id }.toSet()
            val merged = _state.value.blocks.filterNot { it.id in replacedIds } + turn.replacedBlocks + turn.newBlocks
            val (spec, blocks) = mergeSpec(_state.value.spec, turn.specDeltas, merged)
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
                    spec = spec,
                    thinking = false
                )
            }
            persist()
        }
    }

    /** 白板上某个块的条目状态：没有条目就是已定。 */
    fun statusOf(blockId: String): SpecStatus =
        _state.value.spec.firstOrNull { it.blockId == blockId }?.status ?: SpecStatus.FIXED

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
                annotations = s.annotations,
                spec = s.spec
            )
        )
        _state.update { it.copy(sessions = store.list()) }
    }

    companion object {
        /** 只数用户的回复；到这一轮就出摘要，用户继续说就接着聊。 */
        const val SUMMARY_ROUND = 6

        const val CLOSING_SENTENCE =
            "这是最后一轮。不再提问，给一页想法摘要：结论，由我的哪几条回答推出，接下来要查什么。"

        fun factory(context: Context): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = context.applicationContext
                StudioViewModel(LlmSettings(app), SessionStore(app))
            }
        }
    }
}

/**
 * 合并模型给的条目增量：模型只报新增和状态变化，这里并进存量。
 * 带 blockId 的更新那个块的状态；没带 blockId 的新建一个待定节点。
 *
 * 抽成顶层函数是为了能单独测——模型增量合并是最容易悄悄坏掉的一步。
 */
internal fun mergeSpec(
    existing: List<SpecItem>,
    deltas: List<SpecDelta>,
    blocks: List<Block>
): Pair<List<SpecItem>, List<Block>> {
    if (deltas.isEmpty()) return existing to blocks
    val items = existing.toMutableList()
    var workingBlocks = blocks
    deltas.forEach { delta ->
        val bid = delta.blockId
        if (bid != null) {
            val index = items.indexOfFirst { it.blockId == bid }
            if (index >= 0) {
                items[index] = items[index].copy(text = delta.text, status = delta.status)
            } else {
                items.add(SpecItem(id = bid, text = delta.text, status = delta.status, blockId = bid))
            }
        } else {
            val newId = "spec-" + UUID.randomUUID().toString().take(6)
            val pendingBlock = TextBlock(
                id = newId, label = "待定",
                frame = Frame(24f, 24f + workingBlocks.size * 150f, 300f, 110f),
                body = delta.text
            )
            workingBlocks = workingBlocks + pendingBlock
            items.add(SpecItem(id = newId, text = delta.text, status = delta.status, blockId = newId))
        }
    }
    return items to workingBlocks
}

/** 只数用户的回复；到第 6 轮才追加收口句。抽出来是为了能单独测。 */
internal fun closingSystemFor(userReplies: Int): String =
    if (userReplies == StudioViewModel.SUMMARY_ROUND) "\n\n" + StudioViewModel.CLOSING_SENTENCE else ""

private fun Block.withFrame(frame: Frame): Block = when (this) {
    is com.gs.aibuilder.core.model.TextBlock -> copy(frame = frame)
    is com.gs.aibuilder.core.model.ImageBlock -> copy(frame = frame)
    is com.gs.aibuilder.core.model.SketchBlock -> copy(frame = frame)
    is com.gs.aibuilder.core.model.PaletteBlock -> copy(frame = frame)
    is com.gs.aibuilder.core.model.BulletsBlock -> copy(frame = frame)
    is com.gs.aibuilder.core.model.ShapeBlock -> copy(frame = frame)
}
