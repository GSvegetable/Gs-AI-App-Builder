package com.gs.aibuilder.ui.chat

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.gs.aibuilder.ui.theme.IconCopy
import com.gs.aibuilder.ui.theme.IconDots
import com.gs.aibuilder.ui.theme.IconMic
import com.gs.aibuilder.ui.theme.IconSliders
import com.gs.aibuilder.ui.theme.Ink
import com.gs.aibuilder.ui.theme.InkDeep
import com.gs.aibuilder.ui.theme.Kicker
import com.gs.aibuilder.ui.theme.Panel
import com.gs.aibuilder.ui.theme.PanelHi
import com.gs.aibuilder.ui.theme.Sage
import com.gs.aibuilder.ui.theme.Text
import com.gs.aibuilder.ui.theme.TextDim
import com.gs.aibuilder.ui.theme.TextFaint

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
    Column(
        modifier
            .fillMaxSize()
            .background(Panel)
    ) {
        ChatHeader(state, title, modelConnected, provider, onToggleProvider)
        LazyColumn(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("chat-list"),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!modelConnected) {
                item { ModelBanner() }
            }
            if (state.messages.isEmpty()) {
                item { EmptyState() }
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
private fun ChatHeader(
    state: StudioState,
    title: String,
    modelConnected: Boolean,
    provider: LlmProvider,
    onToggleProvider: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Panel)
            .padding(start = 18.dp, end = 14.dp, top = 14.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            androidx.compose.material3.Text(
                title,
                style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                color = Text,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Kicker(
                if (modelConnected) "已接模型" else "还没接模型",
                color = if (modelConnected) Sage else TextFaint
            )
        }
        HeaderIcon { IconCopy(Modifier.size(16.dp), color = TextDim) }
        Spacer(Modifier.width(6.dp))
        HeaderIcon { IconDots(Modifier.size(16.dp), color = TextDim) }
    }
}

@Composable
private fun HeaderIcon(content: @Composable () -> Unit) {
    Box(
        Modifier
            .size(30.dp)
            .background(PanelHi, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/** 空态：星芒 + 一句话，像 Claude 的欢迎页。 */
@Composable
private fun EmptyState() {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 60.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconBurst(Modifier.size(30.dp), color = Accent)
        Spacer(Modifier.height(14.dp))
        androidx.compose.material3.Text(
            "把模糊的念头说出来",
            style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
            color = Text
        )
        Spacer(Modifier.height(6.dp))
        androidx.compose.material3.Text(
            "AI 会一边追问，一边把想到的东西摆到右边的空间里",
            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
            color = TextFaint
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
                    .background(PanelHi, RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                androidx.compose.material3.Text(
                    message.text,
                    style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                    color = Text
                )
            }
        }
    } else {
        Column(Modifier.fillMaxWidth()) {
            androidx.compose.material3.Text(
                message.text,
                style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                color = Text
            )
            if (message.canvasNote != null) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(6.dp)
                            .background(Accent, CircleShape)
                    )
                    Spacer(Modifier.width(7.dp))
                    androidx.compose.material3.Text(
                        "空间：" + message.canvasNote,
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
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
            .heightIn(min = 42.dp)
            .background(bg, RoundedCornerShape(12.dp))
            .border(1.dp, border, RoundedCornerShape(12.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            androidx.compose.material3.Text(
                choice.label,
                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                color = if (picked) Accent else Text
            )
            if (choice.detail != null) {
                androidx.compose.material3.Text(
                    choice.detail,
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = TextFaint
                )
            }
        }
        if (picked) {
            androidx.compose.material3.Text(
                "已选",
                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                color = Accent
            )
        }
    }
}

@Composable
private fun ThinkingRow() {
    Row(
        Modifier
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(6.dp)
                .background(Accent, CircleShape)
        )
        Spacer(Modifier.width(8.dp))
        androidx.compose.material3.Text(
            "正在想",
            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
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
    Column(
        Modifier
            .fillMaxWidth()
            .background(Panel)
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .background(PanelHi, RoundedCornerShape(20.dp))
                .border(1.dp, Hair, RoundedCornerShape(20.dp))
                .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 10.dp)
        ) {
            Column {
                if (value.isEmpty()) {
                    androidx.compose.material3.Text(
                        "向 AI 提问…",
                        style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                        color = TextFaint
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    textStyle = TextStyle(
                        fontWeight = FontWeight.Normal,
                        fontSize = 14.sp,
                        color = Text
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat-input"),
                    cursorBrush = SolidColor(TextDim)
                )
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
                        androidx.compose.material3.Text(
                            provider.label,
                            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                            color = TextDim
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Box(
                        Modifier
                            .size(30.dp)
                            .background(Panel, CircleShape)
                            .border(1.dp, Hair, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        IconMic(Modifier.size(14.dp), color = TextDim)
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier
                            .size(32.dp)
                            .background(Accent, CircleShape)
                            .clickable { onSend() }
                            .testTag("chat-send"),
                        contentAlignment = Alignment.Center
                    ) {
                        IconArrowUp(Modifier.size(16.dp), color = InkDeep)
                    }
                }
            }
        }
    }
}

@Composable
private fun ModelBanner() {
    Row(
        Modifier
            .fillMaxWidth()
            .background(AccentSoft, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        androidx.compose.material3.Text(
            "还没接模型 · 现在是本地假 AI",
            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
            color = Clay
        )
    }
}
