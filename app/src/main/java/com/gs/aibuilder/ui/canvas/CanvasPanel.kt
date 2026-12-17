package com.gs.aibuilder.ui.canvas

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.gs.aibuilder.core.model.Annotation
import com.gs.aibuilder.core.model.Block
import com.gs.aibuilder.core.model.FreehandStroke
import com.gs.aibuilder.core.model.NormRect
import com.gs.aibuilder.core.model.PrimKind
import com.gs.aibuilder.core.model.ShapeBlock
import com.gs.aibuilder.core.model.ShapeKind
import com.gs.aibuilder.core.model.ShapePrim
import com.gs.aibuilder.core.model.SpecStatus
import com.gs.aibuilder.core.model.StrokePoint
import com.gs.aibuilder.core.model.TextBlock
import com.gs.aibuilder.core.model.Tone
import com.gs.aibuilder.core.store.StudioState
import com.gs.aibuilder.ui.LineIconButton
import com.gs.aibuilder.ui.theme.Accent
import com.gs.aibuilder.ui.theme.AccentGlow
import com.gs.aibuilder.ui.theme.AccentSoft
import com.gs.aibuilder.ui.theme.CanvasBase
import com.gs.aibuilder.ui.theme.CanvasGlow
import com.gs.aibuilder.ui.theme.Dot
import com.gs.aibuilder.ui.theme.Hair
import com.gs.aibuilder.ui.theme.IconCrop
import com.gs.aibuilder.ui.theme.IconExpand
import com.gs.aibuilder.ui.theme.IconCrosshair
import com.gs.aibuilder.ui.theme.IconCursor
import com.gs.aibuilder.ui.theme.IconMove
import com.gs.aibuilder.ui.theme.IconNote
import com.gs.aibuilder.ui.theme.IconPen
import com.gs.aibuilder.ui.theme.IconShape
import com.gs.aibuilder.ui.theme.IconSpark
import com.gs.aibuilder.ui.theme.IconText
import com.gs.aibuilder.ui.theme.Ink
import com.gs.aibuilder.ui.theme.InkDeep
import com.gs.aibuilder.ui.theme.Kicker
import com.gs.aibuilder.ui.theme.Panel
import com.gs.aibuilder.ui.theme.PanelHi
import com.gs.aibuilder.ui.theme.Text
import com.gs.aibuilder.ui.theme.TextDim
import com.gs.aibuilder.ui.theme.TextFaint
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

private const val ZOOM_MIN = 0.35f
private const val ZOOM_MAX = 3.2f

/** 点阵的世界间距（dp）。屏幕上的疏密按缩放自动换挡，保证看着一直是同一个密度。 */
private const val GRID_STEP = 28f

enum class CanvasMode(val label: String) {
    SELECT("选择"),
    PAN("平移"),
    TEXT("文字"),
    SHAPE("形状"),
    NOTE("便签"),
    PEN("画笔"),
    RECT("圈选")
}

private data class PendingMark(
    val blockId: String,
    val blockLabel: String,
    val rect: NormRect
)

