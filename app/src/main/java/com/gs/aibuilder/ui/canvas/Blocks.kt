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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gs.aibuilder.core.model.Block
import com.gs.aibuilder.core.model.BulletsBlock
import com.gs.aibuilder.core.model.ImageBlock
import com.gs.aibuilder.core.model.PaletteBlock
import com.gs.aibuilder.core.model.SketchBlock
import com.gs.aibuilder.core.model.ShapeBlock
import com.gs.aibuilder.core.model.ShapeKind
import com.gs.aibuilder.core.model.SketchKind
import com.gs.aibuilder.core.model.SpecStatus
import com.gs.aibuilder.core.model.TextBlock
import com.gs.aibuilder.core.model.Tone
import com.gs.aibuilder.ui.theme.Accent
import com.gs.aibuilder.ui.theme.Clay
import com.gs.aibuilder.ui.theme.Hair
import com.gs.aibuilder.ui.theme.Ink
import com.gs.aibuilder.ui.theme.Kicker
import com.gs.aibuilder.ui.theme.Panel
import com.gs.aibuilder.ui.theme.PanelHi
import com.gs.aibuilder.ui.theme.Sage
import com.gs.aibuilder.ui.theme.Text
import com.gs.aibuilder.ui.theme.TextDim
import com.gs.aibuilder.ui.theme.TextFaint

/** 内容块的色板，深色底上调低饱和，避免抢掉文字。 */
fun toneColor(tone: Tone): Color = when (tone) {
    Tone.GOLD -> Color(0xFFC9A46A)
    Tone.SKY -> Color(0xFF7C9BB0)
    Tone.MOSS -> Color(0xFF8A9A7B)
    Tone.INK -> Color(0xFF4A4845)
    Tone.CREAM -> Color(0xFFD8D2C6)
    Tone.CLAY -> Color(0xFFB0745C)
}

/** 模型给的色值可能写坏（少个 #、位数不对）。解析失败就退回中性灰，别让整屏崩掉。 */
private fun safeColor(hex: String): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex.trim())) }
        .getOrDefault(Color(0xFF7E7A72))

/**
 * 内容块卡片。三态：
 * - 已定：实心 + 发丝线
 * - 待定：虚线灰描边（架构文档里写的「虚线灰节点」，之前其实画的是实线）
 * - 已否决：枯萎底色 + 斜纹
 */
@Composable
fun BlockCard(block: Block, status: SpecStatus = SpecStatus.FIXED) {
    val bg = when (status) {
        SpecStatus.FIXED -> PanelHi
        SpecStatus.PENDING -> Color(0xFF262523)
        SpecStatus.REJECTED -> Color(0xFF1E1D1C)
    }
    val border = when (status) {
        SpecStatus.FIXED -> Hair
        SpecStatus.PENDING -> Color.Transparent
        SpecStatus.REJECTED -> Color(0xFF4A4744)
    }
    val tag = when (status) {
        SpecStatus.FIXED -> null
        SpecStatus.PENDING -> "待定"
        SpecStatus.REJECTED -> "已否决"
    }
    val density = LocalDensity.current.density
    Box(
        Modifier
            .fillMaxSize()
            .background(bg, RoundedCornerShape(12.dp))
            .border(1.dp, border, RoundedCornerShape(12.dp))
    ) {
        Column(Modifier.fillMaxSize().padding(11.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(7.dp)
                        .background(
                            when (status) {
                                SpecStatus.FIXED -> Accent
                                SpecStatus.PENDING -> TextFaint
                                SpecStatus.REJECTED -> Clay
                            },
                            RoundedCornerShape(2.dp)
                        )
                )
                Spacer(Modifier.width(7.dp))
                Kicker(block.label, color = TextDim)
                if (tag != null) {
                    Spacer(Modifier.width(6.dp))
                    Kicker(tag, color = if (status == SpecStatus.PENDING) TextFaint else Clay)
                }
            }
            Spacer(Modifier.height(8.dp))
            when (block) {
                is TextBlock -> TextBlockBody(block.body)
                is BulletsBlock -> BulletsBody(block.items)
                is PaletteBlock -> PaletteBody(block.colors, block.caption)
                is ImageBlock -> ImageBody(block.tone, block.caption, block.hint)
                is SketchBlock -> SketchBody(block.kind, block.variant, block.caption)
                is ShapeBlock -> ShapeBody(block.kind, block.tone)
            }
        }
        if (status == SpecStatus.PENDING) {
            Canvas(Modifier.fillMaxSize()) {
                drawRoundRect(
                    color = TextFaint,
                    cornerRadius = CornerRadius(12f * density, 12f * density),
                    style = Stroke(
                        width = 1.5f * density,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f * density, 6f * density))
                    )
                )
            }
        }
        if (status == SpecStatus.REJECTED) {
            Canvas(Modifier.fillMaxSize()) {
                val step = 16f * density
                var x = -size.height
                while (x < size.width + size.height) {
                    drawLine(
                        // 之前这个颜色在深色底上几乎看不见，换成暖白的淡斜纹
                        color = Color(0x1FEDE9E3),
                        start = Offset(x, size.height),
                        end = Offset(x + size.height, 0f),
                        strokeWidth = 3f
                    )
                    x += step
                }
            }
        }
    }
}

