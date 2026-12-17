package com.gs.aibuilder

import com.gs.aibuilder.core.agent.BlockParser
import com.gs.aibuilder.core.model.Block
import com.gs.aibuilder.core.model.Frame
import com.gs.aibuilder.core.model.PrimKind
import com.gs.aibuilder.core.model.ShapeBlock
import com.gs.aibuilder.core.model.ShapeKind
import com.gs.aibuilder.core.model.ShapePrim
import com.gs.aibuilder.core.model.SpecDelta
import com.gs.aibuilder.core.model.SpecItem
import com.gs.aibuilder.core.model.SpecStatus
import com.gs.aibuilder.core.model.TextBlock
import com.gs.aibuilder.core.model.Tone
import com.gs.aibuilder.core.store.applyTurn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 一轮模型产出并进存量之后：卡片同步、标题、去重、自动排版、图元解析。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class CanvasTurnTest {

    private fun overlap(p: Block, q: Block): Boolean =
        !(p.frame.x + p.frame.w <= q.frame.x || q.frame.x + q.frame.w <= p.frame.x ||
            p.frame.y + p.frame.h <= q.frame.y || q.frame.y + q.frame.h <= p.frame.y)

    private fun assertNoOverlap(blocks: List<Block>) {
        for (i in blocks.indices) for (j in i + 1 until blocks.size) {
            assertFalse(
                "块不能重叠：" + blocks[i].id + " vs " + blocks[j].id,
                overlap(blocks[i], blocks[j])
            )
        }
    }

    @Test
    fun specTextAndStatusChangeFollowsToTheCard() {
        val spec0 = listOf(SpecItem("arm", "竹节灯臂", SpecStatus.PENDING, "arm"))
        val blocks0: List<Block> = listOf(
            TextBlock("arm", "竹节灯臂", Frame(24f, 24f, 320f, 110f), "竹节灯臂")
        )
        val deltas = listOf(SpecDelta("arm", "竹节灯臂（可弯）", SpecStatus.FIXED))
        val (spec, blocks) = applyTurn(spec0, blocks0, deltas, emptyList())

        assertEquals("竹节灯臂（可弯）", spec[0].text)
        assertEquals(SpecStatus.FIXED, spec[0].status)
        assertEquals("卡片上的字要跟着条目走", "竹节灯臂（可弯）", (blocks[0] as TextBlock).body)
    }

    @Test
    fun statusOnlyDeltaKeepsTheOldText() {
        val spec0 = listOf(SpecItem("arm", "竹节灯臂", SpecStatus.PENDING, "arm"))
        val blocks0: List<Block> = listOf(
            TextBlock("arm", "竹节灯臂", Frame(24f, 24f, 320f, 110f), "竹节灯臂")
        )
        val (spec, blocks) = applyTurn(
            spec0, blocks0,
            listOf(SpecDelta("arm", "", SpecStatus.REJECTED)), emptyList()
        )
        assertEquals("只改状态不能把文字清掉", "竹节灯臂", spec[0].text)
        assertEquals("竹节灯臂", (blocks[0] as TextBlock).body)
    }

    @Test
    fun autoCardHasNoTitleSoBodyIsNotRepeated() {
        val text = "竹节灯臂可以自由弯折"
        val (spec, blocks) = applyTurn(
            emptyList(), emptyList(),
            listOf(SpecDelta(null, text, SpecStatus.PENDING)), emptyList()
        )
        val card = blocks.first { it.id == spec[0].blockId }
        assertNotEquals("标题不能拿状态当", "待定", card.label)
        assertTrue("自动生成的卡片不要标题，只留正文", card.label.isBlank())
        assertEquals(text, (card as TextBlock).body)
    }

    @Test
    fun newBlocksArePlacedNextToSourceWithoutOverlap() {
        val existing: List<Block> = listOf(
            TextBlock("a", "草稿", Frame(24f, 24f, 300f, 120f), "草稿")
        )
        // 模型给的新块没有坐标（默认 24,24），由代码排
        val b = TextBlock("b", "第二块", Frame(24f, 24f, 300f, 120f), "第二块")
        val c = TextBlock("c", "第三块", Frame(24f, 24f, 300f, 120f), "第三块")
        val (_, blocks) = applyTurn(emptyList(), existing, emptyList(), listOf(b, c))

        assertEquals(3, blocks.size)
        assertNoOverlap(blocks)

        val a = blocks.first { it.id == "a" }
        val nb = blocks.first { it.id == "b" }
        val gap = 16f
        val beside = (kotlin.math.abs(nb.frame.x - (a.frame.x + a.frame.w + gap)) < 0.5f && nb.frame.y == a.frame.y) ||
            (kotlin.math.abs(nb.frame.y - (a.frame.y + a.frame.h + gap)) < 0.5f && nb.frame.x == a.frame.x)
        assertTrue("新块应该挨着来源块", beside)
    }

    @Test
    fun parentSpecItemIsPlacedNextToParent() {
        val blocks0: List<Block> = listOf(
            TextBlock("lamp", "台灯", Frame(24f, 24f, 300f, 120f), "台灯")
        )
        val spec0 = listOf(SpecItem("lamp", "台灯", SpecStatus.FIXED, "lamp"))
        val deltas = listOf(SpecDelta(null, "竹节灯臂", SpecStatus.PENDING, parent = "lamp"))
        val (spec, blocks) = applyTurn(spec0, blocks0, deltas, emptyList())

        val item = spec.first { it.text == "竹节灯臂" }
        assertEquals("parent 要存下来", "lamp", item.parent)
        assertNoOverlap(blocks)
        val card = blocks.first { it.id == item.blockId }
        val lamp = blocks.first { it.id == "lamp" }
        val gap = 16f
        val beside = (kotlin.math.abs(card.frame.x - (lamp.frame.x + lamp.frame.w + gap)) < 0.5f && card.frame.y == lamp.frame.y) ||
            (kotlin.math.abs(card.frame.y - (lamp.frame.y + lamp.frame.h + gap)) < 0.5f && card.frame.x == lamp.frame.x)
        assertTrue("子条目应该排在父条目旁边", beside)
    }

    @Test
    fun specItemAndMatchingBlockCollapseToOneCard() {
        val shape = ShapeBlock(
            "arm", "竹节灯臂", Frame(24f, 24f, 320f, 240f), ShapeKind.RECT, Tone.SKY, "竹节灯臂",
            prims = listOf(ShapePrim(PrimKind.RECT, 0.1f, 0.1f, 0.8f, 0.2f))
        )
        val deltas = listOf(SpecDelta(null, "竹节灯臂", SpecStatus.PENDING))
        val (spec, blocks) = applyTurn(emptyList(), emptyList(), deltas, listOf(shape))

        assertEquals("同一件事只能留一块", 1, blocks.size)
        assertEquals("条目要挂到模型发的那块上", "arm", spec[0].blockId)
        assertEquals("竹节灯臂", spec[0].text)
    }

    @Test
    fun replacedBlockKeepsItsPlace() {
        val existing: List<Block> = listOf(
            TextBlock("a", "草稿", Frame(100f, 120f, 300f, 120f), "旧")
        )
        val incoming: List<Block> = listOf(
            TextBlock("a", "草稿", Frame(24f, 24f, 300f, 120f), "新")
        )
        val (_, blocks) = applyTurn(emptyList(), existing, emptyList(), incoming)
        assertEquals(1, blocks.size)
        assertEquals(100f, blocks[0].frame.x, 0.001f)
        assertEquals(120f, blocks[0].frame.y, 0.001f)
        assertEquals("新", (blocks[0] as TextBlock).body)
    }

    @Test
    fun shapePrimsAreCappedAt24AndClamped() {
        val prims = (1..30).joinToString(",") {
            "{\"kind\":\"rect\",\"x\":1.5,\"y\":-0.2,\"w\":0.5,\"h\":0.4}"
        }
        val json = "{\"reply\":\"x\",\"choices\":[],\"spec\":[],\"blocks\":[{\"id\":\"s1\",\"type\":\"shape\",\"label\":\"草图\",\"caption\":\"c\",\"shape\":\"rect\",\"tone\":\"sky\",\"prims\":[" + prims + "]}],\"canvasNote\":null}"
        val turn = BlockParser.parseTurn(json)
        val shape = turn.newBlocks.first() as ShapeBlock
        assertEquals(24, shape.prims.size)
        assertEquals(1f, shape.prims[0].x, 0.001f)
        assertEquals(0f, shape.prims[0].y, 0.001f)
    }

    @Test
    fun roundRectAndPolyPrimsAreParsed() {
        val prims = "{\"kind\":\"roundrect\",\"x\":0.1,\"y\":0.1,\"w\":0.5,\"h\":0.2,\"r\":0.08}," +
            "{\"kind\":\"poly\",\"points\":[[0.1,0.2],[0.4,0.5],[0.7,0.2],[0.9,0.4]]}"
        val json = "{\"reply\":\"x\",\"choices\":[],\"spec\":[],\"blocks\":[{\"id\":\"s3\",\"type\":\"shape\",\"label\":\"草图\",\"caption\":\"c\",\"tone\":\"sky\",\"prims\":[" + prims + "]}],\"canvasNote\":null}"
        val turn = BlockParser.parseTurn(json)
        val shape = turn.newBlocks.first() as ShapeBlock
        assertEquals(PrimKind.ROUND_RECT, shape.prims[0].kind)
        assertEquals(0.08f, shape.prims[0].r, 0.001f)
        assertEquals(PrimKind.POLY, shape.prims[1].kind)
        assertEquals(8, shape.prims[1].points.size)
        assertEquals(0.4f, shape.prims[1].points[2], 0.001f)
    }

    @Test
    fun shapeWithoutPrimsParsesWithEmptyPrims() {
        val json = "{\"reply\":\"x\",\"choices\":[],\"spec\":[],\"blocks\":[{\"id\":\"s2\",\"type\":\"shape\",\"label\":\"草图\",\"caption\":\"只有文字\"}],\"canvasNote\":null}"
        val turn = BlockParser.parseTurn(json)
        val shape = turn.newBlocks.first() as ShapeBlock
        assertTrue(shape.prims.isEmpty())
        assertEquals("只有文字", shape.caption)
    }
}
