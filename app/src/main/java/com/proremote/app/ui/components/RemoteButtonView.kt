package com.proremote.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.proremote.app.data.ButtonElement
import com.proremote.app.data.ButtonShape
import com.proremote.app.data.ButtonZone
import com.proremote.app.data.ElementKind
import com.proremote.app.data.RemoteButton
import com.proremote.app.data.ZoneConfig
import com.proremote.app.data.directionKey
import com.proremote.app.data.isMultiZone
import com.proremote.app.data.zoneLayout
import com.proremote.app.ui.theme.SignalOrange
import kotlin.math.min
import kotlinx.coroutines.delay

private enum class PadStyle { Solid, Ring, Cross }

/**
 * Live, draw-phase-only visual state for an inner element that is currently
 * being dragged/resized/rotated in Studio. Values are absolute visual values
 * (dp / degrees); the draw layer derives its deltas against the persisted
 * [ButtonElement], so once the committed model catches up the deltas collapse
 * to identity with no flash.
 */
data class LiveElementTransform(
    val id: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val rotation: Float
)

/**
 * Resolves a pointer position to a [ButtonZone].
 *
 * Offsets arrive in the button's local coordinate space: Compose applies the
 * inverse of the button's rotation transform during hit-testing, so the math
 * here is already rotation-aware even though it works on unrotated offsets.
 */
fun resolveButtonZone(
    position: Offset,
    size: Size,
    shape: ButtonShape,
    centerRadiusRatio: Float = 0.34f
): ButtonZone? {
    if (size.width <= 0f || size.height <= 0f) return null
    val cx = size.width / 2f
    val cy = size.height / 2f
    val dx = position.x - cx
    val dy = position.y - cy
    return when (shape) {
        ButtonShape.VerticalRocker ->
            if (position.y < cy) ButtonZone.UP else ButtonZone.DOWN
        ButtonShape.HorizontalPill ->
            if (position.x < cx) ButtonZone.LEFT else ButtonZone.RIGHT
        ButtonShape.DPad, ButtonShape.RingDPad, ButtonShape.CrossDPad, ButtonShape.SculptedPlus -> {
            val nx = dx / cx
            val ny = dy / cy
            val radius = kotlin.math.hypot(nx, ny)
            if (radius <= centerRadiusRatio) {
                ButtonZone.CENTER
            } else {
                val angle = Math.toDegrees(kotlin.math.atan2(dy, dx).toDouble()).toFloat()
                when {
                    angle in -135f..-45f -> ButtonZone.UP
                    angle in -45f..45f -> ButtonZone.RIGHT
                    angle in 45f..135f -> ButtonZone.DOWN
                    else -> ButtonZone.LEFT
                }
            }
        }
        else -> ButtonZone.CENTER
    }
}

