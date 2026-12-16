package com.proremote.app.ui.components

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.min

class PlusShape(private val armFraction: Float = 0.43f) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        if (size.width <= 0f || size.height <= 0f) return Outline.Rectangle(Rect.Zero)
        val arm = min(size.width, size.height) * armFraction
        val radius = min(size.width, size.height) * 0.13f

        val vertical = Path().apply {
            addRoundRect(
                RoundRect(
                    left = (size.width - arm) / 2f,
                    top = 0f,
                    right = (size.width + arm) / 2f,
                    bottom = size.height,
                    radiusX = radius,
                    radiusY = radius
                )
            )
        }
        val horizontal = Path().apply {
            addRoundRect(
                RoundRect(
                    left = 0f,
                    top = (size.height - arm) / 2f,
                    right = size.width,
                    bottom = (size.height + arm) / 2f,
                    radiusX = radius,
                    radiusY = radius
                )
            )
        }
        val result = Path()
        result.op(vertical, horizontal, PathOperation.Union)
        return Outline.Generic(result)
    }
}

class ArcSegmentShape : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        if (size.width <= 0f || size.height <= 0f) return Outline.Rectangle(Rect.Zero)
        val side = min(size.width, size.height)
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outerRadius = side / 2f
        val innerRadius = outerRadius * 0.46f
        val sweep = 88f
        val start = -90f - sweep / 2f

        val outer = Rect(
            left = cx - outerRadius,
            top = cy - outerRadius,
            right = cx + outerRadius,
            bottom = cy + outerRadius
        )
        val inner = Rect(
            left = cx - innerRadius,
            top = cy - innerRadius,
            right = cx + innerRadius,
            bottom = cy + innerRadius
        )

        val path = Path().apply {
            arcTo(outer, start, sweep, true)
            arcTo(inner, start + sweep, -sweep, false)
            close()
        }
        return Outline.Generic(path)
    }
}

class ChevronShape : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        if (size.width <= 0f || size.height <= 0f) return Outline.Rectangle(Rect.Zero)
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.08f, h * 0.94f)
            quadraticTo(w * 0.50f, h * 0.02f, w * 0.92f, h * 0.94f)
            lineTo(w * 0.72f, h * 0.98f)
            quadraticTo(w * 0.50f, h * 0.42f, w * 0.28f, h * 0.98f)
            close()
        }
        return Outline.Generic(path)
    }
}
