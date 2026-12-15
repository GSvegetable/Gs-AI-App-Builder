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
    val caption: String = ""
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
    val spec: List<SpecItem> = emptyList()
)

data class SessionSummary(
    val id: String,
    val title: String,
    val updatedAt: Long,
    val messageCount: Int
)