@Composable
fun RemoteButtonView(
    button: RemoteButton,
    muted: Boolean,
    hapticsEnabled: Boolean,
    editMode: Boolean,
    selected: Boolean,
    onFire: (String) -> Unit,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    onFireRepeat: ((String) -> Unit)? = null,
    zoneSelectionMode: Boolean = false,
    onZoneSelected: (ButtonZone) -> Unit = {},
    highlightedZone: ButtonZone? = null,
    liveElement: State<LiveElementTransform?>? = null
) {
    val shape = remoteButtonShape(button)
    val color = Color(button.color)
    val ink = Color(button.textColor)
    val zones = button.shape.zoneLayout
    val multiZone = zones.size > 1
    var pressedZone by remember(button.id) { mutableStateOf<ButtonZone?>(null) }
    val feedback = LocalTactileFeedback.current
    val zoneInteractive = multiZone && (zoneSelectionMode || !editMode)

    val tiltX by animateFloatAsState(
        targetValue = when (pressedZone) {
            ButtonZone.UP -> 7f
            ButtonZone.DOWN -> -7f
            else -> 0f
        },
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 800f),
        label = "zone-tilt-x"
    )
    val tiltY by animateFloatAsState(
        targetValue = when (pressedZone) {
            ButtonZone.LEFT -> -7f
            ButtonZone.RIGHT -> 7f
            else -> 0f
        },
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 800f),
        label = "zone-tilt-y"
    )

    val zoneGesture = if (zoneInteractive) {
        Modifier.pointerInput(button.id, button.shape, zoneSelectionMode) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                down.consume()
                var zone = resolveButtonZone(down.position, Size(size.width.toFloat(), size.height.toFloat()), button.shape)

                fun press(next: ButtonZone?) {
                    pressedZone = next
                    if (next == null) return
                    feedback?.press(muted, hapticsEnabled)
                    if (zoneSelectionMode) {
                        onZoneSelected(next)
                    } else {
                        onFire(next.directionKey)
                    }
                }

                press(zone)
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    change.consume()
                    if (!change.pressed) break
                    val next = resolveButtonZone(change.position, Size(size.width.toFloat(), size.height.toFloat()), button.shape)
                    if (next != zone) {
                        feedback?.release(muted, hapticsEnabled)
                        zone = next
                        press(zone)
                    }
                }
                if (zone != null) feedback?.release(muted, hapticsEnabled)
                pressedZone = null
            }
        }
    } else {
        Modifier
    }

    LaunchedEffect(pressedZone, zoneSelectionMode) {
        val zone = pressedZone ?: return@LaunchedEffect
        if (zoneSelectionMode || !zone.isDirectional) return@LaunchedEffect
        delay(420)
        while (true) {
            val repeat = onFireRepeat
            if (repeat != null) repeat(zone.directionKey) else onFire(zone.directionKey)
            delay(120)
        }
    }

    val primaryClick: (() -> Unit)? = when {
        editMode -> onSelect
        multiZone -> null
        else -> {
            val zone = zones.firstOrNull() ?: ButtonZone.CENTER
            { onFire(zone.directionKey) }
        }
    }

    TactileSurface(
        modifier = modifier
            .graphicsLayer {
                rotationX = tiltX
                rotationY = tiltY
                cameraDistance = 14f * density
            }
            .then(zoneGesture),
        shape = shape,
        color = color,
        muted = muted,
        hapticsEnabled = hapticsEnabled,
        elevation = (button.elevation.coerceIn(0.25f, 3f) * 8f).dp,
        bevelDepth = button.bevelDepth,
        glossy = button.glossy,
        pressedScale = if (multiZone) 1f else 0.94f,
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
                    button, ink, pressedZone, PadStyle.Solid
                )
                ButtonShape.RingDPad -> DirectionalPadContent(
                    button, ink, pressedZone, PadStyle.Ring
                )
                ButtonShape.CrossDPad -> DirectionalPadContent(
                    button, ink, pressedZone, PadStyle.Cross
                )
                ButtonShape.SculptedPlus -> DirectionalPadContent(
                    button, ink, pressedZone, PadStyle.Cross
                )
                ButtonShape.VerticalRocker -> RockerContent(
                    button, ink, pressedZone, vertical = true
                )
                ButtonShape.HorizontalPill -> RockerContent(
                    button, ink, pressedZone, vertical = false
                )
                else -> StandardButtonContent(button, ink)
            }

            if (pressedZone != null) {
                pressedZone?.let { ZonePressOverlay(zone = it) }
            }
            if (highlightedZone != null && multiZone) {
                ZoneSelectionOutline(zone = highlightedZone)
            }

            if (!button.shape.isMultiZone) {
                button.elements.forEach { element ->
                    ButtonElementView(
                        element = element,
                        fallbackInk = ink,
                        liveTransform = liveElement,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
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
    val center = button.zones[ButtonZone.CENTER]
    val label = center?.label ?: button.label
    val icon = center?.symbol ?: button.icon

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
        val symbol = if (icon.isBlank()) null else remoteSymbol(icon)
        val hasLabel = label.isNotBlank() || button.secondaryLabel.isNotBlank()
        val textStyle = MaterialTheme.typography.labelSmall.copy(
            fontSize = button.textSize.sp,
            fontWeight = if (button.textBold) FontWeight.Bold else FontWeight.Normal,
            fontFamily = if (button.textMono) FontFamily.Monospace else FontFamily.SansSerif,
            color = ink
        )
        val labelBlock: @Composable () -> Unit = {
            LabelBlock(button.copy(label = label), textStyle, ink)
        }

        when {
            icon == "text" -> labelBlock()
            symbol != null && hasLabel && wide -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                SymbolMark(
                    symbol = symbol,
                    glyph = symbol.glyph,
                    ink = ink,
                    size = iconSize.coerceAtMost(24.dp),
                    contentDescription = label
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
                    contentDescription = label
                )
                Spacer(Modifier.height(3.dp))
                labelBlock()
            }
            symbol != null -> SymbolMark(
                symbol = symbol,
                glyph = symbol.glyph,
                ink = ink,
                size = iconSize,
                contentDescription = label
            )
            hasLabel -> labelBlock()
        }
    }
}

