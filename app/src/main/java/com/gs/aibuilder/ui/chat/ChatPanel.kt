package com.gs.aibuilder.ui.chat

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text as M3Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.gs.aibuilder.core.model.Choice
import com.gs.aibuilder.core.model.Message
import com.gs.aibuilder.core.model.Role
import com.gs.aibuilder.core.store.StudioState
import com.gs.aibuilder.ui.theme.Accent
import com.gs.aibuilder.ui.theme.AccentGlow
import com.gs.aibuilder.ui.theme.AccentSoft
import com.gs.aibuilder.ui.theme.Clay
import com.gs.aibuilder.ui.theme.Hair
import com.gs.aibuilder.ui.theme.Panel
import com.gs.aibuilder.ui.theme.PanelHi
import com.gs.aibuilder.ui.theme.Text
import com.gs.aibuilder.ui.theme.TextDim
import com.gs.aibuilder.ui.theme.TextFaint

/**
 * 上滑出来的对话流：只读的完整历史。
 * 对话不再是常驻面板——平时只有底部浮层和胶囊，想看全文/往前翻才滑上来。
 */
@Composable
fun TranscriptPanel(state: StudioState, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    val count = state.messages.size + (if (state.thinking) 1 else 0)
    LaunchedEffect(state.sessionId, state.messages.size, state.thinking) {
        if (count > 0) listState.scrollToItem(count - 1)
    }
    LazyColumn(
        modifier
            .fillMaxSize()
            .testTag("chat-list"),
        state = listState,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!state.modelConnected) {
            item { ModelBanner() }
        }
        items(state.messages, key = { it.id }) { message ->
            MessageRow(message)
        }
        if (state.thinking) {
            item { ThinkingRow() }
        }
    }
}

@Composable
private fun MessageRow(message: Message) {
    if (message.role == Role.USER) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Box(
                Modifier
                    .widthIn(max = 480.dp)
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
                            picked = message.picked.contains(choice.label)
                        )
                    }
                }
            }
        }
    }
}

/** 对话流里的选项只读：能点的是底部那两颗胶囊。 */
@Composable
private fun ChoiceRow(choice: Choice, picked: Boolean) {
    val border = if (picked) Accent else Hair
    val bg = if (picked) AccentSoft else Color.Transparent
    Row(
        Modifier
            .fillMaxWidth()
            .alpha(if (picked) 1f else 0.75f)
            .heightIn(min = 42.dp)
            .background(bg, RoundedCornerShape(12.dp))
            .border(1.dp, border, RoundedCornerShape(12.dp))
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
private fun ModelBanner() {
    Row(
        Modifier
            .fillMaxWidth()
            .background(AccentSoft, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        M3Text(
            "还没接模型 · 现在是本地假 AI（设置里填 API Key）",
            style = MaterialTheme.typography.bodySmall,
            color = Clay
        )
    }
}