@Composable
private fun TextBlockBody(body: String) {
    androidx.compose.material3.Text(
        body,
        style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
        color = Text,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun BulletsBody(items: List<String>) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
        items.forEach { item ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Box(
                    Modifier
                        .padding(top = 6.dp)
                        .size(6.dp)
                        .background(Sage, RoundedCornerShape(2.dp))
                )
                Spacer(Modifier.width(8.dp))
                androidx.compose.material3.Text(
                    item,
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = TextDim
                )
            }
        }
    }
}

@Composable
private fun PaletteBody(colors: List<String>, caption: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        colors.forEach { hex ->
            Box(
                Modifier
                    .padding(end = 6.dp)
                    .size(30.dp)
                    .background(safeColor(hex), RoundedCornerShape(6.dp))
                    .border(1.dp, Hair, RoundedCornerShape(6.dp))
            )
        }
    }
    Spacer(Modifier.height(6.dp))
    androidx.compose.material3.Text(
        caption,
        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
        color = TextFaint
    )
}

@Composable
private fun ColumnScope.ImageBody(tone: Tone, caption: String, hint: String) {
    val base = toneColor(tone)
    Box(
        Modifier
            .fillMaxWidth()
            .weight(1f)
            .background(base.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
            .border(1.dp, Hair, RoundedCornerShape(8.dp))
    ) {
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
                .padding(6.dp)
                .background(Ink, RoundedCornerShape(4.dp))
                .padding(horizontal = 5.dp, vertical = 2.dp),
            color = TextDim,
            fontWeight = FontWeight.Medium,
            fontSize = 9.sp
        )
    }
    Spacer(Modifier.height(6.dp))
    androidx.compose.material3.Text(
        caption,
        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
        color = TextDim
    )
}

@Composable
private fun ColumnScope.SketchBody(kind: SketchKind, variant: Int, caption: String) {
    Box(
        Modifier
            .fillMaxWidth()
            .weight(1f)
            .background(Color(0xFF262523), RoundedCornerShape(8.dp))
            .border(1.dp, Hair, RoundedCornerShape(8.dp))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            when (kind) {
                SketchKind.POWER_STRIP -> {
                    val bodyLeft = w * 0.08f
                    val bodyTop = h * 0.30f
                    val bodyW = w * 0.84f
                    val bodyH = h * 0.40f
                    drawRect(
                        color = Panel,
                        topLeft = Offset(bodyLeft, bodyTop),
                        size = Size(bodyW, bodyH)
                    )
                    drawRect(
                        color = TextDim,
                        topLeft = Offset(bodyLeft, bodyTop),
                        size = Size(bodyW, bodyH),
                        style = Stroke(width = 4f)
                    )
                    val count = 3 + variant
                    val gap = bodyW / (count + 1)
                    for (i in 1..count) {
                        val cx = bodyLeft + gap * i
                        val cy = bodyTop + bodyH / 2f
                        drawCircle(
                            color = TextDim,
                            radius = bodyH * 0.26f,
                            center = Offset(cx, cy),
                            style = Stroke(width = 4f)
                        )
                    }
                    if (variant >= 1) {
                        drawRect(
                            color = Accent.copy(alpha = 0.7f),
                            topLeft = Offset(bodyLeft, bodyTop + bodyH),
                            size = Size(bodyW, h * 0.06f)
                        )
                    }
                    if (variant >= 2) {
                        drawRect(
                            color = Sage.copy(alpha = 0.6f),
                            topLeft = Offset(bodyLeft + bodyW * 0.04f, bodyTop - h * 0.12f),
                            size = Size(bodyW * 0.30f, h * 0.08f)
                        )
                    }
                }
                SketchKind.MOOD_GRID -> {
                    val cell = w / 3.4f
                    val tones = listOf(
                        Color(0xFFC9A46A),
                        Color(0xFF7C9BB0),
                        Sage,
                        Clay,
                        Color(0xFF7E7A72),
                        Color(0xFF4A4845)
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
                            color = if (i % 3 == 0) Accent.copy(alpha = 0.7f) else TextDim.copy(alpha = 0.6f),
                            topLeft = Offset(w * sx, h * sy),
                            size = Size(w * 0.12f, h * 0.12f)
                        )
                        i++
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(6.dp))
    androidx.compose.material3.Text(
        caption,
        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
        color = TextFaint
    )
}

@Composable
private fun ColumnScope.ShapeBody(kind: ShapeKind, tone: Tone) {
    Box(
        Modifier
            .fillMaxWidth()
            .weight(1f)
            .background(Color(0xFF262523), RoundedCornerShape(8.dp))
            .border(1.dp, Hair, RoundedCornerShape(8.dp))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val color = toneColor(tone)
            val w = size.width
            val h = size.height
            when (kind) {
                ShapeKind.RECT -> drawRect(
                    color = color,
                    topLeft = Offset(w * 0.18f, h * 0.18f),
                    size = Size(w * 0.64f, h * 0.64f),
                    style = Stroke(width = 6f)
                )
                ShapeKind.CIRCLE -> drawCircle(
                    color = color,
                    radius = minOf(w, h) * 0.32f,
                    center = Offset(w * 0.5f, h * 0.5f),
                    style = Stroke(width = 6f)
                )
                ShapeKind.TRIANGLE -> {
                    val path = androidx.compose.ui.graphics.Path().apply {
                        moveTo(w * 0.5f, h * 0.16f)
                        lineTo(w * 0.84f, h * 0.82f)
                        lineTo(w * 0.16f, h * 0.82f)
                        close()
                    }
                    drawPath(path, color, style = Stroke(width = 6f))
                }
            }
        }
    }
}
