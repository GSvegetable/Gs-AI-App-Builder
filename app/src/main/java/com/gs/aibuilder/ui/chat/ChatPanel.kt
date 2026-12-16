package com.gs.aibuilder.ui.chat

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text as M3Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gs.aibuilder.core.llm.LlmProvider
import com.gs.aibuilder.core.model.Choice
import com.gs.aibuilder.core.model.Message
import com.gs.aibuilder.core.model.Role
import com.gs.aibuilder.core.store.StudioState
import com.gs.aibuilder.ui.LineIconButton
import com.gs.aibuilder.ui.theme.Accent
import com.gs.aibuilder.ui.theme.AccentGlow
import com.gs.aibuilder.ui.theme.AccentSoft
import com.gs.aibuilder.ui.theme.Clay
import com.gs.aibuilder.ui.theme.Hair
import com.gs.aibuilder.ui.theme.IconArrowUp
import com.gs.aibuilder.ui.theme.IconSliders
import com.gs.aibuilder.ui.theme.InkDeep
import com.gs.aibuilder.ui.theme.Panel
import com.gs.aibuilder.ui.theme.PanelHi
import com.gs.aibuilder.ui.theme.Sage
import com.gs.aibuilder.ui.theme.Text
import com.gs.aibuilder.ui.theme.TextDim
import com.gs.aibuilder.ui.theme.TextFaint

/**
 * 对话面板：进去就是一片留白加一个输入框。
 * 没有标题、没有状态小字、没有示例按钮——想不出开头就自己开口，
 * 说错了再删。空着比教一遍更省事。
 */
@Composable
fun ChatPanel(
    state: StudioState,
    modelConnected: Boolean = false,
    provider: LlmProvider = LlmProvider.DEEPSEEK,
    focusRequest: Int = 0,
    onSend: (String) -> Unit,
    onPick: (String, String) -> Unit,
    onToggleProvider: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }

    // AI 空间里点「问 AI」，把焦点送到输入框
    LaunchedEffect(focusRequest) {
        if (focusRequest > 0) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    // 新消息 / 切会话 / 开始思考时，滚到最后一项。
    // 不跟着流式文字滚：否则用户往上翻着看时会被一直拽回去。
    val itemCount = (if (!modelConnected) 1 else 0) +
        (if (state.messages.isEmpty()) 1 else 0) +
        state.messages.size +
        (if (state.thinking) 1 else 0)
    LaunchedEffect(state.sessionId, state.messages.size, state.thinking) {
        if (state.messages.isNotEmpty() && itemCount > 0) {
            listState.scrollToItem(itemCount - 1)
        }
    }

    Column(
        modifier
            .fillMaxSize()
            .background(Panel)
    ) {
        LazyColumn(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("chat-list"),
            state = listState,
            // 顶部留出浮动按钮的位置，别让消息顶到「历史」那个图标下面
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 52.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!modelConnected) {
                item { ModelBanner(onOpenSettings) }
            }
            items(state.messages, key = { it.id }) { message ->
                MessageRow(message = message, onPick = onPick)
            }
            if (state.thinking) {
                item { ThinkingRow() }
            }
        }
        InputBar(
            value = input,
            provider = provider,
            focusRequester = focusRequester,
            onValueChange = { input = it },
            onSend = {
                if (input.isNotBlank()) {
                    onSend(input)
                    input = ""
                }
            },
            onToggleProvider = onToggleProvider,
            onOpenSettings = onOpenSettings
        )
    }
}

