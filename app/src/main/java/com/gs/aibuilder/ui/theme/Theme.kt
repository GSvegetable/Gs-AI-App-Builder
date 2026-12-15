package com.gs.aibuilder.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 视觉基调照 Claude App 走：暖调深灰底 + 1px 发丝线 + 一个陶土色强调色。
 * 不用渐变、不用玻璃拟态，层次靠留白和细线拉开。
 */
val Ink = Color(0xFF1B1A19)
val InkDeep = Color(0xFF141312)
val Panel = Color(0xFF232220)
val PanelHi = Color(0xFF2C2B28)
val Hair = Color(0xFF3C3A36)
val Text = Color(0xFFEDE9E3)
val TextDim = Color(0xFF9A958D)
val TextFaint = Color(0xFF6E6A64)
val Accent = Color(0xFFD97757)
val AccentSoft = Color(0xFF3A2A23)
val Sage = Color(0xFF8A9A7B)
val Clay = Color(0xFFB0745C)

private val ClaudeScheme = darkColorScheme(
    primary = Accent,
    onPrimary = InkDeep,
    primaryContainer = AccentSoft,
    onPrimaryContainer = Text,
    secondary = Sage,
    onSecondary = InkDeep,
    background = Ink,
    onBackground = Text,
    surface = Panel,
    onSurface = Text,
    surfaceVariant = PanelHi,
    onSurfaceVariant = TextDim,
    error = Clay,
    onError = InkDeep,
    outline = Hair
)

private val ClaudeType = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp, lineHeight = 25.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp, lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal,
        fontSize = 14.sp, lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal,
        fontSize = 13.sp, lineHeight = 19.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal,
        fontSize = 11.5.sp, lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium,
        fontSize = 10.sp, lineHeight = 13.sp, letterSpacing = 1.1.sp
    )
)

@Composable
fun ClaudeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ClaudeScheme,
        typography = ClaudeType,
        content = content
    )
}

/**
 * 面板底：1px 发丝线描边 + 圆角，靠细线而不是阴影分层。
 */
@Composable
fun PanelBox(
    modifier: Modifier = Modifier,
    bg: Color = Panel,
    borderColor: Color = Hair,
    borderWidth: Dp = 1.dp,
    radius: Dp = 14.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier
            .background(bg, RoundedCornerShape(radius))
            .border(borderWidth, borderColor, RoundedCornerShape(radius))
    ) {
        content()
    }
}

/**
 * 面板外壳：圆角卡片 + 1px 发丝线，Claude 那种「一块块浮起来」的层次。
 */
@Composable
fun PanelShell(
    modifier: Modifier = Modifier,
    radius: Dp = 16.dp,
    bg: Color = Panel,
    borderColor: Color = Hair,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier
            .clip(RoundedCornerShape(radius))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(radius))
    ) {
        content()
    }
}

/** 小标签：字距拉开、颜色压暗，只做层级提示，不抢眼。 */
@Composable
fun Kicker(text: String, color: Color = TextFaint) {
    androidx.compose.material3.Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = color
    )
}
