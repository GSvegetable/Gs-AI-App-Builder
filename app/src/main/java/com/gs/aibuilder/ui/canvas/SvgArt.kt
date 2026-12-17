package com.gs.aibuilder.ui.canvas

import android.util.Xml
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader

/**
 * 模型写的 SVG 线稿 → Compose Canvas 上的线。不走 WebView。
 *
 * 白名单解析：
 * - 元素只认 svg / g / path / line / polyline / polygon / rect / circle / ellipse / text；
 *   别的（script、style、image、foreignObject…）连同整棵子树一起丢掉；
 * - 属性也走白名单，不在名单里的（on* 事件、href、xlink:href、style…）一律不读；
 * - fill 一律忽略（只描边）；stroke-width 钳到 1..2；
 * - 文本长 3000 字符封顶、图元 160 个封顶，坏 XML 也保留已解析出的部分。
 *
 * viewBox 固定 0 0 100 100。
 */
sealed interface SvgOp {
    data class P(val path: Path, val stroke: Float) : SvgOp
    data class L(val x1: Float, val y1: Float, val x2: Float, val y2: Float, val stroke: Float) : SvgOp
    data class Poly(val path: Path, val stroke: Float) : SvgOp
    data class Rect(val x: Float, val y: Float, val w: Float, val h: Float, val rx: Float, val stroke: Float) : SvgOp
    data class Circle(val cx: Float, val cy: Float, val r: Float, val stroke: Float) : SvgOp
    data class Ellipse(val cx: Float, val cy: Float, val rx: Float, val ry: Float, val stroke: Float) : SvgOp
    data class T(val x: Float, val y: Float, val text: String, val size: Float) : SvgOp
}

object SvgArt {
    const val VIEW = 100f
    const val MAX_CHARS = 3000
    const val MAX_OPS = 160
    private const val MAX_TEXT = 40
    private const val MIN_STROKE = 1f
    private const val MAX_STROKE = 2f
    private const val DEFAULT_STROKE = 1.2f

    private val ELEMENTS = setOf(
        "svg", "g", "path", "line", "polyline", "polygon", "rect", "circle", "ellipse", "text"
    )

    /** 每个元素允许读哪些属性（小写比较）。不在表里的属性当不存在。 */
    private val ATTRS: Map<String, Set<String>> = mapOf(
        "svg" to setOf("viewbox"),
        "g" to setOf(),
        "path" to setOf("d", "stroke-width"),
        "line" to setOf("x1", "y1", "x2", "y2", "stroke-width"),
        "polyline" to setOf("points", "stroke-width"),
        "polygon" to setOf("points", "stroke-width"),
        "rect" to setOf("x", "y", "width", "height", "rx", "ry", "stroke-width"),
        "circle" to setOf("cx", "cy", "r", "stroke-width"),
        "ellipse" to setOf("cx", "cy", "rx", "ry", "stroke-width"),
        "text" to setOf("x", "y", "font-size", "stroke-width")
    )

