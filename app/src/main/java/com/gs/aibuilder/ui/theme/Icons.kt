package com.gs.aibuilder.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * 一套代码画的线性图标。
 *
 * 规矩只有三条：
 * - 不引图标库、不用 emoji、不用系统图标，全是路径画出来的；
 * - 纯线条，笔画 1.8dp 上下，端点圆头、拐角圆角，没有尖角；
 * - 同一族图标共用同一套 24 单位的画布比例，缩放只改 size，不改内部坐标。
 */

private fun androidx.compose.ui.graphics.drawscope.DrawScope.roundStroke(
    color: Color,
    width: Float,
    path: Path
) {
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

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

/** 设置：一排横杆推子。 */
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
            val s = w * 1.9f
            drawRoundRect(
                color,
                Offset(kx - s / 2f, cy - s / 2f),
                Size(s, s),
                CornerRadius(s * 0.35f)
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
        roundStroke(color, w, path)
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
        roundStroke(color, w, back)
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
            CornerRadius(r),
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

// ────────────────────────── 工作台用的那组 ──────────────────────────

/** 历史：一个钟面加两根指针。 */
@Composable
fun IconHistory(modifier: Modifier = Modifier, color: Color = Text, stroke: Dp = 1.8.dp) {
    Canvas(modifier) {
        val w = stroke.toPx()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.34f
        drawCircle(color, r, Offset(cx, cy), style = Stroke(w))
        drawLine(color, Offset(cx, cy), Offset(cx, cy - r * 0.52f), w, StrokeCap.Round)
        drawLine(color, Offset(cx, cy), Offset(cx + r * 0.42f, cy + r * 0.26f), w, StrokeCap.Round)
    }
}

/** 归位：靶心加四个刻度。 */
@Composable
fun IconCrosshair(modifier: Modifier = Modifier, color: Color = Text, stroke: Dp = 1.8.dp) {
    Canvas(modifier) {
        val w = stroke.toPx()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.26f
        drawCircle(color, r, Offset(cx, cy), style = Stroke(w))
        val o = size.minDimension * 0.42f
        drawLine(color, Offset(cx, cy - o), Offset(cx, cy - r * 1.35f), w, StrokeCap.Round)
        drawLine(color, Offset(cx, cy + o), Offset(cx, cy + r * 1.35f), w, StrokeCap.Round)
        drawLine(color, Offset(cx - o, cy), Offset(cx - r * 1.35f, cy), w, StrokeCap.Round)
        drawLine(color, Offset(cx + o, cy), Offset(cx + r * 1.35f, cy), w, StrokeCap.Round)
    }
}

/** 关闭：两条对角线。 */
@Composable
fun IconClose(modifier: Modifier = Modifier, color: Color = TextDim, stroke: Dp = 1.8.dp) {
    Canvas(modifier) {
        val w = stroke.toPx()
        val l = size.width * 0.28f
        val t = size.height * 0.28f
        val r = size.width * 0.72f
        val b = size.height * 0.72f
        drawLine(color, Offset(l, t), Offset(r, b), w, StrokeCap.Round)
        drawLine(color, Offset(r, t), Offset(l, b), w, StrokeCap.Round)
    }
}

/** 删除：垃圾桶。 */
@Composable
fun IconTrash(modifier: Modifier = Modifier, color: Color = TextDim, stroke: Dp = 1.7.dp) {
    Canvas(modifier) {
        val w = stroke.toPx()
        val cx = size.width / 2f
        val l = size.width * 0.28f
        val r = size.width * 0.72f
        val t = size.height * 0.3f
        val b = size.height * 0.78f
        drawLine(color, Offset(l - size.width * 0.06f, t), Offset(r + size.width * 0.06f, t), w, StrokeCap.Round)
        drawLine(color, Offset(cx - size.width * 0.12f, t - size.height * 0.08f), Offset(cx + size.width * 0.12f, t - size.height * 0.08f), w, StrokeCap.Round)
        val body = Path().apply {
            moveTo(l, t)
            lineTo(l + size.width * 0.05f, b)
            lineTo(r - size.width * 0.05f, b)
            lineTo(r, t)
        }
        roundStroke(color, w, body)
        drawLine(color, Offset(cx - size.width * 0.07f, t + size.height * 0.1f), Offset(cx - size.width * 0.05f, b - size.height * 0.06f), w, StrokeCap.Round)
        drawLine(color, Offset(cx + size.width * 0.07f, t + size.height * 0.1f), Offset(cx + size.width * 0.05f, b - size.height * 0.06f), w, StrokeCap.Round)
    }
}

/** 选择：一个箭头指针。 */
@Composable
fun IconCursor(modifier: Modifier = Modifier, color: Color = Text, stroke: Dp = 1.7.dp) {
    Canvas(modifier) {
        val w = stroke.toPx()
        val path = Path().apply {
            moveTo(size.width * 0.3f, size.height * 0.18f)
            lineTo(size.width * 0.3f, size.height * 0.8f)
            lineTo(size.width * 0.44f, size.height * 0.64f)
            lineTo(size.width * 0.56f, size.height * 0.86f)
            lineTo(size.width * 0.68f, size.height * 0.79f)
            lineTo(size.width * 0.56f, size.height * 0.58f)
            lineTo(size.width * 0.74f, size.height * 0.55f)
            close()
        }
        roundStroke(color, w, path)
    }
}

/** 平移：四向箭头。 */
@Composable
fun IconMove(modifier: Modifier = Modifier, color: Color = Text, stroke: Dp = 1.7.dp) {
    Canvas(modifier) {
        val w = stroke.toPx()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.3f
        val head = size.minDimension * 0.1f
        drawLine(color, Offset(cx - r, cy), Offset(cx + r, cy), w, StrokeCap.Round)
        drawLine(color, Offset(cx, cy - r), Offset(cx, cy + r), w, StrokeCap.Round)
        listOf(
            Triple(Offset(cx - r, cy), Offset(cx - r + head, cy - head), Offset(cx - r + head, cy + head)),
            Triple(Offset(cx + r, cy), Offset(cx + r - head, cy - head), Offset(cx + r - head, cy + head)),
            Triple(Offset(cx, cy - r), Offset(cx - head, cy - r + head), Offset(cx + head, cy - r + head)),
            Triple(Offset(cx, cy + r), Offset(cx - head, cy + r - head), Offset(cx + head, cy + r - head))
        ).forEach { (tip, a, b) ->
            drawLine(color, a, tip, w, StrokeCap.Round)
            drawLine(color, b, tip, w, StrokeCap.Round)
        }
    }
}

/** 文字：一个大 T。 */
@Composable
fun IconText(modifier: Modifier = Modifier, color: Color = Text, stroke: Dp = 1.8.dp) {
    Canvas(modifier) {
        val w = stroke.toPx()
        drawLine(
            color,
            Offset(size.width * 0.24f, size.height * 0.3f),
            Offset(size.width * 0.76f, size.height * 0.3f),
            w,
            StrokeCap.Round
        )
        drawLine(
            color,
            Offset(size.width * 0.5f, size.height * 0.3f),
            Offset(size.width * 0.5f, size.height * 0.74f),
            w,
            StrokeCap.Round
        )
    }
}

/** 形状：一个圆角方框。 */
@Composable
fun IconShape(modifier: Modifier = Modifier, color: Color = Text, stroke: Dp = 1.8.dp) {
    Canvas(modifier) {
        val w = stroke.toPx()
        drawRoundRect(
            color,
            Offset(size.width * 0.24f, size.height * 0.24f),
            Size(size.width * 0.52f, size.height * 0.52f),
            CornerRadius(size.minDimension * 0.12f),
            style = Stroke(w)
        )
    }
}

/** 便签：一张纸，右下角折起来。 */
@Composable
fun IconNote(modifier: Modifier = Modifier, color: Color = Text, stroke: Dp = 1.7.dp) {
    Canvas(modifier) {
        val w = stroke.toPx()
        val l = size.width * 0.26f
        val t = size.height * 0.22f
        val r = size.width * 0.74f
        val b = size.height * 0.78f
        val f = size.minDimension * 0.2f
        val path = Path().apply {
            moveTo(l, t)
            lineTo(r - f, t)
            lineTo(r, t + f)
            lineTo(r, b)
            lineTo(l, b)
            close()
        }
        roundStroke(color, w, path)
        drawLine(color, Offset(r - f, t), Offset(r - f, t + f), w, StrokeCap.Round)
        drawLine(color, Offset(r - f, t + f), Offset(r, t + f), w, StrokeCap.Round)
    }
}

/** 画笔：一支斜着的笔。 */
@Composable
fun IconPen(modifier: Modifier = Modifier, color: Color = Text, stroke: Dp = 1.7.dp) {
    Canvas(modifier) {
        val w = stroke.toPx()
        val path = Path().apply {
            moveTo(size.width * 0.26f, size.height * 0.74f)
            lineTo(size.width * 0.38f, size.height * 0.5f)
            lineTo(size.width * 0.66f, size.height * 0.22f)
            lineTo(size.width * 0.78f, size.height * 0.34f)
            lineTo(size.width * 0.5f, size.height * 0.62f)
            close()
        }
        roundStroke(color, w, path)
        drawLine(
            color,
            Offset(size.width * 0.26f, size.height * 0.74f),
            Offset(size.width * 0.18f, size.height * 0.82f),
            w,
            StrokeCap.Round
        )
    }
}

/** 圈选：四个角的取景框。 */
@Composable
fun IconCrop(modifier: Modifier = Modifier, color: Color = Text, stroke: Dp = 1.7.dp) {
    Canvas(modifier) {
        val w = stroke.toPx()
        val l = size.width * 0.26f
        val t = size.height * 0.26f
        val r = size.width * 0.74f
        val b = size.height * 0.74f
        val k = size.minDimension * 0.16f
        drawLine(color, Offset(l, t + k), Offset(l, t), w, StrokeCap.Round)
        drawLine(color, Offset(l, t), Offset(l + k, t), w, StrokeCap.Round)
        drawLine(color, Offset(r - k, t), Offset(r, t), w, StrokeCap.Round)
        drawLine(color, Offset(r, t), Offset(r, t + k), w, StrokeCap.Round)
        drawLine(color, Offset(l, b - k), Offset(l, b), w, StrokeCap.Round)
        drawLine(color, Offset(l, b), Offset(l + k, b), w, StrokeCap.Round)
        drawLine(color, Offset(r - k, b), Offset(r, b), w, StrokeCap.Round)
        drawLine(color, Offset(r, b), Offset(r, b - k), w, StrokeCap.Round)
    }
}

/** 勾：一笔画出来的对勾。 */
@Composable
fun IconCheck(modifier: Modifier = Modifier, color: Color = Text, stroke: Dp = 1.9.dp) {
    Canvas(modifier) {
        val w = stroke.toPx()
        drawLine(
            color,
            Offset(size.width * 0.22f, size.height * 0.52f),
            Offset(size.width * 0.43f, size.height * 0.72f),
            w,
            StrokeCap.Round
        )
        drawLine(
            color,
            Offset(size.width * 0.43f, size.height * 0.72f),
            Offset(size.width * 0.78f, size.height * 0.3f),
            w,
            StrokeCap.Round
        )
    }
}

/** 问 AI：一颗四角星芒。 */
@Composable
fun IconSpark(modifier: Modifier = Modifier, color: Color = AccentGlow, stroke: Dp = 1.6.dp) {
    Canvas(modifier) {
        val w = stroke.toPx()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.36f
        val waist = size.minDimension * 0.08f
        val path = Path().apply {
            moveTo(cx, cy - r)
            quadraticTo(cx + waist, cy - waist, cx + r, cy)
            quadraticTo(cx + waist, cy + waist, cx, cy + r)
            quadraticTo(cx - waist, cy + waist, cx - r, cy)
            quadraticTo(cx - waist, cy - waist, cx, cy - r)
            close()
        }
        roundStroke(color, w, path)
    }
}
