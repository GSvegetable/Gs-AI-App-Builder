package com.gs.aibuilder.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gs.aibuilder.ui.theme.Accent
import com.gs.aibuilder.ui.theme.AccentSoft
import com.gs.aibuilder.ui.theme.Hair
import com.gs.aibuilder.ui.theme.IconBox
import com.gs.aibuilder.ui.theme.IconBubble
import com.gs.aibuilder.ui.theme.IconPlus
import com.gs.aibuilder.ui.theme.IconSliders
import com.gs.aibuilder.ui.theme.Ink
import com.gs.aibuilder.ui.theme.InkDeep
import com.gs.aibuilder.ui.theme.PanelHi
import com.gs.aibuilder.ui.theme.Sage
import com.gs.aibuilder.ui.theme.Text
import com.gs.aibuilder.ui.theme.TextFaint

/**
 * 最左边的图标栏，参照 Claude App：新会话是大白圆，其余是描边图标，底下一个头像圈。
 *
 * - 当前所在的入口会亮成陶土色（sessionsActive / spaceActive）
 * - 头像右下角的小点表示模型有没有接上（苔绿 = 已接，灰 = 没接）
 */
@Composable
fun IconRail(
    connected: Boolean,
    onNew: () -> Unit,
    onSessions: () -> Unit,
    onSpace: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
    sessionsActive: Boolean = false,
    spaceActive: Boolean = false
) {
    Column(
        modifier
            .width(64.dp)
            .fillMaxHeight()
            .background(Ink)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // 新会话：白底黑加号，Claude 里最显眼的那颗
        Box(
            Modifier
                .size(44.dp)
                .background(Color(0xFFF2EFE9), CircleShape)
                .clickable { onNew() },
            contentAlignment = Alignment.Center
        ) {
            IconPlus(Modifier.size(20.dp), color = InkDeep)
        }
        Spacer(Modifier.size(14.dp))
        RailIcon(active = sessionsActive, onClick = onSessions) { tint ->
            IconBubble(Modifier.size(19.dp), color = tint)
        }
        Spacer(Modifier.size(8.dp))
        RailIcon(active = spaceActive, onClick = onSpace) { tint ->
            IconBox(Modifier.size(19.dp), color = tint)
        }
        Spacer(Modifier.size(8.dp))
        RailIcon(active = false, onClick = onSettings) { tint ->
            IconSliders(Modifier.size(19.dp), color = tint)
        }
        Spacer(Modifier.weight(1f))
        // 头像：陶土色圆圈 + 名字首字，右下角是模型连接状态
        Box(Modifier.size(42.dp)) {
            Box(
                Modifier
                    .size(38.dp)
                    .align(Alignment.Center)
                    .background(Accent, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.Text(
                    "宫",
                    color = Color(0xFF231512),
                    fontSize = 16.sp
                )
            }
            Box(
                Modifier
                    .size(14.dp)
                    .align(Alignment.BottomEnd)
                    .background(Ink, CircleShape)
                    .padding(2.5.dp)
                    .background(if (connected) Sage else TextFaint, CircleShape)
            )
        }
    }
}

@Composable
private fun RailIcon(
    active: Boolean,
    onClick: () -> Unit,
    content: @Composable (Color) -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier
            .size(38.dp)
            .background(if (active) AccentSoft else PanelHi, shape)
            .border(1.dp, if (active) Accent else Hair, shape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        content(if (active) Accent else Text)
    }
}
