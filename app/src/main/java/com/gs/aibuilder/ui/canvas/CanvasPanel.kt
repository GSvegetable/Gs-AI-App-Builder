package com.gs.aibuilder.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.font.FontFamily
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
import com.gs.aibuilder.ui.theme.Brick
import com.gs.aibuilder.ui.theme.Cream
import com.gs.aibuilder.ui.theme.CreamHi
import com.gs.aibuilder.ui.theme.Dim
import com.gs.aibuilder.ui.theme.Gold
import com.gs.aibuilder.ui.theme.Ink
import com.gs.aibuilder.ui.theme.Kicker
import com.gs.aibuilder.ui.theme.Moss
import com.gs.aibuilder.ui.theme.PixelSurface
import com.gs.aibuilder.ui.theme.Sand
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
            .background(Cream)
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
                        drawCircle(color = Sand, radius = 2.2f * density.density, center = Offset(x, y))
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
                                        color = Brick,
                                        style = Stroke(width = 4f)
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
                        .align(Alignment.BottomCenter)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.material3.Text(
                        mode.label + modeHint(mode),
                        modifier = Modifier
                            .background(Ink)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        color = Gold,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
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
    CanvasMode.SELECT -> "：拖动块可以挪位置"
    CanvasMode.PAN -> "：拖动空白处平移画布"
    CanvasMode.TEXT -> "：点一下放一个文字块"
    CanvasMode.SHAPE -> "：点一下放一个形状"
    CanvasMode.NOTE -> "：点一下贴一张便签"
    CanvasMode.PEN -> "：按住拖动自由画"
    CanvasMode.RECT -> "：在块上拖一个框，圈出想改的地方"
    CanvasMode.AI -> "：问 AI"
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
            .background(Ink)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(14.dp)
                .background(Gold)
                .border(2.dp, Cream, RoundedCornerShape(1.dp))
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            androidx.compose.material3.Text(
                "AI 空间",
                color = Cream,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                fontSize = 13.sp,
                letterSpacing = 1.sp
            )
            Kicker("CANVAS · AI 的通道", color = Dim)
        }
        ToolChip(text = "整理", onClick = onArrange)
        Spacer(Modifier.width(6.dp))
        ToolChip(text = "-", onClick = { onZoom(-0.15f) })
        ToolChip(text = "+", onClick = { onZoom(0.15f) })
        Spacer(Modifier.width(6.dp))
        Kicker("×" + ((zoom * 100).roundToInt()) + "%  " + blockCount + " 块", color = Dim)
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
            .background(Ink)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ToolChip(text = "选", active = mode == CanvasMode.SELECT, onClick = { onSelect(CanvasMode.SELECT) })
        ToolChip(text = "移", active = mode == CanvasMode.PAN, onClick = { onSelect(CanvasMode.PAN) })
        ToolChip(text = "字", active = mode == CanvasMode.TEXT, onClick = { onSelect(CanvasMode.TEXT) })
        ToolChip(text = "形", active = mode == CanvasMode.SHAPE, onClick = { onSelect(CanvasMode.SHAPE) })
        ToolChip(text = "签", active = mode == CanvasMode.NOTE, onClick = { onSelect(CanvasMode.NOTE) })
        ToolChip(text = "笔", active = mode == CanvasMode.PEN, onClick = { onSelect(CanvasMode.PEN) })
        ToolChip(text = "圈", active = mode == CanvasMode.RECT, onClick = { onSelect(CanvasMode.RECT) })
        Spacer(Modifier.width(4.dp))
        ToolChip(text = "AI", active = mode == CanvasMode.AI, onClick = onAskAi)
    }
}

