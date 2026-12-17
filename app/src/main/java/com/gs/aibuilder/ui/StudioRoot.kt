package com.gs.aibuilder.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text as M3Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gs.aibuilder.core.model.Annotation
import com.gs.aibuilder.core.model.Choice
import com.gs.aibuilder.core.model.NormRect
import com.gs.aibuilder.core.model.Role
import com.gs.aibuilder.core.model.SessionSummary
import com.gs.aibuilder.core.store.StudioState
import com.gs.aibuilder.core.store.StudioViewModel
import com.gs.aibuilder.ui.canvas.CanvasMode
import com.gs.aibuilder.ui.canvas.CanvasPanel
import com.gs.aibuilder.ui.canvas.modeHint
import com.gs.aibuilder.ui.chat.TranscriptPanel
import com.gs.aibuilder.ui.theme.Accent
import com.gs.aibuilder.ui.theme.AccentGlow
import com.gs.aibuilder.ui.theme.AccentSoft
import com.gs.aibuilder.ui.theme.CanvasBase
import com.gs.aibuilder.ui.theme.Hair
import com.gs.aibuilder.ui.theme.IconArrowUp
import com.gs.aibuilder.ui.theme.IconClose
import com.gs.aibuilder.ui.theme.IconCrop
import com.gs.aibuilder.ui.theme.IconCursor
import com.gs.aibuilder.ui.theme.IconHistory
import com.gs.aibuilder.ui.theme.IconMic
import com.gs.aibuilder.ui.theme.IconNote
import com.gs.aibuilder.ui.theme.IconPen
import com.gs.aibuilder.ui.theme.IconPlus
import com.gs.aibuilder.ui.theme.IconShape
import com.gs.aibuilder.ui.theme.IconSliders
import com.gs.aibuilder.ui.theme.Ink
import com.gs.aibuilder.ui.theme.InkDeep
import com.gs.aibuilder.ui.theme.Panel
import com.gs.aibuilder.ui.theme.PanelHi
import com.gs.aibuilder.ui.theme.Text
import com.gs.aibuilder.ui.theme.TextDim
import com.gs.aibuilder.ui.theme.TextFaint
import kotlinx.coroutines.delay
import java.util.UUID

private enum class BottomMenu { NONE, TOOLS, BLOCK_ACTIONS }

private data class PendingMark(
    val blockId: String,
    val blockLabel: String,
    val rect: NormRect
)

/**
 * 全屏画布工作台。
 *
 * 屏幕只有画布；对话降级成叠在画布上的浮层：底部输入栏常驻，
 * AI 回复是一小段会淡出的浮字，选项是输入栏上方两颗胶囊，上滑看完整对话。
 */
