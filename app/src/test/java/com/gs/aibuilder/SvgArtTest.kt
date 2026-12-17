package com.gs.aibuilder

import com.gs.aibuilder.ui.canvas.SvgArt
import com.gs.aibuilder.ui.canvas.SvgOp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SvgArtTest {

    @Test
    fun parsesHandWrittenFixtures() {
        listOf(SvgFixtures.PENDULUM, SvgFixtures.LAMP_ARM, SvgFixtures.GRIPPER).forEach { svg ->
            val ops = SvgArt.parse(svg)
            assertTrue("三份手写线稿都应能解析出图元", ops.size >= 6)
            assertTrue("每份都有文字标注", ops.any { it is SvgOp.T })
            assertTrue("每份都有线", ops.any { it is SvgOp.L || it is SvgOp.P || it is SvgOp.Poly || it is SvgOp.Circle || it is SvgOp.Rect })
            // 所有 stroke 都在 1..2
            ops.forEach { op ->
                val sw = when (op) {
                    is SvgOp.P -> op.stroke
                    is SvgOp.L -> op.stroke
                    is SvgOp.Poly -> op.stroke
                    is SvgOp.Rect -> op.stroke
                    is SvgOp.Circle -> op.stroke
                    is SvgOp.Ellipse -> op.stroke
                    is SvgOp.T -> null
                }
                if (sw != null) assertTrue("stroke-width 必须 1..2，实际 " + sw, sw in 1f..2f)
            }
        }
    }

    @Test
    fun whitelistDropsScriptStyleImageForeignObjectLinksAndEvents() {
        val evil = """<svg viewBox="0 0 100 100" onload="alert(1)">""" +
            "<script>alert('x')</script>" +
            "<style>path{fill:red}</style>" +
            """<image href="http://evil/x.png" x="0" y="0" width="10" height="10"/>""" +
            """<foreignObject x="0" y="0" width="10" height="10"><div xmlns="http://www.w3.org/1999/xhtml">hi</div></foreignObject>""" +
            """<a href="http://evil"><path d="M0 0 L10 10"/></a>""" +
            """<line x1="0" y1="0" x2="10" y2="10" onclick="evil()" stroke-width="9"/>""" +
            """<circle cx="50" cy="50" r="10" fill="url(#x)" stroke-width="1.5"/>""" +
            "</svg>"
        val ops = SvgArt.parse(evil)
        // 白名单外元素连子树一起丢：只剩 line 和 circle 两条
        assertEquals(2, ops.size)
        assertTrue(ops[0] is SvgOp.L)
        assertEquals("stroke-width 钳到 2", 2f, (ops[0] as SvgOp.L).stroke, 0.001f)
        assertTrue(ops[1] is SvgOp.Circle)
        assertEquals(1.5f, (ops[1] as SvgOp.Circle).stroke, 0.001f)
    }

    @Test
    fun truncatesLongInputAndSurvivesBrokenXml() {
        val long = "<svg viewBox=\"0 0 100 100\">" + "<line x1=\"0\" y1=\"0\" x2=\"10\" y2=\"10\"/>" .repeat(200) + "</svg>"
        val ops = SvgArt.parse(long)
        assertTrue("超长输入也要能截断后解析", ops.isNotEmpty())
        assertTrue(ops.size <= SvgArt.MAX_OPS)

        val broken = "<svg viewBox=\"0 0 100 100\"><line x1=\"1\" y1=\"1\" x2=\"9\" y2=\"9\"/><path d=\"M0 0"
        val ops2 = SvgArt.parse(broken)
        assertTrue("坏 XML 保留已经解析出的部分", ops2.isNotEmpty())
    }
}
