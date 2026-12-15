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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gs.aibuilder.core.model.Block
import com.gs.aibuilder.core.model.BulletsBlock
import com.gs.aibuilder.core.model.ImageBlock
import com.gs.aibuilder.core.model.PaletteBlock
import com.gs.aibuilder.core.model.SketchBlock
import com.gs.aibuilder.core.model.SpecStatus
import com.gs.aibuilder.core.model.ShapeBlock
import com.gs.aibuilder.core.model.ShapeKind
import com.gs.aibuilder.core.model.SketchKind
import com.gs.aibuilder.core.model.TextBlock
import com.gs.aibuilder.core.model.Tone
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
import com.gs.aibuilder.ui.theme.Sky

fun toneColor(tone: Tone): Color = when (tone) {
    Tone.GOLD -> Gold
    Tone.SKY -> Sky
    Tone.MOSS -> Moss
    Tone.INK -> Ink
    Tone.CREAM -> Cream
    Tone.CLAY -> Brick
}

@Composable
fun BlockCard(block: Block, status: SpecStatus = SpecStatus.FIXED) {
    val bg = when (status) {
        SpecStatus.FIXED -> CreamHi
        SpecStatus.PENDING -> Cream
        SpecStatus.REJECTED -> Color(0xFFC9BFA4)
    }
    val border = when (status) {
        SpecStatus.FIXED -> Ink
        SpecStatus.PENDING -> Dim
        SpecStatus.REJECTED -> Color(0xFF8A7B5C)
    }
    val tag = when (status) {
        SpecStatus.FIXED -> null
        SpecStatus.PENDING -> "待定"
        SpecStatus.REJECTED -> "已否决"
    }
    val density = LocalDensity.current.density
    PixelSurface(
        Modifier.fillMaxSize(),
        bg = bg,
        borderColor = border,
        shadow = status == SpecStatus.FIXED,
        dashed = status != SpecStatus.FIXED
    ) {
        Column(Modifier.fillMaxSize().padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(10.dp)
                        .background(if (status == SpecStatus.REJECTED) Dim else Gold)
                        .border(2.dp, Ink, RoundedCornerShape(1.dp))
                )
                Spacer(Modifier.width(6.dp))
                Kicker(block.label, color = Brown2)
                if (tag != null) {
                    Spacer(Modifier.width(6.dp))
                    Kicker(tag, color = if (status == SpecStatus.PENDING) Dim else Brick)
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
        if (status == SpecStatus.REJECTED) {
            Canvas(Modifier.fillMaxSize()) {
                val step = 18f * density
                var x = -size.height
                while (x < size.width + size.height) {
                    drawLine(
                        color = Color(0x55211D15),
                        start = Offset(x, size.height),
                        end = Offset(x + size.height, 0f),
                        strokeWidth = 4f
                    )
                    x += step
                }
            }
        }
    }
}

private val Brown2 = Color(0xFF211D15)

@Composable
private fun TextBlockBody(body: String) {
    androidx.compose.material3.Text(
        body,
        style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
        color = Brown2,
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
                        .padding(top = 5.dp)
                        .size(8.dp)
                        .background(Moss)
                        .border(2.dp, Ink, RoundedCornerShape(1.dp))
                )
                Spacer(Modifier.width(8.dp))
                androidx.compose.material3.Text(
                    item,
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = Brown2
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
                    .size(34.dp)
                    .background(Color(android.graphics.Color.parseColor(hex)))
                    .border(3.dp, Ink, RoundedCornerShape(2.dp))
            )
        }
    }
    Spacer(Modifier.height(6.dp))
    androidx.compose.material3.Text(
        caption,
        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
        color = Dim
    )
}

