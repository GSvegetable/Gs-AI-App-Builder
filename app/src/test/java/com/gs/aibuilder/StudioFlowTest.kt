package com.gs.aibuilder

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.gs.aibuilder.ui.StudioRoot
import com.gs.aibuilder.ui.theme.StudioTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.Duration

/** 窄屏：满屏画布 + 底部输入栏 + 回复浮层 + 选项胶囊 + 上滑对话流。 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w411dp-h891dp-xhdpi")
class StudioFlowTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun settle(ms: Long = 2000L) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))
        rule.waitForIdle()
    }

    private fun shot(name: String) {
        rule.waitForIdle()
        val view = rule.activity.window.decorView
        val w = view.width
        val h = view.height
        if (w <= 0 || h <= 0) return
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val out = File("/workspace/output")
        out.mkdirs()
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        File(out, name).writeBytes(stream.toByteArray())
        println("SAVED " + name)
    }

    @Test
    fun ideaFlow() {
        rule.setContent {
            StudioTheme {
                StudioRoot()
            }
        }
        settle(500)
        shot("01-empty.png")

        rule.onNodeWithTag("chat-input").performTextInput("我想设计一个插排，但没什么好想法")
        rule.onNodeWithTag("chat-send").performClick()
        settle(2500)
        rule.onNodeWithText("先把感觉摊开再说", substring = true).assertExists()
        shot("02-first-reply.png")

        // 选项是输入栏上方的胶囊
        rule.onNodeWithText("更像一件工业产品").performClick()
        settle(2500)
        shot("03-after-choice.png")

        rule.onNodeWithText("书桌 / 办公桌上").performClick()
        settle(2500)
        shot("04-third-turn.png")

        // 上滑看全文（对话流）
        rule.onNodeWithTag("open-transcript").performClick()
        settle(500)
        shot("05-transcript.png")

        rule.onNodeWithTag("open-history").performClick()
        settle(500)
        shot("06-history-drawer.png")
    }
}
