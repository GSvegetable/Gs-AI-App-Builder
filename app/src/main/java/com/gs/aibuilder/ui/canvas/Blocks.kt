package com.gs.aibuilder.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gs.aibuilder.core.model.Block
import com.gs.aibuilder.core.model.BulletsBlock
import com.gs.aibuilder.core.model.ImageBlock
import com.gs.aibuilder.core.model.PaletteBlock
import com.gs.aibuilder.core.model.PrimKind
import com.gs.aibuilder.core.model.ShapeBlock
import com.gs.aibuilder.core.model.ShapePrim
import com.gs.aibuilder.core.model.SketchBlock
import com.gs.aibuilder.core.model.SketchKind
import com.gs.aibuilder.core.model.SpecStatus
import com.gs.aibuilder.core.model.TextBlock
import com.gs.aibuilder.core.model.Tone
import com.gs.aibuilder.ui.theme.AccentGlow
import com.gs.aibuilder.ui.theme.Clay
import com.gs.aibuilder.ui.theme.Hair
import com.gs.aibuilder.ui.theme.Kicker
import com.gs.aibuilder.ui.theme.Panel
import com.gs.aibuilder.ui.theme.Sage
import com.gs.aibuilder.ui.theme.Text
import com.gs.aibuilder.ui.theme.TextDim
import com.gs.aibuilder.ui.theme.TextFaint

/** 内容块的色板，深色底上调低饱和，避免抢掉文字。 */
fun toneColor(tone: Tone): Color = when (tone) {
    Tone.GOLD -> Color(0xFF9E9C93)
    Tone.SKY -> Color(0xFF7C9BB0)
    Tone.MOSS -> Color(0xFF7E9A8C)
    Tone.INK -> Color(0xFF474C55)
    Tone.CREAM -> Color(0xFFD2D7DE)
    Tone.CLAY -> Color(0xFF8E7273)
}

/** 模型给的色值可能写坏（少个 #、位数不对）。解析失败就退回中性灰，别让整屏崩掉。 */
private fun safeColor(hex: String): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex.trim())) }
        .getOrDefault(Color(0xFF78808C))

/**
 * 画布上的块：去卡片化——没有底色、没有边框，只画内容。
 *
 * 三态用文字样式区分：
 * - 已定：正常亮度
 * - 待定：偏暗，文字下加一条虚线
 * - 已否决：变灰、文字加删除线（缩小由 BlockItem 做）
 *
 * 选中 / 拖动时才显示淡框（由 BlockItem 画）。
 */
@Composable
fun BlockView(block: Block, status: SpecStatus) {
    val pending = status == SpecStatus.PENDING
    val rejected = status == SpecStatus.REJECTED
    Column(Modifier.fillMaxSize()) {
        if (block.label.isNotBlank()) {
            Kicker(block.label, color = if (rejected) TextFaint else TextDim)
            Spacer(Modifier.height(4.dp))
        }
        when (block) {
            is TextBlock -> TextBody(block.body, pending, rejected)
            is BulletsBlock -> BulletsBody(block.items, pending, rejected)
            is PaletteBlock -> PaletteBody(block.colors, block.caption, rejected)
            is ImageBlock -> ImageBody(block.tone, block.caption, block.hint, rejected)
            is SketchBlock -> SketchBody(block.kind, block.variant, block.caption, rejected)
            is ShapeBlock -> ShapeBody(block, rejected)
        }
    }
}

/** 正文文字；待定时在最后一行文字下面画一条虚线（按实际排版宽度，不是整块宽度）。 */
@Composable
private fun TextBody(body: String, pending: Boolean, rejected: Boolean) {
    var info by remember { mutableStateOf<TextLayoutResult?>(null) }
    val color = when {
        rejected -> TextFaint
        pending -> TextDim
        else -> Text
    }
    androidx.compose.material3.Text(
        text = body,
        style = MaterialTheme.typography.bodyMedium,
        color = color,
        textDecoration = if (rejected) TextDecoration.LineThrough else null,
        onTextLayout = { lr -> if (info !== lr) info = lr },
        modifier = Modifier
            .fillMaxWidth()
            .drawWithContent {
                drawContent()
                if (!pending) return@drawWithContent
                val lr = info ?: return@drawWithContent
                if (lr.lineCount == 0) return@drawWithContent
                val last = lr.lineCount - 1
                val y = lr.getLineBottom(last) - 2.dp.toPx()
                drawLine(
                    color = TextFaint,
                    start = Offset(lr.getLineLeft(last), y),
                    end = Offset(lr.getLineRight(last), y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
                )
            }
    )
}

@Composable
private fun BulletsBody(items: List<String>, pending: Boolean, rejected: Boolean) {
    val color = when {
        rejected -> TextFaint
        pending -> TextDim
        else -> TextDim
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
        items.forEach { item ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Box(
                    Modifier
                        .padding(top = 6.dp)
                        .size(5.dp)
                        .background(if (rejected) TextFaint else Sage, RoundedCornerShape(2.dp))
                )
                Spacer(Modifier.width(8.dp))
                androidx.compose.material3.Text(
                    item,
                    style = MaterialTheme.typography.bodySmall,
                    color = color,
                    textDecoration = if (rejected) TextDecoration.LineThrough else null
                )
            }
        }
    }
}