@Composable
private fun ColumnScope.ImageBody(tone: Tone, caption: String, hint: String) {
    val base = toneColor(tone)
    Box(
        Modifier
            .fillMaxWidth()
            .weight(1f)
            .background(base)
            .border(3.dp, Ink, RoundedCornerShape(2.dp))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val step = size.width / 6f
            var i = 0
            while (i < 14) {
                drawLine(
                    color = Ink.copy(alpha = 0.16f),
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
                .background(Ink)
                .padding(horizontal = 5.dp, vertical = 2.dp),
            color = Cream,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            fontSize = 9.sp
        )
    }
    Spacer(Modifier.height(6.dp))
    androidx.compose.material3.Text(
        caption,
        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
        color = Brown2
    )
}

@Composable
private fun ColumnScope.SketchBody(kind: SketchKind, variant: Int, caption: String) {
    Box(
        Modifier
            .fillMaxWidth()
            .weight(1f)
            .background(Sand)
            .border(3.dp, Ink, RoundedCornerShape(2.dp))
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
                        color = CreamHi,
                        topLeft = Offset(bodyLeft, bodyTop),
                        size = Size(bodyW, bodyH)
                    )
                    drawRect(
                        color = Ink,
                        topLeft = Offset(bodyLeft, bodyTop),
                        size = Size(bodyW, bodyH),
                        style = Stroke(width = 5f)
                    )
                    val count = 3 + variant
                    val gap = bodyW / (count + 1)
                    for (i in 1..count) {
                        val cx = bodyLeft + gap * i
                        val cy = bodyTop + bodyH / 2f
                        drawCircle(
                            color = Ink,
                            radius = bodyH * 0.26f,
                            center = Offset(cx, cy),
                            style = Stroke(width = 5f)
                        )
                        drawRect(
                            color = Ink,
                            topLeft = Offset(cx - 5f, cy - bodyH * 0.13f),
                            size = Size(10f, bodyH * 0.26f)
                        )
                    }
                    if (variant >= 1) {
                        drawRect(
                            color = Gold,
                            topLeft = Offset(bodyLeft, bodyTop + bodyH),
                            size = Size(bodyW, h * 0.06f)
                        )
                    }
                    if (variant >= 2) {
                        drawRect(
                            color = Moss,
                            topLeft = Offset(bodyLeft + bodyW * 0.04f, bodyTop - h * 0.12f),
                            size = Size(bodyW * 0.30f, h * 0.08f)
                        )
                    }
                }
                SketchKind.MOOD_GRID -> {
                    val cell = w / 3.4f
                    val tones = listOf(Gold, Sky, Moss, Brick, Sand, Ink)
                    tones.forEachIndexed { index, c ->
                        val r = index / 3
                        val col = index % 3
                        drawRect(
                            color = c,
                            topLeft = Offset(w * 0.08f + col * cell, h * 0.12f + r * cell),
                            size = Size(cell * 0.82f, cell * 0.82f),
                            style = Stroke(width = 4f)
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
                            color = if (i % 3 == 0) Gold else Ink.copy(alpha = 0.75f),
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
        color = Dim
    )
}

@Composable
private fun ColumnScope.ShapeBody(kind: ShapeKind, tone: Tone) {
    Box(
        Modifier
            .fillMaxWidth()
            .weight(1f)
            .background(Sand)
            .border(3.dp, Ink, RoundedCornerShape(2.dp))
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
                    style = Stroke(width = 8f)
                )
                ShapeKind.CIRCLE -> drawCircle(
                    color = color,
                    radius = minOf(w, h) * 0.32f,
                    center = Offset(w * 0.5f, h * 0.5f),
                    style = Stroke(width = 8f)
                )
                ShapeKind.TRIANGLE -> {
                    val path = androidx.compose.ui.graphics.Path().apply {
                        moveTo(w * 0.5f, h * 0.16f)
                        lineTo(w * 0.84f, h * 0.82f)
                        lineTo(w * 0.16f, h * 0.82f)
                        close()
                    }
                    drawPath(path, color = color, style = Stroke(width = 8f))
                }
            }
        }
    }
}