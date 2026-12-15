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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gs.aibuilder.core.model.SessionSummary
import com.gs.aibuilder.ui.theme.Hair
import com.gs.aibuilder.ui.theme.IconMenu
import com.gs.aibuilder.ui.theme.IconSearch
import com.gs.aibuilder.ui.theme.Ink
import com.gs.aibuilder.ui.theme.Panel
import com.gs.aibuilder.ui.theme.PanelHi
import com.gs.aibuilder.ui.theme.Text
import com.gs.aibuilder.ui.theme.TextDim
import com.gs.aibuilder.ui.theme.TextFaint

/**
 * 历史对话列表，参照 Claude App 左列：搜索框 + 一行标题 + 右侧时间。
 */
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
            .background(Panel)
            .border(1.dp, Hair, RoundedCornerShape(16.dp))
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(30.dp)
                    .background(PanelHi, RoundedCornerShape(10.dp))
                    .clickable { },
                contentAlignment = Alignment.Center
            ) {
                IconMenu(Modifier.size(15.dp), color = Text)
            }
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .weight(1f)
                    .height(34.dp)
                    .background(PanelHi, RoundedCornerShape(10.dp))
                    .padding(horizontal = 9.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    androidx.compose.material3.Text(
                        "搜索对话",
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                        color = TextFaint
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    textStyle = TextStyle(
                        fontWeight = FontWeight.Normal,
                        fontSize = 12.sp,
                        color = Text
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    cursorBrush = SolidColor(TextDim)
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .size(30.dp)
                    .background(PanelHi, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                IconSearch(Modifier.size(15.dp), color = TextDim)
            }
        }

        if (filtered.isEmpty()) {
            androidx.compose.material3.Text(
                "还没有历史对话",
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                color = TextFaint
            )
        }

        LazyColumn(Modifier.weight(1f)) {
            items(filtered, key = { it.id }) { item ->
                val active = item.id == currentId
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .weight(1f)
                            .background(if (active) PanelHi else androidx.compose.ui.graphics.Color.Transparent)
                            .clickable { onOpen(item.id) }
                            .padding(horizontal = 10.dp, vertical = 9.dp)
                    ) {
                        androidx.compose.material3.Text(
                            item.title,
                            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                            color = if (active) Text else TextDim,
                            maxLines = 1
                        )
                    }
                    androidx.compose.material3.Text(
                        relativeTime(item.updatedAt),
                        modifier = Modifier.padding(start = 6.dp, end = 8.dp),
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                        color = TextFaint,
                        maxLines = 1
                    )
                    Box(
                        Modifier
                            .size(24.dp)
                            .background(PanelHi, RoundedCornerShape(8.dp))
                            .clickable { onDelete(item.id) },
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Text(
                            "×",
                            color = TextDim,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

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
