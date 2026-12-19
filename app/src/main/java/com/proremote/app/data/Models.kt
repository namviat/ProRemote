package com.proremote.app.data

import kotlinx.serialization.Serializable

@Serializable
enum class ButtonShape {
    Circle,
    Squircle,
    CapsulePill,
    RoundedRectangle,
    WideBar,
    DPad,
    VerticalRocker,
    HorizontalPill,
    SculptedPlus,
    Chevron,
    ArcSegment,
    RingDPad,
    CrossDPad
}

val ButtonShape.defaultWidth: Float
    get() = when (this) {
        ButtonShape.Circle, ButtonShape.Squircle -> 84f
        ButtonShape.CapsulePill -> 150f
        ButtonShape.RoundedRectangle -> 112f
        ButtonShape.WideBar -> 160f
        ButtonShape.VerticalRocker -> 66f
        ButtonShape.HorizontalPill -> 180f
        ButtonShape.DPad, ButtonShape.RingDPad, ButtonShape.CrossDPad -> 146f
        ButtonShape.SculptedPlus -> 132f
        ButtonShape.Chevron -> 74f
        ButtonShape.ArcSegment -> 102f
    }

val ButtonShape.defaultHeight: Float
    get() = when (this) {
        ButtonShape.Circle, ButtonShape.Squircle -> 84f
        ButtonShape.CapsulePill -> 54f
        ButtonShape.RoundedRectangle -> 76f
        ButtonShape.WideBar -> 58f
        ButtonShape.VerticalRocker -> 176f
        ButtonShape.HorizontalPill -> 54f
        ButtonShape.DPad, ButtonShape.RingDPad, ButtonShape.CrossDPad -> 146f
        ButtonShape.SculptedPlus -> 132f
        ButtonShape.Chevron -> 54f
        ButtonShape.ArcSegment -> 102f
    }

val ButtonShape.isDirectional: Boolean
    get() = this in setOf(
        ButtonShape.DPad,
        ButtonShape.RingDPad,
        ButtonShape.CrossDPad,
        ButtonShape.VerticalRocker,
        ButtonShape.HorizontalPill
    )

fun ButtonShape.directionKeys(): List<String> = when (this) {
    ButtonShape.DPad, ButtonShape.RingDPad, ButtonShape.CrossDPad -> DPadDirection.all
    ButtonShape.VerticalRocker -> listOf(DPadDirection.Up, DPadDirection.Down)
    ButtonShape.HorizontalPill -> listOf(DPadDirection.Left, DPadDirection.Right)
    else -> listOf(DPadDirection.Ok)
}

@Serializable
enum class ButtonZone {
    CENTER,
    UP,
    DOWN,
    LEFT,
    RIGHT;

    val label: String
        get() = when (this) {
            CENTER -> "OK"
            UP -> "UP"
            DOWN -> "DOWN"
            LEFT -> "LEFT"
            RIGHT -> "RIGHT"
        }

    val isDirectional: Boolean
        get() = this != CENTER
}

@Serializable
data class ZoneConfig(
    val irSignal: IrSignal? = null,
    val label: String? = null,
    val symbol: String? = null,
    val textSize: Float? = null,
    val color: Int? = null
)

val ButtonShape.zoneLayout: List<ButtonZone>
    get() = when (this) {
        ButtonShape.DPad, ButtonShape.RingDPad, ButtonShape.CrossDPad, ButtonShape.SculptedPlus ->
            listOf(ButtonZone.UP, ButtonZone.DOWN, ButtonZone.LEFT, ButtonZone.RIGHT, ButtonZone.CENTER)
        ButtonShape.VerticalRocker -> listOf(ButtonZone.UP, ButtonZone.DOWN)
        ButtonShape.HorizontalPill -> listOf(ButtonZone.LEFT, ButtonZone.RIGHT)
        else -> listOf(ButtonZone.CENTER)
    }

val ButtonShape.zoneCount: Int
    get() = zoneLayout.size

val ButtonShape.isMultiZone: Boolean
    get() = zoneCount > 1

