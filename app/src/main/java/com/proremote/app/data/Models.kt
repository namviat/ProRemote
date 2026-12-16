package com.proremote.app.data

import kotlinx.serialization.Serializable

@Serializable
enum class ButtonShape {
    Circle,
    Squircle,
    VerticalRocker,
    HorizontalPill,
    WideBar,
    DPad
}

val ButtonShape.defaultWidth: Float
    get() = when (this) {
        ButtonShape.Circle, ButtonShape.Squircle -> 84f
        ButtonShape.VerticalRocker -> 66f
        ButtonShape.HorizontalPill -> 180f
        ButtonShape.WideBar -> 160f
        ButtonShape.DPad -> 146f
    }

val ButtonShape.defaultHeight: Float
    get() = when (this) {
        ButtonShape.Circle, ButtonShape.Squircle -> 84f
        ButtonShape.VerticalRocker -> 176f
        ButtonShape.HorizontalPill -> 54f
        ButtonShape.WideBar -> 58f
        ButtonShape.DPad -> 146f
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
data class RemoteButton(
    val id: String,
    val label: String = "BUTTON",
    val icon: String = "power",
    val shape: ButtonShape = ButtonShape.Squircle,
    val x: Float = 24f,
    val y: Float = 24f,
    val width: Float = 88f,
    val height: Float = 88f,
    val color: Int = 0xFF252522.toInt(),
    val textColor: Int = 0xFFF5F1E8.toInt(),
    val signal: IrSignal? = null,
    val dpadSignals: Map<String, IrSignal> = emptyMap()
) {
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
    val accentColor: Int = 0xFFF2B441.toInt(),
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Serializable
data class AppSettings(
    val muted: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val snapToGrid: Boolean = true,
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
