package com.gs.aibuilder.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gs.aibuilder.core.model.SessionSummary
import com.gs.aibuilder.core.store.StudioState
import com.gs.aibuilder.core.store.StudioViewModel
import com.gs.aibuilder.ui.canvas.CanvasPanel
import com.gs.aibuilder.ui.chat.ChatPanel
import com.gs.aibuilder.ui.theme.Accent
import com.gs.aibuilder.ui.theme.AccentGlow
import com.gs.aibuilder.ui.theme.AccentSoft
import com.gs.aibuilder.ui.theme.CanvasBase
import com.gs.aibuilder.ui.theme.Hair
import com.gs.aibuilder.ui.theme.IconHistory
import com.gs.aibuilder.ui.theme.IconPlus
import com.gs.aibuilder.ui.theme.Ink
import com.gs.aibuilder.ui.theme.InkDeep
import com.gs.aibuilder.ui.theme.Panel
import com.gs.aibuilder.ui.theme.TextDim
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * 分隔条的三档：偏左 / 均衡 / 偏右。
 * 拖到附近会被吸过去，松手再补一段带阻尼的动画，不会生硬卡死。
 */
private val SnapRatios = listOf(0.38f, 0.5f, 0.62f)

private fun nearestSnap(value: Float): Float =
    SnapRatios.minByOrNull { abs(it - value) } ?: value

/** 磁吸：离档位越近拉得越狠，但不会越过档位。 */
private fun magnet(raw: Float): Float {
    val near = nearestSnap(raw)
    val dist = abs(near - raw)
    val pull = ((0.035f - dist) / 0.035f).coerceIn(0f, 1f) * 0.9f
    return raw + (near - raw) * pull
}

/**
 * 工作台：进来就是「对话 + AI 空间」两块并排，中间一条可拖的分隔。
 * 没有左侧常驻导航，没有标题栏，没有教学引导。
 */
