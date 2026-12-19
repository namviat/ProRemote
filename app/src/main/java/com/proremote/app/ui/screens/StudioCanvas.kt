package com.proremote.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.proremote.app.data.AppSettings
import com.proremote.app.data.ButtonElement
import com.proremote.app.data.ChassisFinish
import com.proremote.app.data.ElementKind
import com.proremote.app.data.RemoteButton
import com.proremote.app.data.RemoteProfile
import com.proremote.app.data.isMultiZone
import com.proremote.app.ui.components.RemoteButtonView
import com.proremote.app.ui.components.TactileSurface
import com.proremote.app.ui.components.remoteIcon
import com.proremote.app.ui.theme.ChassisStyle
import com.proremote.app.ui.theme.Cream
import com.proremote.app.ui.theme.Ink
import com.proremote.app.ui.theme.Mustard
import com.proremote.app.ui.theme.Oxblood
import com.proremote.app.ui.theme.PaperLight
import com.proremote.app.ui.theme.SignalOrange
import com.proremote.app.ui.theme.style
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private data class AlignmentGuide(val vertical: Boolean, val positionDp: Float)

data class StudioCanvasMetrics(
    val widthDp: Float = 0f,
    val heightDp: Float = 0f,
    val topInsetDp: Float = 0f
)

private enum class ResizeMode { Width, Height, Proportional }

