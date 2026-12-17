package com.gs.aibuilder.core.model

import org.json.JSONArray
import org.json.JSONObject

object ModelJson {

    fun blockToJson(block: Block): JSONObject {
        val o = JSONObject()
            .put("id", block.id)
            .put("label", block.label)
            .put("x", block.frame.x.toDouble())
            .put("y", block.frame.y.toDouble())
            .put("w", block.frame.w.toDouble())
            .put("h", block.frame.h.toDouble())
        when (block) {
            is TextBlock -> o.put("type", "text").put("body", block.body)
            is ImageBlock -> o.put("type", "image").put("tone", block.tone.name).put("caption", block.caption)
            is SketchBlock -> o.put("type", "sketch").put("kind", block.kind.name).put("caption", block.caption).put("variant", block.variant)
            is PaletteBlock -> o.put("type", "palette").put("caption", block.caption).put("colors", JSONArray(block.colors))
            is BulletsBlock -> o.put("type", "bullets").put("items", JSONArray(block.items))
            is ShapeBlock -> o.put("type", "shape").put("shape", block.kind.name).put("tone", block.tone.name).put("caption", block.caption)
        }
        return o
    }

    fun blockFromJson(o: JSONObject): Block? {
        val id = o.optString("id").ifBlank { return null }
        val label = o.optString("label", "内容")
        val frame = Frame(
            o.optDouble("x", 24.0).toFloat(),
            o.optDouble("y", 24.0).toFloat(),
            o.optDouble("w", 358.0).toFloat(),
            o.optDouble("h", 200.0).toFloat()
        )
        return when (o.optString("type", "text")) {
            "image" -> ImageBlock(
                id, label, frame,
                toneOf(o.optString("tone")),
                o.optString("caption"),
                o.optString("hint", "AI 图 · 占位")
            )
            "sketch" -> SketchBlock(
                id, label, frame,
                kindOf(o.optString("kind")),
                o.optString("caption"),
                o.optInt("variant")
            )
            "palette" -> PaletteBlock(
                id, label, frame,
                stringsOf(o.optJSONArray("colors")),
                o.optString("caption")
            )
            "bullets" -> BulletsBlock(
                id, label, frame,
                stringsOf(o.optJSONArray("items"))
            )
            "shape" -> ShapeBlock(
                id, label, frame,
                shapeKindOf(o.optString("shape")),
                toneOf(o.optString("tone")),
                o.optString("caption")
            )
            else -> TextBlock(id, label, frame, o.optString("body"))
        }
    }

    fun annotationToJson(a: Annotation): JSONObject = JSONObject()
        .put("id", a.id)
        .put("blockId", a.blockId)
        .put("blockLabel", a.blockLabel)
        .put("left", a.rect.left.toDouble())
        .put("top", a.rect.top.toDouble())
        .put("right", a.rect.right.toDouble())
        .put("bottom", a.rect.bottom.toDouble())
        .put("note", a.note)

    fun annotationFromJson(o: JSONObject): Annotation = Annotation(
        id = o.optString("id"),
        blockId = o.optString("blockId"),
        blockLabel = o.optString("blockLabel"),
        rect = NormRect(
            o.optDouble("left", 0.0).toFloat(),
            o.optDouble("top", 0.0).toFloat(),
            o.optDouble("right", 1.0).toFloat(),
            o.optDouble("bottom", 1.0).toFloat()
        ),
        note = o.optString("note")
    )

    private fun toneOf(name: String): Tone = runCatching { Tone.valueOf(name.uppercase()) }
        .getOrDefault(Tone.GOLD)

    private fun kindOf(name: String): SketchKind = runCatching { SketchKind.valueOf(name.uppercase()) }
        .getOrDefault(SketchKind.POWER_STRIP)

    private fun shapeKindOf(name: String): ShapeKind = runCatching { ShapeKind.valueOf(name.uppercase()) }
        .getOrDefault(ShapeKind.RECT)

    private fun stringsOf(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        val out = ArrayList<String>()
        for (i in 0 until array.length()) {
            val v = array.optString(i).trim()
            if (v.isNotEmpty()) out.add(v)
        }
        return out
    }
}