@Composable
fun StudioRoot() {
    val context = LocalContext.current
    val vm: StudioViewModel = viewModel(factory = StudioViewModel.factory(context))
    val state by vm.state.collectAsState()
    val density = LocalDensity.current.density
    SideEffect { vm.setDensity(density) }

    var showSessions by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var focusChat by remember { mutableStateOf(0) }

    // 对话区占多宽（0~1）。拖动时直接跟手，松手后补间到档位。
    var ratio by remember { mutableFloatStateOf(0.5f) }
    var releaseJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()

    Box(
        Modifier
            .fillMaxSize()
            .background(InkDeep)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val totalWidth = with(LocalDensity.current) { maxWidth.toPx() }

            Row(Modifier.fillMaxSize()) {
                // ── 对话区 ──
                Box(
                    Modifier
                        .weight(ratio)
                        .fillMaxHeight()
                        .background(Panel)
                ) {
                    ChatPanel(
                        state = state,
                        modelConnected = state.modelConnected,
                        provider = state.provider,
                        focusRequest = focusChat,
                        onSend = { vm.send(it) },
                        onPick = { id, label -> vm.pick(id, label) },
                        onToggleProvider = { vm.toggleProvider() },
                        onOpenSettings = { showSettings = true }
                    )
                    // 左上角只留一个入口：历史。要用的时候才呼出来。
                    LineIconButton(
                        icon = { c -> IconHistory(Modifier.size(16.dp), color = c) },
                        onClick = { showSessions = true },
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                        size = 34.dp,
                        background = Ink.copy(alpha = 0.72f),
                        borderColor = Hair,
                        tint = TextDim,
                        tag = "open-history"
                    )
                }

                SplitHandle(
                    totalWidth = totalWidth,
                    ratio = ratio,
                    onDrag = { v ->
                        // 手指一动，之前那段吸附动画就作废
                        releaseJob?.cancel()
                        releaseJob = null
                        ratio = v
                    },
                    onRelease = { target ->
                        releaseJob?.cancel()
                        releaseJob = scope.launch {
                            val from = ratio
                            val start = withFrameNanos { it }
                            val duration = 320_000_000L
                            while (true) {
                                val now = withFrameNanos { it }
                                val t = ((now - start).toFloat() / duration).coerceIn(0f, 1f)
                                ratio = from + (target - from) * FastOutSlowInEasing.transform(t)
                                if (t >= 1f) break
                            }
                        }
                    },
                    onCycle = {
                        val cur = ratio
                        val idx = SnapRatios.indexOfFirst { abs(it - cur) < 0.02f }
                        val next = if (idx < 0) 1 else (idx + 1) % SnapRatios.size
                        releaseJob?.cancel()
                        releaseJob = scope.launch {
                            val from = ratio
                            val start = withFrameNanos { it }
                            val duration = 320_000_000L
                            while (true) {
                                val now = withFrameNanos { it }
                                val t = ((now - start).toFloat() / duration).coerceIn(0f, 1f)
                                ratio = from + (SnapRatios[next] - from) * FastOutSlowInEasing.transform(t)
                                if (t >= 1f) break
                            }
                        }
                    }
                )

                // ── AI 空间 ──
                Box(
                    Modifier
                        .weight(1f - ratio)
                        .fillMaxHeight()
                        .background(CanvasBase)
                ) {
                    CanvasPanel(
                        state = state,
                        onAnnotate = { vm.annotate(it) },
                        onClearAnnotation = { vm.clearAnnotation(it) },
                        onMoveBlock = { id, dx, dy -> vm.moveBlock(id, dx, dy) },
                        onArrange = { vm.arrangeBlocks() },
                        onAddBlock = { vm.addBlock(it) },
                        onAddStroke = { vm.addStroke(it) },
                        onAskAi = { focusChat += 1 }
                    )
                }
            }
        }

        // ── 历史对话：抽屉 ──
        HistoryDrawer(
            visible = showSessions,
            sessions = state.sessions,
            currentId = state.sessionId,
            onOpen = { id ->
                vm.openSession(id)
                showSessions = false
            },
            onDelete = { vm.deleteSession(it) },
            onNew = {
                vm.newSession()
                showSessions = false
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

/**
 * 中间那条分隔线。
 *
 * 默认是几乎看不见的一根暗白线；手指按上去就变粗、提亮，松手复原。
 * 拖动实时跟手，靠近档位会被磁吸，松手补一段带阻尼的动画。
 */
@Composable
private fun SplitHandle(
    totalWidth: Float,
    ratio: Float,
    onDrag: (Float) -> Unit,
    onRelease: (Float) -> Unit,
    onCycle: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val ratioNow = rememberUpdatedState(ratio)
    val glow by animateFloatAsState(
        targetValue = if (pressed) 1f else 0.26f,
        animationSpec = tween(150),
        label = "handleGlow"
    )
    val thick by animateDpAsState(
        targetValue = if (pressed) 3.5.dp else 1.5.dp,
        animationSpec = tween(150),
        label = "handleThick"
    )

    Box(
        Modifier
            .width(20.dp)
            .fillMaxHeight()
            .pointerInput(totalWidth) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    val startRatio = ratioNow.value
                    var moved = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.changedToUpIgnoreConsumed()) break
                        val dx = change.position.x - down.position.x
                        if (!moved && abs(dx) > 4.dp.toPx()) moved = true
                        if (moved) {
                            change.consume()
                            val raw = (startRatio + dx / totalWidth).coerceIn(0.24f, 0.78f)
                            onDrag(magnet(raw))
                        }
                    }
                    pressed = false
                    if (moved) onRelease(nearestSnap(ratioNow.value)) else onCycle()
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .width(thick)
                .fillMaxHeight(0.34f)
                .background(Color.White.copy(alpha = glow), RoundedCornerShape(2.dp))
        )
    }
}

/**
 * 历史对话抽屉：从左边滑出来，盖在对话区上面，不用时收走，不占画布宽度。
 * 新建会话的入口放在抽屉右下角。
 */
@Composable
private fun HistoryDrawer(
    visible: Boolean,
    sessions: List<SessionSummary>,
    currentId: String,
    onOpen: (String) -> Unit,
    onDelete: (String) -> Unit,
    onNew: () -> Unit,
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
                    .border(
                        1.dp,
                        Hair,
                        RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp)
                    )
            ) {
                Column(Modifier.fillMaxSize()) {
                    SessionList(
                        sessions = sessions,
                        currentId = currentId,
                        onOpen = onOpen,
                        onDelete = onDelete,
                        modifier = Modifier.weight(1f)
                    )
                    // 新建会话：抽屉右下角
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
