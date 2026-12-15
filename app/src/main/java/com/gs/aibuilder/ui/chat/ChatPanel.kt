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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gs.aibuilder.core.model.Choice
import com.gs.aibuilder.core.model.Message
import com.gs.aibuilder.core.model.Role
import com.gs.aibuilder.core.store.StudioState
import com.gs.aibuilder.ui.theme.Brick
import com.gs.aibuilder.ui.theme.Brown
import com.gs.aibuilder.ui.theme.Cream
import com.gs.aibuilder.ui.theme.CreamHi
import com.gs.aibuilder.ui.theme.Dim
import com.gs.aibuilder.ui.theme.Gold
import com.gs.aibuilder.ui.theme.GoldHi
import com.gs.aibuilder.ui.theme.Ink
import com.gs.aibuilder.ui.theme.Kicker
import com.gs.aibuilder.ui.theme.Moss
import com.gs.aibuilder.ui.theme.PixelSurface
import com.gs.aibuilder.ui.theme.Sand

@Composable
fun ChatPanel(
    state: StudioState,
    title: String = "新的想法",
    modelConnected: Boolean = false,
    onSend: (String) -> Unit,
    onPick: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var input by remember { mutableStateOf("") }
    Column(
        modifier
            .fillMaxSize()
            .background(Cream)
    ) {
        ChatHeader(state, title, modelConnected)
        LazyColumn(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("chat-list"),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!modelConnected) {
                item { ModelBanner() }
            }
            if (state.messages.isEmpty()) {
                item { StarterHint() }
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
            onValueChange = { input = it },
            onSend = {
                if (input.isNotBlank()) {
                    onSend(input)
                    input = ""
                }
            }
        )
    }
}

@Composable
private fun ChatHeader(state: StudioState, title: String, modelConnected: Boolean) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Ink)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(16.dp)
                .background(Gold)
                .border(3.dp, Cream, RoundedCornerShape(2.dp))
        )
        Spacer(Modifier.width(8.dp))
        Column {
            androidx.compose.material3.Text(
                title,
                color = Cream,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                fontSize = 15.sp,
                letterSpacing = 1.sp
            )
            Kicker(if (modelConnected) "CHAT · 已接模型" else "CHAT · 未接模型", color = if (modelConnected) Moss else Dim)
        }
    }
}

@Composable
private fun StarterHint() {
    PixelSurface(
        Modifier
            .fillMaxWidth()
            .padding(top = 20.dp),
        bg = CreamHi
    ) {
        Column(Modifier.padding(14.dp)) {
            Kicker("怎么用", color = Dim)
            Spacer(Modifier.height(8.dp))
            androidx.compose.material3.Text(
                "把脑子里那个模糊的念头丢进来，越糊越好。",
                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                color = Ink
            )
            Spacer(Modifier.height(6.dp))
            androidx.compose.material3.Text(
                "例：我想设计一个插排，但我没什么好想法。",
                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                color = Dim
            )
            Spacer(Modifier.height(10.dp))
            androidx.compose.material3.Text(
                "AI 会一边追问一边往右边的画布上摆东西；你可以在画布上圈出哪里不对，它照着改。",
                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                color = Brown
            )
        }
    }
}

@Composable
private fun MessageRow(message: Message, onPick: (String, String) -> Unit) {
    if (message.role == Role.USER) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            PixelSurface(
                Modifier
                    .widthIn()
                    .padding(start = 40.dp),
                bg = GoldHi
            ) {
                androidx.compose.material3.Text(
                    message.text,
                    modifier = Modifier.padding(10.dp),
                    style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                    color = Ink
                )
            }
        }
    } else {
        PixelSurface(Modifier.fillMaxWidth(), bg = CreamHi) {
            Column(Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(12.dp)
                            .background(Moss)
                    )
                    Spacer(Modifier.width(6.dp))
                    Kicker("AI", color = Moss)
                }
                Spacer(Modifier.height(8.dp))
                androidx.compose.material3.Text(
                    message.text,
                    style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                    color = Ink
                )
                if (message.canvasNote != null) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .background(Gold)
                                .border(2.dp, Ink, RoundedCornerShape(1.dp))
                        )
                        Spacer(Modifier.width(6.dp))
                        androidx.compose.material3.Text(
                            "画布：" + message.canvasNote,
                            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                            color = Brown
                        )
                    }
                }
                if (message.choices.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Kicker("选一个，或者自己说", color = Dim)
                    Spacer(Modifier.height(6.dp))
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
}

@Composable
private fun ChoiceRow(
    choice: Choice,
    picked: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val bg = when {
        picked -> Moss
        else -> Sand
    }
    val fg = when {
        picked -> CreamHi
        else -> Ink
    }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .background(bg)
            .border(3.dp, Ink, RoundedCornerShape(3.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(18.dp)
                .background(if (picked) CreamHi else Gold)
                .border(3.dp, Ink, RoundedCornerShape(2.dp)),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.material3.Text(
                if (picked) "✓" else "?",
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                color = Ink
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            androidx.compose.material3.Text(
                choice.label,
                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                color = fg
            )
            if (choice.detail != null) {
                androidx.compose.material3.Text(
                    choice.detail,
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = if (picked) CreamHi else Dim
                )
            }
        }
    }
}

@Composable
private fun ThinkingRow() {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Sand)
            .border(3.dp, Ink, RoundedCornerShape(3.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Kicker("AI 正在想", color = Brick)
        Spacer(Modifier.width(8.dp))
        androidx.compose.material3.Text(
            "▓▒░",
            color = Gold,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            fontSize = 14.sp
        )
    }
}

@Composable
private fun InputBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Sand)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .weight(1f)
                .heightIn(min = 44.dp)
                .background(CreamHi)
                .border(3.dp, Ink, RoundedCornerShape(3.dp))
                .padding(horizontal = 10.dp, vertical = 10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty()) {
                androidx.compose.material3.Text(
                    "说说你在想什么……",
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = Dim
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    color = Ink
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("chat-input"),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(Ink)
            )
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier
                .size(46.dp)
                .background(Gold)
                .border(3.dp, Ink, RoundedCornerShape(3.dp))
                .clickable { onSend() },
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.material3.Text(
                "▶",
                color = Ink,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
private fun ModelBanner() {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Brick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        androidx.compose.material3.Text(
            "还没接模型 · 现在是本地假 AI",
            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
            color = CreamHi
        )
    }
}