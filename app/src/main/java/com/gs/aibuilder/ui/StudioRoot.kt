package com.gs.aibuilder.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.gs.aibuilder.ui.theme.Panel
import com.gs.aibuilder.ui.theme.PanelShell
import com.gs.aibuilder.ui.theme.TextDim

enum class StudioTab { CHAT, SPACE }

// 图标栏宽 64dp，再加 6dp 的呼吸缝；窄屏抽屉要躲开这两个数
private val RailGap = 6.dp
private val DrawerOffset = 64.dp + RailGap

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
                    onSpace = {
                        tab = StudioTab.SPACE
                        showSessions = false
                    },
                    onSettings = { showSettings = true },
                    // 宽屏历史列常驻，所以图标常亮；窄屏跟着抽屉开合
                    sessionsActive = wide || showSessions,
                    spaceActive = !wide && !landscape && tab == StudioTab.SPACE
                )
                Spacer(Modifier.width(RailGap))
                if (wide) {
                    SessionList(
                        sessions = state.sessions,
                        currentId = state.sessionId,
                        onOpen = { vm.openSession(it) },
                        onDelete = { vm.deleteSession(it) },
                        modifier = Modifier
                            .width(268.dp)
                            .fillMaxHeight()
                            .padding(end = 8.dp)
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

            AnimatedVisibility(
                visible = !wide && showSessions,
                enter = slideInHorizontally(initialOffsetX = { it / 5 }, animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f)) + fadeIn(tween(180)),
                exit = slideOutHorizontally(targetOffsetX = { it / 5 }, animationSpec = tween(150)) + fadeOut(tween(120))
            ) {
                Row(Modifier.fillMaxSize()) {
                    Spacer(Modifier.width(DrawerOffset))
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
                                tab = StudioTab.CHAT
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
        Row(Modifier.fillMaxSize()) {
            PanelShell(
                Modifier
                    .fillMaxHeight()
                    .weight(ratio)
                    .padding(end = 5.dp)
            ) {
                ChatArea(state, vm, onTab, onAskAi, onOpenSettings)
            }
            SplitHandle(
                horizontal = false,
                onDelta = { delta -> ratio = (ratio + delta * 0.002f).coerceIn(0.25f, 0.75f) }
            )
            PanelShell(
                Modifier
                    .fillMaxHeight()
                    .weight(1f - ratio)
                    .padding(start = 5.dp)
            ) {
                SpaceArea(state, vm, onAskAi)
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
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = {
                        val forward = targetState == StudioTab.SPACE
                        val enter = slideInVertically(
                            initialOffsetY = { if (forward) it / 14 else -it / 14 },
                            animationSpec = spring(dampingRatio = 0.9f, stiffness = 380f)
                        ) + fadeIn(tween(180))
                        val exit = slideOutVertically(
                            targetOffsetY = { if (forward) -it / 18 else it / 18 },
                            animationSpec = tween(150)
                        ) + fadeOut(tween(120))
                        enter togetherWith exit
                    },
                    label = "studio-tab-transition"
                ) { target ->
                    if (target == StudioTab.CHAT) {
                        ChatArea(state, vm, onTab, onAskAi, onOpenSettings)
                    } else {
                        SpaceArea(state, vm, onAskAi)
                    }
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

/** 窄屏的「聊天 / AI 空间」切换：一条分段控件，不再是两颗各自带描边的按钮。 */
@Composable
private fun TabBar(tab: StudioTab, onTab: (StudioTab) -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .background(Panel, shape)
            .border(1.dp, Hair, shape)
            .padding(3.dp)
    ) {
        TabButton("聊天", tab == StudioTab.CHAT) { onTab(StudioTab.CHAT) }
        Spacer(Modifier.width(3.dp))
        TabButton("AI 空间", tab == StudioTab.SPACE) { onTab(StudioTab.SPACE) }
    }
}

@Composable
private fun RowScope.TabButton(text: String, active: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(11.dp)
    Box(
        Modifier
            .weight(1f)
            .background(if (active) AccentSoft else Color.Transparent, shape)
            .border(1.dp, if (active) Accent.copy(alpha = 0.5f) else Color.Transparent, shape)
            .clickable { onClick() }
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.material3.Text(
            text,
            color = if (active) Accent else TextDim,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

/** 横屏中间那条可拖的分隔条，中间有一小段把手，看得出能拖。 */
@Composable
private fun SplitHandle(horizontal: Boolean, onDelta: (Float) -> Unit) {
    Box(
        Modifier
            .then(
                if (horizontal) Modifier.fillMaxWidth().height(10.dp)
                else Modifier.fillMaxHeight().width(10.dp)
            )
            .background(InkDeep)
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
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .then(
                    if (horizontal) Modifier.width(36.dp).height(3.dp)
                    else Modifier.width(3.dp).height(36.dp)
                )
                .background(Hair, RoundedCornerShape(2.dp))
        )
    }
}
