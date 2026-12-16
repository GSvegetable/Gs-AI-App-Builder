package com.gs.aibuilder.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gs.aibuilder.core.store.StudioState
import com.gs.aibuilder.core.store.StudioViewModel
import com.gs.aibuilder.ui.canvas.CanvasPanel
import com.gs.aibuilder.ui.chat.ChatPanel
import com.gs.aibuilder.ui.theme.Accent
import com.gs.aibuilder.ui.theme.AccentSoft
import com.gs.aibuilder.ui.theme.Hair
import com.gs.aibuilder.ui.theme.InkDeep
import com.gs.aibuilder.ui.theme.PanelShell
import com.gs.aibuilder.ui.theme.Panel
import com.gs.aibuilder.ui.theme.TextDim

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
            .background(InkDeep)
    ) {
        val wide = maxWidth >= 720.dp
        val landscape = maxWidth > maxHeight

        Box(
            Modifier
                .fillMaxSize()
                .padding(8.dp)
        ) {
            Row(Modifier.fillMaxSize()) {
                IconRail(
                    connected = state.modelConnected,
                    onNew = {
                        vm.newSession()
                        tab = StudioTab.CHAT
                        showSessions = false
                    },
                    onSessions = { showSessions = !showSessions },
                    onSpace = { tab = StudioTab.SPACE },
                    onSettings = { showSettings = true }
                )
                if (wide) {
                    SessionList(
                        sessions = state.sessions,
                        currentId = state.sessionId,
                        onOpen = { vm.openSession(it) },
                        onDelete = { vm.deleteSession(it) },
                        modifier = Modifier
                            .width(268.dp)
                            .fillMaxHeight()
                            .padding(end = 12.dp)
                    )
                }
                MainArea(
                    state = state,
                    vm = vm,
                    tab = tab,
                    onTab = { tab = it },
                    landscape = landscape,
                    onAskAi = { tab = StudioTab.CHAT },
                    onOpenSettings = { showSettings = true }
                )
            }

            if (!wide && showSessions) {
                Row(Modifier.fillMaxSize()) {
                    Spacer(Modifier.width(64.dp))
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(Color(0xCC141312))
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
                                .width(272.dp)
                                .fillMaxHeight()
                                .padding(8.dp)
                        )
                    }
                }
            }
        }
    }

    if (showSettings) {
        SettingsDialog(
            connected = state.modelConnected,
            provider = state.provider,
            apiKey = state.apiKey,
            baseUrl = state.baseUrl,
            model = state.model,
            thinking = state.thinking,
            onDismiss = { showSettings = false },
            onSave = { provider, key, base, model, thinking ->
                vm.applyProvider(provider, key, base, model, thinking)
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
    onAskAi: () -> Unit,
    onOpenSettings: () -> Unit
) {
    if (landscape) {
        var ratio by remember { mutableFloatStateOf(0.45f) }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val availableWidthPx = with(LocalDensity.current) { (maxWidth - 12.dp).toPx() }
            Row(Modifier.fillMaxSize()) {
                PanelShell(
                    Modifier
                        .fillMaxHeight()
                        .weight(ratio)
                ) {
                    ChatArea(state, vm, onTab, onAskAi, onOpenSettings)
                }
                SplitHandle(
                    onDelta = { deltaPx ->
                        if (availableWidthPx > 0f) {
                            ratio = (ratio + deltaPx / availableWidthPx).coerceIn(0.25f, 0.75f)
                        }
                    }
                )
                PanelShell(
                    Modifier
                        .fillMaxHeight()
                        .weight(1f - ratio)
                ) {
                    SpaceArea(state, vm, onAskAi)
                }
            }
        }
    } else {
        Column(Modifier.fillMaxSize()) {
            TabBar(tab, onTab)
            PanelShell(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (tab == StudioTab.CHAT) {
                    ChatArea(state, vm, onTab, onAskAi, onOpenSettings)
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
    onAskAi: () -> Unit,
    onOpenSettings: () -> Unit
) {
    ChatPanel(
        state = state,
        title = state.sessions.firstOrNull { it.id == state.sessionId }?.title ?: "新的想法",
        modelConnected = state.modelConnected,
        provider = state.provider,
        onSend = { vm.send(it) },
        onPick = { id, label -> vm.pick(id, label) },
        onToggleProvider = { vm.toggleProvider() },
        onOpenSettings = onOpenSettings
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
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        TabButton("聊天", tab == StudioTab.CHAT) { onTab(StudioTab.CHAT) }
        Spacer(Modifier.width(8.dp))
        TabButton("AI 空间", tab == StudioTab.SPACE) { onTab(StudioTab.SPACE) }
    }
}

@Composable
private fun TabButton(text: String, active: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .background(
                if (active) AccentSoft else Panel,
                RoundedCornerShape(10.dp)
            )
            .border(
                1.dp,
                if (active) Accent else Hair,
                RoundedCornerShape(10.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        androidx.compose.material3.Text(
            text,
            color = if (active) Accent else TextDim,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun SplitHandle(onDelta: (Float) -> Unit) {
    var dragging by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (dragging) 1.22f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "splitHandleScale"
    )

    Box(
        Modifier
            .fillMaxHeight()
            .width(12.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    dragging = true
                    try {
                        val dragStart = awaitHorizontalTouchSlopOrCancellation(down.id) { change, overSlop ->
                            change.consume()
                            onDelta(overSlop)
                        }
                        if (dragStart != null) {
                            horizontalDrag(dragStart.id) { change ->
                                val delta = change.position.x - change.previousPosition.x
                                if (delta != 0f) {
                                    onDelta(delta)
                                    change.consume()
                                }
                            }
                        }
                    } finally {
                        dragging = false
                    }
                }
            },
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        Box(
            Modifier
                .width(2.dp)
                .height(34.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .background(
                    if (dragging) Accent else Hair,
                    RoundedCornerShape(50)
                )
        )
    }
}
