package com.proremote.app.ui.theme

import androidx.compose.ui.graphics.Color
import com.proremote.app.data.ChassisFinish

data class ChassisStyle(
    val label: String,
    val top: Color,
    val bottom: Color,
    val shell: Color,
    val shellEdge: Color,
    val gridDot: Color,
    val ink: Color,
    val mutedInk: Color
)

fun ChassisFinish.style(): ChassisStyle = when (this) {
    ChassisFinish.MatteCream -> ChassisStyle(
        label = "MATTE CREAM",
        top = Paper,
        bottom = PaperDeep,
        shell = Color(0xFFF2EDE3),
        shellEdge = Color(0xFFC9C1B2),
        gridDot = Color(0x33201F1B),
        ink = Ink,
        mutedInk = Ink.copy(alpha = 0.45f)
    )

    ChassisFinish.AnodizedSilver -> ChassisStyle(
        label = "ANODIZED SILVER",
        top = Color(0xFFD9DBD8),
        bottom = Color(0xFFBFC2BE),
        shell = Color(0xFFE3E4E1),
        shellEdge = Color(0xFF8F928D),
        gridDot = Color(0x33494C48),
        ink = Ink,
        mutedInk = Ink.copy(alpha = 0.46f)
    )

    ChassisFinish.SoftTouchBlack -> ChassisStyle(
        label = "SOFT-TOUCH BLACK",
        top = Color(0xFF2C2C29),
        bottom = Color(0xFF181816),
        shell = Color(0xFF242421),
        shellEdge = Color(0xFF0F0F0E),
        gridDot = Color(0x33F5F1E8),
        ink = Cream,
        mutedInk = Cream.copy(alpha = 0.45f)
    )

    ChassisFinish.BrushedGunmetal -> ChassisStyle(
        label = "BRUSHED GUNMETAL",
        top = Color(0xFF4C4E4C),
        bottom = Color(0xFF2B2D2C),
        shell = Color(0xFF3A3C3B),
        shellEdge = Color(0xFF1B1C1B),
        gridDot = Color(0x33F5F1E8),
        ink = Cream,
        mutedInk = Cream.copy(alpha = 0.46f)
    )
}