@Composable
fun StudioCanvas(
    profile: RemoteProfile?,
    settings: AppSettings,
    editMode: Boolean,
    selectedButtonId: String?,
    selectedElementId: String?,
    onCreateRemote: () -> Unit,
    onOpenSwitcher: () -> Unit,
    onSelect: (String?) -> Unit,
    onSelectElement: (String?) -> Unit,
    onOpenEditor: (String) -> Unit,
    onMove: (String, Float, Float) -> Unit,
    onResize: (String, Float, Float) -> Unit,
    onRotate: (String, Float) -> Unit,
    onUpdateElement: (String, String, (ButtonElement) -> ButtonElement) -> Unit,
    onDeleteElement: (String, String) -> Unit,
    onDeleteButton: (String) -> Unit,
    onFire: (RemoteButton, String) -> Unit,
    onFireRepeat: (RemoteButton, String) -> Unit = onFire,
    onMetrics: (StudioCanvasMetrics) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val chassis = profile?.chassis ?: ChassisFinish.MatteCream
    val chassisStyle = chassis.style()
    var guides by remember { mutableStateOf<List<AlignmentGuide>>(emptyList()) }

    BoxWithConstraints(
        modifier = modifier
            .clipToBounds()
            .background(
                Brush.verticalGradient(
                    listOf(chassisStyle.top, chassisStyle.bottom)
                )
            )
    ) {
        val canvasWidthDp = maxWidth.value
        val canvasHeightDp = maxHeight.value
        val grid = settings.gridSizeDp
        val density = LocalDensity.current
        val haptic = LocalHapticFeedback.current
        val topInsetDp = with(density) {
            max(
                WindowInsets.statusBars.getTop(this),
                WindowInsets.displayCutout.getTop(this)
            ).toDp().value
        }

        LaunchedEffect(canvasWidthDp, canvasHeightDp, topInsetDp) {
            onMetrics(StudioCanvasMetrics(canvasWidthDp, canvasHeightDp, topInsetDp))
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawStudioGrid(grid, density.density, chassisStyle.gridDot)
                .pointerInput(editMode) {
                    if (editMode) {
                        detectTapGestures(
                            onTap = { onSelect(null) }
                        )
                    } else {
                        detectDeliberateLongPress(900L) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onOpenSwitcher()
                        }
                    }
                }
        ) {
            val buttons = profile?.buttons.orEmpty()

            Canvas(Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.06f)),
                        center = center,
                        radius = size.maxDimension * 0.72f
                    )
                )
            }

            if (profile == null) {
                EmptyStart(
                    settings = settings,
                    onCreateRemote = onCreateRemote,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            buttons.forEach { button ->
                CanvasButton(
                    button = button,
                    settings = settings,
                    editMode = editMode,
                    selected = button.id == selectedButtonId,
                    selectedElementId = selectedElementId,
                    canvasWidthDp = canvasWidthDp,
                    canvasHeightDp = canvasHeightDp,
                    allButtons = buttons,
                    onSelect = { onSelect(button.id) },
                    onSelectElement = onSelectElement,
                    onOpenEditor = { onOpenEditor(button.id) },
                    onMove = onMove,
                    onResize = onResize,
                    onRotate = onRotate,
                    onUpdateElement = onUpdateElement,
                    onDeleteElement = onDeleteElement,
                    onDeleteButton = onDeleteButton,
                    onGuides = { guides = it },
                    onFire = onFire,
                    onFireRepeat = onFireRepeat
                )
            }

            if (guides.isNotEmpty()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(12f)
                ) {
                    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    guides.forEach { guide ->
                        if (guide.vertical) {
                            val x = guide.positionDp * density.density
                            drawLine(
                                color = SignalOrange.copy(alpha = 0.82f),
                                start = Offset(x, 0f),
                                end = Offset(x, size.height),
                                strokeWidth = 1.4f,
                                pathEffect = dash
                            )
                        } else {
                            val y = guide.positionDp * density.density
                            drawLine(
                                color = SignalOrange.copy(alpha = 0.82f),
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1.4f,
                                pathEffect = dash
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyStart(
    settings: AppSettings,
    onCreateRemote: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "REMOTE BAY",
            style = MaterialTheme.typography.labelSmall,
            color = Ink.copy(alpha = 0.42f)
        )
        Spacer(Modifier.height(10.dp))
        TactileSurface(
            modifier = Modifier
                .width(196.dp)
                .height(58.dp),
            shape = RoundedCornerShape(18.dp),
            color = SignalOrange,
            muted = settings.muted,
            hapticsEnabled = settings.hapticsEnabled,
            pressedScale = 0.95f,
            onClick = onCreateRemote
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = remoteIcon("plus"),
                    contentDescription = null,
                    tint = Ink,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "CREATE REMOTE",
                    style = MaterialTheme.typography.labelLarge,
                    color = Ink
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Blank hardware canvas · no templates",
            style = MaterialTheme.typography.bodySmall,
            color = Ink.copy(alpha = 0.42f)
        )
    }
}

@Composable
private fun CanvasButton(
    button: RemoteButton,
    settings: AppSettings,
    editMode: Boolean,
    selected: Boolean,
    selectedElementId: String?,
    canvasWidthDp: Float,
    canvasHeightDp: Float,
    allButtons: List<RemoteButton>,
    onSelect: () -> Unit,
    onSelectElement: (String?) -> Unit,
    onOpenEditor: () -> Unit,
    onMove: (String, Float, Float) -> Unit,
    onResize: (String, Float, Float) -> Unit,
    onRotate: (String, Float) -> Unit,
    onUpdateElement: (String, String, (ButtonElement) -> ButtonElement) -> Unit,
    onDeleteElement: (String, String) -> Unit,
    onDeleteButton: (String) -> Unit,
    onGuides: (List<AlignmentGuide>) -> Unit,
    onFire: (RemoteButton, String) -> Unit,
    onFireRepeat: (RemoteButton, String) -> Unit
) {
    val density = LocalDensity.current
    val densityValue = density.density
    var rawDrag by remember(button.id) { mutableStateOf(Offset.Zero) }
    var dragOffset by remember(button.id) { mutableStateOf(Offset.Zero) }
    var lastX by remember(button.id) { mutableStateOf(button.x) }
    var lastY by remember(button.id) { mutableStateOf(button.y) }
    var rawResize by remember(button.id) { mutableStateOf(Offset.Zero) }
    var resizeOffset by remember(button.id) { mutableStateOf(Offset.Zero) }
    var liveRotation by remember(button.id) { mutableStateOf(button.rotation) }
    var rotating by remember(button.id) { mutableStateOf(false) }

    val baseWidthPx = with(density) { button.width.dp.toPx() }
    val baseHeightPx = with(density) { button.height.dp.toPx() }
    val displayWidthPx = (baseWidthPx + resizeOffset.x).coerceAtLeast(with(density) { 40.dp.toPx() })
    val displayHeightPx = (baseHeightPx + resizeOffset.y).coerceAtLeast(with(density) { 40.dp.toPx() })
    val displayRotation = if (rotating) liveRotation else button.rotation
    val selectedElement = button.elements.firstOrNull { it.id == selectedElementId }

    val grid = settings.gridSizeDp

    fun snap(value: Float): Float {
        if (!settings.snapToGrid) return value
        return (value / grid).roundToInt() * grid
    }

    fun clampX(value: Float): Float = value.coerceIn(0f, (canvasWidthDp - button.width).coerceAtLeast(0f))
    fun clampY(value: Float): Float = value.coerceIn(0f, (canvasHeightDp - button.height).coerceAtLeast(0f))

    fun alignmentFor(
        rawX: Float,
        rawY: Float
    ): Triple<Float, Float, List<AlignmentGuide>> {
        var x = if (settings.snapToGrid) snap(rawX) else rawX
        var y = if (settings.snapToGrid) snap(rawY) else rawY
        val guideList = mutableListOf<AlignmentGuide>()

        if (settings.smartGuides) {
            val xEdges = listOf(x, x + button.width / 2f, x + button.width)
            val yEdges = listOf(y, y + button.height / 2f, y + button.height)
            val xTargets = buildList {
                add(0f)
                add(canvasWidthDp / 2f)
                add(canvasWidthDp)
                allButtons.filter { it.id != button.id }.forEach {
                    add(it.x)
                    add(it.x + it.width / 2f)
                    add(it.x + it.width)
                }
            }
            val yTargets = buildList {
                add(0f)
                add(canvasHeightDp / 2f)
                add(canvasHeightDp)
                allButtons.filter { it.id != button.id }.forEach {
                    add(it.y)
                    add(it.y + it.height / 2f)
                    add(it.y + it.height)
                }
            }

            val xMatch = closestMatch(xEdges, xTargets, 5f)
            if (xMatch != null) {
                x += xMatch.second - xMatch.first
                guideList += AlignmentGuide(vertical = true, positionDp = xMatch.second)
            }
            val yMatch = closestMatch(yEdges, yTargets, 5f)
            if (yMatch != null) {
                y += yMatch.second - yMatch.first
                guideList += AlignmentGuide(vertical = false, positionDp = yMatch.second)
            }
        }

        return Triple(clampX(x), clampY(y), guideList)
    }

    val dragModifier = if (editMode) {
        Modifier.pointerInput(
            button,
            allButtons,
            settings.snapToGrid,
            settings.smartGuides,
            grid
        ) {
            detectDragGestures(
                onDragStart = {
                    onSelect()
                    rawDrag = Offset.Zero
                    lastX = button.x
                    lastY = button.y
                },
                onDragCancel = {
                    rawDrag = Offset.Zero
                    dragOffset = Offset.Zero
                    onGuides(emptyList())
                },
                onDragEnd = {
                    onMove(button.id, lastX, lastY)
                    rawDrag = Offset.Zero
                    dragOffset = Offset.Zero
                    onGuides(emptyList())
                }
            ) { change, amount ->
                change.consume()
                rawDrag += amount
                val rawX = button.x + rawDrag.x / densityValue
                val rawY = button.y + rawDrag.y / densityValue
                val (x, y, alignmentGuides) = alignmentFor(rawX, rawY)
                lastX = x
                lastY = y
                dragOffset = Offset(
                    x = (x - button.x) * densityValue,
                    y = (y - button.y) * densityValue
                )
                onGuides(alignmentGuides)
            }
        }
    } else {
        Modifier
    }

    val selectionModifier = if (editMode && selected) {
        Modifier.border(1.5.dp, SignalOrange, RoundedCornerShape(18.dp))
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    (with(density) { button.x.dp.toPx() } + dragOffset.x).roundToInt(),
                    (with(density) { button.y.dp.toPx() } + dragOffset.y).roundToInt()
                )
            }
            .width(with(density) { displayWidthPx.toDp() })
            .height(with(density) { displayHeightPx.toDp() })
            .zIndex(if (selected) 3f else 1f)
            .then(selectionModifier)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .rotate(displayRotation)
        ) {
            RemoteButtonView(
                button = button,
                muted = settings.muted,
                hapticsEnabled = settings.hapticsEnabled,
                editMode = editMode,
                selected = selected,
                onFire = { direction -> onFire(button, direction) },
                onFireRepeat = { direction -> onFireRepeat(button, direction) },
                onSelect = {
                    if (editMode) {
                        if (selected) onOpenEditor() else onSelect()
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .then(dragModifier)
            )

            if (editMode && selected && !button.shape.isMultiZone) {
                button.elements.forEach { element ->
                    ElementOverlay(
                        element = element,
                        selected = element.id == selectedElementId,
                        density = densityValue,
                        onSelect = { onSelectElement(element.id) },
                        onMove = { dx, dy ->
                            onUpdateElement(button.id, element.id) {
                                it.copy(x = snap(it.x + dx), y = snap(it.y + dy))
                            }
                        },
                        onResize = { dw, dh ->
                            onUpdateElement(button.id, element.id) {
                                it.copy(
                                    width = (it.width + dw).coerceIn(12f, 320f),
                                    height = (it.height + dh).coerceIn(12f, 320f)
                                )
                            }
                        },
                        onRotate = { delta ->
                            onUpdateElement(button.id, element.id) {
                                it.copy(rotation = ((it.rotation + delta) % 360f + 360f) % 360f)
                            }
                        },
                        onDelete = { onDeleteElement(button.id, element.id) }
                    )
                }
            }
        }

        if (editMode && selected) {
            ResizeGrip(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = 9.dp),
                width = 16.dp,
                height = 34.dp,
                onDrag = { amount ->
                    rawResize += amount
                    val widthPx = (baseWidthPx + rawResize.x).coerceIn(
                        with(density) { 40.dp.toPx() },
                        with(density) { (canvasWidthDp - button.x).coerceAtLeast(40f).dp.toPx() }
                    )
                    resizeOffset = Offset(widthPx - baseWidthPx, resizeOffset.y)
                },
                onEnd = {
                    commitResize(
                        button, baseWidthPx, baseHeightPx, resizeOffset, densityValue, grid,
                        settings.snapToGrid, canvasWidthDp, canvasHeightDp, onResize
                    )
                    rawResize = Offset.Zero
                    resizeOffset = Offset.Zero
                }
            )

            ResizeGrip(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 9.dp),
                width = 34.dp,
                height = 16.dp,
                onDrag = { amount ->
                    rawResize += amount
                    val heightPx = (baseHeightPx + rawResize.y).coerceIn(
                        with(density) { 40.dp.toPx() },
                        with(density) { (canvasHeightDp - button.y).coerceAtLeast(40f).dp.toPx() }
                    )
                    resizeOffset = Offset(resizeOffset.x, heightPx - baseHeightPx)
                },
                onEnd = {
                    commitResize(
                        button, baseWidthPx, baseHeightPx, resizeOffset, densityValue, grid,
                        settings.snapToGrid, canvasWidthDp, canvasHeightDp, onResize
                    )
                    rawResize = Offset.Zero
                    resizeOffset = Offset.Zero
                }
            )

            ResizeGrip(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 10.dp, y = 10.dp),
                width = 24.dp,
                height = 24.dp,
                round = false,
                onDrag = { amount ->
                    rawResize += amount
                    val ratioW = (baseWidthPx + rawResize.x) / baseWidthPx
                    val ratioH = (baseHeightPx + rawResize.y) / baseHeightPx
                    val ratio = max(0.25f, max(ratioW, ratioH))
                    val maxRatio = min(
                        (canvasWidthDp - button.x) / button.width,
                        (canvasHeightDp - button.y) / button.height
                    ).coerceAtLeast(0.25f)
                    val finalRatio = ratio.coerceAtMost(maxRatio)
                    resizeOffset = Offset(
                        baseWidthPx * (finalRatio - 1f),
                        baseHeightPx * (finalRatio - 1f)
                    )
                },
                onEnd = {
                    commitResize(
                        button, baseWidthPx, baseHeightPx, resizeOffset, densityValue, grid,
                        settings.snapToGrid, canvasWidthDp, canvasHeightDp, onResize
                    )
                    rawResize = Offset.Zero
                    resizeOffset = Offset.Zero
                }
            )

            RotationHandle(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-32).dp),
                buttonWidthPx = displayWidthPx,
                buttonHeightPx = displayHeightPx,
                rotation = displayRotation,
                rotating = rotating
            ) { changePosition, start, end ->
                if (start) {
                    rotating = true
                    liveRotation = button.rotation
                }
                if (end) {
                    rotating = false
                    onRotate(button.id, liveRotation)
                } else if (changePosition != null) {
                    val center = Offset(displayWidthPx / 2f, displayHeightPx / 2f)
                    val handleLeft = displayWidthPx / 2f - with(density) { 13.dp.toPx() }
                    val handleTop = with(density) { (-32).dp.toPx() }
                    val pointer = Offset(
                        handleLeft + changePosition.x,
                        handleTop + changePosition.y
                    )
                    val angle = Math.toDegrees(
                        atan2(
                            (pointer.y - center.y).toDouble(),
                            (pointer.x - center.x).toDouble()
                        )
                    ).toFloat() + 90f
                    liveRotation = snapAngle(angle)
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = (-11).dp, y = (-11).dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Oxblood)
                    .border(1.dp, Cream.copy(alpha = 0.7f), CircleShape)
                    .clickable { onDeleteButton(button.id) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "×",
                    color = Cream,
                    style = MaterialTheme.typography.labelMedium
                )
            }

            if (selectedElement != null && !button.shape.isMultiZone) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (-64).dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(Ink)
                        .padding(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    listOf(Cream, SignalOrange, Mustard).forEach { color ->
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(1.dp, Cream.copy(alpha = 0.35f), CircleShape)
                                .clickable {
                                    onUpdateElement(button.id, selectedElement.id) {
                                        it.copy(color = color.toArgb())
                                    }
                                }
                        )
                    }
                    QuickKey("A−") {
                        onUpdateElement(button.id, selectedElement.id) {
                            if (it.kind == ElementKind.Text) {
                                it.copy(textSize = (it.textSize - 1f).coerceAtLeast(5f))
                            } else {
                                it.copy(
                                    width = (it.width - 4f).coerceAtLeast(12f),
                                    height = (it.height - 4f).coerceAtLeast(12f)
                                )
                            }
                        }
                    }
                    QuickKey("A+") {
                        onUpdateElement(button.id, selectedElement.id) {
                            if (it.kind == ElementKind.Text) {
                                it.copy(textSize = (it.textSize + 1f).coerceAtMost(48f))
                            } else {
                                it.copy(
                                    width = (it.width + 4f).coerceAtMost(320f),
                                    height = (it.height + 4f).coerceAtMost(320f)
                                )
                            }
                        }
                    }
                    QuickKey("×") {
                        onDeleteElement(button.id, selectedElement.id)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickKey(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(Cream.copy(alpha = 0.14f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Cream
        )
    }
}

@Composable
private fun BoxScope.ElementOverlay(
    element: ButtonElement,
    selected: Boolean,
    density: Float,
    onSelect: () -> Unit,
    onMove: (Float, Float) -> Unit,
    onResize: (Float, Float) -> Unit,
    onRotate: (Float) -> Unit,
    onDelete: () -> Unit
) {
    Box(
        modifier = Modifier
            .align(Alignment.Center)
            .offset(x = element.x.dp, y = element.y.dp)
            .size(
                width = element.width.coerceIn(12f, 320f).dp,
                height = element.height.coerceIn(12f, 320f).dp
            )
            .rotate(element.rotation)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) SignalOrange else SignalOrange.copy(alpha = 0.34f),
                shape = RoundedCornerShape(7.dp)
            )
            .pointerInput(element.id) {
                detectTapGestures { onSelect() }
            }
            .pointerInput(element.id) {
                detectDragGestures(onDragStart = { onSelect() }) { change, amount ->
                    change.consume()
                    onMove(amount.x / density, amount.y / density)
                }
            }
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 7.dp, y = 7.dp)
                    .size(14.dp)
                    .background(SignalOrange, RoundedCornerShape(4.dp))
                    .border(1.dp, Ink.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                    .pointerInput(element.id) {
                        detectDragGestures { change, amount ->
                            change.consume()
                            onResize(amount.x / density, amount.y / density)
                        }
                    }
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-22).dp)
                    .size(18.dp)
                    .background(PaperLight, CircleShape)
                    .border(1.5.dp, SignalOrange, CircleShape)
                    .pointerInput(element.id) {
                        detectDragGestures { change, amount ->
                            change.consume()
                            onRotate((amount.x - amount.y) * 1.2f)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "↻",
                    style = MaterialTheme.typography.labelSmall,
                    color = Ink
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 8.dp, y = (-8).dp)
                    .size(18.dp)
                    .background(Oxblood, CircleShape)
                    .border(1.dp, Cream.copy(alpha = 0.7f), CircleShape)
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "×",
                    style = MaterialTheme.typography.labelSmall,
                    color = Cream
                )
            }
        }
    }
}