@Composable
private fun PaletteBody(colors: List<String>, caption: String, rejected: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        colors.forEach { hex ->
            Box(
                Modifier
                    .padding(end = 6.dp)
                    .size(28.dp)
                    .background(safeColor(hex), RoundedCornerShape(6.dp))
                    .border(1.dp, Hair, RoundedCornerShape(6.dp))
            )
        }
    }
    if (caption.isNotBlank()) {
        Spacer(Modifier.height(6.dp))
        androidx.compose.material3.Text(
            caption,
            style = MaterialTheme.typography.bodySmall,
            color = TextFaint,
            textDecoration = if (rejected) TextDecoration.LineThrough else null
        )
    }
}

@Composable
private fun ColumnScope.ImageBody(tone: Tone, caption: String, hint: String, rejected: Boolean) {
    val base = if (rejected) Color(0xFF4A505A) else toneColor(tone)
    Box(Modifier.fillMaxWidth().weight(1f)) {
        Canvas(Modifier.fillMaxSize()) {
            val step = size.width / 6f
            var i = 0
            while (i < 14) {
                drawLine(
                    color = base.copy(alpha = 0.30f),
                    start = Offset(i * step, size.height),
                    end = Offset(i * step + size.height * 0.5f, 0f),
                    strokeWidth = 6f
                )
                i += 2
            }
        }
        androidx.compose.material3.Text(
            hint,
            modifier = Modifier
                .align(Alignment.TopStart)
                .background(Panel, RoundedCornerShape(4.dp))
                .padding(horizontal = 5.dp, vertical = 2.dp),
            color = TextDim,
            fontWeight = FontWeight.Medium,
            fontSize = 9.sp
        )
    }
    if (caption.isNotBlank()) {
        Spacer(Modifier.height(6.dp))
        androidx.compose.material3.Text(
            caption,
            style = MaterialTheme.typography.bodySmall,
            color = if (rejected) TextFaint else TextDim,
            textDecoration = if (rejected) TextDecoration.LineThrough else null
        )
    }
}

@Composable
private fun ColumnScope.SketchBody(kind: SketchKind, variant: Int, caption: String, rejected: Boolean) {
    val lineColor = if (rejected) TextFaint else TextDim
    Box(Modifier.fillMaxWidth().weight(1f)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            when (kind) {
                SketchKind.POWER_STRIP -> {
                    val bodyLeft = w * 0.08f
                    val bodyTop = h * 0.30f
                    val bodyW = w * 0.84f
                    val bodyH = h * 0.40f
                    drawRect(color = lineColor, topLeft = Offset(bodyLeft, bodyTop), size = Size(bodyW, bodyH), style = Stroke(width = 4f))
                    val count = 3 + variant
                    val gap = bodyW / (count + 1)
                    for (i in 1..count) {
                        drawCircle(
                            color = lineColor,
                            radius = bodyH * 0.26f,
                            center = Offset(bodyLeft + gap * i, bodyTop + bodyH / 2f),
                            style = Stroke(width = 4f)
                        )
                    }
                    if (variant >= 1) {
                        drawRect(
                            color = AccentGlow.copy(alpha = 0.6f),
                            topLeft = Offset(bodyLeft, bodyTop + bodyH),
                            size = Size(bodyW, h * 0.06f)
                        )
                    }
                }
                SketchKind.MOOD_GRID -> {
                    val cell = w / 3.4f
                    val tones = listOf(
                        Color(0xFF9E9C93), Color(0xFF7C9BB0), Sage, Clay, Color(0xFF78808C), Color(0xFF474C55)
                    )
                    tones.forEachIndexed { index, c ->
                        val r = index / 3
                        val col = index % 3
                        drawRect(
                            color = c,
                            topLeft = Offset(w * 0.08f + col * cell, h * 0.12f + r * cell),
                            size = Size(cell * 0.82f, cell * 0.82f),
                            style = Stroke(width = 3f)
                        )
                    }
                }
                SketchKind.ABSTRACT -> {
                    val seed = variant * 7 + 3
                    var i = 0
                    while (i < 10) {
                        val sx = ((seed * (i + 3)) % 90).toFloat() / 100f
                        val sy = ((seed * (i + 5)) % 80).toFloat() / 100f
                        drawRect(
                            color = if (i % 3 == 0) AccentGlow.copy(alpha = 0.7f) else TextDim.copy(alpha = 0.6f),
                            topLeft = Offset(w * sx, h * sy),
                            size = Size(w * 0.12f, h * 0.12f)
                        )
                        i++
                    }
                }
            }
        }
    }
    if (caption.isNotBlank()) {
        Spacer(Modifier.height(6.dp))
        androidx.compose.material3.Text(
            caption,
            style = MaterialTheme.typography.bodySmall,
            color = TextFaint,
            textDecoration = if (rejected) TextDecoration.LineThrough else null
        )
    }
}

