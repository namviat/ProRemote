package com.proremote.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.proremote.app.data.ButtonElement
import com.proremote.app.data.ButtonShape
import com.proremote.app.data.DPadDirection
import com.proremote.app.data.ElementKind
import com.proremote.app.data.RemoteButton
import com.proremote.app.ui.theme.SignalOrange
import kotlin.math.min

private enum class PadStyle { Solid, Ring, Cross }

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
    val shape = remoteButtonShape(button)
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
        elevation = (button.elevation.coerceIn(0.25f, 3f) * 8f).dp,
        bevelDepth = button.bevelDepth,
        glossy = button.glossy,
        onClick = primaryClick
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(button.cropInset.coerceIn(0f, 24f).dp)
                .clipToBounds()
        ) {
            when (button.shape) {
                ButtonShape.DPad -> DirectionalPadContent(
                    ink, editMode, muted, hapticsEnabled, onFire, PadStyle.Solid
                )
                ButtonShape.RingDPad -> DirectionalPadContent(
                    ink, editMode, muted, hapticsEnabled, onFire, PadStyle.Ring
                )
                ButtonShape.CrossDPad -> DirectionalPadContent(
                    ink, editMode, muted, hapticsEnabled, onFire, PadStyle.Cross
                )
                ButtonShape.VerticalRocker -> VerticalRockerContent(
                    button, ink, editMode, muted, hapticsEnabled, onFire
                )
                ButtonShape.HorizontalPill -> HorizontalPillContent(
                    button, ink, editMode, muted, hapticsEnabled, onFire
                )
                else -> StandardButtonContent(button, ink)
            }

            button.elements.forEach { element ->
                ButtonElementView(
                    element = element,
                    fallbackInk = ink,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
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
        val iconSize = (shortest * 0.34f).dp.coerceIn(14.dp, 40.dp)
        val wide = button.shape in setOf(
            ButtonShape.WideBar,
            ButtonShape.CapsulePill,
            ButtonShape.RoundedRectangle
        )
        val symbol = if (button.icon.isBlank()) null else remoteSymbol(button.icon)
        val hasLabel = button.label.isNotBlank() || button.secondaryLabel.isNotBlank()
        val textStyle = MaterialTheme.typography.labelSmall.copy(
            fontSize = button.textSize.sp,
            fontWeight = if (button.textBold) FontWeight.Bold else FontWeight.Normal,
            fontFamily = if (button.textMono) FontFamily.Monospace else FontFamily.SansSerif,
            color = ink
        )
        val labelBlock: @Composable () -> Unit = {
            LabelBlock(button, textStyle, ink)
        }

        when {
            button.icon == "text" -> labelBlock()
            symbol != null && hasLabel && wide -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                SymbolMark(
                    symbol = symbol,
                    glyph = symbol.glyph,
                    ink = ink,
                    size = iconSize.coerceAtMost(24.dp),
                    contentDescription = button.label
                )
                Spacer(Modifier.width(7.dp))
                labelBlock()
            }
            symbol != null && hasLabel -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                SymbolMark(
                    symbol = symbol,
                    glyph = symbol.glyph,
                    ink = ink,
                    size = iconSize,
                    contentDescription = button.label
                )
                Spacer(Modifier.height(3.dp))
                labelBlock()
            }
            symbol != null -> SymbolMark(
                symbol = symbol,
                glyph = symbol.glyph,
                ink = ink,
                size = iconSize,
                contentDescription = button.label
            )
            hasLabel -> labelBlock()
        }
    }
}