fun zoneForDirection(direction: String): ButtonZone = when (direction) {
    DPadDirection.Up -> ButtonZone.UP
    DPadDirection.Down -> ButtonZone.DOWN
    DPadDirection.Left -> ButtonZone.LEFT
    DPadDirection.Right -> ButtonZone.RIGHT
    else -> ButtonZone.CENTER
}

val ButtonZone.directionKey: String
    get() = when (this) {
        ButtonZone.CENTER -> DPadDirection.Ok
        ButtonZone.UP -> DPadDirection.Up
        ButtonZone.DOWN -> DPadDirection.Down
        ButtonZone.LEFT -> DPadDirection.Left
        ButtonZone.RIGHT -> DPadDirection.Right
    }

@Serializable
enum class ChassisFinish {
    MatteCream,
    AnodizedSilver,
    SoftTouchBlack,
    BrushedGunmetal
}

@Serializable
enum class SignalSource {
    ManualHex,
    ManualRaw,
    LearnedUsb,
    LearnedAudio,
    Preset
}

@Serializable
enum class OutputPreference {
    Auto,
    BuiltIn,
    Usb,
    AudioJack
}

@Serializable
data class IrSignal(
    val frequencyHz: Int = 38_000,
    val pattern: List<Int> = emptyList(),
    val source: SignalSource = SignalSource.ManualRaw,
    val label: String? = null,
    val hexCode: String? = null
) {
    val durationMicros: Long get() = pattern.sumOf { it.toLong() }

    fun summary(): String {
        if (pattern.isEmpty()) return "No signal"
        val carrier = "${frequencyHz / 1000}.${(frequencyHz % 1000) / 100} kHz"
        return "$carrier · ${pattern.size} pulses · ${durationMicros / 1000} ms"
    }
}

@Serializable
enum class ElementKind {
    Symbol,
    Text
}

@Serializable
data class ButtonElement(
    val id: String,
    val kind: ElementKind,
    val content: String = "",
    val x: Float = 0f,
    val y: Float = 0f,
    val width: Float = 44f,
    val height: Float = 28f,
    val rotation: Float = 0f,
    val color: Int? = null,
    val textSize: Float = 12f,
    val bold: Boolean = true
)