@Composable
fun ButtonElementView(
    element: ButtonElement,
    fallbackInk: Color,
    modifier: Modifier = Modifier,
    liveTransform: State<LiveElementTransform?>? = null
) {
    val color = element.color?.let { Color(it) } ?: fallbackInk
    Box(
        modifier = modifier
            .offset(x = element.x.dp, y = element.y.dp)
            .size(
                width = element.width.coerceIn(12f, 320f).dp,
                height = element.height.coerceIn(12f, 320f).dp
            )
            .rotate(element.rotation)
            .graphicsLayer {
                val live = liveTransform?.value
                if (live != null && live.id == element.id) {
                    translationX = (live.x - element.x) * density
                    translationY = (live.y - element.y) * density
                    scaleX = if (element.width > 0f) live.width / element.width else 1f
                    scaleY = if (element.height > 0f) live.height / element.height else 1f
                    rotationZ = live.rotation - element.rotation
                }
            },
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
    button: RemoteButton,
    ink: Color,
    pressedZone: ButtonZone?,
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

        ZoneMark(
            button = button,
            zone = ButtonZone.UP,
            ink = ink,
            pressedZone = pressedZone,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.32f)
        )
        ZoneMark(
            button = button,
            zone = ButtonZone.DOWN,
            ink = ink,
            pressedZone = pressedZone,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.32f)
        )
        ZoneMark(
            button = button,
            zone = ButtonZone.LEFT,
            ink = ink,
            pressedZone = pressedZone,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .fillMaxWidth(0.32f)
        )
        ZoneMark(
            button = button,
            zone = ButtonZone.RIGHT,
            ink = ink,
            pressedZone = pressedZone,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .fillMaxWidth(0.32f)
        )

        CenterCap(
            button = button,
            ink = ink,
            pressedZone = pressedZone,
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxSize(0.33f)
        )
    }
}

@Composable
private fun RockerContent(
    button: RemoteButton,
    ink: Color,
    pressedZone: ButtonZone?,
    vertical: Boolean
) {
    Box(Modifier.fillMaxSize()) {
        if (vertical) {
            Column(Modifier.fillMaxSize()) {
                ZoneMark(
                    button = button,
                    zone = ButtonZone.UP,
                    ink = ink,
                    pressedZone = pressedZone,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(ink.copy(alpha = 0.10f))
                )
                ZoneMark(
                    button = button,
                    zone = ButtonZone.DOWN,
                    ink = ink,
                    pressedZone = pressedZone,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        } else {
            Row(Modifier.fillMaxSize()) {
                ZoneMark(
                    button = button,
                    zone = ButtonZone.LEFT,
                    ink = ink,
                    pressedZone = pressedZone,
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(1f)
                )
                Box(
                    Modifier
                        .fillMaxHeight()
                        .width(1.dp)
                        .background(ink.copy(alpha = 0.10f))
                )
                ZoneMark(
                    button = button,
                    zone = ButtonZone.RIGHT,
                    ink = ink,
                    pressedZone = pressedZone,
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ZoneMark(
    button: RemoteButton,
    zone: ButtonZone,
    ink: Color,
    pressedZone: ButtonZone?,
    modifier: Modifier = Modifier
) {
    val config = button.zones[zone]
    val pressed = pressedZone == zone
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.82f else 1f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = 900f),
        label = "zone-scale-${zone.name}"
    )
    Box(
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        contentAlignment = Alignment.Center
    ) {
        ZoneMarkContent(config, ink, button.textSize)
    }
}

@Composable
private fun ZoneMarkContent(config: ZoneConfig?, ink: Color, baseTextSize: Float) {
    val label = config?.label
    val symbol = config?.symbol
    val tint = config?.color?.let { Color(it) } ?: ink.copy(alpha = 0.86f)
    val markSize = (config?.textSize ?: baseTextSize).coerceIn(5f, 48f)
    when {
        !label.isNullOrBlank() -> Text(
            text = label,
            color = tint,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = markSize.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        !symbol.isNullOrBlank() -> {
            val resolved = remoteSymbol(symbol)
            SymbolMark(
                symbol = resolved,
                glyph = resolved?.glyph,
                ink = tint,
                size = markSize.dp,
                contentDescription = symbol
            )
        }
    }
}

@Composable
private fun CenterCap(
    button: RemoteButton,
    ink: Color,
    pressedZone: ButtonZone?,
    modifier: Modifier = Modifier
) {
    val config = button.zones[ButtonZone.CENTER]
    val pressed = pressedZone == ButtonZone.CENTER
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.78f else 1f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = 900f),
        label = "center-cap-scale"
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(ink.copy(alpha = if (pressed) 0.18f else 0.10f)),
        contentAlignment = Alignment.Center
    ) {
        ZoneMarkContent(config, ink, button.textSize)
    }
}

@Composable
private fun ZonePressOverlay(zone: ButtonZone) {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val white = Color.White
        when (zone) {
            ButtonZone.UP -> drawRect(
                brush = Brush.verticalGradient(
                    listOf(white.copy(alpha = 0.20f), Color.Transparent),
                    startY = 0f,
                    endY = h * 0.55f
                ),
                size = Size(w, h * 0.55f)
            )
            ButtonZone.DOWN -> drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color.Transparent, white.copy(alpha = 0.20f)),
                    startY = h * 0.45f,
                    endY = h
                ),
                topLeft = Offset(0f, h * 0.45f),
                size = Size(w, h * 0.55f)
            )
            ButtonZone.LEFT -> drawRect(
                brush = Brush.horizontalGradient(
                    listOf(white.copy(alpha = 0.20f), Color.Transparent),
                    startX = 0f,
                    endX = w * 0.55f
                ),
                size = Size(w * 0.55f, h)
            )
            ButtonZone.RIGHT -> drawRect(
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, white.copy(alpha = 0.20f)),
                    startX = w * 0.45f,
                    endX = w
                ),
                topLeft = Offset(w * 0.45f, 0f),
                size = Size(w * 0.55f, h)
            )
            ButtonZone.CENTER -> {
                drawCircle(
                    color = white.copy(alpha = 0.16f),
                    radius = min(w, h) * 0.18f
                )
                drawCircle(
                    color = Color.Black.copy(alpha = 0.14f),
                    radius = min(w, h) * 0.20f,
                    style = Stroke(width = min(w, h) * 0.02f)
                )
            }
        }
    }
}

