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
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.proremote.app.data.AppSettings
import com.proremote.app.data.ButtonElement
import com.proremote.app.data.ChassisFinish
import com.proremote.app.data.ElementKind
import com.proremote.app.data.RemoteButton
import com.proremote.app.data.RemoteProfile
import com.proremote.app.data.isMultiZone
import com.proremote.app.ui.components.LiveElementTransform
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
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.withTimeoutOrNull

private data class AlignmentGuide(val vertical: Boolean, val positionDp: Float)

private enum class ElementGesture { Move, Resize, Rotate }

data class StudioCanvasMetrics(
    val widthDp: Float = 0f,
    val heightDp: Float = 0f,
    val topInsetDp: Float = 0f
)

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
    // Read only in the draw phase so per-frame guide updates never recompose
    // the canvas or its buttons.
    val guides = remember { mutableStateOf<List<AlignmentGuide>>(emptyList()) }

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
        val pxPerDp = density.density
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
                    guides = guides,
                    onSelect = { onSelect(button.id) },
                    onSelectElement = onSelectElement,
                    onOpenEditor = { onOpenEditor(button.id) },
                    onMove = onMove,
                    onResize = onResize,
                    onRotate = onRotate,
                    onUpdateElement = onUpdateElement,
                    onDeleteElement = onDeleteElement,
                    onDeleteButton = onDeleteButton,
                    onFire = onFire,
                    onFireRepeat = onFireRepeat
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(12f)
            ) {
                val activeGuides = guides.value
                if (activeGuides.isEmpty()) return@Canvas
                val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                // Draw-phase guide overlay: pooled guide state is read only here.
                activeGuides.forEach { guide ->
                    if (guide.vertical) {
                        val x = guide.positionDp * pxPerDp
                        drawLine(
                            color = SignalOrange.copy(alpha = 0.82f),
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 1.4f,
                            pathEffect = dash
                        )
                    } else {
                        val y = guide.positionDp * pxPerDp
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
    guides: MutableState<List<AlignmentGuide>>,
    onSelect: () -> Unit,
    onSelectElement: (String?) -> Unit,
    onOpenEditor: () -> Unit,
    onMove: (String, Float, Float) -> Unit,
    onResize: (String, Float, Float) -> Unit,
    onRotate: (String, Float) -> Unit,
    onUpdateElement: (String, String, (ButtonElement) -> ButtonElement) -> Unit,
    onDeleteElement: (String, String) -> Unit,
    onDeleteButton: (String) -> Unit,
    onFire: (RemoteButton, String) -> Unit,
    onFireRepeat: (RemoteButton, String) -> Unit
) {
    val density = LocalDensity.current
    val densityValue = density.density
    val baseWidthPx = with(density) { button.width.dp.toPx() }
    val baseHeightPx = with(density) { button.height.dp.toPx() }

    // Callback/model holders so long-lived pointerInput coroutines never need
    // to restart when the surrounding state changes.
    val currentButton = rememberUpdatedState(button)
    val currentSelected = rememberUpdatedState(selected)
    val currentSettings = rememberUpdatedState(settings)
    val currentAllButtons = rememberUpdatedState(allButtons)
    val currentCanvasWidth = rememberUpdatedState(canvasWidthDp)
    val currentCanvasHeight = rememberUpdatedState(canvasHeightDp)
    val currentDensity = rememberUpdatedState(densityValue)
    val currentOnMove = rememberUpdatedState(onMove)
    val currentOnResize = rememberUpdatedState(onResize)
    val currentOnRotate = rememberUpdatedState(onRotate)
    val currentOnSelect = rememberUpdatedState(onSelect)
    val currentOnSelectElement = rememberUpdatedState(onSelectElement)
    val currentOnOpenEditor = rememberUpdatedState(onOpenEditor)
    val currentOnUpdateElement = rememberUpdatedState(onUpdateElement)
    val currentOnDeleteElement = rememberUpdatedState(onDeleteElement)
    val currentOnDeleteButton = rememberUpdatedState(onDeleteButton)

    // --- Move state -------------------------------------------------------
    var dragging by remember(button.id) { mutableStateOf(false) }
    var dragDelta by remember(button.id) { mutableStateOf(Offset.Zero) }
    var pendingMove by remember(button.id) { mutableStateOf<Offset?>(null) }

    // --- Resize state -----------------------------------------------------
    var resizing by remember(button.id) { mutableStateOf(false) }
    // Visual size in dp while resizing or while the committed model catches up.
    var resizeVisual by remember(button.id) { mutableStateOf<Offset?>(null) }
    var resizeBase by remember(button.id) { mutableStateOf(Offset(button.width, button.height)) }

    // --- Rotate state -----------------------------------------------------
    var rotating by remember(button.id) { mutableStateOf(false) }
    val liveRotation = remember(button.id) { mutableFloatStateOf(button.rotation) }
    var pendingRotation by remember(button.id) { mutableStateOf<Float?>(null) }

    // --- Inner element state ---------------------------------------------
    var elementDragging by remember(button.id) { mutableStateOf(false) }
    var elementGesture by remember(button.id) { mutableStateOf<ElementGesture?>(null) }
    var elementBase by remember(button.id) { mutableStateOf<ButtonElement?>(null) }
    var pendingElement by remember(button.id) { mutableStateOf<ButtonElement?>(null) }
    val liveElement = remember(button.id) { mutableStateOf<LiveElementTransform?>(null) }

    val selectedElement = button.elements.firstOrNull { it.id == selectedElementId }

    fun snapValue(value: Float): Float {
        val s = currentSettings.value
        val grid = s.gridSizeDp
        return if (s.snapToGrid && grid > 0f) {
            (value / grid).roundToInt() * grid
        } else {
            value
        }
    }

    fun alignmentFor(
        rawX: Float,
        rawY: Float,
        width: Float,
        height: Float
    ): Triple<Float, Float, List<AlignmentGuide>> {
        val s = currentSettings.value
        var x = snapValue(rawX)
        var y = snapValue(rawY)
        val guideList = mutableListOf<AlignmentGuide>()

        if (s.smartGuides) {
            val cw = currentCanvasWidth.value
            val ch = currentCanvasHeight.value
            val own = currentButton.value
            val xEdges = listOf(x, x + width / 2f, x + width)
            val yEdges = listOf(y, y + height / 2f, y + height)
            val xTargets = buildList {
                add(0f)
                add(cw / 2f)
                add(cw)
                currentAllButtons.value.filter { it.id != own.id }.forEach {
                    add(it.x)
                    add(it.x + it.width / 2f)
                    add(it.x + it.width)
                }
            }
            val yTargets = buildList {
                add(0f)
                add(ch / 2f)
                add(ch)
                currentAllButtons.value.filter { it.id != own.id }.forEach {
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

        val maxX = (currentCanvasWidth.value - width).coerceAtLeast(0f)
        val maxY = (currentCanvasHeight.value - height).coerceAtLeast(0f)
        return Triple(
            x.coerceIn(0f, maxX),
            y.coerceIn(0f, maxY),
            guideList
        )
    }

    // --- Outer move gesture (stable key: button id only) -------------------
    val dragModifier = if (editMode) {
        Modifier.pointerInput(button.id) {
            var baseX = 0f
            var baseY = 0f
            var finalX = 0f
            var finalY = 0f
            var raw = Offset.Zero
            detectDragGestures(
                onDragStart = {
                    currentOnSelect.value()
                    dragging = true
                    raw = Offset.Zero
                    val model = currentButton.value
                    val pending = pendingMove
                    val visual = pending ?: Offset(model.x, model.y)
                    baseX = visual.x
                    baseY = visual.y
                    finalX = baseX
                    finalY = baseY
                    guides.value = emptyList()
                },
                onDragEnd = {
                    dragging = false
                    guides.value = emptyList()
                    val model = currentButton.value
                    val targetX = finalX
                    val targetY = finalY
                    if (abs(model.x - targetX) < 0.01f && abs(model.y - targetY) < 0.01f) {
                        pendingMove = null
                        dragDelta = Offset.Zero
                    } else {
                        pendingMove = Offset(targetX, targetY)
                        dragDelta = Offset.Zero
                        currentOnMove.value(model.id, targetX, targetY)
                    }
                },
                onDragCancel = {
                    dragging = false
                    dragDelta = Offset.Zero
                    pendingMove = null
                    guides.value = emptyList()
                }
            ) { change, amount ->
                change.consume()
                raw += amount
                val factor = currentDensity.value
                val model = currentButton.value
                val (snappedX, snappedY, alignmentGuides) = alignmentFor(
                    rawX = baseX + raw.x / factor,
                    rawY = baseY + raw.y / factor,
                    width = model.width,
                    height = model.height
                )
                finalX = snappedX
                finalY = snappedY
                val renderBase = pendingMove ?: Offset(model.x, model.y)
                dragDelta = Offset(
                    x = (snappedX - renderBase.x) * factor,
                    y = (snappedY - renderBase.y) * factor
                )
                guides.value = alignmentGuides
            }
        }
    } else {
        Modifier
    }

    LaunchedEffect(button.x, button.y) {
        if (!dragging) {
            pendingMove = null
            dragDelta = Offset.Zero
        }
    }
    LaunchedEffect(button.width, button.height) {
        if (!resizing) {
            resizeVisual = null
        }
    }
    LaunchedEffect(button.rotation) {
        if (!rotating) {
            pendingRotation = null
            liveRotation.floatValue = button.rotation
        }
    }
    LaunchedEffect(button.elements) {
        if (!elementDragging) {
            pendingElement = null
            liveElement.value = null
        }
    }

    // --- Resize helpers ---------------------------------------------------
    fun applyResize(targetWidth: Float, targetHeight: Float) {
        resizeVisual = Offset(targetWidth, targetHeight)
    }

    fun beginResize() {
        resizing = true
        val model = currentButton.value
        val base = resizeVisual ?: Offset(model.width, model.height)
        resizeBase = base
        resizeVisual = base
    }

    fun endResize() {
        resizing = false
        val model = currentButton.value
        val visual = resizeVisual ?: Offset(model.width, model.height)
        val targetW = visual.x.coerceAtLeast(40f)
        val targetH = visual.y.coerceAtLeast(40f)
        if (abs(model.width - targetW) < 0.01f && abs(model.height - targetH) < 0.01f) {
            resizeVisual = null
        } else {
            resizeVisual = Offset(targetW, targetH)
            currentOnResize.value(model.id, targetW, targetH)
        }
    }

    // --- Rotate helpers ---------------------------------------------------
    fun beginRotation() {
        rotating = true
        val model = currentButton.value
        val base = pendingRotation ?: model.rotation
        liveRotation.floatValue = base
    }

    fun endRotation() {
        rotating = false
        val model = currentButton.value
        val target = normalizeAngle(liveRotation.floatValue)
        val diff = abs(normalizeAngle(target - model.rotation + 180f) - 180f)
        if (diff < 0.01f) {
            pendingRotation = null
            liveRotation.floatValue = model.rotation
        } else {
            pendingRotation = target
            liveRotation.floatValue = target
            currentOnRotate.value(model.id, target)
        }
    }

    // --- Inner element helpers -------------------------------------------
    fun visualElement(id: String): ButtonElement? {
        val model = currentButton.value.elements.firstOrNull { it.id == id } ?: return null
        val pending = pendingElement
        return if (pending != null && pending.id == id) pending else model
    }

    fun beginElementGesture(id: String, gesture: ElementGesture) {
        val base = visualElement(id) ?: return
        elementBase = base
        elementDragging = true
        elementGesture = gesture
        liveElement.value = LiveElementTransform(
            id = id,
            x = base.x,
            y = base.y,
            width = base.width,
            height = base.height,
            rotation = base.rotation
        )
    }

    fun dragElementMove(id: String, totalDxPx: Float, totalDyPx: Float) {
        val base = elementBase ?: return
        val live = liveElement.value ?: return
        val factor = densityValue
        val halfW = currentButton.value.width.coerceAtLeast(0f)
        val halfH = currentButton.value.height.coerceAtLeast(0f)
        val targetX = snapValue(base.x + totalDxPx / factor).coerceIn(-halfW, halfW)
        val targetY = snapValue(base.y + totalDyPx / factor).coerceIn(-halfH, halfH)
        liveElement.value = live.copy(id = id, x = targetX, y = targetY)
    }

    fun dragElementResize(id: String, totalDxPx: Float, totalDyPx: Float) {
        val base = elementBase ?: return
        val live = liveElement.value ?: return
        val factor = densityValue
        val targetW = (base.width + totalDxPx / factor).coerceIn(12f, 320f)
        val targetH = (base.height + totalDyPx / factor).coerceIn(12f, 320f)
        liveElement.value = live.copy(id = id, width = targetW, height = targetH)
    }

    fun dragElementRotate(id: String, totalDxPx: Float, totalDyPx: Float) {
        val base = elementBase ?: return
        val live = liveElement.value ?: return
        val factor = densityValue
        var angle = normalizeAngle(base.rotation + ((totalDxPx - totalDyPx) / factor) * 1.2f)
        val nearest = (angle / 15f).roundToInt() * 15f
        if (abs(angle - nearest) < 6f) angle = (nearest % 360f + 360f) % 360f
        liveElement.value = live.copy(id = id, rotation = angle)
    }

    fun cancelElementGesture() {
        elementDragging = false
        elementGesture = null
        elementBase = null
        pendingElement = null
        liveElement.value = null
    }

    fun endElementGesture() {
        val gesture = elementGesture
        val live = liveElement.value
        elementDragging = false
        elementGesture = null
        elementBase = null
        if (gesture == null || live == null) {
            pendingElement = null
            liveElement.value = null
            return
        }
        val buttonNow = currentButton.value
        val model = buttonNow.elements.firstOrNull { it.id == live.id }
        if (model == null) {
            pendingElement = null
            liveElement.value = null
            return
        }
        when (gesture) {
            ElementGesture.Move -> {
                val targetX = live.x
                val targetY = live.y
                if (abs(model.x - targetX) < 0.01f && abs(model.y - targetY) < 0.01f) {
                    pendingElement = null
                    liveElement.value = null
                } else {
                    pendingElement = model.copy(x = targetX, y = targetY)
                    currentOnUpdateElement.value(buttonNow.id, live.id) {
                        it.copy(x = targetX, y = targetY)
                    }
                }
            }
            ElementGesture.Resize -> {
                val targetW = live.width.coerceIn(12f, 320f)
                val targetH = live.height.coerceIn(12f, 320f)
                if (abs(model.width - targetW) < 0.01f && abs(model.height - targetH) < 0.01f) {
                    pendingElement = null
                    liveElement.value = null
                } else {
                    pendingElement = model.copy(width = targetW, height = targetH)
                    currentOnUpdateElement.value(buttonNow.id, live.id) {
                        it.copy(width = targetW, height = targetH)
                    }
                }
            }
            ElementGesture.Rotate -> {
                val targetRot = normalizeAngle(live.rotation)
                if (abs(angularDistance(model.rotation, targetRot)) < 0.01f) {
                    pendingElement = null
                    liveElement.value = null
                } else {
                    pendingElement = model.copy(rotation = targetRot)
                    currentOnUpdateElement.value(buttonNow.id, live.id) {
                        it.copy(rotation = targetRot)
                    }
                }
            }
        }
    }

    val selectionBorder = if (editMode && selected) {
        Modifier.border(1.5.dp, SignalOrange, RoundedCornerShape(18.dp))
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .offset(x = button.x.dp, y = button.y.dp)
            .graphicsLayer {
                // Draw-phase-only movement: the committed layout position stays
                // on the model; live drag translation rides the layer.
                val model = currentButton.value
                val pending = pendingMove
                val baseX = pending?.x ?: model.x
                val baseY = pending?.y ?: model.y
                translationX = (baseX - model.x) * densityValue + dragDelta.x
                translationY = (baseY - model.y) * densityValue + dragDelta.y
            }
            .width(with(density) { button.width.dp })
            .height(with(density) { button.height.dp })
            .zIndex(if (selected) 3f else 1f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val visual = resizeVisual
                    val model = currentButton.value
                    scaleX = if (visual != null) {
                        (visual.x / model.width.coerceAtLeast(1f)).coerceAtLeast(0.01f)
                    } else {
                        1f
                    }
                    scaleY = if (visual != null) {
                        (visual.y / model.height.coerceAtLeast(1f)).coerceAtLeast(0.01f)
                    } else {
                        1f
                    }
                    transformOrigin = TransformOrigin(0f, 0f)
                }
                .then(selectionBorder)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationZ = if (rotating || pendingRotation != null) {
                            liveRotation.floatValue
                        } else {
                            button.rotation
                        }
                    }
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
                            if (currentSelected.value) currentOnOpenEditor.value()
                            else currentOnSelect.value()
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .then(dragModifier),
                    liveElement = liveElement
                )

                if (editMode && selected && !button.shape.isMultiZone) {
                    button.elements.forEach { element ->
                        ElementOverlay(
                            element = element,
                            selected = element.id == selectedElementId,
                            liveTransform = liveElement,
                            onSelect = { currentOnSelectElement.value(element.id) },
                            onGestureStart = { id, gesture -> beginElementGesture(id, gesture) },
                            onMove = { id, dx, dy -> dragElementMove(id, dx, dy) },
                            onResize = { id, dx, dy -> dragElementResize(id, dx, dy) },
                            onRotate = { id, dx, dy -> dragElementRotate(id, dx, dy) },
                            onGestureEnd = { endElementGesture() },
                            onGestureCancel = { cancelElementGesture() },
                            onDelete = {
                                currentOnDeleteElement.value(button.id, element.id)
                            }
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
                    onStart = { beginResize() },
                    onDrag = { amount ->
                        val base = resizeBase
                        val model = currentButton.value
                        val maxW = (currentCanvasWidth.value - model.x).coerceAtLeast(40f)
                        val maxH = (currentCanvasHeight.value - model.y).coerceAtLeast(40f)
                        val targetW = snapValue(base.x + amount.x / densityValue)
                            .coerceIn(40f, maxW)
                        val targetH = base.y.coerceIn(40f, maxH)
                        applyResize(targetW, targetH)
                    },
                    onEnd = { endResize() }
                )

                ResizeGrip(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = 9.dp),
                    width = 34.dp,
                    height = 16.dp,
                    onStart = { beginResize() },
                    onDrag = { amount ->
                        val base = resizeBase
                        val model = currentButton.value
                        val maxW = (currentCanvasWidth.value - model.x).coerceAtLeast(40f)
                        val maxH = (currentCanvasHeight.value - model.y).coerceAtLeast(40f)
                        val targetW = base.x.coerceIn(40f, maxW)
                        val targetH = snapValue(base.y + amount.y / densityValue)
                            .coerceIn(40f, maxH)
                        applyResize(targetW, targetH)
                    },
                    onEnd = { endResize() }
                )

                ResizeGrip(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 10.dp, y = 10.dp),
                    width = 24.dp,
                    height = 24.dp,
                    round = false,
                    onStart = { beginResize() },
                    onDrag = { amount ->
                        val base = resizeBase
                        val model = currentButton.value
                        val maxW = (currentCanvasWidth.value - model.x).coerceAtLeast(40f)
                        val maxH = (currentCanvasHeight.value - model.y).coerceAtLeast(40f)
                        val ratioW = (base.x + amount.x / densityValue) / base.x.coerceAtLeast(1f)
                        val ratioH = (base.y + amount.y / densityValue) / base.y.coerceAtLeast(1f)
                        val ratio = max(0.25f, max(ratioW, ratioH))
                        val maxRatio = min(maxW / base.x.coerceAtLeast(1f), maxH / base.y.coerceAtLeast(1f))
                            .coerceAtLeast(0.25f)
                        val finalRatio = ratio.coerceAtMost(maxRatio)
                        applyResize(base.x * finalRatio, base.y * finalRatio)
                    },
                    onEnd = { endResize() }
                )

                RotationHandle(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (-32).dp),
                    buttonWidthPx = baseWidthPx,
                    buttonHeightPx = baseHeightPx
                ) { changePosition, start, end ->
                    if (start) {
                        beginRotation()
                    }
                    if (end) {
                        endRotation()
                    } else if (changePosition != null) {
                        val model = currentButton.value
                        val widthPx = with(density) { model.width.dp.toPx() }
                        val heightPx = with(density) { model.height.dp.toPx() }
                        val center = Offset(widthPx / 2f, heightPx / 2f)
                        val handleLeft = widthPx / 2f - with(density) { 13.dp.toPx() }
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
                        liveRotation.floatValue = snapAngle(angle)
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
                        .clickable { currentOnDeleteButton.value(button.id) },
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
                                        currentOnUpdateElement.value(button.id, selectedElement.id) {
                                            it.copy(color = color.toArgb())
                                        }
                                    }
                            )
                        }
                        QuickKey("A−") {
                            currentOnUpdateElement.value(button.id, selectedElement.id) {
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
                            currentOnUpdateElement.value(button.id, selectedElement.id) {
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
                            currentOnDeleteElement.value(button.id, selectedElement.id)
                        }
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
    liveTransform: State<LiveElementTransform?>,
    onSelect: () -> Unit,
    onGestureStart: (String, ElementGesture) -> Unit,
    onMove: (String, Float, Float) -> Unit,
    onResize: (String, Float, Float) -> Unit,
    onRotate: (String, Float, Float) -> Unit,
    onGestureEnd: () -> Unit,
    onGestureCancel: () -> Unit,
    onDelete: () -> Unit
) {
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnGestureStart by rememberUpdatedState(onGestureStart)
    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnResize by rememberUpdatedState(onResize)
    val currentOnRotate by rememberUpdatedState(onRotate)
    val currentOnGestureEnd by rememberUpdatedState(onGestureEnd)
    val currentOnGestureCancel by rememberUpdatedState(onGestureCancel)
    val currentOnDelete by rememberUpdatedState(onDelete)

    Box(
        modifier = Modifier
            .align(Alignment.Center)
            .offset(x = element.x.dp, y = element.y.dp)
            .size(
                width = element.width.coerceIn(12f, 320f).dp,
                height = element.height.coerceIn(12f, 320f).dp
            )
            .rotate(element.rotation)
            .graphicsLayer {
                val live = liveTransform.value
                if (live != null && live.id == element.id) {
                    translationX = (live.x - element.x) * density
                    translationY = (live.y - element.y) * density
                    scaleX = if (element.width > 0f) live.width / element.width else 1f
                    scaleY = if (element.height > 0f) live.height / element.height else 1f
                    rotationZ = live.rotation - element.rotation
                }
            }
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) SignalOrange else SignalOrange.copy(alpha = 0.34f),
                shape = RoundedCornerShape(7.dp)
            )
            .pointerInput(element.id) {
                detectTapGestures { currentOnSelect() }
            }
            .pointerInput(element.id) {
                var total = Offset.Zero
                detectDragGestures(
                    onDragStart = {
                        total = Offset.Zero
                        currentOnGestureStart(element.id, ElementGesture.Move)
                    },
                    onDragEnd = { currentOnGestureEnd() },
                    onDragCancel = { currentOnGestureCancel() }
                ) { change, amount ->
                    change.consume()
                    total += amount
                    currentOnMove(element.id, total.x, total.y)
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
                        var total = Offset.Zero
                        detectDragGestures(
                            onDragStart = {
                                total = Offset.Zero
                                currentOnGestureStart(element.id, ElementGesture.Resize)
                            },
                            onDragEnd = { currentOnGestureEnd() },
                            onDragCancel = { currentOnGestureCancel() }
                        ) { change, amount ->
                            change.consume()
                            total += amount
                            currentOnResize(element.id, total.x, total.y)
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
                        var total = Offset.Zero
                        detectDragGestures(
                            onDragStart = {
                                total = Offset.Zero
                                currentOnGestureStart(element.id, ElementGesture.Rotate)
                            },
                            onDragEnd = { currentOnGestureEnd() },
                            onDragCancel = { currentOnGestureCancel() }
                        ) { change, amount ->
                            change.consume()
                            total += amount
                            currentOnRotate(element.id, total.x, total.y)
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
                    .clickable { currentOnDelete() },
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
    onStart: () -> Unit = {},
    onDrag: (Offset) -> Unit,
    onEnd: () -> Unit
) {
    val currentStart by rememberUpdatedState(onStart)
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
                var total = Offset.Zero
                detectDragGestures(
                    onDragStart = {
                        total = Offset.Zero
                        currentStart()
                    },
                    onDragEnd = { currentEnd() },
                    onDragCancel = { currentEnd() }
                ) { change, amount ->
                    change.consume()
                    total += amount
                    currentDrag(total)
                }
            }
    )
}

@Composable
private fun BoxScope.RotationHandle(
    modifier: Modifier,
    buttonWidthPx: Float,
    buttonHeightPx: Float,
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
            text = "↻",
            style = MaterialTheme.typography.labelSmall,
            color = Ink
        )
    }
}

private fun normalizeAngle(angle: Float): Float = ((angle % 360f) + 360f) % 360f

private fun angularDistance(a: Float, b: Float): Float {
    val diff = abs(normalizeAngle(a - b))
    return min(diff, 360f - diff)
}

private fun snapAngle(angle: Float): Float {
    val normalized = normalizeAngle(angle)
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
