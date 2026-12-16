package com.gs.aibuilder.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import com.gs.aibuilder.ui.theme.Accent
import com.gs.aibuilder.ui.theme.AccentSoft
import com.gs.aibuilder.ui.theme.Clay
import com.gs.aibuilder.ui.theme.Hair
import com.gs.aibuilder.ui.theme.IconArrowUp
import com.gs.aibuilder.ui.theme.IconBurst
import com.gs.aibuilder.ui.theme.IconSliders
import com.gs.aibuilder.ui.theme.InkDeep
import com.gs.aibuilder.ui.theme.Kicker
import com.gs.aibuilder.ui.theme.Panel
import com.gs.aibuilder.ui.theme.PanelHi
import com.gs.aibuilder.ui.theme.Sage
import com.gs.aibuilder.ui.theme.Text
import com.gs.aibuilder.ui.theme.TextDim
import com.gs.aibuilder.ui.theme.TextFaint

/** 空态里给一点开头的话，点一下就发出去，免得面对空白输入框发呆。 */
private val Starters = listOf(
    "我想设计一个插排，但没什么好想法",
    "想做一个只给自己用的小工具",
    "想把阳台改得更好用"
)

@Composable
fun ChatPanel(
    state: StudioState,
    title: String = "新的想法",
    modelConnected: Boolean = false,
    provider: LlmProvider = LlmProvider.DEEPSEEK,
    onSend: (String) -> Unit,
    onPick: (String, String) -> Unit,
    onToggleProvider: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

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
        ChatHeader(title, modelConnected, provider)
        Hairline()
        LazyColumn(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("chat-list"),
            state = listState,
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!modelConnected) {
                item { ModelBanner(onOpenSettings) }
            }
            if (state.messages.isEmpty()) {
                item { EmptyState(onStarter = onSend) }
            }
            items(state.messages, key = { it.id }) { message ->
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn(tween(220)) + slideInVertically(
                        initialOffsetY = { it / 7 },
                        animationSpec = tween(240)
                    ),
                    label = "message-enter"
                ) {
                    MessageRow(message = message, onPick = onPick)
                }
            }
            if (state.thinking) {
                item { ThinkingRow() }
            }
        }
        InputBar(
            value = input,
            provider = provider,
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
private fun Hairline() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Hair)
    )
}

@Composable
private fun ChatHeader(
    title: String,
    modelConnected: Boolean,
    provider: LlmProvider
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Panel)
            .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 11.dp)
    ) {
        M3Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = Text,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(5.dp)
                    .background(if (modelConnected) Sage else TextFaint, CircleShape)
            )
            Spacer(Modifier.width(6.dp))
            Kicker(
                if (modelConnected) "已接模型 · " + provider.label else "还没接模型",
                color = if (modelConnected) Sage else TextFaint
            )
        }
    }
}

/** 空态：星芒 + 一句话 + 三个可以直接点的开头。 */
@Composable
private fun EmptyState(onStarter: (String) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 44.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconBurst(Modifier.size(30.dp), color = Accent)
        Spacer(Modifier.height(14.dp))
        M3Text(
            "把模糊的念头说出来",
            style = MaterialTheme.typography.titleLarge,
            color = Text
        )
        Spacer(Modifier.height(6.dp))
        M3Text(
            "AI 会一边追问，一边把想到的东西摆进 AI 空间",
            style = MaterialTheme.typography.bodySmall,
            color = TextFaint
        )
        Spacer(Modifier.height(28.dp))
        Kicker("试试这样开头")
        Spacer(Modifier.height(10.dp))
        Column(
            Modifier.widthIn(max = 420.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Starters.forEach { text ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .border(1.dp, Hair, RoundedCornerShape(12.dp))
                        .clickable { onStarter(text) }
                        .padding(horizontal = 14.dp, vertical = 11.dp)
                ) {
                    M3Text(
                        text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextDim
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageRow(message: Message, onPick: (String, String) -> Unit) {
    if (message.role == Role.USER) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Box(
                Modifier
                    .widthIn(max = 480.dp)
                    // 右下角收小一点，像 Claude 的气泡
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
                            .background(Accent, CircleShape)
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
                color = if (picked) Accent else Text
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
                color = Accent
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
                .background(Accent, CircleShape)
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
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    onToggleProvider: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val canSend = value.isNotBlank()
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
                        .onFocusChanged { focused = it.isFocused }
                        .testTag("chat-input"),
                    cursorBrush = SolidColor(Accent)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(30.dp)
                        .background(Panel, CircleShape)
                        .border(1.dp, Hair, CircleShape)
                        .clickable { onOpenSettings() },
                    contentAlignment = Alignment.Center
                ) {
                    IconSliders(Modifier.size(14.dp), color = TextDim)
                }
                Spacer(Modifier.width(8.dp))
                // 模型胶囊：点一下在 DeepSeek / 本地模型之间切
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
                Spacer(Modifier.weight(1f))
                // 没内容时发送键熄灭，有内容才亮成陶土色
                Box(
                    Modifier
                        .size(32.dp)
                        .background(if (canSend) Accent else Panel, CircleShape)
                        .border(1.dp, if (canSend) Accent else Hair, CircleShape)
                        .clickable(enabled = canSend) { onSend() }
                        .testTag("chat-send"),
                    contentAlignment = Alignment.Center
                ) {
                    IconArrowUp(
                        Modifier.size(16.dp),
                        color = if (canSend) InkDeep else TextFaint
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
            color = Accent
        )
    }
}