    fun parse(svg: String): List<SvgOp> {
        val ops = ArrayList<SvgOp>()
        if (svg.isBlank()) return ops
        val src = if (svg.length > MAX_CHARS) svg.substring(0, MAX_CHARS) else svg
        val parser = runCatching { Xml.newPullParser() }.getOrNull() ?: return ops
        try {
            parser.setInput(StringReader(src))
            var event = parser.eventType
            var inText = false
            var tx = 0f
            var ty = 0f
            var tsize = 3.2f
            val tb = StringBuilder()
            while (event != XmlPullParser.END_DOCUMENT && ops.size < MAX_OPS) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        val name = (parser.name ?: "").substringAfter(':').lowercase()
                        if (name !in ELEMENTS) {
                            // 白名单外：整棵子树跳过（script / style / image / foreignObject …）
                            skipSubtree(parser)
                        } else {
                            val a = attrs(parser, name)
                            when (name) {
                                "path" -> {
                                    val d = a["d"].orEmpty().trim()
                                    if (d.isNotEmpty()) {
                                        runCatching {
                                            val path = PathParser().parsePathString(d).toPath()
                                            ops.add(SvgOp.P(path, sw(a)))
                                        }
                                    }
                                }
                                "line" -> ops.add(
                                    SvgOp.L(f(a, "x1"), f(a, "y1"), f(a, "x2"), f(a, "y2"), sw(a))
                                )
                                "polyline" -> poly(a, false)?.let { ops.add(it) }
                                "polygon" -> poly(a, true)?.let { ops.add(it) }
                                "rect" -> ops.add(
                                    SvgOp.Rect(
                                        f(a, "x"), f(a, "y"), f(a, "width"), f(a, "height"),
                                        if (f(a, "rx") > 0f) f(a, "rx") else f(a, "ry"), sw(a)
                                    )
                                )
                                "circle" -> ops.add(SvgOp.Circle(f(a, "cx"), f(a, "cy"), f(a, "r"), sw(a)))
                                "ellipse" -> ops.add(
                                    SvgOp.Ellipse(f(a, "cx"), f(a, "cy"), f(a, "rx"), f(a, "ry"), sw(a))
                                )
                                "text" -> {
                                    inText = true
                                    tx = f(a, "x")
                                    ty = f(a, "y")
                                    tsize = a["font-size"]?.toFloatOrNull()?.coerceIn(2f, 8f) ?: 3.2f
                                    tb.setLength(0)
                                }
                                else -> Unit
                            }
                        }
                    }
                    XmlPullParser.TEXT -> if (inText) tb.append(parser.text ?: "")
                    XmlPullParser.END_TAG -> {
                        val name = (parser.name ?: "").substringAfter(':').lowercase()
                        if (name == "text" && inText) {
                            val content = tb.toString().trim().replace(Regex("\\s+"), " ")
                            if (content.isNotEmpty()) {
                                ops.add(SvgOp.T(tx, ty, content.take(MAX_TEXT), tsize))
                            }
                            inText = false
                        }
                    }
                }
                event = parser.next()
            }
        } catch (e: Exception) {
            // 截断或坏 XML：保留已经解析出的部分
        }
        return ops
    }

    /** 跳过当前元素整棵子树（调用时 parser 停在该元素的 START_TAG 上）。 */
    private fun skipSubtree(parser: XmlPullParser) {
        var depth = 1
        var event = parser.next()
        while (event != XmlPullParser.END_DOCUMENT && depth > 0) {
            if (event == XmlPullParser.START_TAG) depth++
            if (event == XmlPullParser.END_TAG) depth--
            if (depth > 0) event = parser.next()
        }
    }

    /** 只读白名单里的属性；on* 事件、href、style 之类根本不会进这个 map。 */
    private fun attrs(parser: XmlPullParser, element: String): Map<String, String> {
        val allowed = ATTRS[element] ?: return emptyMap()
        val out = HashMap<String, String>()
        for (i in 0 until parser.attributeCount) {
            val key = (parser.getAttributeName(i) ?: "").lowercase()
            if (key in allowed) out[key] = parser.getAttributeValue(i) ?: ""
        }
        return out
    }

    private fun f(a: Map<String, String>, key: String): Float =
        a[key]?.trim()?.toFloatOrNull()?.takeIf { it.isFinite() } ?: 0f

    private fun sw(a: Map<String, String>): Float =
        (a["stroke-width"]?.toFloatOrNull()?.takeIf { it.isFinite() } ?: DEFAULT_STROKE)
            .coerceIn(MIN_STROKE, MAX_STROKE)

    private fun poly(a: Map<String, String>, close: Boolean): SvgOp.Poly? {
        val nums = ArrayList<Float>()
        a["points"].orEmpty().trim().split(Regex("[\\s,]+")).forEach { tok ->
            tok.toFloatOrNull()?.takeIf { it.isFinite() }?.let { nums.add(it) }
        }
        if (nums.size < 4) return null
        val path = Path()
        path.moveTo(nums[0], nums[1])
        var i = 2
        while (i + 1 < nums.size) {
            path.lineTo(nums[i], nums[i + 1])
            i += 2
        }
        if (close) path.close()
        return SvgOp.Poly(path, sw(a))
    }
}

/** 把解析好的线稿画到画布上：[scale] 是 1 个 viewBox 单位对应多少像素，[origin] 是 100×100 方框的左上角。 */
fun DrawScope.drawSvgOps(
    ops: List<SvgOp>,
    color: Color,
    scale: Float,
    origin: Offset,
    measurer: TextMeasurer
) {
    if (ops.isEmpty()) return
    val join = StrokeJoin.Round
    val cap = StrokeCap.Round
    withTransform({
        translate(origin.x, origin.y)
        scale(scale, scale, pivot = Offset.Zero)
    }) {
        ops.forEach { op ->
            when (op) {
                is SvgOp.P -> drawPath(op.path, color, style = Stroke(op.stroke, cap = cap, join = join))
                is SvgOp.L -> drawLine(color, Offset(op.x1, op.y1), Offset(op.x2, op.y2), op.stroke, cap = cap)
                is SvgOp.Poly -> drawPath(op.path, color, style = Stroke(op.stroke, cap = cap, join = join))
                is SvgOp.Rect -> drawRoundRect(
                    color, Offset(op.x, op.y), Size(maxOf(op.w, 0.01f), maxOf(op.h, 0.01f)),
                    CornerRadius(maxOf(op.rx, 0f)), style = Stroke(op.stroke, join = join)
                )
                is SvgOp.Circle -> drawCircle(
                    color, radius = maxOf(op.r, 0.01f), center = Offset(op.cx, op.cy), style = Stroke(op.stroke)
                )
                is SvgOp.Ellipse -> drawOval(
                    color, Offset(op.cx - op.rx, op.cy - op.ry),
                    Size(maxOf(op.rx * 2, 0.01f), maxOf(op.ry * 2, 0.01f)), style = Stroke(op.stroke)
                )
                is SvgOp.T -> Unit
            }
        }
    }
    ops.forEach { op ->
        if (op is SvgOp.T) {
            val px = (op.size * scale).coerceIn(6f, 30f)
            val layout = measurer.measure(op.text, TextStyle(color = color, fontSize = px.toSp()))
            drawText(
                layout,
                topLeft = Offset(origin.x + op.x * scale, origin.y + op.y * scale - layout.size.height)
            )
        }
    }
}
