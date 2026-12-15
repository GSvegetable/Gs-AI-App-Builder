package com.gs.aibuilder.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * 一套手绘线性图标。不引图标库、不用 emoji，笔画统一 1.8dp、圆头。
 */

@Composable
fun IconPlus(modifier: Modifier = Modifier, color: Color = Text, stroke: Dp = 1.8.dp) {
    Canvas(modifier) {
        val w = stroke.toPx()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.28f
        drawLine(color, Offset(cx, cy - r), Offset(cx, cy + r), w, StrokeCap.Round)
        drawLine(color, Offset(cx - r, cy), Offset(cx + r, cy), w, StrokeCap.Round)
    }
}

@Composable
fun IconMenu(modifier: Modifier = Modifier, color: Color = Text, stroke: Dp = 1.8.dp) {
    Canvas(modifier) {
        val w = stroke.toPx()
        val x0 = size.width * 0.22f
        val x1 = size.width * 0.78f
        val ys = listOf(0.28f, 0.5f, 0.72f).map { it * size.height }
        ys.forEach { y -> drawLine(color, Offset(x0, y), Offset(x1, y), w, StrokeCap.Round) }
    }
}

@Composable
fun IconSearch(modifier: Modifier = Modifier, color: Color = TextDim, stroke: Dp = 1.8.dp) {
    Canvas(modifier) {
        val w = stroke.toPx()
        val r = size.minDimension * 0.28f
        val cx = size.width * 0.42f
        val cy = size.height * 0.42f
        drawCircle(color, r, Offset(cx, cy), style = Stroke(w))
        drawLine(
            color,
            Offset(cx + r * 0.72f, cy + r * 0.72f),
            Offset(size.width * 0.86f, size.height * 0.86f),
            w,
            StrokeCap.Round
        )
    }
}

/** 设置：Claude 用的那种横杆推子。 */
@Composable
fun IconSliders(modifier: Modifier = Modifier, color: Color = Text, stroke: Dp = 1.6.dp) {
    Canvas(modifier) {
        val w = stroke.toPx()
        val x0 = size.width * 0.14f
        val x1 = size.width * 0.86f
        val rows = listOf(0.24f, 0.5f, 0.76f)
        val knob = listOf(0.72f, 0.28f, 0.55f)
        rows.forEachIndexed { i, y ->
            val cy = size.height * y
            drawLine(color, Offset(x0, cy), Offset(x1, cy), w, StrokeCap.Round)
            val kx = x0 + (x1 - x0) * knob[i]
            // 推子头上的小方块，比圆点更像「设置」
            val s = w * 1.9f
            drawRoundRect(
                color,
                Offset(kx - s / 2f, cy - s / 2f),
                Size(s, s),
                androidx.compose.ui.geometry.CornerRadius(s * 0.35f)
            )
        }
    }
}

@Composable
fun IconBubble(modifier: Modifier = Modifier, color: Color = Text, stroke: Dp = 1.8.dp) {
    Canvas(modifier) {
        val w = stroke.toPx()
        val path = Path().apply {
            moveTo(size.width * 0.18f, size.height * 0.24f)
            lineTo(size.width * 0.82f, size.height * 0.24f)
            lineTo(size.width * 0.82f, size.height * 0.62f)
            lineTo(size.width * 0.46f, size.height * 0.62f)
            lineTo(size.width * 0.30f, size.height * 0.82f)
            lineTo(size.width * 0.30f, size.height * 0.62f)
            lineTo(size.width * 0.18f, size.height * 0.62f)
            close()
        }
        drawPath(path, color, style = Stroke(w))
    }
}

@Composable
fun IconBox(modifier: Modifier = Modifier, color: Color = Text, stroke: Dp = 1.8.dp) {
    Canvas(modifier) {
        val w = stroke.toPx()
        val l = size.width * 0.2f
        val t = size.height * 0.26f
        val r = size.width * 0.8f
        val b = size.height * 0.76f
        drawLine(color, Offset(l, t + (b - t) * 0.22f), Offset(r, t + (b - t) * 0.22f), w, StrokeCap.Round)
        val body = Path().apply {
            moveTo(l, t + (b - t) * 0.22f)
            lineTo(l, b)
            lineTo(size.width * 0.5f, b - size.height * 0.12f)
            lineTo(r, b)
            lineTo(r, t + (b - t) * 0.22f)
        }
        drawPath(body, color, style = Stroke(w))
    }
}

@Composable
fun IconCode(modifier: Modifier = Modifier, color: Color = Text, stroke: Dp = 1.8.dp) {
    Canvas(modifier) {
        val w = stroke.toPx()
        val cy = size.height / 2f
        drawLine(color, Offset(size.width * 0.38f, size.height * 0.3f), Offset(size.width * 0.2f, cy), w, StrokeCap.Round)
        drawLine(color, Offset(size.width * 0.2f, cy), Offset(size.width * 0.38f, size.height * 0.7f), w, StrokeCap.Round)
        drawLine(color, Offset(size.width * 0.62f, size.height * 0.3f), Offset(size.width * 0.8f, cy), w, StrokeCap.Round)
        drawLine(color, Offset(size.width * 0.8f, cy), Offset(size.width * 0.62f, size.height * 0.7f), w, StrokeCap.Round)
    }
}

