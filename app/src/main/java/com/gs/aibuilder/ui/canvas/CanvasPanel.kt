package com.gs.aibuilder.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.gs.aibuilder.core.model.Annotation
import com.gs.aibuilder.core.model.Block
import com.gs.aibuilder.core.model.FreehandStroke
import com.gs.aibuilder.core.model.NormRect
import com.gs.aibuilder.core.model.ShapeBlock
import com.gs.aibuilder.core.model.ShapeKind
import com.gs.aibuilder.core.model.SpecStatus
import com.gs.aibuilder.core.model.StrokePoint
import com.gs.aibuilder.core.model.TextBlock
import com.gs.aibuilder.core.model.Tone
import com.gs.aibuilder.core.store.StudioState
import com.gs.aibuilder.ui.theme.Accent
import com.gs.aibuilder.ui.theme.AccentSoft
import com.gs.aibuilder.ui.theme.Clay
import com.gs.aibuilder.ui.theme.Hair
import com.gs.aibuilder.ui.theme.Ink
import com.gs.aibuilder.ui.theme.InkDeep
import com.gs.aibuilder.ui.theme.Kicker
import com.gs.aibuilder.ui.theme.Panel
import com.gs.aibuilder.ui.theme.PanelHi
import com.gs.aibuilder.ui.theme.Sage
import com.gs.aibuilder.ui.theme.Text
import com.gs.aibuilder.ui.theme.TextDim
import com.gs.aibuilder.ui.theme.TextFaint
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

private const val WORLD_W = 420f
private const val WORLD_H = 2100f

enum class CanvasMode(val label: String) {
    SELECT("选择"),
    PAN("平移"),
    TEXT("文字"),
    SHAPE("形状"),
    NOTE("便签"),
    PEN("画笔"),
    RECT("圈选"),
    AI("问 AI")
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
    val pan = remember { mutableStateOf(Offset.Zero) }
    val zoom = remember { mutableFloatStateOf(1f) }
    val pending = remember { mutableStateMapOf<String, Offset>() }
    var mode by remember { mutableStateOf(CanvasMode.SELECT) }
    var pendingMark by remember { mutableStateOf<PendingMark?>(null) }

    fun toWorld(p: Offset): Offset = Offset(
        (p.x - pan.value.x) / zoom.floatValue,
        (p.y - pan.value.y) / zoom.floatValue
    )