@Composable
fun CanvasPanel(
    state: StudioState,
    onAnnotate: (Annotation) -> Unit,
    onClearAnnotation: (String) -> Unit,
    onMoveBlock: (String, Float, Float) -> Unit,
    onArrange: () -> Unit,
    onAddBlock: (Block) -> Unit,
    onAddStroke: (FreehandStroke) -> Unit,
    onAskAi: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    // 视口平移量（px）与缩放。世界坐标没有边界：往哪边滑都是无限的。
    val pan = remember { mutableStateOf(Offset.Zero) }
    val zoom = remember { mutableFloatStateOf(1f) }

    // 拖动中块的临时位置，单位是世界 dp。
    val pending = remember { mutableStateMapOf<String, Offset>() }
    // 手势协程不随重组重启，用 rememberUpdatedState 拿最新的块列表
    val blocksNow by rememberUpdatedState(state.blocks)
    var mode by remember { mutableStateOf(CanvasMode.SELECT) }
    var pendingMark by remember { mutableStateOf<PendingMark?>(null) }
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    var inertiaJob by remember { mutableStateOf<Job?>(null) }

    // 状态里的位置追上了临时位置（或者块已经没了），就放掉临时位置
    LaunchedEffect(state.blocks) {
        pending.keys.toList().forEach { id ->
            val b = state.blocks.firstOrNull { it.id == id }
            val p = pending[id]
            if (b == null || (p != null && abs(b.frame.x - p.x) < 0.01f && abs(b.frame.y - p.y) < 0.01f)) {
                pending.remove(id)
            }
        }
    }

    fun toWorld(p: Offset): Offset = Offset(
        (p.x - pan.value.x) / zoom.floatValue,
        (p.y - pan.value.y) / zoom.floatValue
    )

    fun blockOrigin(block: Block): Offset =
        pending[block.id] ?: Offset(block.frame.x, block.frame.y)

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(CanvasBase)
    ) {
    // 窄面板（手机竖屏）里工具栏要换行，提示也要收短
    val compact = maxWidth < 320.dp
    Column(Modifier.fillMaxSize()) {
        // 顶部只有一行功能条：条目、圈注，加最右边的归位。没有标题。
        Row(
            Modifier
                .fillMaxWidth()
                .background(CanvasBase)
                .padding(start = 12.dp, end = 10.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (state.spec.isNotEmpty()) {
                SpecStrip(state.spec)
            } else {
                Spacer(Modifier.weight(1f))
            }
            LineIconButton(
                icon = { c -> IconCrosshair(Modifier.size(16.dp), color = c) },
                onClick = {
                    // 归位：有内容就回到内容中心，没内容就回到原点
                    val target = if (state.blocks.isEmpty()) {
                        Offset.Zero
                    } else {
                        val n = state.blocks.size
                        val cx = state.blocks.fold(0f) { acc, b -> acc + b.frame.x + b.frame.w / 2f } / n
                        val cy = state.blocks.fold(0f) { acc, b -> acc + b.frame.y + b.frame.h / 2f } / n
                        Offset(
                            viewport.width / 2f - cx * density.density,
                            viewport.height / 2f - cy * density.density
                        )
                    }
                    animateView(scope, pan, zoom, target, 1f)
                },
                size = 32.dp,
                tint = TextDim,
                activeTint = AccentGlow,
                tag = "canvas-reset"
            )
            Spacer(Modifier.width(6.dp))
            LineIconButton(
                icon = { c -> IconExpand(Modifier.size(15.dp), color = c) },
                onClick = onArrange,
                size = 32.dp,
                tint = TextDim,
                activeTint = AccentGlow,
                tag = "canvas-arrange"
            )
        }

        if (state.annotations.isNotEmpty()) {
            AnnotationStrip(state.annotations, onClearAnnotation)
        }

        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
                .onSizeChanged { viewport = it }
        ) {
            // 手势层放在块的外面：块是它的子节点，块先拿事件，空白处的平移才轮到这里。
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(mode) {
                        awaitEachGesture {
                            inertiaJob?.cancel()
                            inertiaJob = null
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val tracker = VelocityTracker()
                            tracker.addPosition(down.uptimeMillis, down.position)

                            val world = toWorld(down.position)
                            val onBlock = blocksNow.any { block ->
                                val o = blockOrigin(block)
                                world.x >= o.x && world.x <= o.x + block.frame.w &&
                                    world.y >= o.y && world.y <= o.y + block.frame.h
                            }

                            var used = false
                            var pinching = false
                            var prevDist = 0f
                            var prevCentroid = down.position
                            val stroke = ArrayList<Offset>()

                            while (true) {
                                val event = awaitPointerEvent()
                                val pressedCount = event.changes.count { it.pressed }

                                // 双指：捏合缩放 + 跟着质心平移
                                if (pressedCount >= 2 && mode != CanvasMode.PEN) {
                                    val ps = event.changes.filter { it.pressed }.map { it.position }
                                    val dist = (ps[0] - ps[1]).getDistance()
                                    val centroid = (ps[0] + ps[1]) / 2f
                                    if (!pinching) {
                                        pinching = true
                                        prevDist = dist
                                        prevCentroid = centroid
                                    } else {
                                        val factor = if (prevDist > 1f) dist / prevDist else 1f
                                        val next = (zoom.floatValue * factor).coerceIn(ZOOM_MIN, ZOOM_MAX)
                                        val applied = next / zoom.floatValue
                                        pan.value = centroid - (centroid - pan.value) * applied +
                                            (centroid - prevCentroid)
                                        zoom.floatValue = next
                                        prevDist = dist
                                        prevCentroid = centroid
                                    }
                                    used = true
                                    event.changes.forEach { it.consume() }
                                    continue
                                }

                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (change.changedToUpIgnoreConsumed()) break
                                if (change.positionChanged()) {
                                    tracker.addPosition(change.uptimeMillis, change.position)
                                }
                                // 事件被块吃掉了（正在拖块），这里不抢
                                if (change.isConsumed) break

                                if (!used) {
                                    val moved = (change.position - down.position).getDistance()
                                    if (moved > viewConfiguration.touchSlop) {
                                        used = true
                                        if (mode == CanvasMode.PEN) stroke.add(down.position)
                                    }
                                }

                                if (used && !pinching) {
                                    if (mode == CanvasMode.PEN) {
                                        stroke.add(change.position)
                                        change.consume()
                                    } else if (!onBlock) {
                                        pan.value += change.position - change.previousPosition
                                        change.consume()
                                    }
                                }
                            }

                            if (mode == CanvasMode.PEN && stroke.size > 1) {
                                onAddStroke(
                                    FreehandStroke(
                                        id = "s-" + UUID.randomUUID().toString().take(6),
                                        points = stroke.map { val w = toWorld(it); StrokePoint(w.x, w.y) }
                                    )
                                )
                            } else if (used && !pinching && !onBlock && mode != CanvasMode.PEN) {
                                // 惯性：松手之后继续滑一段，慢慢停
                                val v = tracker.calculateVelocity()
                                inertiaJob = scope.launch {
                                    glide(pan, Offset(v.x, v.y))
                                }
                            } else if (!used) {
                                // 轻点：文字 / 形状 / 便签直接落在点上的位置
                                when (mode) {
                                    CanvasMode.TEXT -> onAddBlock(
                                        TextBlock(
                                            id = "u-" + UUID.randomUUID().toString().take(6),
                                            label = "文字",
                                            frame = com.gs.aibuilder.core.model.Frame(
                                                world.x, world.y, 300f, 120f
                                            ),
                                            body = "双击这里改文字"
                                        )
                                    )
                                    CanvasMode.NOTE -> onAddBlock(
                                        TextBlock(
                                            id = "u-" + UUID.randomUUID().toString().take(6),
                                            label = "便签",
                                            frame = com.gs.aibuilder.core.model.Frame(
                                                world.x, world.y, 220f, 140f
                                            ),
                                            body = "便签"
                                        )
                                    )
                                    CanvasMode.SHAPE -> onAddBlock(
                                        ShapeBlock(
                                            id = "u-" + UUID.randomUUID().toString().take(6),
                                            label = "形状",
                                            frame = com.gs.aibuilder.core.model.Frame(
                                                world.x, world.y, 160f, 160f
                                            ),
                                            kind = ShapeKind.RECT, tone = Tone.SKY, caption = "",
                                            // 手放的空形状给一个默认矩形图元，不然会按文字卡显示成空白
                                            prims = listOf(
                                                ShapePrim(PrimKind.RECT, 0.2f, 0.2f, 0.6f, 0.6f)
                                            )
                                        )
                                    )
                                    else -> Unit
                                }
                            }
                        }
                    }
            ) {
                // 底：一点极淡的冷光，再叠上无限延展的点阵
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(CanvasGlow, CanvasBase),
                            center = Offset(size.width * 0.5f, size.height * 0.4f),
                            radius = maxOf(size.width, size.height) * 0.8f
                        )
                    )
                    var step = GRID_STEP
                    val z = zoom.floatValue
                    while (step * z < 16f) step *= 2f
                    while (step * z > 54f) step /= 2f
                    val gap = step * z * density.density
                    if (gap > 2f) {
                        val r = 1.5f * density.density
                        var x = pan.value.x % gap - gap
                        while (x < size.width + gap) {
                            var y = pan.value.y % gap - gap
                            while (y < size.height + gap) {
                                drawCircle(color = Dot, radius = r, center = Offset(x, y))
                                y += gap
                            }
                            x += gap
                        }
                    }
                }

                // 自由笔迹：世界坐标画到屏幕上，缩放跟着变
                if (state.strokes.isNotEmpty()) {
                    Canvas(Modifier.fillMaxSize()) {
                        val z = zoom.floatValue
                        val p = pan.value
                        state.strokes.forEach { stroke ->
                            if (stroke.points.size > 1) {
                                val path = Path()
                                path.moveTo(
                                    stroke.points[0].x * z * density.density + p.x,
                                    stroke.points[0].y * z * density.density + p.y
                                )
                                stroke.points.drop(1).forEach { q ->
                                    path.lineTo(
                                        q.x * z * density.density + p.x,
                                        q.y * z * density.density + p.y
                                    )
                                }
                                drawPath(
                                    path = path,
                                    color = AccentGlow.copy(alpha = 0.9f),
                                    style = Stroke(width = 2.6f * density.density, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
                                )
                            }
                        }
                    }
                }

                // 想法地图：有 parent 的条目，从父条目的卡片拉一条细线连过来
                if (state.spec.any { it.parent != null }) {
                    Canvas(Modifier.fillMaxSize()) {
                        val z = zoom.floatValue
                        val p = pan.value
                        val d = density.density
                        fun centerOf(id: String?): Offset? {
                            val b = state.blocks.firstOrNull { it.id == id } ?: return null
                            val o = pending[b.id] ?: Offset(b.frame.x, b.frame.y)
                            return Offset(
                                (o.x + b.frame.w / 2f) * z * d + p.x,
                                (o.y + b.frame.h / 2f) * z * d + p.y
                            )
                        }
                        state.spec.forEach { item ->
                            val pid = item.parent ?: return@forEach
                            val from = centerOf(item.blockId) ?: return@forEach
                            // parent 可能是另一条的 blockId，也可能直接写的是条目 id
                            val parentItem = state.spec.firstOrNull { it.id == pid }
                                ?: state.spec.firstOrNull { it.blockId == pid }
                            val to = centerOf(parentItem?.blockId ?: pid) ?: return@forEach
                            drawLine(
                                color = AccentGlow.copy(alpha = 0.32f),
                                start = to,
                                end = from,
                                strokeWidth = 1.3f * d,
                                cap = androidx.compose.ui.graphics.StrokeCap.Round
                            )
                        }
                    }
                }

                state.blocks.forEach { block ->
                    BlockItem(
                        block = block,
                        annotations = state.annotations.filter { it.blockId == block.id },
                        status = state.spec.firstOrNull { it.blockId == block.id }?.status
                            ?: SpecStatus.FIXED,
                        mode = mode,
                        pan = pan.value,
                        zoom = zoom.floatValue,
                        override = pending[block.id],
                        onDrag = { dx, dy ->
                            pending[block.id] = Offset(block.frame.x + dx, block.frame.y + dy)
                        },
                        onDragEnd = { dx, dy ->
                            if (dx == 0f && dy == 0f) {
                                pending.remove(block.id)
                            } else {
                                pending[block.id] = Offset(block.frame.x + dx, block.frame.y + dy)
                                onMoveBlock(block.id, dx, dy)
                            }
                        },
                        onMark = { rect ->
                            pendingMark = PendingMark(block.id, block.label, rect)
                        }
                    )
                }
            }

            // 右下角：当前模式的说明（图标本身不带文字，这里补一句）
            androidx.compose.material3.Text(
                if (compact) mode.label else mode.label + modeHint(mode),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .background(Ink.copy(alpha = 0.8f), RoundedCornerShape(9.dp))
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                color = TextDim,
                fontWeight = FontWeight.Medium,
                fontSize = 10.sp
            )
        }

        ToolBar(
            mode = mode,
            onSelect = { mode = it },
            onAskAi = onAskAi
        )
    }
    }

    pendingMark?.let { mark ->
        MarkDialog(
            mark = mark,
            onDismiss = { pendingMark = null },
            onConfirm = { note ->
                onAnnotate(
                    Annotation(
                        id = UUID.randomUUID().toString(),
                        blockId = mark.blockId,
                        blockLabel = mark.blockLabel,
                        rect = mark.rect,
                        note = note
                    )
                )
                pendingMark = null
            }
        )
    }
}