@Composable
private fun ZoneSelectionOutline(zone: ButtonZone) {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val color = SignalOrange
        val stroke = Stroke(width = 2.dp.toPx())
        val inset = 3.dp.toPx()
        when (zone) {
            ButtonZone.UP -> {
                drawRoundRect(
                    color = color.copy(alpha = 0.16f),
                    topLeft = Offset(w * 0.2f, inset),
                    size = Size(w * 0.6f, h * 0.34f),
                    cornerRadius = CornerRadius(h * 0.1f)
                )
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.2f, inset),
                    size = Size(w * 0.6f, h * 0.34f),
                    cornerRadius = CornerRadius(h * 0.1f),
                    style = stroke
                )
            }
            ButtonZone.DOWN -> {
                val top = h * 0.66f
                drawRoundRect(
                    color = color.copy(alpha = 0.16f),
                    topLeft = Offset(w * 0.2f, top),
                    size = Size(w * 0.6f, h * 0.34f - inset),
                    cornerRadius = CornerRadius(h * 0.1f)
                )
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.2f, top),
                    size = Size(w * 0.6f, h * 0.34f - inset),
                    cornerRadius = CornerRadius(h * 0.1f),
                    style = stroke
                )
            }
            ButtonZone.LEFT -> {
                drawRoundRect(
                    color = color.copy(alpha = 0.16f),
                    topLeft = Offset(inset, h * 0.2f),
                    size = Size(w * 0.34f, h * 0.6f),
                    cornerRadius = CornerRadius(w * 0.1f)
                )
                drawRoundRect(
                    color = color,
                    topLeft = Offset(inset, h * 0.2f),
                    size = Size(w * 0.34f, h * 0.6f),
                    cornerRadius = CornerRadius(w * 0.1f),
                    style = stroke
                )
            }
            ButtonZone.RIGHT -> {
                val left = w * 0.66f
                drawRoundRect(
                    color = color.copy(alpha = 0.16f),
                    topLeft = Offset(left, h * 0.2f),
                    size = Size(w * 0.34f - inset, h * 0.6f),
                    cornerRadius = CornerRadius(w * 0.1f)
                )
                drawRoundRect(
                    color = color,
                    topLeft = Offset(left, h * 0.2f),
                    size = Size(w * 0.34f - inset, h * 0.6f),
                    cornerRadius = CornerRadius(w * 0.1f),
                    style = stroke
                )
            }
            ButtonZone.CENTER -> {
                drawCircle(
                    color = color.copy(alpha = 0.16f),
                    radius = min(w, h) * 0.17f
                )
                drawCircle(
                    color = color,
                    radius = min(w, h) * 0.17f,
                    style = stroke
                )
            }
        }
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
