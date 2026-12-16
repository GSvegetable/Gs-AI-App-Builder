package com.gs.aibuilder.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gs.aibuilder.ui.theme.AccentGlow
import com.gs.aibuilder.ui.theme.TextDim

/**
 * 统一的线条图标按钮。
 *
 * 反馈不靠水波纹，靠两件事：按下时轻微缩一下（带阻尼的回弹），
 * 同时描边和图标颜色往冷光蓝上走一档。手感统一，也不用系统图标那套。
 */
@Composable
fun LineIconButton(
    icon: @Composable (Color) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 34.dp,
    enabled: Boolean = true,
    active: Boolean = false,
    tint: Color = TextDim,
    activeTint: Color = AccentGlow,
    background: Color = Color.Transparent,
    borderColor: Color = Color.Transparent,
    shape: Shape = RoundedCornerShape(11.dp),
    tag: String? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.88f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "pressScale"
    )
    val lit = when {
        !enabled -> false
        pressed -> true
        else -> active
    }
    Box(
        modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(background, shape)
            .border(
                1.dp,
                if (pressed && enabled) activeTint.copy(alpha = 0.55f) else borderColor,
                shape
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .then(
                if (tag != null) {
                    Modifier.testTag(tag)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        icon(if (enabled) (if (lit) activeTint else tint) else tint.copy(alpha = 0.35f))
    }
}
