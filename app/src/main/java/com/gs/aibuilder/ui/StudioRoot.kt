package com.gs.aibuilder.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gs.aibuilder.core.store.StudioViewModel
import com.gs.aibuilder.ui.canvas.CanvasPanel
import com.gs.aibuilder.ui.chat.ChatPanel
import com.gs.aibuilder.ui.theme.Ink

@Composable
fun StudioRoot(vm: StudioViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    val density = LocalDensity.current.density
    SideEffect { vm.setDensity(density) }
    PixelSplitLayout(
        chat = {
            ChatPanel(
                state = state,
                onSend = { vm.send(it) },
                onPick = { id, label -> vm.pick(id, label) }
            )
        },
        canvas = {
            CanvasPanel(
                state = state,
                onAnnotate = { vm.annotate(it) },
                onClearAnnotation = { vm.clearAnnotation(it) },
                onMoveBlock = { id, dx, dy -> vm.moveBlock(id, dx, dy) },
                onArrange = { vm.arrangeBlocks() }
            )
        }
    )
}

@Composable
private fun PixelSplitLayout(
    chat: @Composable () -> Unit,
    canvas: @Composable () -> Unit
) {
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Ink)
    ) {
        val landscape = maxWidth > maxHeight
        var ratio by remember { mutableFloatStateOf(0.52f) }
        val density = LocalDensity.current

        if (landscape) {
            val widthPx = with(density) { maxWidth.toPx() }
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxHeight().weight(ratio)) { chat() }
                SplitHandle(
                    horizontal = false,
                    onDelta = { delta ->
                        ratio = (ratio + delta / widthPx).coerceIn(0.25f, 0.8f)
                    }
                )
                Box(Modifier.fillMaxHeight().weight(1f - ratio)) { canvas() }
            }
        } else {
            val heightPx = with(density) { maxHeight.toPx() }
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().weight(ratio)) { chat() }
                SplitHandle(
                    horizontal = true,
                    onDelta = { delta ->
                        ratio = (ratio - delta / heightPx).coerceIn(0.25f, 0.8f)
                    }
                )
                Box(Modifier.fillMaxWidth().weight(1f - ratio)) { canvas() }
            }
        }
    }
}

@Composable
private fun SplitHandle(horizontal: Boolean, onDelta: (Float) -> Unit) {
    Box(
        Modifier
            .then(
                if (horizontal) Modifier.fillMaxWidth().height(10.dp)
                else Modifier.fillMaxHeight().width(10.dp)
            )
            .background(Ink)
            .pointerInput(horizontal) {
                if (horizontal) {
                    detectVerticalDragGestures { change, dragAmount ->
                        change.consume()
                        onDelta(dragAmount)
                    }
                } else {
                    detectHorizontalDragGestures { change, dragAmount ->
                        change.consume()
                        onDelta(dragAmount)
                    }
                }
            }
    )
}