    Column(
        modifier
            .fillMaxSize()
            .background(Panel)
    ) {
        CanvasTopBar(
            zoom = zoom.floatValue,
            onZoom = { delta -> zoom.floatValue = (zoom.floatValue + delta).coerceIn(0.4f, 2.4f) },
            onArrange = onArrange,
            blockCount = state.blocks.size
        )

        if (state.spec.isNotEmpty()) {
            SpecStrip(state.spec)
        }

        if (state.annotations.isNotEmpty()) {
            AnnotationStrip(state.annotations, onClearAnnotation)
        }

        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val gap = 26f * density.density
                var x = 0f
                while (x < size.width) {
                    var y = 0f
                    while (y < size.height) {
                        drawCircle(color = Hair, radius = 1.6f * density.density, center = Offset(x, y))
                        y += gap
                    }
                    x += gap
                }
            }

            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(mode, state.blocks) {
                        when (mode) {
                            CanvasMode.PAN -> {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val world = toWorld(down.position)
                                    val onBlock = state.blocks.any { block ->
                                        world.x >= block.frame.x && world.x <= block.frame.x + block.frame.w &&
                                            world.y >= block.frame.y && world.y <= block.frame.y + block.frame.h
                                    }
                                    if (onBlock) return@awaitEachGesture
                                    var last = down.position
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (change.changedToUpIgnoreConsumed()) break
                                        val delta = change.position - last
                                        last = change.position
                                        pan.value = pan.value + delta
                                        change.consume()
                                    }
                                }
                            }
                            CanvasMode.TEXT, CanvasMode.NOTE, CanvasMode.SHAPE -> {
                                detectTapGestures { offset ->
                                    val w = toWorld(offset)
                                    val id = "u-" + UUID.randomUUID().toString().take(6)
                                    val block = when (mode) {
                                        CanvasMode.TEXT -> TextBlock(
                                            id = id, label = "文字",
                                            frame = com.gs.aibuilder.core.model.Frame(w.x, w.y, 300f, 120f),
                                            body = "双击这里改文字"
                                        )
                                        CanvasMode.NOTE -> TextBlock(
                                            id = id, label = "便签",
                                            frame = com.gs.aibuilder.core.model.Frame(w.x, w.y, 220f, 140f),
                                            body = "便签"
                                        )
                                        else -> ShapeBlock(
                                            id = id, label = "形状",
                                            frame = com.gs.aibuilder.core.model.Frame(w.x, w.y, 160f, 160f),
                                            kind = ShapeKind.RECT, tone = Tone.GOLD, caption = ""
                                        )
                                    }
                                    onAddBlock(block)
                                }
                            }
                            CanvasMode.PEN -> {
                                var points = ArrayList<Offset>()
                                detectDragGestures(
                                    onDragStart = { points = arrayListOf(toWorld(it)) },
                                    onDrag = { change, _ ->
                                        points.add(toWorld(change.position))
                                        change.consume()
                                    },
                                    onDragEnd = {
                                        if (points.size > 1) {
                                            onAddStroke(
                                                FreehandStroke(
                                                    id = "s-" + UUID.randomUUID().toString().take(6),
                                                    points = points.map { StrokePoint(it.x, it.y) }
                                                )
                                            )
                                        }
                                    }
                                )
                            }
                            else -> Unit
                        }
                    }
            ) {
                Box(
                    Modifier
                        .offset { IntOffset(pan.value.x.roundToInt(), pan.value.y.roundToInt()) }
                        .graphicsLayer {
                            scaleX = zoom.floatValue
                            scaleY = zoom.floatValue
                            transformOrigin = TransformOrigin(0f, 0f)
                        }
                        .size(WORLD_W.dp, WORLD_H.dp)
                ) {
                    if (state.strokes.isNotEmpty()) {
                        Canvas(Modifier.fillMaxSize()) {
                            state.strokes.forEach { stroke ->
                                if (stroke.points.size > 1) {
                                    val path = androidx.compose.ui.graphics.Path()
                                    path.moveTo(stroke.points[0].x, stroke.points[0].y)
                                    stroke.points.drop(1).forEach { p -> path.lineTo(p.x, p.y) }
                                    drawPath(
                                        path = path,
                                        color = Accent,
                                        style = Stroke(width = 3.5f)
                                    )
                                }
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
                            pendingDx = pending[block.id]?.x ?: 0f,
                            pendingDy = pending[block.id]?.y ?: 0f,
                            onDrag = { dx, dy -> pending[block.id] = Offset(dx, dy) },
                            onDragEnd = { dx, dy ->
                                pending.remove(block.id)
                                onMoveBlock(block.id, dx, dy)
                            },
                            onMark = { rect ->
                                pendingMark = PendingMark(block.id, block.label, rect)
                            }
                        )
                    }
                }

                if (state.blocks.isEmpty() && state.strokes.isEmpty()) {
                    EmptyCanvasHint()
                }

                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.material3.Text(
                        mode.label + modeHint(mode),
                        modifier = Modifier
                            .background(Ink, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        color = TextDim,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.sp
                    )
                }
            }
        }

        ToolBar(
            mode = mode,
            onSelect = { mode = it },
            onAskAi = {
                mode = CanvasMode.AI
                onAskAi()
            }
        )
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

private fun modeHint(mode: CanvasMode): String = when (mode) {
    CanvasMode.SELECT -> " · 拖动块挪位置"
    CanvasMode.PAN -> " · 拖空白处平移"
    CanvasMode.TEXT -> " · 点一下放文字"
    CanvasMode.SHAPE -> " · 点一下放形状"
    CanvasMode.NOTE -> " · 点一下贴便签"
    CanvasMode.PEN -> " · 按住拖动自由画"
    CanvasMode.RECT -> " · 在块上拖个框，圈出想改的地方"
    CanvasMode.AI -> " · 问 AI"
}

