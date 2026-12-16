package com.gs.aibuilder.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text as M3Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gs.aibuilder.core.model.SessionSummary
import com.gs.aibuilder.ui.theme.Accent
import com.gs.aibuilder.ui.theme.Hair
import com.gs.aibuilder.ui.theme.IconSearch
import com.gs.aibuilder.ui.theme.Panel
import com.gs.aibuilder.ui.theme.PanelHi
import com.gs.aibuilder.ui.theme.Text
import com.gs.aibuilder.ui.theme.TextDim
import com.gs.aibuilder.ui.theme.TextFaint

/**
 * 历史对话列表，参照 Claude App 左列：标题 + 搜索框 + 一行标题 + 右侧时间。
 *
 * - 整块先裁圆角再上底色，选中行不会戳出圆角
 * - 当前对话右侧是删除键，其余对话右侧是相对时间（触屏上没有 hover，不让 × 常驻满屏）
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
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .clip(shape)
            .background(Panel)
            .border(1.dp, Hair, shape)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 14.dp, top = 14.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            M3Text(
                "历史对话",
                style = MaterialTheme.typography.titleMedium,
                color = Text,
                modifier = Modifier.weight(1f)
            )
            if (sessions.isNotEmpty()) {
                M3Text(
                    sessions.size.toString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextFaint
                )
            }
        }

        // 搜索框：图标在框里，清空键在右边
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
                .height(36.dp)
                .background(PanelHi, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconSearch(Modifier.size(14.dp), color = TextFaint)
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    M3Text(
                        "搜索对话",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextFaint
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        fontWeight = FontWeight.Normal,
                        fontSize = 12.sp,
                        color = Text
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    cursorBrush = SolidColor(TextDim)
                )
            }
            if (query.isNotEmpty()) {
                Box(
                    Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .clickable { query = "" },
                    contentAlignment = Alignment.Center
                ) {
                    M3Text("×", color = TextDim, fontSize = 14.sp)
                }
            }
        }
        Spacer(Modifier.height(6.dp))

        if (filtered.isEmpty()) {
            M3Text(
                if (query.isBlank()) "还没有历史对话" else "没有匹配的对话",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = TextFaint
            )
        }

        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items(filtered, key = { it.id }) { item ->
                val active = item.id == currentId
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) PanelHi else Color.Transparent)
                        .clickable { onOpen(item.id) }
                        .padding(start = 10.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (active) {
                        Box(
                            Modifier
                                .size(6.dp)
                                .background(Accent, RoundedCornerShape(3.dp))
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    M3Text(
                        item.title,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (active) Text else TextDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (active) {
                        Box(
                            Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onDelete(item.id) },
                            contentAlignment = Alignment.Center
                        ) {
                            M3Text("×", color = TextDim, fontSize = 14.sp)
                        }
                    } else {
                        M3Text(
                            relativeTime(item.updatedAt),
                            modifier = Modifier.padding(start = 8.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextFaint,
                            maxLines = 1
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
        else -> (day / 30).toString() + " 个月前"
    }
}
