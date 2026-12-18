package com.proremote.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.proremote.app.feedback.TactileFeedback
import com.proremote.app.ui.theme.Cream
import com.proremote.app.ui.theme.Ink

internal val LocalTactileFeedback = staticCompositionLocalOf<TactileFeedback?> { null }

@Composable
fun ProvideTactileFeedback(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val feedback = remember { TactileFeedback(context) }
    DisposableEffect(feedback) {
        onDispose { feedback.dispose() }
    }
    CompositionLocalProvider(LocalTactileFeedback provides feedback, content = content)
}

@Composable
fun TactileSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    color: Color = Ink,
    muted: Boolean = false,
    hapticsEnabled: Boolean = true,
    enabled: Boolean = true,
    pressedScale: Float = 0.94f,
    elevation: Dp = 8.dp,
    bevelDepth: Float = 1f,
    glossy: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val feedback = LocalTactileFeedback.current
    var wasPressed by remember { mutableStateOf(false) }

    LaunchedEffect(pressed) {
        if (pressed) {
            feedback?.press(muted, hapticsEnabled)
        } else if (wasPressed) {
            feedback?.release(muted, hapticsEnabled)
        }
        wasPressed = pressed
    }

    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.42f,
            stiffness = 900f
        ),
        label = "tactile-scale"
    )
    val restingElevation = elevation.coerceIn(2.dp, 26.dp)
    val animatedElevation by animateDpAsState(
        targetValue = if (pressed) {
            (restingElevation * 0.24f).coerceAtLeast(1.dp)
        } else {
            restingElevation
        },
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 700f),
        label = "tactile-elevation"
    )
    val bevel = bevelDepth.coerceIn(0.25f, 2.5f)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = animatedElevation,
                shape = shape,
                clip = false,
                ambientColor = Color(0xFF2A2118).copy(alpha = 0.42f),
                spotColor = Color(0xFF2A2118).copy(alpha = 0.50f)
            )
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    listOf(
                        lerp(color, Color.White, 0.18f),
                        color,
                        lerp(color, Color.Black, 0.24f)
                    )
                ),
                shape = shape
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = (0.30f + bevel * 0.10f).coerceAtMost(0.55f)),
                        Color.White.copy(alpha = 0.05f),
                        Color.Black.copy(alpha = (0.22f + bevel * 0.10f).coerceAtMost(0.45f))
                    )
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled && onClick != null,
                onClick = { onClick?.invoke() }
            )
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.White.copy(alpha = if (glossy) 0.30f else 0.16f),
                        0.34f to Color.Transparent,
                        0.84f to Color.Black.copy(alpha = 0.07f),
                        1f to Color.Black.copy(alpha = if (glossy) 0.26f else 0.20f)
                    )
                )
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(2.dp)
                .border(
                    width = 0.75.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.16f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.10f)
                        )
                    ),
                    shape = shape
                )
        )
        content()
    }
}

fun Color.lighten(amount: Float): Color = lerp(this, Color.White, amount.coerceIn(0f, 1f))

fun Color.darken(amount: Float): Color = lerp(this, Color.Black, amount.coerceIn(0f, 1f))

fun Color.inkOn(): Color = if (luminance() > 0.42f) Ink else Cream

fun Offset.snapped(gridPx: Float): Offset {
    if (gridPx <= 0f) return this
    return Offset(
        x = (x / gridPx).toInt() * gridPx,
        y = (y / gridPx).toInt() * gridPx
    )
}