@Composable
private fun CanvasTopBar(
    zoom: Float,
    onZoom: (Float) -> Unit,
    onArrange: () -> Unit,
    blockCount: Int
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Panel)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            androidx.compose.material3.Text(
                "AI 空间",
                style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                color = Text
            )
            Spacer(Modifier.height(2.dp))
            Kicker(blockCount.toString() + " 个块 · " + ((zoom * 100).roundToInt()) + "%")
        }
        TopBarAction(text = "整理", onClick = onArrange)
        Spacer(Modifier.width(6.dp))
        TopBarAction(text = "−", onClick = { onZoom(-0.15f) })
        Spacer(Modifier.width(6.dp))
        TopBarAction(text = "+", onClick = { onZoom(0.15f) })
    }
}

@Composable
private fun ToolBar(
    mode: CanvasMode,
    onSelect: (CanvasMode) -> Unit,
    onAskAi: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Panel)
            .padding(horizontal = 10.dp, vertical = 9.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CanvasMode.values().forEach { tool ->
            IconToolButton(
                mode = tool,
                active = mode == tool,
                onClick = {
                    if (tool == CanvasMode.AI) onAskAi() else onSelect(tool)
                }
            )
        }
    }
}

@Composable
private fun IconToolButton(
    mode: CanvasMode,
    active: Boolean,
    onClick: () -> Unit
) {
    val tint = if (active) Accent else TextDim
    Box(
        Modifier
            .size(40.dp)
            .background(
                if (active) AccentSoft else PanelHi,
                RoundedCornerShape(11.dp)
            )
            .border(
                1.dp,
                if (active) Accent.copy(alpha = 0.8f) else Hair,
                RoundedCornerShape(11.dp)
            )
            .clickable(
                onClickLabel = mode.label,
                onClick = onClick
            )
            .padding(9.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val s = size.minDimension
            val sw = 1.8.dp.toPx()
            fun line(a: Offset, b: Offset) = drawLine(tint, a, b, sw, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            fun star(cx: Float, cy: Float, r: Float) {
                val p = androidx.compose.ui.graphics.Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r * 0.22f, cy - r * 0.22f)
                    lineTo(cx + r, cy)
                    lineTo(cx + r * 0.22f, cy + r * 0.22f)
                    lineTo(cx, cy + r)
                    lineTo(cx - r * 0.22f, cy + r * 0.22f)
                    lineTo(cx - r, cy)
                    lineTo(cx - r * 0.22f, cy - r * 0.22f)
                    close()
                }
                drawPath(p, tint)
            }
            when (mode) {
                CanvasMode.SELECT -> {
                    val p = androidx.compose.ui.graphics.Path().apply {
                        moveTo(s * 0.20f, s * 0.10f)
                        lineTo(s * 0.20f, s * 0.82f)
                        lineTo(s * 0.40f, s * 0.62f)
                        lineTo(s * 0.55f, s * 0.91f)
                        lineTo(s * 0.69f, s * 0.84f)
                        lineTo(s * 0.54f, s * 0.55f)
                        lineTo(s * 0.83f, s * 0.55f)
                        close()
                    }
                    drawPath(p, tint)
                }
                CanvasMode.PAN -> {
                    val c = Offset(s * 0.5f, s * 0.5f)
                    line(Offset(c.x, s * 0.12f), Offset(c.x, s * 0.88f))
                    line(Offset(s * 0.12f, c.y), Offset(s * 0.88f, c.y))
                    line(Offset(s * 0.5f, s * 0.12f), Offset(s * 0.34f, s * 0.29f))
                    line(Offset(s * 0.5f, s * 0.12f), Offset(s * 0.66f, s * 0.29f))
                    line(Offset(s * 0.5f, s * 0.88f), Offset(s * 0.34f, s * 0.71f))
                    line(Offset(s * 0.5f, s * 0.88f), Offset(s * 0.66f, s * 0.71f))
                    line(Offset(s * 0.12f, s * 0.5f), Offset(s * 0.29f, s * 0.34f))
                    line(Offset(s * 0.12f, s * 0.5f), Offset(s * 0.29f, s * 0.66f))
                    line(Offset(s * 0.88f, s * 0.5f), Offset(s * 0.71f, s * 0.34f))
                    line(Offset(s * 0.88f, s * 0.5f), Offset(s * 0.71f, s * 0.66f))
                }
                CanvasMode.TEXT -> {
                    line(Offset(s * 0.18f, s * 0.22f), Offset(s * 0.82f, s * 0.22f))
                    line(Offset(s * 0.5f, s * 0.22f), Offset(s * 0.5f, s * 0.84f))
                }
                CanvasMode.SHAPE -> {
                    drawRoundRect(tint, Offset(s * 0.14f, s * 0.14f), Size(s * 0.72f, s * 0.72f), androidx.compose.ui.geometry.CornerRadius(s * 0.08f), style = Stroke(sw))
                    drawCircle(tint, s * 0.13f, Offset(s * 0.5f, s * 0.5f), style = Stroke(sw))
                }
                CanvasMode.NOTE -> {
                    val p = androidx.compose.ui.graphics.Path().apply {
                        moveTo(s * 0.18f, s * 0.12f)
                        lineTo(s * 0.62f, s * 0.12f)
                        lineTo(s * 0.82f, s * 0.32f)
                        lineTo(s * 0.82f, s * 0.88f)
                        lineTo(s * 0.18f, s * 0.88f)
                        close()
                    }
                    drawPath(p, tint, style = Stroke(sw))
                    line(Offset(s * 0.62f, s * 0.12f), Offset(s * 0.62f, s * 0.32f))
                    line(Offset(s * 0.62f, s * 0.32f), Offset(s * 0.82f, s * 0.32f))
                    line(Offset(s * 0.30f, s * 0.52f), Offset(s * 0.68f, s * 0.52f))
                    line(Offset(s * 0.30f, s * 0.68f), Offset(s * 0.62f, s * 0.68f))
                }
                CanvasMode.PEN -> {
                    val p = androidx.compose.ui.graphics.Path().apply {
                        moveTo(s * 0.22f, s * 0.76f)
                        lineTo(s * 0.68f, s * 0.22f)
                        lineTo(s * 0.82f, s * 0.36f)
                        lineTo(s * 0.36f, s * 0.82f)
                        close()
                    }
                    drawPath(p, tint, style = Stroke(sw))
                    line(Offset(s * 0.22f, s * 0.76f), Offset(s * 0.16f, s * 0.88f))
                }
                CanvasMode.RECT -> {
                    drawRoundRect(tint, Offset(s * 0.12f, s * 0.18f), Size(s * 0.76f, s * 0.64f), androidx.compose.ui.geometry.CornerRadius(s * 0.06f), style = Stroke(sw, pathEffect = PathEffect.dashPathEffect(floatArrayOf(s * 0.12f, s * 0.08f))))
                }
                CanvasMode.AI -> {
                    star(s * 0.43f, s * 0.48f, s * 0.34f)
                    star(s * 0.79f, s * 0.20f, s * 0.13f)
                    star(s * 0.78f, s * 0.78f, s * 0.10f)
                }
            }
        }
    }
}