@Composable
private fun MessageRow(message: Message, onPick: (String, String) -> Unit) {
    if (message.role == Role.USER) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Box(
                Modifier
                    .widthIn(max = 480.dp)
                    // 右下角收小一点
                    .background(PanelHi, RoundedCornerShape(18.dp, 18.dp, 6.dp, 18.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                SelectionContainer {
                    M3Text(
                        message.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Text
                    )
                }
            }
        }
    } else {
        Column(Modifier.fillMaxWidth()) {
            // 长按可选中复制
            SelectionContainer {
                M3Text(
                    message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Text
                )
            }
            if (message.canvasNote != null) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(6.dp)
                            .background(AccentGlow, CircleShape)
                    )
                    Spacer(Modifier.width(7.dp))
                    M3Text(
                        "空间：" + message.canvasNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextFaint
                    )
                }
            }
            if (message.choices.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    message.choices.forEach { choice ->
                        ChoiceRow(
                            choice = choice,
                            picked = message.picked.contains(choice.label),
                            enabled = message.picked.isEmpty() ||
                                message.picked.contains(choice.label),
                            onClick = { onPick(message.id, choice.label) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChoiceRow(
    choice: Choice,
    picked: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val border = if (picked) Accent else Hair
    val bg = if (picked) AccentSoft else Color.Transparent
    Row(
        Modifier
            .fillMaxWidth()
            // 别的选项已经选过了：这一条退到后面，一眼看出哪条是被选中的
            .alpha(if (enabled) 1f else 0.4f)
            .heightIn(min = 42.dp)
            .background(bg, RoundedCornerShape(12.dp))
            .border(1.dp, border, RoundedCornerShape(12.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            M3Text(
                choice.label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (picked) AccentGlow else Text
            )
            if (choice.detail != null) {
                M3Text(
                    choice.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextFaint
                )
            }
        }
        if (picked) {
            M3Text(
                "已选",
                style = MaterialTheme.typography.bodySmall,
                color = AccentGlow
            )
        }
    }
}

@Composable
private fun ThinkingRow() {
    val transition = rememberInfiniteTransition(label = "thinking")
    val pulse by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(720), RepeatMode.Reverse),
        label = "pulse"
    )
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(7.dp)
                .alpha(pulse)
                .background(AccentGlow, CircleShape)
        )
        Spacer(Modifier.width(8.dp))
        M3Text(
            "正在想…",
            style = MaterialTheme.typography.bodySmall,
            color = TextFaint
        )
    }
}

@Composable
private fun InputBar(
    value: String,
    provider: LlmProvider,
    focusRequester: FocusRequester,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    onToggleProvider: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val canSend = value.isNotBlank()
    BoxWithConstraints(Modifier.fillMaxWidth()) {
    val wide = maxWidth >= 240.dp
    Column(
        Modifier
            .fillMaxWidth()
            .background(Panel)
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(PanelHi, RoundedCornerShape(20.dp))
                .border(
                    1.dp,
                    if (focused) Accent.copy(alpha = 0.55f) else Hair,
                    RoundedCornerShape(20.dp)
                )
                .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 10.dp)
        ) {
            // 占位字叠在输入框上面，而不是把输入框往下挤一行
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 22.dp)
            ) {
                if (value.isEmpty()) {
                    M3Text(
                        "说说你的念头…",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextFaint
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    maxLines = 6,
                    textStyle = TextStyle(
                        fontWeight = FontWeight.Normal,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = Text
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged { focused = it.isFocused }
                        .testTag("chat-input"),
                    cursorBrush = SolidColor(AccentGlow)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                LineIconButton(
                    icon = { c -> IconSliders(Modifier.size(14.dp), color = c) },
                    onClick = onOpenSettings,
                    size = 30.dp,
                    tint = TextDim,
                    activeTint = AccentGlow,
                    background = Panel,
                    borderColor = Hair,
                    shape = CircleShape,
                    tag = "open-settings"
                )
                Spacer(Modifier.width(8.dp))
                // 模型胶囊：点一下在 DeepSeek / 本地模型之间切。
                // 面板太窄就收起来，设置里还能换。
                if (wide) {
                    Box(
                        Modifier
                            .background(Panel, RoundedCornerShape(14.dp))
                            .border(1.dp, Hair, RoundedCornerShape(14.dp))
                            .clickable { onToggleProvider() }
                            .padding(horizontal = 11.dp, vertical = 5.dp)
                    ) {
                        M3Text(
                            provider.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextDim
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                // 没内容时发送键熄灭，有内容才亮
                LineIconButton(
                    icon = { c -> IconArrowUp(Modifier.size(16.dp), color = c) },
                    onClick = onSend,
                    enabled = canSend,
                    size = 32.dp,
                    tint = TextFaint,
                    activeTint = InkDeep,
                    background = if (canSend) Accent else Panel,
                    borderColor = if (canSend) Accent else Hair,
                    shape = CircleShape,
                    tag = "chat-send"
                )
            }
        }
    }
    }
}

/** 没接模型时的提示条，整条可点，直接去设置。 */
@Composable
private fun ModelBanner(onOpenSettings: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(AccentSoft, RoundedCornerShape(12.dp))
            .clickable { onOpenSettings() }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        M3Text(
            "还没接模型 · 现在是本地假 AI",
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = Clay
        )
        M3Text(
            "去连接 ›",
            style = MaterialTheme.typography.bodySmall,
            color = AccentGlow
        )
    }
}