@Serializable
data class RemoteButton(
    val id: String,
    val label: String = "",
    val secondaryLabel: String = "",
    val icon: String = "",
    val shape: ButtonShape = ButtonShape.Squircle,
    val x: Float = 24f,
    val y: Float = 24f,
    val width: Float = 88f,
    val height: Float = 88f,
    val rotation: Float = 0f,
    val color: Int = 0xFF252522.toInt(),
    val textColor: Int = 0xFFF5F1E8.toInt(),
    val glossy: Boolean = false,
    val cornerRadii: List<Float> = emptyList(),
    val cropInset: Float = 0f,
    val bevelDepth: Float = 1f,
    val elevation: Float = 1f,
    val textSize: Float = 9f,
    val textBold: Boolean = true,
    val textMono: Boolean = true,
    val textOffsetX: Float = 0f,
    val textOffsetY: Float = 0f,
    val textRotation: Float = 0f,
    val elements: List<ButtonElement> = emptyList(),
    val signal: IrSignal? = null,
    val dpadSignals: Map<String, IrSignal> = emptyMap(),
    val zones: Map<ButtonZone, ZoneConfig> = emptyMap()
) {
    fun element(id: String): ButtonElement? = elements.firstOrNull { it.id == id }

    fun signalFor(direction: String): IrSignal? {
        if (direction == DPadDirection.Ok) return signal ?: dpadSignals[DPadDirection.Ok]
        return dpadSignals[direction] ?: signal
    }

    fun withSignal(direction: String, value: IrSignal?): RemoteButton {
        if (direction == DPadDirection.Ok) return copy(signal = value)
        val next = dpadSignals.toMutableMap()
        if (value == null) next.remove(direction) else next[direction] = value
        return copy(dpadSignals = next)
    }

    /**
     * Resolves a zone signal with legacy fallbacks:
     * zones[zone] wins, then the old dpadSignals/top-level signal fields.
     * Multi-zone keys only inherit the legacy field for that zone so one
     * zone's code can never bleed into its neighbours.
     */
    fun signalForZone(zone: ButtonZone): IrSignal? {
        zones[zone]?.irSignal?.let { return it }
        val direction = when (zone) {
            ButtonZone.CENTER -> DPadDirection.Ok
            ButtonZone.UP -> DPadDirection.Up
            ButtonZone.DOWN -> DPadDirection.Down
            ButtonZone.LEFT -> DPadDirection.Left
            ButtonZone.RIGHT -> DPadDirection.Right
        }
        if (shape.zoneCount <= 1) return signalFor(direction)
        return when (zone) {
            ButtonZone.CENTER -> dpadSignals[DPadDirection.Ok] ?: signal
            else -> dpadSignals[direction]
        }
    }

    fun withZoneSignal(zone: ButtonZone, value: IrSignal?): RemoteButton {
        if (shape.zoneCount <= 1 && zone == ButtonZone.CENTER) {
            return copy(signal = value)
        }
        val next = zones.toMutableMap()
        if (value == null) {
            val existing = next[zone]
            if (existing != null) {
                val updated = existing.copy(irSignal = null)
                if (updated == ZoneConfig()) next.remove(zone) else next[zone] = updated
            }
        } else {
            next[zone] = (next[zone] ?: ZoneConfig()).copy(irSignal = value)
        }
        val updated = copy(zones = next)
        if (value != null) return updated
        return when (zone) {
            ButtonZone.CENTER -> updated.copy(
                signal = null,
                dpadSignals = updated.dpadSignals - DPadDirection.Ok
            )
            ButtonZone.UP -> updated.copy(dpadSignals = updated.dpadSignals - DPadDirection.Up)
            ButtonZone.DOWN -> updated.copy(dpadSignals = updated.dpadSignals - DPadDirection.Down)
            ButtonZone.LEFT -> updated.copy(dpadSignals = updated.dpadSignals - DPadDirection.Left)
            ButtonZone.RIGHT -> updated.copy(dpadSignals = updated.dpadSignals - DPadDirection.Right)
        }
    }

    fun withZoneLabel(zone: ButtonZone, value: String?): RemoteButton =
        withZoneConfig(zone) { it.copy(label = value?.takeIf { text -> text.isNotBlank() }) }

    fun withZoneSymbol(zone: ButtonZone, value: String?): RemoteButton =
        withZoneConfig(zone) { it.copy(symbol = value?.takeIf { text -> text.isNotBlank() }) }

    fun withZoneTextSize(zone: ButtonZone, value: Float?): RemoteButton =
        withZoneConfig(zone) { it.copy(textSize = value) }

    fun withZoneColor(zone: ButtonZone, value: Int?): RemoteButton =
        withZoneConfig(zone) { it.copy(color = value) }

    private fun withZoneConfig(
        zone: ButtonZone,
        transform: (ZoneConfig) -> ZoneConfig
    ): RemoteButton {
        val next = zones.toMutableMap()
        val updated = transform(next[zone] ?: ZoneConfig())
        if (updated == ZoneConfig()) next.remove(zone) else next[zone] = updated
        return copy(zones = next)
    }
}

object DPadDirection {
    const val Up = "up"
    const val Down = "down"
    const val Left = "left"
    const val Right = "right"
    const val Ok = "ok"

    val all = listOf(Up, Down, Left, Right, Ok)

    fun label(key: String): String = when (key) {
        Up -> "UP"
        Down -> "DOWN"
        Left -> "LEFT"
        Right -> "RIGHT"
        else -> "OK"
    }
}

@Serializable
data class RemoteProfile(
    val id: String,
    val name: String,
    val buttons: List<RemoteButton> = emptyList(),
    val chassis: ChassisFinish = ChassisFinish.MatteCream,
    val accentColor: Int = 0xFFF2B441.toInt(),
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Serializable
data class AppSettings(
    val muted: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val snapToGrid: Boolean = true,
    val smartGuides: Boolean = true,
    val gridSizeDp: Float = 8f,
    val outputPreference: OutputPreference = OutputPreference.Auto
)

@Serializable
data class ProfileStore(
    val profiles: List<RemoteProfile> = emptyList(),
    val activeProfileId: String = "",
    val settings: AppSettings = AppSettings()
) {
    val activeProfile: RemoteProfile?
        get() = profiles.firstOrNull { it.id == activeProfileId } ?: profiles.firstOrNull()
}
