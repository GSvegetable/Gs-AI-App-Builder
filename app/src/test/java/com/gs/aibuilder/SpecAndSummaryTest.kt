package com.gs.aibuilder

import android.content.Context
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.gs.aibuilder.core.agent.BlockParser
import com.gs.aibuilder.core.llm.LlmSettings
import com.gs.aibuilder.core.model.Role
import com.gs.aibuilder.core.model.SpecStatus
import com.gs.aibuilder.core.store.SessionStore
import com.gs.aibuilder.core.store.StudioViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/** 条目增量解析 + 第 6 轮强制收口。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SpecAndSummaryTest {

    @Test
    fun parsesSpecDeltas() {
        val json = """
            {"reply":"我先猜：你在办公桌上用","choices":["桌面","旅行"],
             "spec":[{"blockId":"sk-1","text":"场景：书桌","status":"fixed"},
                     {"text":"配色待定","status":"pending"}],
             "blocks":[],"canvasNote":"x"}
        """.trimIndent()
        val turn = BlockParser.parseTurn(json)
        assertTrue(turn.parsed)
        assertEquals(2, turn.specDeltas.size)
        assertEquals("sk-1", turn.specDeltas[0].blockId)
        assertEquals(SpecStatus.FIXED, turn.specDeltas[0].status)
        assertNull(turn.specDeltas[1].blockId)
        assertEquals(SpecStatus.PENDING, turn.specDeltas[1].status)
    }

    @Test
    fun nonJsonIsMarkedUnparsed() {
        val turn = BlockParser.parseTurn("就是一段普通文字")
        assertFalse(turn.parsed)
        assertEquals("就是一段普通文字", turn.text)
    }

    @Test
    fun sixthUserReplyTriggersSummary() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = StudioViewModel(LlmSettings(context), SessionStore(context))
        repeat(6) { index ->
            vm.send("我的想法 " + (index + 1))
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(3))
        }
        val replies = vm.state.value.messages.filter { it.role == Role.AGENT }
        assertTrue("第 6 轮应该出摘要", replies.last().text.contains("想法摘要"))
        assertTrue("摘要后不该再追问", replies.last().choices.isEmpty())
    }
}
