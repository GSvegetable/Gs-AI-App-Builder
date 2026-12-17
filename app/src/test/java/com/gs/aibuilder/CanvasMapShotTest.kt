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
import com.gs.aibuilder.core.model.PrimKind
import com.gs.aibuilder.core.model.ShapeBlock
import com.gs.aibuilder.core.model.ShapeKind
import com.gs.aibuilder.core.model.ShapePrim
import com.gs.aibuilder.core.model.SpecItem
import com.gs.aibuilder.core.model.SpecStatus
import com.gs.aibuilder.core.model.TextBlock
import com.gs.aibuilder.core.model.Tone
import com.gs.aibuilder.core.store.StudioState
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

/** 只截一张画布：shape 图元、三态、parent 连线。 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w900dp-h700dp-xhdpi")
class CanvasMapShotTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun canvasMapShot() {
        val blocks = listOf(
            TextBlock("lamp", "台灯", Frame(24f, 24f, 320f, 110f), "台灯：放在书桌上"),
            ShapeBlock(
                "arm", "竹节灯臂", Frame(360f, 24f, 320f, 240f), ShapeKind.RECT, Tone.SKY,
                "竹节灯臂可以自由弯折",
                prims = listOf(
                    ShapePrim(PrimKind.RECT, 0.3f, 0.5f, 0.4f, 0.08f),
                    ShapePrim(PrimKind.CIRCLE, 0.44f, 0.38f, 0.12f, 0.16f),
                    ShapePrim(PrimKind.LINE, 0.3f, 0.58f, 0.4f, 0f),
                    ShapePrim(PrimKind.TEXT, 0.1f, 0.8f, 0.8f, 0.15f, "竹节灯臂")
                )
            ),
            TextBlock("dims", "尺寸还没定", Frame(360f, 280f, 320f, 110f), "尺寸还没定，取决于书桌大小"),
            TextBlock("plastic", "塑料外壳方向", Frame(24f, 150f, 300f, 110f), "塑料外壳、圆润造型"),
            ShapeBlock(
                "plain", "只有文字的形状", Frame(24f, 280f, 300f, 120f), ShapeKind.RECT, Tone.SKY,
                "这块没有图元，按文字卡显示",
                prims = emptyList()
            )
        )
        val spec = listOf(
            SpecItem("lamp", "台灯", SpecStatus.FIXED, "lamp"),
            SpecItem("arm", "竹节灯臂可以自由弯折", SpecStatus.PENDING, "arm", parent = "lamp"),
            SpecItem("dims", "尺寸还没定", SpecStatus.PENDING, "dims", parent = "arm"),
            SpecItem("plastic", "塑料外壳方向", SpecStatus.REJECTED, "plastic", parent = "lamp")
        )
        rule.setContent {
            StudioTheme {
                Box(Modifier.fillMaxSize().background(com.gs.aibuilder.ui.theme.InkDeep)) {
                    CanvasPanel(
                        state = StudioState(blocks = blocks, spec = spec),
                        onAnnotate = {}, onClearAnnotation = {}, onMoveBlock = { _, _, _ -> },
                        onArrange = {}, onAddBlock = {}, onAddStroke = {}, onAskAi = {}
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
        File(out, "20-canvas-map.png").writeBytes(stream.toByteArray())
        println("SAVED 20-canvas-map.png")
    }
}
