package com.proremote.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.proremote.app.data.ButtonShape
import com.proremote.app.data.DPadDirection
import com.proremote.app.data.RemoteButton
import com.proremote.app.ui.theme.SignalOrange
import kotlin.math.min

@Composable
fun RemoteButtonView(
    button: RemoteButton,
    muted: Boolean,
    hapticsEnabled: Boolean,
    editMode: Boolean,
    selected: Boolean,
    onFire: (String) -> Unit,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = shapeFor(button.shape)
    val color = Color(button.color)
    val ink = Color(button.textColor)
    val primaryClick: () -> Unit = if (editMode) {
        onSelect
    } else {
        when (button.shape) {
            ButtonShape.VerticalRocker -> ({ onFire(DPadDirection.Up) })
            ButtonShape.HorizontalPill -> ({ onFire(DPadDirection.Left) })
            else -> ({ onFire(DPadDirection.Ok) })
        }
    }

    TactileSurface(
        modifier = modifier,
        shape = shape,
        color = color,
        muted = muted,
        hapticsEnabled = hapticsEnabled,
        onClick = primaryClick
    ) {
        when (button.shape) {
            ButtonShape.DPad -> DPadContent(button, ink, editMode, muted, hapticsEnabled, onFire)
            ButtonShape.VerticalRocker -> VerticalRockerContent(
                button, ink, editMode, muted, hapticsEnabled, onFire
            )
            ButtonShape.HorizontalPill -> HorizontalPillContent(
                button, ink, editMode, muted, hapticsEnabled, onFire
            )
            else -> StandardButtonContent(button, ink)
        }

        if (editMode && selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(SignalOrange)
            )
        }
    }
}

@Composable
private fun StandardButtonContent(button: RemoteButton, ink: Color) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        val shortest = min(maxWidth.value, maxHeight.value)
        val iconSize = (shortest * 0.34f).dp.coerceIn(16.dp, 38.dp)
        val wide = button.shape == ButtonShape.WideBar
        val showLabel = maxHeight > 52.dp

        if (button.icon == "text") {
            Text(
                text = button.label,
                color = ink,
                style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        } else if (wide) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = remoteIcon(button.icon),
                    contentDescription = button.label,
                    tint = ink,
                    modifier = Modifier.size(iconSize.coerceAtMost(24.dp))
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = button.label,
                    color = ink,
                    style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = remoteIcon(button.icon),
                    contentDescription = button.label,
                    tint = ink,
                    modifier = Modifier.size(iconSize)
                )
                if (showLabel) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = button.label,
                        color = ink.copy(alpha = 0.9f),
                        style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun BoxScope.DPadContent(
    button: RemoteButton,
    ink: Color,
    editMode: Boolean,
    muted: Boolean,
    hapticsEnabled: Boolean,
    onFire: (String) -> Unit
) {
    DirectionHub(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .fillMaxHeight(0.32f),
        label = "UP",
        enabled = !editMode,
        muted = muted,
        hapticsEnabled = hapticsEnabled,
        onClick = { onFire(DPadDirection.Up) }
    ) { DirectionIcon("up", ink) }

    DirectionHub(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .fillMaxHeight(0.32f),
        label = "DOWN",
        enabled = !editMode,
        muted = muted,
        hapticsEnabled = hapticsEnabled,
        onClick = { onFire(DPadDirection.Down) }
    ) { DirectionIcon("down", ink) }

    DirectionHub(
        modifier = Modifier
            .align(Alignment.CenterStart)
            .fillMaxHeight()
            .fillMaxWidth(0.32f),
        label = "LEFT",
        enabled = !editMode,
        muted = muted,
        hapticsEnabled = hapticsEnabled,
        onClick = { onFire(DPadDirection.Left) }
    ) { DirectionIcon("left", ink) }

    DirectionHub(
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .fillMaxHeight()
            .fillMaxWidth(0.32f),
        label = "RIGHT",
        enabled = !editMode,
        muted = muted,
        hapticsEnabled = hapticsEnabled,
        onClick = { onFire(DPadDirection.Right) }
    ) { DirectionIcon("right", ink) }

    Box(
        modifier = Modifier
            .align(Alignment.Center)
            .fillMaxSize(0.33f)
            .clip(CircleShape)
            .background(ink.copy(alpha = 0.10f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "OK",
            color = ink.copy(alpha = 0.85f),
            style = androidx.compose.material3.MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
private fun VerticalRockerContent(
    button: RemoteButton,
    ink: Color,
    editMode: Boolean,
    muted: Boolean,
    hapticsEnabled: Boolean,
    onFire: (String) -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            DirectionHub(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                label = "UP",
                enabled = !editMode,
                muted = muted,
                hapticsEnabled = hapticsEnabled,
                onClick = { onFire(DPadDirection.Up) }
            ) { DirectionIcon("up", ink) }

            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(ink.copy(alpha = 0.10f))
            )

            DirectionHub(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                label = "DOWN",
                enabled = !editMode,
                muted = muted,
                hapticsEnabled = hapticsEnabled,
                onClick = { onFire(DPadDirection.Down) }
            ) { DirectionIcon("down", ink) }
        }

        Text(
            text = button.label,
            color = ink.copy(alpha = 0.8f),
            style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

@Composable
private fun HorizontalPillContent(
    button: RemoteButton,
    ink: Color,
    editMode: Boolean,
    muted: Boolean,
    hapticsEnabled: Boolean,
    onFire: (String) -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxSize()) {
            DirectionHub(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(1f),
                label = "LEFT",
                enabled = !editMode,
                muted = muted,
                hapticsEnabled = hapticsEnabled,
                onClick = { onFire(DPadDirection.Left) }
            ) { DirectionIcon("left", ink) }

            Box(
                Modifier
                    .fillMaxHeight()
                    .width(1.dp)
                    .background(ink.copy(alpha = 0.10f))
            )

            DirectionHub(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(1f),
                label = "RIGHT",
                enabled = !editMode,
                muted = muted,
                hapticsEnabled = hapticsEnabled,
                onClick = { onFire(DPadDirection.Right) }
            ) { DirectionIcon("right", ink) }
        }

        Text(
            text = button.label,
            color = ink.copy(alpha = 0.86f),
            style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 34.dp)
        )
    }
}

@Composable
private fun DirectionIcon(direction: String, tint: Color) {
    Icon(
        imageVector = remoteIcon(direction),
        contentDescription = direction,
        tint = tint,
        modifier = Modifier.size(20.dp)
    )
}

@Composable
private fun DirectionHub(
    modifier: Modifier,
    label: String,
    enabled: Boolean,
    muted: Boolean,
    hapticsEnabled: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    if (!enabled) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) { content() }
        return
    }

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val feedback = LocalTactileFeedback.current
    var wasPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = 900f),
        label = "hub-scale"
    )

    LaunchedEffect(pressed) {
        if (pressed) {
            feedback?.press(muted, hapticsEnabled)
        } else if (wasPressed) {
            feedback?.release(muted, hapticsEnabled)
        }
        wasPressed = pressed
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

private fun shapeFor(shape: ButtonShape): Shape = when (shape) {
    ButtonShape.Circle, ButtonShape.DPad -> CircleShape
    ButtonShape.Squircle -> RoundedCornerShape(28.dp)
    ButtonShape.VerticalRocker, ButtonShape.HorizontalPill -> RoundedCornerShape(percent = 50)
    ButtonShape.WideBar -> RoundedCornerShape(18.dp)
}
