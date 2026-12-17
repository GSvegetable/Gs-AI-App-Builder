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
import com.gs.aibuilder.core.model.BulletsBlock
import com.gs.aibuilder.core.model.ImageBlock
import com.gs.aibuilder.core.model.PaletteBlock
import com.gs.aibuilder.core.model.ShapeBlock
import com.gs.aibuilder.core.model.SketchBlock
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
    val error: String? = null,
    /** 手动拖过的块：钉住，代码排布时不再移动它们 */
    val pinned: Set<String> = emptySet()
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
            pinned = session.pinned.toSet(),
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
                },
                // 手动拖过的块钉住：以后代码排布（新块落位、整理）都不再动它
                pinned = s.pinned + id
            )
        }
        persist()
    }

    fun arrangeBlocks() {
        _state.update { s ->
            // 钉住的块原地不动，其余按顺序重新找空位
            val pinnedBlocks = s.blocks.filter { it.id in s.pinned }
            val movable = s.blocks.filter { it.id !in s.pinned }.sortedBy { it.frame.y }
            val placed = pinnedBlocks.toMutableList()
            movable.forEach { b ->
                val spot = findFreeSpot(
                    anchor = placed.lastOrNull()?.frame,
                    w = b.frame.w,
                    h = b.frame.h,
                    obstacles = placed.map { it.frame }
                )
                placed.add(b.withFrame(spot))
            }
            s.copy(blocks = placed)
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
            val (spec, blocks) = applyTurn(
                existingSpec = _state.value.spec,
                existingBlocks = _state.value.blocks,
                deltas = turn.specDeltas,
                incoming = turn.replacedBlocks + turn.newBlocks
            )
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
                spec = s.spec,
                pinned = s.pinned.toList()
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
 * 把模型这一轮交回来的东西并进存量：条目增量、卡片同步、去重、自动排版。
 *
 * - 带 blockId 的增量：更新条目的文字 / 状态 / parent，同时把对应卡片上的文字改掉
 * - 没带 blockId 的增量：新建一条条目；这一轮要是已经为它发过块，就用那块当卡片（同一件事只留一块）
 * - 新块不认模型给的坐标：代码在它来源块（parent 指向的块）旁边找不重叠的空位
 * - 同 id 的块是替换：保留原来的位置，不动（手动拖过的块本来就钉在原处）
 */
internal fun applyTurn(
    existingSpec: List<SpecItem>,
    existingBlocks: List<Block>,
    deltas: List<SpecDelta>,
    incoming: List<Block>
): Pair<List<SpecItem>, List<Block>> {
    val items = existingSpec.toMutableList()
    val blocks = existingBlocks.toMutableList()

    // 1) 同 id 的块是替换：内容换新，位置留着
    val fresh = ArrayList<Block>()
    incoming.forEach { b ->
        val at = blocks.indexOfFirst { it.id == b.id }
        if (at >= 0) {
            blocks[at] = b.withFrame(blocks[at].frame)
        } else if (fresh.none { it.id == b.id }) {
            fresh.add(b)
        }
    }

    // 2) 条目增量
    deltas.forEach { delta ->
        val bid = delta.blockId
        if (bid != null) {
            val index = items.indexOfFirst { it.blockId == bid }
            val fallback = blocks.firstOrNull { it.id == bid }?.label
                ?: fresh.firstOrNull { it.id == bid }?.label
                ?: bid
            val text = delta.text.ifBlank { items.getOrNull(index)?.text ?: fallback }
            if (index >= 0) {
                val old = items[index]
                items[index] = old.copy(
                    text = text,
                    status = delta.status,
                    parent = delta.parent ?: old.parent
                )
            } else {
                items.add(
                    SpecItem(id = bid, text = text, status = delta.status, blockId = bid, parent = delta.parent)
                )
            }
            // 卡片上的字跟着条目走（顶部标签和卡片不能一个新一个旧）
            val bi = blocks.indexOfFirst { it.id == bid }
            if (bi >= 0) blocks[bi] = blocks[bi].withSpecText(text)
            val fi = fresh.indexOfFirst { it.id == bid }
            if (fi >= 0) fresh[fi] = fresh[fi].withSpecText(text)
        } else {
            // 新条目：这一轮已经为它发过块（同一件事），就不再另生一张文字卡
            val existing = fresh.firstOrNull { sameThing(it, delta.text) }
            val cardId: String
            if (existing != null) {
                cardId = existing.id
            } else {
                cardId = "spec-" + UUID.randomUUID().toString().take(6)
                fresh.add(
                    TextBlock(
                        id = cardId,
                        // 标题用条目文字的前几个字，不拿状态当标题
                        label = titleOf(delta.text),
                        frame = Frame(24f, 24f, 320f, 110f),
                        body = delta.text
                    )
                )
            }
            items.add(
                SpecItem(id = cardId, text = delta.text, status = delta.status, blockId = cardId, parent = delta.parent)
            )
        }
    }

    // 3) 自动排版：新块挨着它的来源块（parent），没有来源就挨着最后一块；碰撞检测找空位
    val placed = blocks.toMutableList()
    fresh.forEach { b ->
        val item = items.firstOrNull { it.blockId == b.id }
        val fromParent = item?.parent?.let { pid ->
            val parentItem = items.firstOrNull { it.blockId == pid } ?: items.firstOrNull { it.id == pid }
            val parentBlockId = parentItem?.blockId ?: pid
            placed.firstOrNull { it.id == parentBlockId }?.frame
        }
        val anchor = fromParent ?: placed.lastOrNull { it.id != b.id }?.frame
        val spot = findFreeSpot(anchor, b.frame.w, b.frame.h, placed.map { it.frame })
        placed.add(b.withFrame(spot))
    }
    return items to placed
}

/** 在来源块旁边找一块不和任何已有块重叠的空位。四个正方向先试，再从近到远一圈圈往外找。 */
internal fun findFreeSpot(
    anchor: Frame?,
    w: Float,
    h: Float,
    obstacles: List<Frame>,
    gap: Float = 16f
): Frame {
    val baseX = anchor?.x ?: 24f
    val baseY = anchor?.y ?: 24f
    fun free(x: Float, y: Float): Boolean = obstacles.none { o ->
        !(x + w + gap <= o.x || o.x + o.w + gap <= x || y + h + gap <= o.y || o.y + o.h + gap <= y)
    }
    if (anchor != null) {
        listOf(
            anchor.x + anchor.w + gap to anchor.y,
            anchor.x to anchor.y + anchor.h + gap,
            anchor.x - w - gap to anchor.y,
            anchor.x to anchor.y - h - gap
        ).forEach { (x, y) -> if (free(x, y)) return Frame(x, y, w, h) }
    } else {
        if (free(baseX, baseY)) return Frame(baseX, baseY, w, h)
    }
    val stepX = w + gap
    val stepY = h + gap
    for (ring in 1..16) {
        for (dy in -ring..ring) {
            for (dx in -ring..ring) {
                if (maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy)) != ring) continue
                val x = baseX + dx * stepX
                val y = baseY + dy * stepY
                if (free(x, y)) return Frame(x, y, w, h)
            }
        }
    }
    return Frame(baseX, baseY + (obstacles.size + 1) * stepY, w, h)
}

