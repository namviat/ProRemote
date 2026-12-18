package com.proremote.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.proremote.app.data.ButtonShape
import com.proremote.app.data.RemoteButton
import com.proremote.app.data.defaultHeight
import com.proremote.app.data.defaultWidth
import com.proremote.app.ui.theme.Ink

/**
 * A compact, native silhouette glyph for a hardware button shape.
 * Uses the real shape geometry so spawn keys read at a glance.
 */
@Composable
fun ShapeGlyph(
    shape: ButtonShape,
    modifier: Modifier = Modifier,
    color: Color = Ink,
    maxSize: Float = 26f
) {
    val sample = remember(shape) { RemoteButton(id = "glyph", shape = shape) }
    val silhouette = remember(shape) { remoteButtonShape(sample) }
    val ratio = shape.defaultWidth / shape.defaultHeight
    val glyphWidth = if (ratio >= 1f) maxSize else maxSize * ratio
    val glyphHeight = if (ratio >= 1f) maxSize / ratio else maxSize

    Box(
        modifier = modifier
            .size(glyphWidth.dp, glyphHeight.dp)
            .clip(silhouette)
            .background(color.copy(alpha = 0.12f))
            .border(1.4.dp, color, silhouette),
        contentAlignment = Alignment.Center
    ) {
        when (shape) {
            ButtonShape.DPad, ButtonShape.RingDPad, ButtonShape.CrossDPad -> {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 1.2.dp.toPx()
                    if (shape == ButtonShape.RingDPad) {
                        drawCircle(
                            color = color.copy(alpha = 0.55f),
                            radius = size.minDimension * 0.2f,
                            style = Stroke(stroke)
                        )
                    } else {
                        drawLine(
                            color = color.copy(alpha = 0.55f),
                            start = Offset(size.width / 2f, size.height * 0.26f),
                            end = Offset(size.width / 2f, size.height * 0.74f),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = color.copy(alpha = 0.55f),
                            start = Offset(size.width * 0.26f, size.height / 2f),
                            end = Offset(size.width * 0.74f, size.height / 2f),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
            ButtonShape.VerticalRocker -> Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(color.copy(alpha = 0.45f))
            )
            ButtonShape.HorizontalPill -> Box(
                Modifier
                    .fillMaxHeight()
                    .width(1.dp)
                    .background(color.copy(alpha = 0.45f))
            )
            else -> Unit
        }
    }
}