/** 惯性滑行：速度按时间常数衰减，低于阈值就停。 */
private suspend fun glide(
    pan: androidx.compose.runtime.MutableState<Offset>,
    velocity: Offset
) {
    var v = velocity
    var last = withFrameNanos { it }
    while (v.getDistance() > 24f) {
        val now = withFrameNanos { it }
        val dt = ((now - last) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        last = now
        pan.value += v * dt
        v *= (1f - 2.4f * dt)
    }
}

/** 归位：平移和缩放一起补间过去，不要瞬移。 */
private fun animateView(
    scope: kotlinx.coroutines.CoroutineScope,
    pan: androidx.compose.runtime.MutableState<Offset>,
    zoom: androidx.compose.runtime.MutableFloatState,
    targetPan: Offset,
    targetZoom: Float
) {
    scope.launch {
        val startPan = pan.value
        val startZoom = zoom.floatValue
        val start = withFrameNanos { it }
        val duration = 320_000_000L
        while (true) {
            val now = withFrameNanos { it }
            val t = ((now - start).toFloat() / duration).coerceIn(0f, 1f)
            val e = FastOutSlowInEasing.transform(t)
            pan.value = Offset(
                startPan.x + (targetPan.x - startPan.x) * e,
                startPan.y + (targetPan.y - startPan.y) * e
            )
            zoom.floatValue = startZoom + (targetZoom - startZoom) * e
            if (t >= 1f) break
        }
    }
}

private fun modeHint(mode: CanvasMode): String = when (mode) {
    CanvasMode.SELECT -> " · 拖块挪位置，空白处拖动平移"
    CanvasMode.PAN -> " · 拖空白处平移"
    CanvasMode.TEXT -> " · 点一下放文字"
    CanvasMode.SHAPE -> " · 点一下放形状"
    CanvasMode.NOTE -> " · 点一下贴便签"
    CanvasMode.PEN -> " · 按住拖动自由画"
    CanvasMode.RECT -> " · 在块上拖个框，圈出想改的地方"
}

/** 工具条：一排代码画的线条图标，按下有回弹。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ToolBar(
    mode: CanvasMode,
    onSelect: (CanvasMode) -> Unit,
    onAskAi: () -> Unit
) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        // 面板窄的时候工具自动换行，八个都够得着
        FlowRow(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .background(Panel.copy(alpha = 0.94f), RoundedCornerShape(16.dp))
                .border(1.dp, Hair, RoundedCornerShape(16.dp))
                .padding(horizontal = 5.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            ToolIcon(CanvasMode.SELECT, mode, onSelect) { c ->
                IconCursor(Modifier.size(17.dp), color = c)
            }
            ToolIcon(CanvasMode.PAN, mode, onSelect) { c ->
                IconMove(Modifier.size(17.dp), color = c)
            }
            ToolIcon(CanvasMode.TEXT, mode, onSelect) { c ->
                IconText(Modifier.size(17.dp), color = c)
            }
            ToolIcon(CanvasMode.SHAPE, mode, onSelect) { c ->
                IconShape(Modifier.size(17.dp), color = c)
            }
            ToolIcon(CanvasMode.NOTE, mode, onSelect) { c ->
                IconNote(Modifier.size(17.dp), color = c)
            }
            ToolIcon(CanvasMode.PEN, mode, onSelect) { c ->
                IconPen(Modifier.size(17.dp), color = c)
            }
            ToolIcon(CanvasMode.RECT, mode, onSelect) { c ->
                IconCrop(Modifier.size(17.dp), color = c)
            }
            LineIconButton(
                icon = { c -> IconSpark(Modifier.size(16.dp), color = c) },
                onClick = onAskAi,
                size = 34.dp,
                tint = AccentGlow.copy(alpha = 0.85f),
                activeTint = AccentGlow,
                tag = "tool-ask"
            )
        }
    }
}

@Composable
private fun ToolIcon(
    item: CanvasMode,
    mode: CanvasMode,
    onSelect: (CanvasMode) -> Unit,
    icon: @Composable (Color) -> Unit
) {
    LineIconButton(
        icon = icon,
        onClick = { onSelect(item) },
        size = 34.dp,
        active = mode == item,
        tint = TextDim,
        activeTint = AccentGlow,
        background = if (mode == item) AccentSoft else Color.Transparent,
        borderColor = if (mode == item) Accent.copy(alpha = 0.45f) else Color.Transparent,
        tag = "tool-" + item.name.lowercase()
    )
}

@Composable
private fun RowScope.SpecStrip(spec: List<com.gs.aibuilder.core.model.SpecItem>) {
    Row(
        Modifier
            .weight(1f)
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically
    ) {
            spec.forEach { item ->
                val (bg, border, fg) = when (item.status) {
                    com.gs.aibuilder.core.model.SpecStatus.FIXED -> Triple(PanelHi, Hair, Text)
                    com.gs.aibuilder.core.model.SpecStatus.PENDING -> Triple(Color.Transparent, TextFaint, TextDim)
                    com.gs.aibuilder.core.model.SpecStatus.REJECTED -> Triple(Color.Transparent, Color(0xFF3D4553), TextFaint)
                }
                Box(
                    Modifier
                        .padding(end = 6.dp)
                        .background(bg, RoundedCornerShape(9.dp))
                        .border(1.dp, border, RoundedCornerShape(9.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    androidx.compose.material3.Text(
                        item.text,
                        color = fg,
                        fontWeight = FontWeight.Normal,
                        fontSize = 10.sp,
                        maxLines = 1
                    )
                }
            }
        }
}

/** 圈注条：窄屏放不下时可以横向滑，单条过长就截断，点一下清掉这条。 */
@Composable
private fun AnnotationStrip(
    annotations: List<Annotation>,
    onClear: (String) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(AccentSoft)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Kicker("圈注 " + annotations.size, color = AccentGlow)
        Spacer(Modifier.width(8.dp))
        Row(
            Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            annotations.takeLast(3).forEach { annotation ->
                Box(
                    Modifier
                        .padding(end = 6.dp)
                        .background(Panel, RoundedCornerShape(9.dp))
                        .border(1.dp, Hair, RoundedCornerShape(9.dp))
                        .clickable { onClear(annotation.id) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    androidx.compose.material3.Text(
                        annotation.note.ifBlank { annotation.blockLabel },
                        modifier = Modifier.widthIn(max = 180.dp),
                        color = TextDim,
                        fontWeight = FontWeight.Normal,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * 画布上的一个块。
 *
 * - 拖动时块实时跟手（snap），松手提交到状态；
 * - 位置变化不是拖动造成的（整理、AI 替换）就用 260ms 缓动滑过去；
 * - 拖动换算成世界坐标时除掉缩放，缩放状态下拖也贴手。
 */
@Composable
private fun BlockItem(
    block: Block,
    annotations: List<Annotation>,
    status: SpecStatus,
    mode: CanvasMode,
    pan: Offset,
    zoom: Float,
    override: Offset?,
    onDrag: (Float, Float) -> Unit,
    onDragEnd: (Float, Float) -> Unit,
    onMark: (NormRect) -> Unit
) {
    val density = LocalDensity.current
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragNow by remember { mutableStateOf<Offset?>(null) }
    var dragTotal by remember { mutableStateOf(Offset.Zero) }
    val latestOnDrag by rememberUpdatedState(onDrag)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)
    val latestOnMark by rememberUpdatedState(onMark)

    val spec: AnimationSpec<Float> =
        if (override != null) snap<Float>() else tween<Float>(260, easing = FastOutSlowInEasing)
    val x by animateFloatAsState(override?.x ?: block.frame.x, spec, label = "blockX")
    val y by animateFloatAsState(override?.y ?: block.frame.y, spec, label = "blockY")
    // 已否决的卡片缩小一圈（以中心为轴缩）
    val statusScale = if (status == SpecStatus.REJECTED) 0.86f else 1f
    val shrink = (1f - statusScale) / 2f

    Box(
        Modifier
            .offset {
                IntOffset(
                    ((x + block.frame.w * shrink) * zoom * density.density + pan.x).roundToInt(),
                    ((y + block.frame.h * shrink) * zoom * density.density + pan.y).roundToInt()
                )
            }
            .graphicsLayer {
                scaleX = zoom * statusScale
                scaleY = zoom * statusScale
                transformOrigin = TransformOrigin(0f, 0f)
            }
            .size(block.frame.w.dp, block.frame.h.dp)
    ) {
        BlockCard(block, status)

        Canvas(Modifier.fillMaxSize()) {
            annotations.forEach { annotation ->
                val w = size.width
                val h = size.height
                val rect = Rect(
                    left = annotation.rect.left * w,
                    top = annotation.rect.top * h,
                    right = annotation.rect.right * w,
                    bottom = annotation.rect.bottom * h
                )
                drawRect(
                    color = AccentGlow,
                    topLeft = rect.topLeft,
                    size = rect.size,
                    style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 9f)))
                )
                drawRect(color = AccentGlow.copy(alpha = 0.10f), topLeft = rect.topLeft, size = rect.size)
            }
        }

        if (mode == CanvasMode.RECT) {
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(block.id) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            dragStart = down.position
                            dragNow = down.position
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (change.changedToUpIgnoreConsumed()) break
                                dragNow = change.position
                                change.consume()
                            }
                            val s = dragStart
                            val e = dragNow
                            dragStart = null
                            dragNow = null
                            if (s != null && e != null) {
                                val w = size.width.toFloat()
                                val h = size.height.toFloat()
                                val left = (minOf(s.x, e.x) / w).coerceIn(0f, 1f)
                                val top = (minOf(s.y, e.y) / h).coerceIn(0f, 1f)
                                val right = (maxOf(s.x, e.x) / w).coerceIn(0f, 1f)
                                val bottom = (maxOf(s.y, e.y) / h).coerceIn(0f, 1f)
                                if (abs(right - left) > 0.04f && abs(bottom - top) > 0.04f) {
                                    latestOnMark(NormRect(left, top, right, bottom))
                                }
                            }
                        }
                    }
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val s = dragStart
                    val e = dragNow
                    if (s != null && e != null) {
                        drawRect(
                            color = AccentGlow,
                            topLeft = Offset(minOf(s.x, e.x), minOf(s.y, e.y)),
                            size = Size(abs(e.x - s.x), abs(e.y - s.y)),
                            style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 9f)))
                        )
                    }
                }
            }
        } else if (mode == CanvasMode.SELECT) {
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(block.id, zoom) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var total = Offset.Zero
                            var dragging = false
                            while (true) {
                                val event = awaitPointerEvent()
                                // 第二根手指来了：让给外层的双指缩放
                                if (event.changes.count { it.pressed } > 1) {
                                    latestOnDragEnd(0f, 0f)
                                    return@awaitEachGesture
                                }
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (change.changedToUpIgnoreConsumed()) break
                                if (!dragging &&
                                    (change.position - down.position).getDistance() > viewConfiguration.touchSlop
                                ) {
                                    dragging = true
                                }
                                if (dragging) {
                                    total += change.position - change.previousPosition
                                    change.consume()
                                    val k = density.density * zoom
                                    latestOnDrag(total.x / k, total.y / k)
                                }
                            }
                            if (dragging) {
                                val k = density.density * zoom
                                latestOnDragEnd(total.x / k, total.y / k)
                            }
                        }
                    }
            )
        }
    }
}