/** 自动生成的卡片：标题用条目文字的前几个字，不拿状态当标题。 */
internal fun titleOf(text: String): String {
    val t = text.trim().replace("\n", " ")
    if (t.isEmpty()) return "条目"
    return if (t.length <= 8) t else t.take(8)
}

/** 同一件事的判断：块标题或正文已经就是这条条目。 */
private fun sameThing(block: Block, text: String): Boolean {
    val t = text.trim()
    if (t.isEmpty()) return false
    val label = block.label.trim()
    val body = when (block) {
        is TextBlock -> block.body
        is BulletsBlock -> block.items.joinToString(" ")
        is PaletteBlock -> block.caption
        is ImageBlock -> block.caption
        is SketchBlock -> block.caption
        is ShapeBlock -> block.caption
    }.trim()
    if (label == t || body == t || label == titleOf(t)) return true
    val shorter = minOf(body.length, t.length)
    return shorter >= 4 && (body.contains(t) || t.contains(body))
}

/** 条目文字变了：把对应卡片上的正文跟着改掉。 */
internal fun Block.withSpecText(text: String): Block = when (this) {
    is TextBlock -> copy(body = text)
    is BulletsBlock -> copy(items = listOf(text))
    is PaletteBlock -> copy(caption = text)
    is ImageBlock -> copy(caption = text)
    is SketchBlock -> copy(caption = text)
    is ShapeBlock -> copy(caption = text)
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