@Composable
fun StudioRoot() {
    val context = LocalContext.current
    val vm: StudioViewModel = viewModel(factory = StudioViewModel.factory(context))
    val state by vm.state.collectAsState()

    var showSessions by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showTranscript by remember { mutableStateOf(false) }
    var mode by remember { mutableStateOf(CanvasMode.SELECT) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var menu by remember { mutableStateOf(BottomMenu.NONE) }
    var pendingMark by remember { mutableStateOf<PendingMark?>(null) }
    var toastVisible by remember { mutableStateOf(false) }
    var hint by remember { mutableStateOf<String?>(null) }
    var input by remember { mutableStateOf("") }

    val lastAgent = state.messages.lastOrNull { it.role == Role.AGENT && it.text.isNotBlank() }
    val pendingChoices = if (!state.thinking && pendingMark == null && mode == CanvasMode.SELECT) {
        lastAgent?.takeIf { it.choices.isNotEmpty() && it.picked.isEmpty() }?.choices
    } else {
        null
    }

    // 新回复落地：浮出来 5 秒，然后淡出，只留一条「最近一条」细条
    LaunchedEffect(lastAgent?.id, state.thinking) {
        if (state.thinking) {
            toastVisible = false
            return@LaunchedEffect
        }
        if (lastAgent != null) {
            toastVisible = true
            delay(5000)
            toastVisible = false
        }
    }
    LaunchedEffect(hint) {
        if (hint != null) {
            delay(1800)
            hint = null
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(InkDeep)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // ── 满屏画布 ──
        CanvasPanel(
            state = state,
            mode = mode,
            selectedId = selectedId,
            onSelect = { id ->
                selectedId = id
                if (id != null) menu = BottomMenu.NONE else if (menu == BottomMenu.BLOCK_ACTIONS) menu = BottomMenu.NONE
            },
            onMoveBlock = { id, dx, dy -> vm.moveBlock(id, dx, dy) },
            onArrange = { vm.arrangeBlocks() },
            onAddBlock = { vm.addBlock(it) },
            onAddStroke = { vm.addStroke(it) },
            onMark = { blockId, blockLabel, rect ->
                pendingMark = PendingMark(blockId, blockLabel, rect)
                menu = BottomMenu.NONE
            },
            onLongPressEmpty = {
                selectedId = null
                menu = BottomMenu.TOOLS
            },
            onLongPressBlock = { id ->
                selectedId = id
                menu = BottomMenu.BLOCK_ACTIONS
            },
            modifier = Modifier.fillMaxSize()
        )

        // ── 左上角：历史（时钟） ──
        LineIconButton(
            icon = { c -> IconHistory(Modifier.size(16.dp), color = c) },
            onClick = { showSessions = true },
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            size = 36.dp,
            background = Ink.copy(alpha = 0.72f),
            borderColor = Hair,
            tint = TextDim,
            tag = "open-history"
        )

        // ── 底部浮层区（一次只浮一层） ──
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (hint != null) {
                M3Text(
                    hint ?: "",
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .background(Ink.copy(alpha = 0.9f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    color = TextDim,
                    fontSize = 11.sp
                )
            }

            // 回复浮层 / 最近一条（圈注或工具生效时让位）
            if (pendingMark == null && mode == CanvasMode.SELECT && menu == BottomMenu.NONE && lastAgent != null) {
                if (toastVisible && !showTranscript) {
                    ReplyToast(
                        text = lastAgent.text,
                        canvasNote = lastAgent.canvasNote,
                        onOpen = {
                            toastVisible = false
                            showTranscript = true
                        },
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                } else if (!showTranscript) {
                    RecentBar(
                        onClick = { showTranscript = true },
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
            }

            // 选项胶囊
            if (pendingChoices != null) {
                ChoiceCapsules(
                    choices = pendingChoices,
                    enabled = !state.thinking,
                    onPick = { label -> vm.pick(lastAgent?.id ?: "", label) },
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            // 工具托盘 / 块操作
            when {
                menu == BottomMenu.TOOLS -> {
                    ToolPalette(
                        mode = mode,
                        onPick = { m ->
                            mode = m
                            menu = BottomMenu.NONE
                        },
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                menu == BottomMenu.BLOCK_ACTIONS && selectedId != null -> {
                    val target = state.blocks.firstOrNull { it.id == selectedId }
                    BlockActions(
                        label = target?.label?.ifBlank { "这块" } ?: "这块",
                        onAnnotate = {
                            mode = CanvasMode.RECT
                            menu = BottomMenu.NONE
                        },
                        onDelete = {
                            selectedId?.let { vm.removeBlock(it) }
                            selectedId = null
                            menu = BottomMenu.NONE
                        },
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
            }

            // 底部一条：圈注条 / 工具条 / 输入栏
            when {
                pendingMark != null -> AnnotateBar(
                    mark = pendingMark!!,
                    onCancel = { pendingMark = null },
                    onConfirm = { note ->
                        val m = pendingMark
                        if (m != null) {
                            vm.annotate(
                                Annotation(
                                    id = UUID.randomUUID().toString(),
                                    blockId = m.blockId,
                                    blockLabel = m.blockLabel,
                                    rect = m.rect,
                                    note = note
                                )
                            )
                        }
                        pendingMark = null
                        mode = CanvasMode.SELECT
                        selectedId = null
                    }
                )
                mode != CanvasMode.SELECT -> ToolStrip(
                    mode = mode,
                    onExit = {
                        mode = CanvasMode.SELECT
                        selectedId = null
                    }
                )
                else -> InputBar(
                    value = input,
                    thinking = state.thinking,
                    onValueChange = { input = it },
                    onSend = {
                        if (input.isNotBlank()) {
                            vm.send(input)
                            input = ""
                            menu = BottomMenu.NONE
                            selectedId = null
                        }
                    },
                    onMic = { hint = "语音输入还没接上" }
                )
            }
        }

        // ── 上滑：完整对话流 ──
        AnimatedVisibility(
            visible = showTranscript,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(140)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(InkDeep.copy(alpha = 0.55f))
                    .clickable { showTranscript = false }
            ) {
                Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(0.62f)
                        .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                        .background(Panel)
                        .border(1.dp, Hair, RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                        .pointerInput(Unit) { detectTapGestures { } }
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            Modifier
                                .size(36.dp, 4.dp)
                                .background(Hair, RoundedCornerShape(2.dp))
                        )
                    }
                    TranscriptPanel(state, Modifier.weight(1f))
                }
            }
        }

        // ── 历史抽屉 ──
        HistoryDrawer(
            visible = showSessions,
            sessions = state.sessions,
            currentId = state.sessionId,
            onOpen = { id ->
                vm.openSession(id)
                showSessions = false
                showTranscript = false
                selectedId = null
                menu = BottomMenu.NONE
            },
            onDelete = { vm.deleteSession(it) },
            onNew = {
                vm.newSession()
                showSessions = false
                showTranscript = false
                selectedId = null
                menu = BottomMenu.NONE
            },
            onSettings = {
                showSessions = false
                showSettings = true
            },
            onDismiss = { showSessions = false }
        )
    }

    if (showSettings) {
        SettingsDialog(
            connected = state.modelConnected,
            provider = state.provider,
            apiKey = state.apiKey,
            baseUrl = state.baseUrl,
            model = state.model,
            thinking = state.thinking,
            onDismiss = { showSettings = false },
            onSave = { provider, key, base, model, thinking ->
                vm.applyProvider(provider, key, base, model, thinking)
                showSettings = false
            }
        )
    }
}

/** 回复浮层：一小段字，最多 3 行；点开/上滑看全文。 */
@Composable
private fun ReplyToast(
    text: String,
    canvasNote: String?,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Panel.copy(alpha = 0.95f))
            .border(1.dp, Hair, RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount < -6f) onOpen()
                }
            }
            .clickable { onOpen() }
            .padding(horizontal = 14.dp, vertical = 11.dp)
            .testTag("open-transcript")
    ) {
        M3Text(
            text,
            color = Text,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (canvasNote != null) {
                M3Text(
                    "画布：" + canvasNote,
                    modifier = Modifier.weight(1f),
                    color = AccentGlow.copy(alpha = 0.8f),
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            M3Text("上滑看全文", color = TextFaint, fontSize = 10.sp)
        }
    }
}

/** 浮层淡出后留的一条窄条：点开看最近一条/完整对话。 */
@Composable
private fun RecentBar(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Panel.copy(alpha = 0.9f))
            .border(1.dp, Hair, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .testTag("open-transcript")
    ) {
        M3Text("最近一条 · 上滑看全文", color = TextDim, fontSize = 11.sp)
    }
}

@Composable
private fun ChoiceCapsules(
    choices: List<Choice>,
    enabled: Boolean,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        choices.forEachIndexed { index, choice ->
            val primary = index == 0
            Box(
                Modifier
                    .weight(1f, fill = false)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (primary) Accent else Panel.copy(alpha = 0.94f))
                    .border(1.dp, if (primary) Accent else Hair, RoundedCornerShape(16.dp))
                    .clickable(enabled = enabled) { onPick(choice.label) }
                    .padding(horizontal = 14.dp, vertical = 9.dp)
            ) {
                M3Text(
                    choice.label,
                    color = if (primary) Color(0xFFEAF0FA) else Text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** 长按空白画布弹出的工具托盘。 */
@Composable
private fun ToolPalette(
    mode: CanvasMode,
    onPick: (CanvasMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier
            .background(Panel.copy(alpha = 0.95f), RoundedCornerShape(16.dp))
            .border(1.dp, Hair, RoundedCornerShape(16.dp))
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ToolChip(CanvasMode.SELECT, mode, onPick, "tool-select") { c -> IconCursor(Modifier.size(17.dp), color = c) }
        ToolChip(CanvasMode.TEXT, mode, onPick, "tool-text") { c -> com.gs.aibuilder.ui.theme.IconText(Modifier.size(17.dp), color = c) }
        ToolChip(CanvasMode.SHAPE, mode, onPick, "tool-shape") { c -> IconShape(Modifier.size(17.dp), color = c) }
        ToolChip(CanvasMode.NOTE, mode, onPick, "tool-note") { c -> IconNote(Modifier.size(17.dp), color = c) }
        ToolChip(CanvasMode.PEN, mode, onPick, "tool-pen") { c -> IconPen(Modifier.size(17.dp), color = c) }
        ToolChip(CanvasMode.RECT, mode, onPick, "tool-rect") { c -> IconCrop(Modifier.size(17.dp), color = c) }
    }
}

@Composable
private fun ToolChip(
    item: CanvasMode,
    mode: CanvasMode,
    onPick: (CanvasMode) -> Unit,
    tag: String,
    icon: @Composable (Color) -> Unit
) {
    LineIconButton(
        icon = icon,
        onClick = { onPick(item) },
        size = 36.dp,
        active = mode == item,
        tint = TextDim,
        activeTint = AccentGlow,
        background = if (mode == item) AccentSoft else Color.Transparent,
        borderColor = if (mode == item) Accent.copy(alpha = 0.45f) else Color.Transparent,
        tag = tag
    )
}

/** 长按一个块：圈这块 / 删掉。 */
@Composable
private fun BlockActions(
    label: String,
    onAnnotate: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier
            .background(Panel.copy(alpha = 0.96f), RoundedCornerShape(16.dp))
            .border(1.dp, Hair, RoundedCornerShape(16.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        M3Text(
            label,
            modifier = Modifier.padding(horizontal = 8.dp).widthIn(max = 140.dp),
            color = TextDim,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        ActionChip("圈这块", AccentGlow, onAnnotate, "block-annotate")
        Spacer(Modifier.width(6.dp))
        ActionChip("删掉", Color(0xFFA8747A), onDelete, "block-delete")
    }
}

@Composable
private fun ActionChip(text: String, color: Color, onClick: () -> Unit, tag: String) {
    Box(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, Hair, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 7.dp)
            .testTag(tag)
    ) {
        M3Text(text, color = color, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

/** 工具生效时替换输入栏的细工具条。 */
@Composable
private fun ToolStrip(mode: CanvasMode, onExit: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Panel.copy(alpha = 0.96f), RoundedCornerShape(14.dp))
            .border(1.dp, Accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        M3Text(
            mode.label + modeHint(mode),
            modifier = Modifier.weight(1f),
            color = TextDim,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        LineIconButton(
            icon = { c -> IconClose(Modifier.size(13.dp), color = c) },
            onClick = onExit,
            size = 30.dp,
            tint = TextDim,
            activeTint = AccentGlow,
            tag = "tool-exit"
        )
    }
}

/** 圈注条：替换输入栏，写着圈在哪、想怎么改。 */
@Composable
private fun AnnotateBar(mark: PendingMark, onCancel: () -> Unit, onConfirm: (String) -> Unit) {
    var note by remember { mutableStateOf("") }
    val presets = listOf("太空了", "再简洁点", "换成暖色", "这块不要了")
    val canSend = note.isNotBlank()
    Column(
        Modifier
            .fillMaxWidth()
            .background(Panel, RoundedCornerShape(14.dp))
            .border(1.dp, Accent.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            M3Text(
                "圈注 · " + mark.blockLabel.ifBlank { "这块" },
                modifier = Modifier.weight(1f),
                color = AccentGlow,
                fontSize = 11.sp
            )
            LineIconButton(
                icon = { c -> IconClose(Modifier.size(12.dp), color = c) },
                onClick = onCancel,
                size = 26.dp,
                tint = TextFaint,
                tag = "annotate-cancel"
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            presets.forEach { preset ->
                val chosen = note == preset
                Box(
                    Modifier
                        .background(if (chosen) AccentSoft else PanelHi, RoundedCornerShape(9.dp))
                        .border(1.dp, if (chosen) Accent else Hair, RoundedCornerShape(9.dp))
                        .clickable { note = preset }
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    M3Text(preset, fontSize = 11.sp, color = if (chosen) AccentGlow else TextDim)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                if (note.isEmpty()) {
                    M3Text("写一句，比如：这里太空了", color = TextFaint, fontSize = 12.sp)
                }
                BasicTextField(
                    value = note,
                    onValueChange = { note = it },
                    textStyle = TextStyle(fontSize = 13.sp, color = Text),
                    modifier = Modifier.fillMaxWidth().testTag("annotate-input"),
                    cursorBrush = SolidColor(AccentGlow)
                )
            }
            LineIconButton(
                icon = { c -> IconArrowUp(Modifier.size(15.dp), color = c) },
                onClick = { onConfirm(note.trim()) },
                enabled = canSend,
                size = 32.dp,
                tint = Color(0xFFEAF0FA),
                activeTint = InkDeep,
                background = if (canSend) Accent else PanelHi,
                borderColor = if (canSend) Accent else Hair,
                shape = RoundedCornerShape(12.dp),
                tag = "annotate-send"
            )
        }
    }
}

/** 底部输入栏：文字输入 + 麦克风（有字时变发送）。 */
@Composable
private fun InputBar(
    value: String,
    thinking: Boolean,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    onMic: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val canSend = value.isNotBlank()
    val breath by rememberInfiniteTransition(label = "thinkingBorder").animateFloat(
        initialValue = 0.25f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "breath"
    )
    val borderColor = when {
        thinking -> AccentGlow.copy(alpha = breath)
        focused -> Accent.copy(alpha = 0.55f)
        else -> Hair
    }
    Row(
        Modifier
            .fillMaxWidth()
            .background(Panel.copy(alpha = 0.96f), RoundedCornerShape(14.dp))
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) {
                M3Text("说说你的念头…", color = TextFaint, fontSize = 14.sp)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                maxLines = 4,
                textStyle = TextStyle(fontSize = 14.sp, lineHeight = 21.sp, color = Text),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused }
                    .testTag("chat-input"),
                cursorBrush = SolidColor(AccentGlow)
            )
        }
        if (canSend) {
            LineIconButton(
                icon = { c -> IconArrowUp(Modifier.size(16.dp), color = c) },
                onClick = onSend,
                size = 34.dp,
                tint = Color(0xFFEAF0FA),
                activeTint = InkDeep,
                background = Accent,
                borderColor = Accent,
                shape = RoundedCornerShape(12.dp),
                tag = "chat-send"
            )
        } else {
            LineIconButton(
                icon = { c -> IconMic(Modifier.size(18.dp), color = c) },
                onClick = onMic,
                size = 34.dp,
                tint = TextDim,
                activeTint = AccentGlow,
                tag = "chat-mic"
            )
        }
    }
}

/**
 * 历史对话抽屉：从左边滑出来，盖在画布上，不用时收走。
 * 新建会话在抽屉右下角，设置在抽屉标题栏右上角。
 */
@Composable
private fun HistoryDrawer(
    visible: Boolean,
    sessions: List<SessionSummary>,
    currentId: String,
    onOpen: (String) -> Unit,
    onDelete: (String) -> Unit,
    onNew: () -> Unit,
    onSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(140)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(InkDeep.copy(alpha = 0.55f))
                    .clickable { onDismiss() }
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(tween(230)) { -it },
            exit = slideOutHorizontally(tween(190)) { -it },
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            Box(
                Modifier
                    .width(296.dp)
                    .fillMaxHeight()
                    .background(Panel)
                    .border(1.dp, Hair, RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp))
            ) {
                Column(Modifier.fillMaxSize()) {
                    SessionList(
                        sessions = sessions,
                        currentId = currentId,
                        onOpen = onOpen,
                        onDelete = onDelete,
                        onSettings = onSettings,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(end = 14.dp, bottom = 16.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        LineIconButton(
                            icon = { c -> IconPlus(Modifier.size(17.dp), color = c) },
                            onClick = onNew,
                            size = 40.dp,
                            background = AccentSoft,
                            borderColor = Accent.copy(alpha = 0.5f),
                            tint = AccentGlow,
                            tag = "new-session"
                        )
                    }
                }
            }
        }
    }
}
