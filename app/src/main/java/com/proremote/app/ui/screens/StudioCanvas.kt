package com.proremote.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.proremote.app.data.AppSettings
import com.proremote.app.data.RemoteButton
import com.proremote.app.data.RemoteProfile
import com.proremote.app.ui.components.RemoteButtonView
import com.proremote.app.ui.theme.GridDot
import com.proremote.app.ui.theme.Paper
import com.proremote.app.ui.theme.PaperDeep
import com.proremote.app.ui.theme.SignalOrange
import kotlin.math.roundToInt

@Composable
fun StudioCanvas(
    profile: RemoteProfile?,
    settings: AppSettings,
    editMode: Boolean,
    selectedButtonId: String?,
    onSelect: (String?) -> Unit,
    onOpenEditor: (String) -> Unit,
    onMove: (String, Float, Float) -> Unit,
    onResize: (String, Float, Float) -> Unit,
    onFire: (RemoteButton, String) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .clipToBounds()
            .background(
                Brush.verticalGradient(
                    listOf(Paper, PaperDeep.copy(alpha = 0.5f), Paper)
                )
            )
    ) {
        val canvasWidthDp = maxWidth.value
        val canvasHeightDp = maxHeight.value
        val grid = settings.gridSizeDp
        val density = LocalDensity.current

        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawStudioGrid(grid, density.density)
                .pointerInput(editMode) {
                    if (editMode) {
                        detectTapGestures { onSelect(null) }
                    }
                }
        ) {
            val buttons = profile?.buttons.orEmpty()
            if (buttons.isEmpty()) {
                Text(
                    text = if (editMode) "TAP + TO SPAWN A BUTTON" else "STUDIO IS EMPTY",
                    color = Color(0xFF6F685C),
                    modifier = Modifier.align(Alignment.Center),
                    style = androidx.compose.material3.MaterialTheme.typography.labelLarge
                )
            }

            buttons.forEach { button ->
                CanvasButton(
                    button = button,
                    settings = settings,
                    editMode = editMode,
                    selected = button.id == selectedButtonId,
                    canvasWidthDp = canvasWidthDp,
                    canvasHeightDp = canvasHeightDp,
                    onSelect = { onSelect(button.id) },
                    onOpenEditor = { onOpenEditor(button.id) },
                    onMove = onMove,
                    onResize = onResize,
                    onFire = onFire
                )
            }
        }
    }
}

@Composable
private fun CanvasButton(
    button: RemoteButton,
    settings: AppSettings,
    editMode: Boolean,
    selected: Boolean,
    canvasWidthDp: Float,
    canvasHeightDp: Float,
    onSelect: () -> Unit,
    onOpenEditor: () -> Unit,
    onMove: (String, Float, Float) -> Unit,
    onResize: (String, Float, Float) -> Unit,
    onFire: (RemoteButton, String) -> Unit
) {
    val density = LocalDensity.current
    var dragOffset by remember(button.id) { mutableStateOf(Offset.Zero) }
    var resizeOffset by remember(button.id) { mutableStateOf(Offset.Zero) }

    val baseX = with(density) { button.x.dp.toPx() }
    val baseY = with(density) { button.y.dp.toPx() }
    val baseWidth = with(density) { button.width.dp.toPx() }
    val baseHeight = with(density) { button.height.dp.toPx() }
    val grid = settings.gridSizeDp

    fun snap(value: Float): Float {
        if (!settings.snapToGrid) return value
        return (value / grid).roundToInt() * grid
    }

    val dragModifier = if (editMode) {
        Modifier.pointerInput(button.id, settings.snapToGrid, grid) {
            detectDragGestures(
                onDragStart = { onSelect() },
                onDragCancel = { dragOffset = Offset.Zero },
                onDragEnd = {
                    val rawX = with(density) { (baseX + dragOffset.x).toDp().value }
                    val rawY = with(density) { (baseY + dragOffset.y).toDp().value }
                    val maxX = (canvasWidthDp - button.width).coerceAtLeast(0f)
                    val maxY = (canvasHeightDp - button.height).coerceAtLeast(0f)
                    onMove(
                        button.id,
                        snap(rawX).coerceIn(0f, maxX),
                        snap(rawY).coerceIn(0f, maxY)
                    )
                    dragOffset = Offset.Zero
                }
            ) { change, amount ->
                change.consume()
                dragOffset += amount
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
                    (baseX + dragOffset.x).roundToInt(),
                    (baseY + dragOffset.y).roundToInt()
                )
            }
            .width(with(density) { (baseWidth + resizeOffset.x).coerceAtLeast(40.dp.toPx()).toDp() })
            .height(with(density) { (baseHeight + resizeOffset.y).coerceAtLeast(40.dp.toPx()).toDp() })
            .zIndex(if (selected) 2f else 1f)
            .then(selectionModifier)
    ) {
        RemoteButtonView(
            button = button,
            muted = settings.muted,
            hapticsEnabled = settings.hapticsEnabled,
            editMode = editMode,
            selected = selected,
            onFire = { direction -> onFire(button, direction) },
            onSelect = { if (editMode) { onSelect(); onOpenEditor() } },
            modifier = Modifier
                .fillMaxSize()
                .then(dragModifier)
        )

        if (editMode && selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 7.dp, y = 7.dp)
                    .size(26.dp)
                    .background(SignalOrange, RoundedCornerShape(8.dp))
                    .pointerInput(button.id, settings.snapToGrid, grid) {
                        detectDragGestures(
                            onDragCancel = { resizeOffset = Offset.Zero },
                            onDragEnd = {
                                val widthDp = with(density) { (baseWidth + resizeOffset.x).toDp().value }
                                val heightDp = with(density) { (baseHeight + resizeOffset.y).toDp().value }
                                val maxWidth = (canvasWidthDp - button.x).coerceAtLeast(40f)
                                val maxHeight = (canvasHeightDp - button.y).coerceAtLeast(40f)
                                onResize(
                                    button.id,
                                    snap(widthDp).coerceIn(40f, maxWidth),
                                    snap(heightDp).coerceIn(40f, maxHeight)
                                )
                                resizeOffset = Offset.Zero
                            }
                        ) { change, amount ->
                            change.consume()
                            resizeOffset += amount
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "↘",
                    color = Color(0xFF1C1B18),
                    style = androidx.compose.material3.MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

private fun Modifier.drawStudioGrid(gridDp: Float, density: Float): Modifier {
    return this.then(
        Modifier.drawBehind {
            val step = (gridDp * density).coerceAtLeast(4f)
            val dotColor = GridDot
            var x = 0f
            var column = 0
            while (x <= size.width) {
                var y = 0f
                var row = 0
                while (y <= size.height) {
                    val major = column % 4 == 0 && row % 4 == 0
                    drawCircle(
                        color = if (major) dotColor.copy(alpha = 0.55f) else dotColor.copy(alpha = 0.22f),
                        radius = if (major) 1.45f else 0.9f,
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