/**
 * 圈注对话框。没写文字不让发（架构文档「批注校验」那条）：
 * 空白说明发给 AI 等于没说，所以确认键在没内容时熄灭。
 */
@Composable
private fun MarkDialog(
    mark: PendingMark,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var note by remember { mutableStateOf("") }
    val canConfirm = note.isNotBlank()
    val presets = listOf("太空了", "再简洁点", "换成暖色", "这块不要了")
    Dialog(onDismissRequest = onDismiss) {
        Box(
            Modifier
                .fillMaxWidth()
                .background(Panel, RoundedCornerShape(16.dp))
                .border(1.dp, Hair, RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Column {
                Kicker("圈注 · " + mark.blockLabel, color = AccentGlow)
                Spacer(Modifier.height(8.dp))
                androidx.compose.material3.Text(
                    "你想让 AI 怎么改这块？",
                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                    color = Text
                )
                Spacer(Modifier.height(12.dp))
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
                                .padding(horizontal = 9.dp, vertical = 6.dp)
                        ) {
                            androidx.compose.material3.Text(
                                preset,
                                fontWeight = FontWeight.Normal,
                                fontSize = 11.sp,
                                color = if (chosen) AccentGlow else TextDim
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 42.dp)
                        .background(PanelHi, RoundedCornerShape(10.dp))
                        .border(1.dp, Hair, RoundedCornerShape(10.dp))
                        .padding(horizontal = 11.dp, vertical = 11.dp)
                ) {
                    if (note.isEmpty()) {
                        androidx.compose.material3.Text(
                            "写一句就行，比如：这里太空了",
                            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                            color = TextFaint
                        )
                    }
                    BasicTextField(
                        value = note,
                        onValueChange = { note = it },
                        textStyle = TextStyle(
                            fontWeight = FontWeight.Normal,
                            fontSize = 13.sp,
                            color = Text
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        cursorBrush = SolidColor(AccentGlow)
                    )
                }
                if (!canConfirm) {
                    Spacer(Modifier.height(6.dp))
                    androidx.compose.material3.Text(
                        "需要写一句说明，AI 才知道要怎么改。",
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                        color = TextFaint
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .background(PanelHi, RoundedCornerShape(10.dp))
                            .border(1.dp, Hair, RoundedCornerShape(10.dp))
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Text(
                            "取消",
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = TextDim
                        )
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .background(if (canConfirm) Accent else PanelHi, RoundedCornerShape(10.dp))
                            .border(1.dp, if (canConfirm) Accent else Hair, RoundedCornerShape(10.dp))
                            .clickable(enabled = canConfirm) { onConfirm(note.trim()) },
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Text(
                            "告诉 AI",
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = if (canConfirm) Color(0xFFEAF0FA) else TextFaint
                        )
                    }
                }
            }
        }
    }
}
