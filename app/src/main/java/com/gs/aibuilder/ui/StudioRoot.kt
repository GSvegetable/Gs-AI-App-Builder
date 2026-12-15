package com.gs.aibuilder.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gs.aibuilder.core.store.StudioState
import com.gs.aibuilder.core.store.StudioViewModel
import com.gs.aibuilder.ui.canvas.CanvasPanel
import com.gs.aibuilder.ui.chat.ChatPanel
import com.gs.aibuilder.ui.theme.Ink

enum class StudioTab { CHAT, SPACE }

@Composable
fun StudioRoot() {
    val context = LocalContext.current
    val vm: StudioViewModel = viewModel(factory = StudioViewModel.factory(context))
    val state by vm.state.collectAsState()
    val density = LocalDensity.current.density
    SideEffect { vm.setDensity(density) }

    var tab by remember { mutableStateOf(StudioTab.CHAT) }
    var showSessions by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Ink)
    ) {
        val wide = maxWidth >= 720.dp
        val landscape = maxWidth > maxHeight

        Box(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxSize()) {
                IconRail(
                    connected = state.modelConnected,
                    onNew = {
                        vm.newSession()
                        tab = StudioTab.CHAT
                        showSessions = false
                    },
                    onSessions = { showSessions = !showSessions },
                    onSettings = { showSettings = true }
                )
                if (wide) {
                    SessionList(
                        sessions = state.sessions,
                        currentId = state.sessionId,
                        onOpen = { vm.openSession(it) },
                        onDelete = { vm.deleteSession(it) },
                        modifier = Modifier
                            .width(250.dp)
                            .fillMaxHeight()
                    )
                }
                MainArea(
                    state = state,
                    vm = vm,
                    tab = tab,
                    onTab = { tab = it },
                    landscape = landscape,
                    onAskAi = { tab = StudioTab.CHAT }
                )
            }

            if (!wide && showSessions) {
                Row(Modifier.fillMaxSize()) {
                    Spacer(Modifier.width(58.dp))
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(Color(0xCC080808))
                            .clickable { showSessions = false }
                    ) {
                        SessionList(
                            sessions = state.sessions,
                            currentId = state.sessionId,
                            onOpen = {
                                vm.openSession(it)
                                showSessions = false
                            },
                            onDelete = { vm.deleteSession(it) },
                            modifier = Modifier
                                .width(280.dp)
                                .fillMaxHeight()
                        )
                    }
                }
            }
        }
    }

    if (showSettings) {
        SettingsDialog(
            connected = state.modelConnected,
            onDismiss = { showSettings = false },
            onSave = { key, base, model, thinking ->
                vm.setApiKey(key)
                vm.setBaseUrl(base)
                vm.setModel(model)
                vm.setThinking(thinking)
                showSettings = false
            }
        )
    }
}

@Composable
private fun MainArea(
    state: StudioState,
    vm: StudioViewModel,
    tab: StudioTab,
    onTab: (StudioTab) -> Unit,
    landscape: Boolean,
    onAskAi: () -> Unit
) {
    if (landscape) {
        var ratio by remember { mutableFloatStateOf(0.45f) }
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxHeight().weight(ratio)) {
                ChatArea(state, vm, onTab, onAskAi)
            }
            SplitHandle(
                horizontal = false,
                onDelta = { delta -> ratio = (ratio + delta * 0.002f).coerceIn(0.25f, 0.75f) }
            )
            Box(Modifier.fillMaxHeight().weight(1f - ratio)) {
                SpaceArea(state, vm, onAskAi)
            }
        }
    } else {
        Column(Modifier.fillMaxSize()) {
            TabBar(tab, onTab)
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (tab == StudioTab.CHAT) {
                    ChatArea(state, vm, onTab, onAskAi)
                } else {
                    SpaceArea(state, vm, onAskAi)
                }
            }
        }
    }
}

@Composable
private fun ChatArea(
    state: StudioState,
    vm: StudioViewModel,
    onTab: (StudioTab) -> Unit,
    onAskAi: () -> Unit
) {
    ChatPanel(
        state = state,
        title = state.sessions.firstOrNull { it.id == state.sessionId }?.title ?: "新的想法",
        modelConnected = state.modelConnected,
        onSend = { vm.send(it) },
        onPick = { id, label -> vm.pick(id, label) }
    )
}

@Composable
private fun SpaceArea(
    state: StudioState,
    vm: StudioViewModel,
    onAskAi: () -> Unit
) {
    CanvasPanel(
        state = state,
        onAnnotate = { vm.annotate(it) },
        onClearAnnotation = { vm.clearAnnotation(it) },
        onMoveBlock = { id, dx, dy -> vm.moveBlock(id, dx, dy) },
        onArrange = { vm.arrangeBlocks() },
        onAddBlock = { vm.addBlock(it) },
        onAddStroke = { vm.addStroke(it) },
        onAskAi = onAskAi
    )
}

@Composable
private fun TabBar(tab: StudioTab, onTab: (StudioTab) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Ink)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TabButton("聊天", tab == StudioTab.CHAT) { onTab(StudioTab.CHAT) }
        Spacer(Modifier.width(6.dp))
        TabButton("AI 空间", tab == StudioTab.SPACE) { onTab(StudioTab.SPACE) }
    }
}

@Composable
private fun TabButton(text: String, active: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .background(if (active) com.gs.aibuilder.ui.theme.Gold else com.gs.aibuilder.ui.theme.Sand)
            .border(3.dp, com.gs.aibuilder.ui.theme.Ink, androidx.compose.foundation.shape.RoundedCornerShape(3.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        androidx.compose.material3.Text(
            text,
            color = Ink,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Black,
            fontSize = 12.sp
        )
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