@Composable
private fun BlockItem(
    block: Block,
    annotations: List<Annotation>,
    status: SpecStatus,
    mode: CanvasMode,
    pendingDx: Float,
    pendingDy: Float,
    onDrag: (Float, Float) -> Unit,
    onDragEnd: (Float, Float) -> Unit,
    onMark: (NormRect) -> Unit
) {
    val density = LocalDensity.current
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragNow by remember { mutableStateOf<Offset?>(null) }

    Box(
        Modifier
            .offset {
                IntOffset(
                    ((block.frame.x + pendingDx) * density.density).roundToInt(),
                    ((block.frame.y + pendingDy) * density.density).roundToInt()
                )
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
                    color = Accent,
                    topLeft = rect.topLeft,
                    size = rect.size,
                    style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 9f)))
                )
                drawRect(color = Accent.copy(alpha = 0.10f), topLeft = rect.topLeft, size = rect.size)
            }
        }

        if (mode == CanvasMode.RECT) {
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(block.id) {
                        detectDragGestures(
                            onDragStart = { dragStart = it; dragNow = it },
                            onDrag = { change, _ -> dragNow = change.position; change.consume() },
                            onDragEnd = {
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
                                        onMark(NormRect(left, top, right, bottom))
                                    }
                                }
                            }
                        )
                    }
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val s = dragStart
                    val e = dragNow
                    if (s != null && e != null) {
                        drawRect(
                            color = Accent,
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
                    .pointerInput(block.id) {
                        detectDragGestures(
                            onDragStart = { dragStart = it; dragNow = it },
                            onDrag = { change, _ -> dragNow = change.position; change.consume() },
                            onDragEnd = {
                                val s = dragStart
                                val e = dragNow
                                dragStart = null
                                dragNow = null
                                if (s != null && e != null) {
                                    onDrag((e.x - s.x) / density.density, (e.y - s.y) / density.density)
                                }
                            }
                        )
                    }
            )
        }
    }
}

