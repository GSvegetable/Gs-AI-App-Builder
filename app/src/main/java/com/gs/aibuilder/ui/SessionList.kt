package com.gs.aibuilder.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gs.aibuilder.core.model.SessionSummary
import com.gs.aibuilder.ui.theme.Cream
import com.gs.aibuilder.ui.theme.CreamHi
import com.gs.aibuilder.ui.theme.Dim
import com.gs.aibuilder.ui.theme.Gold
import com.gs.aibuilder.ui.theme.Ink
import com.gs.aibuilder.ui.theme.Moss
import com.gs.aibuilder.ui.theme.Sand

/** 历史对话：和聊天区在同一条导航流里，参考 Claude App 的左列。 */
@Composable
fun SessionList(
    sessions: List<SessionSummary>,
    currentId: String,
    onOpen: (String) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(sessions, query) {
        if (query.isBlank()) sessions else sessions.filter { it.title.contains(query, true) }
    }
    Column(
        modifier
            .background(Ink)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.material3.Text(
                "对话",
                color = Cream,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                fontSize = 13.sp,
                letterSpacing = 1.sp
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
                .background(Sand)
                .border(3.dp, Cream, RoundedCornerShape(3.dp))
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            if (query.isEmpty()) {
                androidx.compose.material3.Text(
                    "搜索对话",
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = Dim
                )
            }
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                textStyle = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = Ink
                ),
                modifier = Modifier.fillMaxWidth(),
                cursorBrush = SolidColor(Ink)
            )
        }
        Spacer(Modifier.height(8.dp))
        if (filtered.isEmpty()) {
            androidx.compose.material3.Text(
                "还没有历史对话",
                modifier = Modifier.padding(14.dp),
                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                color = Dim
            )
        }
        LazyColumn(Modifier.weight(1f)) {
            items(filtered, key = { it.id }) { item ->
                val active = item.id == currentId
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .weight(1f)
                            .background(if (active) Gold else Color0)
                            .border(3.dp, if (active) Ink else Cream, RoundedCornerShape(3.dp))
                            .clickable { onOpen(item.id) }
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Column {
                            androidx.compose.material3.Text(
                                item.title,
                                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                color = Ink,
                                maxLines = 1
                            )
                            androidx.compose.material3.Text(
                                relativeTime(item.updatedAt),
                                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                color = if (active) Ink else Dim
                            )
                        }
                    }
                    Box(
                        Modifier
                            .padding(start = 4.dp)
                            .size(26.dp)
                            .background(Sand)
                            .border(3.dp, Cream, RoundedCornerShape(3.dp))
                            .clickable { onDelete(item.id) },
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Text(
                            "×",
                            color = Cream,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

private val Color0 = androidx.compose.ui.graphics.Color(0xFF171717)

private fun relativeTime(ts: Long): String {
    if (ts <= 0L) return ""
    val diff = System.currentTimeMillis() - ts
    val min = diff / 60000
    val hour = diff / 3600000
    val day = diff / 86400000
    return when {
        min < 1 -> "刚刚"
        min < 60 -> min.toString() + " 分钟前"
        hour < 24 -> hour.toString() + " 小时前"
        day < 30 -> day.toString() + " 天前"
        else -> day.toString() + " 天前"
    }
}