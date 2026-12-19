package com.proremote.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.safeContent
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.proremote.app.ui.theme.Ink
import com.proremote.app.ui.theme.PaperLight
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * A tactile bottom sheet whose height is fixed to the viewport and whose
 * vertical position is owned exclusively by the user's drag.
 *
 * Unlike Material's [androidx.compose.material3.ModalBottomSheet], the sheet
 * never re-anchors when its content changes height. Tabs, keyboard focus,
 * capture toggles and any other content mutation leave the sheet exactly where
 * the user parked it.
 *
 * The content lambda receives the modifier that must be applied to the drag
 * handle and/or header row. Everything else stays scrollable and inert.
 */
@Composable
fun TactileBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetColor: Color = PaperLight,
    scrimColor: Color = Ink.copy(alpha = 0.42f),
    initialVisibleFraction: Float = 0.74f,
    content: @Composable (dragModifier: Modifier) -> Unit
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val statusBarPx = with(density) {
        WindowInsets.statusBars.getTop(this).toFloat()
    }

    var entered by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    var snapJob by remember { mutableStateOf<Job?>(null) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val fullHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val sheetHeightPx = (fullHeightPx - statusBarPx).coerceAtLeast(1f)
        val maxOffset = sheetHeightPx * 0.5f
        val heightState = rememberUpdatedState(sheetHeightPx)
        val offsetState = remember { mutableFloatStateOf(sheetHeightPx) }

        val anchors = remember(sheetHeightPx) {
            listOf(0f, sheetHeightPx * 0.25f, maxOffset)
        }
        val initialOffset = remember(sheetHeightPx, initialVisibleFraction) {
            (sheetHeightPx * (1f - initialVisibleFraction.coerceIn(0.35f, 0.92f)))
                .coerceIn(0f, maxOffset)
        }

        fun animateOffsetTo(target: Float) {
            snapJob?.cancel()
            snapJob = scope.launch {
                animate(
                    initialValue = offsetState.floatValue,
                    targetValue = target,
                    animationSpec = spring(
                        dampingRatio = 0.92f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) { value, _ -> offsetState.floatValue = value }
            }
        }

        fun requestDismiss() {
            if (closing) return
            closing = true
            snapJob?.cancel()
            snapJob = scope.launch {
                animate(
                    initialValue = offsetState.floatValue,
                    targetValue = heightState.value,
                    animationSpec = tween(
                        durationMillis = 220,
                        easing = FastOutLinearInEasing
                    )
                ) { value, _ -> offsetState.floatValue = value }
                onDismissRequest()
            }
        }

        BackHandler(enabled = !closing) { requestDismiss() }

        LaunchedEffect(sheetHeightPx) {
            if (!entered) {
                entered = true
                offsetState.floatValue = sheetHeightPx
                animateOffsetTo(initialOffset)
            } else if (!closing) {
                // Never cancel an in-flight intro/snap animation: just keep
                // the current offset inside the new height bounds.
                offsetState.floatValue = offsetState.floatValue.coerceIn(0f, sheetHeightPx)
            }
        }

        val dragState = rememberDraggableState { delta ->
            if (closing) return@rememberDraggableState
            snapJob?.cancel()
            offsetState.floatValue =
                (offsetState.floatValue + delta).coerceIn(0f, heightState.value)
        }

        val dragModifier = Modifier.draggable(
            orientation = Orientation.Vertical,
            state = dragState,
            enabled = !closing,
            onDragStarted = {
                snapJob?.cancel()
            },
            onDragStopped = { velocity ->
                if (closing) return@draggable
                val height = heightState.value
                val dismissCut = height * 0.62f
                val current = offsetState.floatValue
                val target = when {
                    velocity > 1_600f -> anchors.firstOrNull { it > current } ?: height
                    velocity < -1_600f -> anchors.lastOrNull { it < current } ?: 0f
                    else -> anchors.minByOrNull { abs(it - current) } ?: 0f
                }
                val flingDismiss = target >= height - 0.01f ||
                    (velocity > 2_600f && current > height * 0.42f)
                if (current > dismissCut || flingDismiss) {
                    requestDismiss()
                } else {
                    animateOffsetTo(target)
                }
            }
        )

        // Scrim fades with the sheet position without forcing recomposition.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = ((heightState.value - offsetState.floatValue) / heightState.value)
                        .coerceIn(0f, 1f)
                }
                .background(scrimColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { requestDismiss() }
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(with(density) { sheetHeightPx.toDp() })
                .offset { IntOffset(0, statusBarPx.roundToInt()) }
                .graphicsLayer {
                    translationY = offsetState.floatValue
                }
                .shadow(
                    elevation = 28.dp,
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    clip = false
                )
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(sheetColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.safeContent.only(WindowInsetsSides.Bottom)
                    )
            ) {
                content(dragModifier)
            }
        }
    }
}
