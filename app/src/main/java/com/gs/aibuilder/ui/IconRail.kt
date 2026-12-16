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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.gs.aibuilder.ui.theme.Accent
import com.gs.aibuilder.ui.theme.AccentSoft
import com.gs.aibuilder.ui.theme.Hair
import com.gs.aibuilder.ui.theme.IconHistory
import com.gs.aibuilder.ui.theme.IconSliders
import com.gs.aibuilder.ui.theme.IconWorkspace
import com.gs.aibuilder.ui.theme.Ink
import com.gs.aibuilder.ui.theme.PanelHi
import com.gs.aibuilder.ui.theme.Text
import com.gs.aibuilder.ui.theme.TextFaint

/** 精简侧栏：历史对话、AI 空间、设置；不再放新建按钮和底部头像。 */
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
        modifier.width(64.dp).fillMaxHeight().background(Ink).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        RailIcon(active = sessionsActive, onClick = onSessions) { tint ->
            IconHistory(Modifier.size(21.dp), color = tint)
        }
        Spacer(Modifier.size(10.dp))
        RailIcon(active = spaceActive, onClick = onSpace) { tint ->
            IconWorkspace(Modifier.size(21.dp), color = tint)
        }
        Spacer(Modifier.size(10.dp))
        RailIcon(active = false, onClick = onSettings) { tint ->
            IconSliders(Modifier.size(20.dp), color = tint)
        }
        Spacer(Modifier.weight(1f))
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
        Modifier.size(40.dp)
            .background(if (active) AccentSoft else PanelHi, shape)
            .border(1.dp, if (active) Accent else Hair, shape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        content(if (active) Accent else Text)
    }
}
