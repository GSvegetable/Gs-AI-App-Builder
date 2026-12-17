package com.gs.aibuilder

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.gs.aibuilder.core.model.Frame
import com.gs.aibuilder.core.model.ShapeBlock
import com.gs.aibuilder.core.model.ShapeKind
import com.gs.aibuilder.core.model.SpecItem
import com.gs.aibuilder.core.model.SpecStatus
import com.gs.aibuilder.core.model.TextBlock
import com.gs.aibuilder.core.model.Tone
import com.gs.aibuilder.core.store.StudioState
import com.gs.aibuilder.ui.canvas.CanvasMode
import com.gs.aibuilder.ui.canvas.CanvasPanel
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

/** 画布实拍：三份手写 SVG 线稿 + 去卡片化后的文字块三态 + parent 曲线。 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w900dp-h700dp-xhdpi")
class CanvasMapShotTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun canvasMapShot() {
        val blocks = listOf(
            TextBlock("lamp", "台灯", Frame(40f, 40f, 300f, 90f), "台灯：放在书桌上"),
            ShapeBlock(
                "pendulum", "摆锤", Frame(380f, 30f, 230f, 230f), ShapeKind.RECT, Tone.SKY,
                "", svg = SvgFixtures.PENDULUM
            ),
            ShapeBlock(
                "arm", "灯臂", Frame(40f, 180f, 230f, 230f), ShapeKind.RECT, Tone.SKY,
                "", svg = SvgFixtures.LAMP_ARM
            ),
            ShapeBlock(
                "gripper", "夹爪", Frame(380f, 290f, 230f, 230f), ShapeKind.RECT, Tone.SKY,
                "", svg = SvgFixtures.GRIPPER
            ),
            TextBlock("dims", "", Frame(40f, 450f, 300f, 90f), "尺寸还没定，取决于书桌大小"),
            TextBlock("plastic", "", Frame(380f, 560f, 300f, 90f), "塑料外壳、圆润造型")
        )
        val spec = listOf(
            SpecItem("lamp", "台灯", SpecStatus.FIXED, "lamp"),
            SpecItem("arm", "灯臂", SpecStatus.FIXED, "arm", parent = "lamp"),
            SpecItem("dims", "尺寸还没定", SpecStatus.PENDING, "dims", parent = "lamp"),
            SpecItem("plastic", "塑料外壳方向", SpecStatus.REJECTED, "plastic", parent = "arm")
        )
        rule.setContent {
            StudioTheme {
                Box(Modifier.fillMaxSize().background(com.gs.aibuilder.ui.theme.CanvasBase)) {
                    CanvasPanel(
                        state = StudioState(blocks = blocks, spec = spec),
                        mode = CanvasMode.SELECT,
                        selectedId = null,
                        onSelect = {},
                        onMoveBlock = { _, _, _ -> },
                        onArrange = {},
                        onAddBlock = {},
                        onAddStroke = {},
                        onMark = { _, _, _ -> },
                        onLongPressEmpty = {},
                        onLongPressBlock = {}
                    )
                }
            }
        }
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(800))
        rule.waitForIdle()
        val view = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val out = File("/workspace/output")
        out.mkdirs()
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        File(out, "21-svg-fixtures.png").writeBytes(stream.toByteArray())
        println("SAVED 21-svg-fixtures.png")
    }
}