/**
 * shape 块：模型直接写 SVG 线稿，直接画在画布上（无外框、无底色，线条用主题线色）。
 * 没有 svg 时退回旧的 prims 图元；两者都没有就按文字卡显示 caption。
 */
@Composable
private fun ColumnScope.ShapeBody(block: ShapeBlock, rejected: Boolean) {
    val lineColor = if (rejected) TextFaint.copy(alpha = 0.6f) else AccentGlow.copy(alpha = 0.85f)
    if (block.svg.isNotBlank()) {
        val ops = remember(block.svg) { SvgArt.parse(block.svg) }
        if (ops.isNotEmpty()) {
            val measurer = rememberTextMeasurer()
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val side = minOf(size.width, size.height)
                val scale = side / SvgArt.VIEW
                val origin = Offset((size.width - side) / 2f, (size.height - side) / 2f)
                drawSvgOps(ops, lineColor, scale, origin, measurer)
            }
            if (block.caption.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                androidx.compose.material3.Text(
                    block.caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextFaint,
                    textDecoration = if (rejected) TextDecoration.LineThrough else null
                )
            }
            return
        }
    }
    if (block.prims.isNotEmpty()) {
        val color = if (rejected) Color(0xFF566070) else toneColor(block.tone)
        val measurer = rememberTextMeasurer()
        Canvas(
            Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val w = size.width
            val h = size.height
            block.prims.take(ShapePrim.MAX).forEach { p ->
                val px = p.x.coerceIn(0f, 1f) * w
                val py = p.y.coerceIn(0f, 1f) * h
                val pw = p.w.coerceIn(0f, 1f) * w
                val ph = p.h.coerceIn(0f, 1f) * h
                when (p.kind) {
                    PrimKind.RECT -> drawRoundRect(
                        color = color, topLeft = Offset(px, py), size = Size(maxOf(pw, 2f), maxOf(ph, 2f)),
                        cornerRadius = CornerRadius(4f), style = Stroke(width = 2.4f * density)
                    )
                    PrimKind.ROUND_RECT -> {
                        val corner = (p.r.coerceIn(0f, 0.5f) * minOf(pw, ph)).coerceAtLeast(1f)
                        drawRoundRect(
                            color = color, topLeft = Offset(px, py), size = Size(maxOf(pw, 2f), maxOf(ph, 2f)),
                            cornerRadius = CornerRadius(corner), style = Stroke(width = 2.4f * density)
                        )
                    }
                    PrimKind.POLY -> {
                        if (p.points.size >= 4) {
                            val path = androidx.compose.ui.graphics.Path()
                            path.moveTo(p.points[0].coerceIn(0f, 1f) * w, p.points[1].coerceIn(0f, 1f) * h)
                            var k = 2
                            while (k + 1 < p.points.size) {
                                path.lineTo(p.points[k].coerceIn(0f, 1f) * w, p.points[k + 1].coerceIn(0f, 1f) * h)
                                k += 2
                            }
                            drawPath(
                                path = path, color = color,
                                style = Stroke(width = 2.4f * density, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
                            )
                        }
                    }
                    PrimKind.CIRCLE -> drawOval(
                        color = color, topLeft = Offset(px, py), size = Size(maxOf(pw, 2f), maxOf(ph, 2f)),
                        style = Stroke(width = 2.4f * density)
                    )
                    PrimKind.LINE -> drawLine(
                        color = color, start = Offset(px, py), end = Offset(px + pw, py + ph),
                        strokeWidth = 2.4f * density, cap = StrokeCap.Round
                    )
                    PrimKind.TEXT -> drawText(
                        textMeasurer = measurer, text = p.text, topLeft = Offset(px, py),
                        style = TextStyle(color = if (rejected) TextFaint else Text, fontSize = 11.sp)
                    )
                }
            }
        }
        if (block.caption.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            androidx.compose.material3.Text(
                block.caption,
                style = MaterialTheme.typography.bodySmall,
                color = TextFaint,
                textDecoration = if (rejected) TextDecoration.LineThrough else null
            )
        }
        return
    }
    androidx.compose.material3.Text(
        block.caption.ifBlank { " " },
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        style = MaterialTheme.typography.bodyMedium,
        color = if (rejected) TextFaint else Text,
        textDecoration = if (rejected) TextDecoration.LineThrough else null
    )
}
