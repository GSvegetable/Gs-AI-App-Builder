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
import com.gs.aibuilder.ui.theme.Hair
import com.gs.aibuilder.ui.theme.IconBox
import com.gs.aibuilder.ui.theme.IconBubble
import com.gs.aibuilder.ui.theme.IconSliders
import com.gs.aibuilder.ui.theme.IconPlus
import com.gs.aibuilder.ui.theme.Ink
import com.gs.aibuilder.ui.theme.InkDeep
import com.gs.aibuilder.ui.theme.PanelHi
import com.gs.aibuilder.ui.theme.Text

/**
 * 最左边的图标栏，参照 Claude App：新会话是大白圆，其余是描边图标，底下一个头像圈。
 */
@Composable
fun IconRail(
    connected: Boolean,
    onNew: () -> Unit,
    onSessions: () -> Unit,
    onSpace: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier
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
        RailIcon(content = { IconBubble(Modifier.size(19.dp), color = Text) }, onClick = onSessions)
        Spacer(Modifier.size(8.dp))
        RailIcon(content = { IconBox(Modifier.size(19.dp), color = Text) }, onClick = onSpace)
        Spacer(Modifier.size(8.dp))
        RailIcon(content = { IconSliders(Modifier.size(19.dp), color = Text) }, onClick = onSettings)
        Spacer(Modifier.weight(1f))
        // 头像：陶土色圆圈 + 名字首字
        Box(
            Modifier
                .size(38.dp)
                .background(Accent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.material3.Text(
                "宫",
                color = Color(0xFF231512),
                fontSize = 16.sp
            )
        }
    }
}

@Composable
private fun RailIcon(content: @Composable () -> Unit, onClick: () -> Unit) {
    Box(
        Modifier
            .size(38.dp)
            .background(PanelHi, RoundedCornerShape(12.dp))
            .border(1.dp, Hair, RoundedCornerShape(12.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