@Composable
private fun ToolChip(text: String, active: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier
            .size(36.dp)
            .background(if (active) Gold else Sand)
            .border(3.dp, if (active) Ink else Cream, RoundedCornerShape(3.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.material3.Text(
            text,
            color = Ink,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            fontSize = 13.sp
        )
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
                    color = Brick,
                    topLeft = rect.topLeft,
                    size = rect.size,
                    style = Stroke(width = 4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f)))
                )
                drawRect(color = Brick.copy(alpha = 0.12f), topLeft = rect.topLeft, size = rect.size)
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
                            color = Brick,
                            topLeft = Offset(minOf(s.x, e.x), minOf(s.y, e.y)),
                            size = Size(abs(e.x - s.x), abs(e.y - s.y)),
                            style = Stroke(width = 4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f)))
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
            .background(Ink)
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Kicker("条目", color = Gold)
        Spacer(Modifier.width(6.dp))
        Row(
            Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            spec.forEach { item ->
                val bg = when (item.status) {
                    com.gs.aibuilder.core.model.SpecStatus.FIXED -> Gold
                    com.gs.aibuilder.core.model.SpecStatus.PENDING -> Sand
                    com.gs.aibuilder.core.model.SpecStatus.REJECTED -> Color(0xFF8A7B5C)
                }
                Box(
                    Modifier
                        .background(bg)
                        .border(
                            3.dp,
                            if (item.status == com.gs.aibuilder.core.model.SpecStatus.PENDING) Dim else Ink,
                            RoundedCornerShape(3.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    androidx.compose.material3.Text(
                        item.text,
                        color = if (item.status == com.gs.aibuilder.core.model.SpecStatus.REJECTED) Cream else Ink,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium,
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
            .background(Sand)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Kicker("圈注 " + annotations.size, color = Brick)
        Spacer(Modifier.width(8.dp))
        annotations.takeLast(3).forEach { annotation ->
            Box(
                Modifier
                    .padding(end = 6.dp)
                    .background(CreamHi)
                    .border(3.dp, Ink, RoundedCornerShape(3.dp))
                    .clickable { onClear(annotation.id) }
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                androidx.compose.material3.Text(
                    annotation.note.ifBlank { annotation.blockLabel },
                    color = Ink,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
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
        PixelSurface(Modifier.fillMaxWidth(), bg = CreamHi) {
            Column(Modifier.padding(14.dp)) {
                Kicker("空画布", color = Dim)
                Spacer(Modifier.height(8.dp))
                androidx.compose.material3.Text(
                    "AI 会把想到的东西摆在这里",
                    style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                    color = Ink
                )
                Spacer(Modifier.height(6.dp))
                androidx.compose.material3.Text(
                    "先在左边说一句话。",
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = Dim
                )
            }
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
        PixelSurface(Modifier.fillMaxWidth(), bg = CreamHi) {
            Column(Modifier.padding(14.dp)) {
                Kicker("圈注 · " + mark.blockLabel, color = Brick)
                Spacer(Modifier.height(8.dp))
                androidx.compose.material3.Text(
                    "你想让 AI 怎么改这块？",
                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                    color = Ink
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEach { preset ->
                        Box(
                            Modifier
                                .background(Sand)
                                .border(3.dp, Ink, RoundedCornerShape(3.dp))
                                .clickable { note = preset }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            androidx.compose.material3.Text(
                                preset,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp,
                                color = Ink
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 42.dp)
                        .background(Cream)
                        .border(3.dp, Ink, RoundedCornerShape(3.dp))
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    if (note.isEmpty()) {
                        androidx.compose.material3.Text(
                            "写一句就行，比如：这里太空了",
                            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                            color = Dim
                        )
                    }
                    BasicTextField(
                        value = note,
                        onValueChange = { note = it },
                        textStyle = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = Ink
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        cursorBrush = SolidColor(Ink)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .background(Sand)
                            .border(3.dp, Ink, RoundedCornerShape(3.dp))
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Text(
                            "取消",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            color = Ink
                        )
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .background(Gold)
                            .border(3.dp, Ink, RoundedCornerShape(3.dp))
                            .clickable { onConfirm(note) },
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Text(
                            "告诉 AI",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            color = Ink
                        )
                    }
                }
            }
        }
    }
}