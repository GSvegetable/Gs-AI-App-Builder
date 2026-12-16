package com.gs.aibuilder

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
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

/**
 * 宽屏（平板）：左右两块并排（对话 + AI 空间），中间一条可拖的分隔。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w1280dp-h800dp-xhdpi")
class TabletLayoutTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun settle(ms: Long = 2000L) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))
        rule.waitForIdle()
    }

    private fun shot(name: String) {
        rule.waitForIdle()
        val view = rule.activity.window.decorView
        if (view.width <= 0 || view.height <= 0) return
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val out = File("/workspace/output")
        out.mkdirs()
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        File(out, name).writeBytes(stream.toByteArray())
        println("SAVED " + name)
    }

    @Test
    fun wideLayout() {
        rule.setContent {
            StudioTheme {
                StudioRoot()
            }
        }
        settle(600)
        shot("10-tablet-empty.png")

        rule.onNodeWithTag("chat-input").performTextInput("我想设计一个插排，但没什么好想法")
        rule.onNodeWithTag("chat-send").performClick()
        settle(3000)
        shot("11-tablet-reply.png")

        rule.onNodeWithTag("open-history").performClick()
        settle(600)
        shot("12-tablet-drawer.png")
    }
}
