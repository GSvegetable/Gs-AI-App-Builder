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
 * 视觉基调：冷调深蓝。
 *
 * - 底色是接近黑的冷灰，面板比底色亮一档，层次靠 1px 发丝线和留白拉开；
 * - 强调色是低饱和的深靛蓝（Accent），负责填充和选中态；
 * - 暗底上需要「看得见」的地方用冷光蓝（AccentGlow）描边，不用高饱和亮蓝；
 * - 不做渐变、不做玻璃拟态、不堆彩色徽章，一个屏幕只有一个强调色。
 */
val Ink = Color(0xFF14181F)
val InkDeep = Color(0xFF0C0F14)
val Panel = Color(0xFF181D25)
val PanelHi = Color(0xFF222833)
val Hair = Color(0xFF2C3441)
val Text = Color(0xFFE6EAF1)
val TextDim = Color(0xFF98A1AE)
val TextFaint = Color(0xFF6A7382)
val Accent = Color(0xFF3C5A96)
val AccentSoft = Color(0xFF1B2439)
val AccentGlow = Color(0xFF87A9DD)
val Sage = Color(0xFF6E9B8C)
val Clay = Color(0xFFA15C66)

/** AI 空间底色：比对话区更暗更冷，像一块摊开的桌布。 */
val CanvasBase = Color(0xFF0E1219)
val CanvasGlow = Color(0xFF151D2B)

/** 点阵网格的一颗点。 */
val Dot = Color(0xFF2B3442)

private val StudioScheme = darkColorScheme(
    primary = Accent,
    onPrimary = Color(0xFFEAF0FA),
    primaryContainer = AccentSoft,
    onPrimaryContainer = AccentGlow,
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

private val StudioType = Typography(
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
fun StudioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = StudioScheme,
        typography = StudioType,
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
 * 面板外壳：圆角卡片 + 1px 发丝线，一块块浮起来的层次。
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
