package com.gs.aibuilder.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Ink = Color(0xFF080808)
val Cream = Color(0xFFF4ECD9)
val CreamHi = Color(0xFFFCF6E6)
val Sand = Color(0xFFEFE4C8)
val Gold = Color(0xFFF4BD3C)
val GoldHi = Color(0xFFFFD36A)
val Moss = Color(0xFF5C7A54)
val Brick = Color(0xFFB5402A)
val Sky = Color(0xFF6FA8C7)
val Brown = Color(0xFF211D15)
val Dim = Color(0xFF8A7B5C)

private val PixelScheme = lightColorScheme(
    primary = Gold,
    onPrimary = Ink,
    primaryContainer = GoldHi,
    onPrimaryContainer = Ink,
    secondary = Moss,
    onSecondary = CreamHi,
    background = Cream,
    onBackground = Brown,
    surface = CreamHi,
    onSurface = Brown,
    surfaceVariant = Sand,
    onSurfaceVariant = Brown,
    error = Brick,
    onError = CreamHi,
    outline = Ink
)

private val PixelType = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black,
        fontSize = 18.sp, lineHeight = 22.sp, letterSpacing = 1.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black,
        fontSize = 14.sp, lineHeight = 18.sp, letterSpacing = 0.6.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium,
        fontSize = 13.sp, lineHeight = 19.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium,
        fontSize = 11.sp, lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black,
        fontSize = 9.sp, lineHeight = 12.sp, letterSpacing = 1.4.sp
    )
)

@Composable
fun PixelTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PixelScheme,
        typography = PixelType,
        content = content
    )
}

@Composable
fun PixelSurface(
    modifier: Modifier = Modifier,
    bg: Color = CreamHi,
    borderColor: Color = Ink,
    borderWidth: Dp = 3.dp,
    shadow: Boolean = true,
    dashed: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier.drawBehind {
            val bw = borderWidth.toPx()
            val r = 3.dp.toPx()
            if (shadow) {
                drawRoundRect(
                    color = Ink,
                    topLeft = Offset(3.dp.toPx(), 4.dp.toPx()),
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(r)
                )
            }
            drawRoundRect(color = bg, size = size, cornerRadius = CornerRadius(r))
            drawRoundRect(
                color = borderColor,
                size = size,
                cornerRadius = CornerRadius(r),
                style = if (dashed) {
                    Stroke(width = bw, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
                } else {
                    Stroke(width = bw)
                }
            )
        }
    ) {
        content()
    }
}

@Composable
fun Kicker(text: String, color: Color = Dim) {
    androidx.compose.material3.Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = color
    )
}
