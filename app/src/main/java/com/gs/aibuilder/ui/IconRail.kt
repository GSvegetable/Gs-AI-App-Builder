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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gs.aibuilder.ui.theme.Cream
import com.gs.aibuilder.ui.theme.Gold
import com.gs.aibuilder.ui.theme.Ink
import com.gs.aibuilder.ui.theme.Moss

/** Claude App 那种最左侧的图标栏：新会话 / 历史 / 设置。 */
@Composable
fun IconRail(
    connected: Boolean,
    onNew: () -> Unit,
    onSessions: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .width(58.dp)
            .fillMaxHeight()
            .background(Ink)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RailButton("+", Gold, onNew)
        Spacer(Modifier.size(6.dp))
        RailButton("≡", Cream, onSessions)
        Spacer(Modifier.size(6.dp))
        RailButton("设", Cream, onSettings)
        Spacer(Modifier.weight(1f))
        Box(
            Modifier
                .size(12.dp)
                .background(if (connected) Moss else Gold, CircleShape)
        )
    }
}

@Composable
private fun RailButton(text: String, color: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
    Box(
        Modifier
            .size(38.dp)
            .background(if (color == Gold) Gold else androidx.compose.ui.graphics.Color(0xFF1A1A1A))
            .border(3.dp, if (color == Gold) Ink else Cream, RoundedCornerShape(10.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.material3.Text(
            text,
            color = if (color == Gold) Ink else Cream,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            fontSize = 17.sp
        )
    }
}