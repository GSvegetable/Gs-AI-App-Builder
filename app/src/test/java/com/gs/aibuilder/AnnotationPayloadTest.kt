package com.gs.aibuilder

import com.gs.aibuilder.core.agent.AnnotationPayload
import com.gs.aibuilder.core.model.Annotation
import com.gs.aibuilder.core.model.Frame
import com.gs.aibuilder.core.model.NormRect
import com.gs.aibuilder.core.model.SketchBlock
import com.gs.aibuilder.core.model.SketchKind
import org.junit.Assert.assertTrue
import org.junit.Test

class AnnotationPayloadTest {

    private val block = SketchBlock(
        id = "sk-1",
        label = "草稿",
        frame = Frame(24f, 24f, 358f, 250f),
        kind = SketchKind.POWER_STRIP,
        caption = "c"
    )

    private val annotation = Annotation(
        id = "a-1",
        blockId = "sk-1",
        blockLabel = "草稿",
        rect = NormRect(0.1f, 0.2f, 0.5f, 0.6f),
        note = "这里太空了"
    )

    @Test
    fun payloadCarriesCoordinatesAndNote() {
        val text = AnnotationPayload.render(listOf(annotation), listOf(block), 2f)
        assertTrue(text.contains("目标块：草稿"))
        assertTrue(text.contains("id=sk-1"))
        assertTrue(text.contains("用户说明：这里太空了"))
        // 块内相对坐标
        assertTrue(text.contains("左=0.1"))
        // 画布绝对坐标：24 + 0.1*358 = 59.8
        assertTrue(text.contains("x=59.8"))
        // 像素坐标：59.8 * 2 = 119.6
        assertTrue(text.contains("x=119.6"))
    }

    @Test
    fun compactSummaryIsOneLine() {
        val compact = AnnotationPayload.compact(annotation, listOf(block))
        assertTrue(compact.contains("画布 x=59.8"))
        assertTrue(compact.contains("宽 143.2"))
    }
}