@Composable
fun IconCopy(modifier: Modifier = Modifier, color: Color = Text, stroke: Dp = 1.8.dp) {
    Canvas(modifier) {
        val w = stroke.toPx()
        drawRect(
            color,
            Offset(size.width * 0.42f, size.height * 0.16f),
            Size(size.width * 0.4f, size.height * 0.44f),
            style = Stroke(w)
        )
        val back = Path().apply {
            moveTo(size.width * 0.58f, size.height * 0.38f)
            lineTo(size.width * 0.58f, size.height * 0.84f)
            lineTo(size.width * 0.18f, size.height * 0.84f)
            lineTo(size.width * 0.18f, size.height * 0.38f)
        }
        drawPath(back, color, style = Stroke(w))
    }
}

@Composable
fun IconShare(modifier: Modifier = Modifier, color: Color = Text, stroke: Dp = 1.8.dp) {
    Canvas(modifier) {
        val w = stroke.toPx()
        drawLine(color, Offset(size.width * 0.52f, size.height * 0.78f), Offset(size.width * 0.52f, size.height * 0.26f), w, StrokeCap.Round)
        drawLine(color, Offset(size.width * 0.52f, size.height * 0.28f), Offset(size.width * 0.3f, size.height * 0.5f), w, StrokeCap.Round)
        drawLine(color, Offset(size.width * 0.52f, size.height * 0.28f), Offset(size.width * 0.74f, size.height * 0.5f), w, StrokeCap.Round)
        drawLine(color, Offset(size.width * 0.3f, size.height * 0.84f), Offset(size.width * 0.74f, size.height * 0.84f), w, StrokeCap.Round)
    }
}

@Composable
fun IconExpand(modifier: Modifier = Modifier, color: Color = Text, stroke: Dp = 1.8.dp) {
    Canvas(modifier) {
        val w = stroke.toPx()
        val l = size.width * 0.26f
        val t = size.height * 0.26f
        val r = size.width * 0.74f
        val b = size.height * 0.74f
        drawLine(color, Offset(l, t + size.height * 0.16f), Offset(l, t), w, StrokeCap.Round)
        drawLine(color, Offset(l, t), Offset(l + size.width * 0.16f, t), w, StrokeCap.Round)
        drawLine(color, Offset(r - size.width * 0.16f, t), Offset(r, t), w, StrokeCap.Round)
        drawLine(color, Offset(r, t), Offset(r, t + size.height * 0.16f), w, StrokeCap.Round)
        drawLine(color, Offset(l, b - size.height * 0.16f), Offset(l, b), w, StrokeCap.Round)
        drawLine(color, Offset(l, b), Offset(l + size.width * 0.16f, b), w, StrokeCap.Round)
        drawLine(color, Offset(r - size.width * 0.16f, b), Offset(r, b), w, StrokeCap.Round)
        drawLine(color, Offset(r, b), Offset(r, b - size.height * 0.16f), w, StrokeCap.Round)
    }
}

@Composable
fun IconDots(modifier: Modifier = Modifier, color: Color = Text) {
    Canvas(modifier) {
        val r = size.minDimension * 0.09f
        listOf(0.28f, 0.5f, 0.72f).forEach { f ->
            drawCircle(color, r, Offset(size.width * 0.5f, size.height * f))
        }
    }
}

@Composable
fun IconArrowUp(modifier: Modifier = Modifier, color: Color = InkDeep, stroke: Dp = 2.dp) {
    Canvas(modifier) {
        val w = stroke.toPx()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.26f
        drawLine(color, Offset(cx, cy + r), Offset(cx, cy - r), w, StrokeCap.Round)
        drawLine(color, Offset(cx - r, cy - r * 0.4f), Offset(cx, cy - r), w, StrokeCap.Round)
        drawLine(color, Offset(cx + r, cy - r * 0.4f), Offset(cx, cy - r), w, StrokeCap.Round)
    }
}

@Composable
fun IconMic(modifier: Modifier = Modifier, color: Color = Text, stroke: Dp = 1.8.dp) {
    Canvas(modifier) {
        val w = stroke.toPx()
        val cx = size.width / 2f
        val r = size.width * 0.14f
        drawRoundRect(
            color,
            Offset(cx - r, size.height * 0.18f),
            Size(r * 2, size.height * 0.34f),
            androidx.compose.ui.geometry.CornerRadius(r),
            style = Stroke(w)
        )
        drawArc(
            color = color,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(size.width * 0.26f, size.height * 0.30f),
            size = Size(size.width * 0.48f, size.height * 0.40f),
            style = Stroke(w)
        )
        drawLine(color, Offset(cx, size.height * 0.7f), Offset(cx, size.height * 0.84f), w, StrokeCap.Round)
    }
}

/**
 * Claude 那个放射状星芒，当空态的标记用。
 */
@Composable
fun IconBurst(modifier: Modifier = Modifier, color: Color = Accent, stroke: Dp = 2.6.dp) {
    Canvas(modifier) {
        val w = stroke.toPx()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val base = size.minDimension * 0.42f
        repeat(12) { i ->
            val a = i * Math.PI / 6.0
            val len = if (i % 2 == 0) base else base * 0.62f
            drawLine(
                color,
                Offset(cx, cy),
                Offset(cx + (len * cos(a)).toFloat(), cy + (len * sin(a)).toFloat()),
                w,
                StrokeCap.Round
            )
        }
    }
}