@Composable
private fun SpecStrip(spec: List<com.gs.aibuilder.core.model.SpecItem>) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Panel)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Kicker("条目", color = TextDim)
        Spacer(Modifier.width(8.dp))
        Row(
            Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            spec.forEach { item ->
                val (bg, border, fg) = when (item.status) {
                    com.gs.aibuilder.core.model.SpecStatus.FIXED -> Triple(PanelHi, Hair, Text)
                    com.gs.aibuilder.core.model.SpecStatus.PENDING -> Triple(Panel, TextFaint, TextDim)
                    com.gs.aibuilder.core.model.SpecStatus.REJECTED -> Triple(Panel, Color(0xFF4A4744), TextFaint)
                }
                Box(
                    Modifier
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
}

@Composable
private fun AnnotationStrip(
    annotations: List<Annotation>,
    onClear: (String) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(AccentSoft)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Kicker("圈注 " + annotations.size, color = Accent)
        Spacer(Modifier.width(8.dp))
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
                    color = TextDim,
                    fontWeight = FontWeight.Normal,
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun BoxScope.EmptyCanvasHint() {
    Box(
        Modifier
            .align(Alignment.Center)
            .padding(24.dp)
    ) {
        Column(
            Modifier
                .background(PanelHi, RoundedCornerShape(14.dp))
                .border(1.dp, Hair, RoundedCornerShape(14.dp))
                .padding(16.dp)
        ) {
            Kicker("空画布")
            Spacer(Modifier.height(8.dp))
            androidx.compose.material3.Text(
                "AI 会把想到的东西摆在这里",
                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                color = Text
            )
            Spacer(Modifier.height(6.dp))
            androidx.compose.material3.Text(
                "先在左边说一句话。",
                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                color = TextFaint
            )
        }
    }
}

@Composable
private fun MarkDialog(
    mark: PendingMark,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var note by remember { mutableStateOf("") }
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
                Kicker("圈注 · " + mark.blockLabel, color = Accent)
                Spacer(Modifier.height(8.dp))
                androidx.compose.material3.Text(
                    "你想让 AI 怎么改这块？",
                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                    color = Text
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEach { preset ->
                        Box(
                            Modifier
                                .background(PanelHi, RoundedCornerShape(9.dp))
                                .border(1.dp, Hair, RoundedCornerShape(9.dp))
                                .clickable { note = preset }
                                .padding(horizontal = 9.dp, vertical = 6.dp)
                        ) {
                            androidx.compose.material3.Text(
                                preset,
                                fontWeight = FontWeight.Normal,
                                fontSize = 11.sp,
                                color = TextDim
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
                        cursorBrush = SolidColor(TextDim)
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 40.dp)
                            .background(PanelHi, RoundedCornerShape(10.dp))
                            .border(1.dp, Hair, RoundedCornerShape(10.dp))
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Text(
                            "取消",
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = TextDim
                        )
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 40.dp)
                            .background(Accent, RoundedCornerShape(10.dp))
                            .clickable { onConfirm(note) },
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Text(
                            "告诉 AI",
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = InkDeep
                        )
                    }
                }
            }
        }
    }
}


@Composable
private fun TopBarAction(
    text: String,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .background(PanelHi, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.material3.Text(
            text = text,
            style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
            color = Text
        )
    }
}