@Composable
private fun BoxScope.ResizeGrip(
    modifier: Modifier,
    width: Dp,
    height: Dp,
    round: Boolean = true,
    onDrag: (Offset) -> Unit,
    onEnd: () -> Unit
) {
    val currentDrag by rememberUpdatedState(onDrag)
    val currentEnd by rememberUpdatedState(onEnd)
    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .background(
                color = SignalOrange,
                shape = if (round) RoundedCornerShape(percent = 50) else RoundedCornerShape(7.dp)
            )
            .border(
                width = 1.dp,
                color = Ink.copy(alpha = 0.55f),
                shape = if (round) RoundedCornerShape(percent = 50) else RoundedCornerShape(7.dp)
            )
            .pointerInput(width, height) {
                detectDragGestures(
                    onDragEnd = { currentEnd() },
                    onDragCancel = { currentEnd() }
                ) { change, amount ->
                    change.consume()
                    currentDrag(amount)
                }
            }
    )
}

@Composable
private fun BoxScope.RotationHandle(
    modifier: Modifier,
    buttonWidthPx: Float,
    buttonHeightPx: Float,
    rotation: Float,
    rotating: Boolean,
    onRotationEvent: (Offset?, Boolean, Boolean) -> Unit
) {
    val currentEvent by rememberUpdatedState(onRotationEvent)
    Box(
        modifier = modifier
            .size(26.dp)
            .background(PaperLight, CircleShape)
            .border(1.5.dp, SignalOrange, CircleShape)
            .pointerInput(buttonWidthPx, buttonHeightPx) {
                detectDragGestures(
                    onDragStart = { currentEvent(null, true, false) },
                    onDragEnd = { currentEvent(null, false, true) },
                    onDragCancel = { currentEvent(null, false, true) }
                ) { change, _ ->
                    change.consume()
                    currentEvent(change.position, false, false)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (rotating) "${rotation.roundToInt()}°" else "↻",
            style = MaterialTheme.typography.labelSmall,
            color = Ink
        )
    }
}

private fun commitResize(
    button: RemoteButton,
    baseWidthPx: Float,
    baseHeightPx: Float,
    resizeOffset: Offset,
    density: Float,
    grid: Float,
    snapToGrid: Boolean,
    canvasWidthDp: Float,
    canvasHeightDp: Float,
    onResize: (String, Float, Float) -> Unit
) {
    val widthDp = (baseWidthPx + resizeOffset.x) / density
    val heightDp = (baseHeightPx + resizeOffset.y) / density
    val snappedWidth = if (snapToGrid && grid > 0f) (widthDp / grid).roundToInt() * grid else widthDp
    val snappedHeight = if (snapToGrid && grid > 0f) (heightDp / grid).roundToInt() * grid else heightDp
    onResize(
        button.id,
        snappedWidth.coerceIn(40f, (canvasWidthDp - button.x).coerceAtLeast(40f)),
        snappedHeight.coerceIn(40f, (canvasHeightDp - button.y).coerceAtLeast(40f))
    )
}

private fun snapAngle(angle: Float): Float {
    val normalized = ((angle % 360f) + 360f) % 360f
    val nearest = (0..24).minByOrNull { index ->
        val detent = index * 15f
        min(abs(detent - normalized), abs(detent - 360f - normalized))
    }?.times(15f) ?: normalized
    val distance = min(abs(nearest - normalized), abs(nearest - 360f - normalized))
    return if (distance <= 6f) nearest % 360f else normalized
}

private fun closestMatch(
    candidates: List<Float>,
    targets: List<Float>,
    threshold: Float
): Pair<Float, Float>? {
    var best: Pair<Float, Float>? = null
    var bestDistance = threshold
    candidates.forEach { candidate ->
        targets.forEach { target ->
            val distance = abs(candidate - target)
            if (distance < bestDistance) {
                bestDistance = distance
                best = candidate to target
            }
        }
    }
    return best
}

private fun Modifier.drawStudioGrid(
    gridDp: Float,
    density: Float,
    dotColor: Color
): Modifier {
    return this.then(
        Modifier.drawBehind {
            val step = (gridDp * density).coerceAtLeast(4f)
            var x = 0f
            var column = 0
            while (x <= size.width) {
                var y = 0f
                var row = 0
                while (y <= size.height) {
                    val major = column % 4 == 0 && row % 4 == 0
                    drawCircle(
                        color = if (major) dotColor.copy(alpha = 0.38f) else dotColor.copy(alpha = 0.16f),
                        radius = if (major) 1.1f else 0.7f,
                        center = Offset(x, y)
                    )
                    y += step
                    row += 1
                }
                x += step
                column += 1
            }
        }
    )
}

private suspend fun PointerInputScope.detectDeliberateLongPress(
    durationMillis: Long,
    onLongPress: () -> Unit
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val start = down.position
        val timedOut = withTimeoutOrNull(durationMillis) {
            var canceled = false
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id }
                if (change == null || change.isConsumed || !change.pressed ||
                    (change.position - start).getDistance() > viewConfiguration.touchSlop
                ) {
                    canceled = true
                    break
                }
            }
            !canceled
        } == null
        if (timedOut) {
            onLongPress()
            waitForUpOrCancellation()
        }
    }
}
