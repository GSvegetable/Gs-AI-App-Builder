package com.gs.aibuilder.core.model

enum class Role { USER, AGENT }

enum class ChoiceMode { SINGLE, MULTI }

data class Choice(
    val id: String,
    val label: String,
    val detail: String? = null
)

data class Message(
    val id: String,
    val role: Role,
    val text: String,
    val choices: List<Choice> = emptyList(),
    val choiceMode: ChoiceMode = ChoiceMode.SINGLE,
    val picked: List<String> = emptyList(),
    val canvasNote: String? = null,
    val time: Long = System.currentTimeMillis()
)

data class Frame(val x: Float, val y: Float, val w: Float, val h: Float)

enum class Tone { GOLD, SKY, MOSS, INK, CREAM, CLAY }

enum class SketchKind { POWER_STRIP, MOOD_GRID, ABSTRACT }

enum class ShapeKind { RECT, CIRCLE, TRIANGLE }

/** shape 块里的简单图元：矩形 / 圆角矩形 / 圆 / 线 / 折线 / 文字标签。坐标都是块内 0..1 的相对坐标。 */
enum class PrimKind { RECT, ROUND_RECT, CIRCLE, LINE, POLY, TEXT }

/**
 * 一个图元最多 24 个。
 * rect / round_rect / circle 用 (x,y,w,h)，line 从 (x,y) 画到 (x+w,y+h)，
 * poly 用 points 给一串拐点 [x0,y0,x1,y1,...]，text 在 (x,y) 写文字，round_rect 用 r 给圆角。
 */
data class ShapePrim(
    val kind: PrimKind,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val text: String = "",
    /** POLY 的拐点（块内 0..1，平铺成 x,y,x,y…） */
    val points: List<Float> = emptyList(),
    /** ROUND_RECT 的圆角（块内 0..1，乘块短边换算成像素） */
    val r: Float = 0f
) {
    companion object {
        const val MAX = 24
    }
}

data class StrokePoint(val x: Float, val y: Float)

data class FreehandStroke(val id: String, val points: List<StrokePoint>)

sealed interface Block {
    val id: String
    val label: String
    val frame: Frame
}

data class TextBlock(
    override val id: String,
    override val label: String,
    override val frame: Frame,
    val body: String
) : Block

data class ImageBlock(
    override val id: String,
    override val label: String,
    override val frame: Frame,
    val tone: Tone,
    val caption: String,
    val hint: String = "AI 图 · 占位"
) : Block

data class SketchBlock(
    override val id: String,
    override val label: String,
    override val frame: Frame,
    val kind: SketchKind,
    val caption: String,
    val variant: Int = 0
) : Block

data class PaletteBlock(
    override val id: String,
    override val label: String,
    override val frame: Frame,
    val colors: List<String>,
    val caption: String
) : Block

data class BulletsBlock(
    override val id: String,
    override val label: String,
    override val frame: Frame,
    val items: List<String>
) : Block

data class ShapeBlock(
    override val id: String,
    override val label: String,
    override val frame: Frame,
    val kind: ShapeKind,
    val tone: Tone,
    val caption: String = "",
    /** 模型直接写的 SVG 线稿（viewBox 0 0 100 100，白名单元素）；空串 = 没有线稿，按文字卡渲染 */
    val svg: String = "",
    /** 旧版图元（最多 24 个，0..1）：SVG 没写时作兜底 */
    val prims: List<ShapePrim> = emptyList()
) : Block

data class NormRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

data class Annotation(
    val id: String,
    val blockId: String,
    val blockLabel: String,
    val rect: NormRect,
    val note: String,
    val time: Long = System.currentTimeMillis()
)

data class Session(
    val id: String,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long,
    val messages: List<Message>,
    val blocks: List<Block>,
    val annotations: List<Annotation>,
    val spec: List<SpecItem> = emptyList(),
    /** 手动拖过的块：钉住，代码排布时不再移动它 */
    val pinned: List<String> = emptyList()
)

data class SessionSummary(
    val id: String,
    val title: String,
    val updatedAt: Long,
    val messageCount: Int
)