@Composable
fun ButtonElementView(
    element: ButtonElement,
    fallbackInk: Color,
    modifier: Modifier = Modifier
) {
    val color = element.color?.let { Color(it) } ?: fallbackInk
    Box(
        modifier = modifier
            .offset(x = element.x.dp, y = element.y.dp)
            .size(
                width = element.width.coerceIn(12f, 320f).dp,
                height = element.height.coerceIn(12f, 320f).dp
            )
            .rotate(element.rotation),
        contentAlignment = Alignment.Center
    ) {
        if (element.kind == ElementKind.Symbol) {
            val symbol = remoteSymbol(element.content)
            SymbolMark(
                symbol = symbol,
                glyph = symbol?.glyph,
                ink = color,
                size = (min(element.width, element.height) * 0.82f).dp,
                contentDescription = element.content
            )
        } else {
            Text(
                text = element.content,
                color = color,
                fontSize = element.textSize.coerceIn(5f, 48f).sp,
                fontWeight = if (element.bold) FontWeight.Bold else FontWeight.Normal,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LabelBlock(
    button: RemoteButton,
    textStyle: androidx.compose.ui.text.TextStyle,
    ink: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .offset(
                x = button.textOffsetX.coerceIn(-48f, 48f).dp,
                y = button.textOffsetY.coerceIn(-48f, 48f).dp
            )
            .rotate(button.textRotation)
    ) {
        Text(
            text = button.label,
            style = textStyle,
            color = ink,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (button.secondaryLabel.isNotBlank()) {
            Text(
                text = button.secondaryLabel,
                style = textStyle.copy(fontSize = (button.textSize * 0.82f).sp),
                color = ink.copy(alpha = 0.76f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SymbolMark(
    symbol: RemoteSymbol?,
    glyph: String?,
    ink: Color,
    size: androidx.compose.ui.unit.Dp,
    contentDescription: String
) {
    if (glyph != null) {
        Text(
            text = glyph,
            color = ink,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = (size.value * 0.9f).sp,
                fontWeight = FontWeight.Black
            )
        )
    } else {
        Icon(
            imageVector = symbol?.vector ?: remoteIcon("ok"),
            contentDescription = contentDescription,
            tint = ink,
            modifier = Modifier.size(size)
        )
    }
}

@Composable
private fun DirectionalPadContent(
    ink: Color,
    editMode: Boolean,
    muted: Boolean,
    hapticsEnabled: Boolean,
    onFire: (String) -> Unit,
    style: PadStyle
) {
    Box(Modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
        ) {
            val stroke = min(size.width, size.height) * 0.12f
            when (style) {
                PadStyle.Ring -> {
                    val arcSize = Size(size.width, size.height)
                    listOf(-135f, -45f, 45f, 135f).forEach { start ->
                        drawArc(
                            color = ink.copy(alpha = 0.09f),
                            startAngle = start,
                            sweepAngle = 72f,
                            useCenter = false,
                            topLeft = Offset.Zero,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                }
                PadStyle.Solid -> {
                    drawCircle(color = ink.copy(alpha = 0.055f), radius = size.minDimension * 0.48f)
                    drawLine(
                        color = ink.copy(alpha = 0.07f),
                        start = Offset(size.width / 2, size.height * 0.2f),
                        end = Offset(size.width / 2, size.height * 0.8f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = ink.copy(alpha = 0.07f),
                        start = Offset(size.width * 0.2f, size.height / 2),
                        end = Offset(size.width * 0.8f, size.height / 2),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                }
                PadStyle.Cross -> {
                    drawLine(
                        color = ink.copy(alpha = 0.08f),
                        start = Offset(size.width / 2, 0f),
                        end = Offset(size.width / 2, size.height),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = ink.copy(alpha = 0.08f),
                        start = Offset(0f, size.height / 2),
                        end = Offset(size.width, size.height / 2),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        DirectionHub(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.32f),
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
                style = MaterialTheme.typography.labelSmall
            )
        }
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
                enabled = !editMode,
                muted = muted,
                hapticsEnabled = hapticsEnabled,
                onClick = { onFire(DPadDirection.Down) }
            ) { DirectionIcon("down", ink) }
        }

        if (button.label.isNotBlank()) {
            Text(
                text = button.label,
                color = ink.copy(alpha = 0.8f),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.align(Alignment.Center)
            )
        }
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
                enabled = !editMode,
                muted = muted,
                hapticsEnabled = hapticsEnabled,
                onClick = { onFire(DPadDirection.Right) }
            ) { DirectionIcon("right", ink) }
        }

        if (button.label.isNotBlank()) {
            Text(
                text = button.label,
                color = ink.copy(alpha = 0.86f),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 34.dp)
            )
        }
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

fun remoteButtonShape(button: RemoteButton): Shape {
    when (button.shape) {
        ButtonShape.SculptedPlus, ButtonShape.CrossDPad -> return PlusShape()
        ButtonShape.Chevron -> return ChevronShape()
        ButtonShape.ArcSegment -> return ArcSegmentShape()
        else -> Unit
    }

    if (button.cornerRadii.size == 4) {
        return RoundedCornerShape(
            topStart = button.cornerRadii[0].coerceIn(0f, 96f).dp,
            topEnd = button.cornerRadii[1].coerceIn(0f, 96f).dp,
            bottomEnd = button.cornerRadii[2].coerceIn(0f, 96f).dp,
            bottomStart = button.cornerRadii[3].coerceIn(0f, 96f).dp
        )
    }

    return when (button.shape) {
        ButtonShape.Circle, ButtonShape.DPad, ButtonShape.RingDPad -> CircleShape
        ButtonShape.Squircle -> RoundedCornerShape(28.dp)
        ButtonShape.CapsulePill, ButtonShape.VerticalRocker, ButtonShape.HorizontalPill ->
            RoundedCornerShape(percent = 50)
        ButtonShape.WideBar -> RoundedCornerShape(18.dp)
        ButtonShape.RoundedRectangle -> RoundedCornerShape(20.dp)
        ButtonShape.SculptedPlus, ButtonShape.CrossDPad, ButtonShape.Chevron, ButtonShape.ArcSegment ->
            RoundedCornerShape(20.dp)
    }
}
