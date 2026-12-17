package com.proremote.app.ir

import com.proremote.app.data.IrSignal
import com.proremote.app.data.SignalSource
import kotlin.math.roundToInt

sealed interface IrParseResult {
    data class Success(val signal: IrSignal) : IrParseResult
    data class Error(val message: String) : IrParseResult
}

object IrCodec {

    const val DefaultCarrierHz = 38_000

    fun carrierOrDefault(value: String?): Int {
        val parsed = value?.trim()?.toIntOrNull() ?: DefaultCarrierHz
        return parsed.coerceIn(15_000, 60_000)
    }

    fun parseHex(input: String, frequencyHz: Int): IrParseResult {
        val cleaned = input.trim()
            .removePrefix("0x")
            .removePrefix("0X")
            .replace(" ", "")
            .replace("_", "")
        if (cleaned.isEmpty()) return IrParseResult.Error("Enter a hex code, for example 0x20DF10EF.")
        if (cleaned.length > 8 || cleaned.any { it.digitToIntOrNull(16) == null }) {
            return IrParseResult.Error("Hex codes must be 1–8 hexadecimal digits (32-bit NEC style).")
        }
        val code = cleaned.toLong(16) and 0xFFFFFFFFL
        val pattern = NecCodec.encode(code)
        return IrParseResult.Success(
            IrSignal(
                frequencyHz = frequencyHz.coerceIn(15_000, 60_000),
                pattern = pattern,
                source = SignalSource.ManualHex,
                label = "NEC ${cleaned.uppercase().padStart(8, '0')}",
                hexCode = "0x${cleaned.uppercase().padStart(8, '0')}"
            )
        )
    }

    fun parseRaw(input: String, frequencyHz: Int): IrParseResult {
        val parts = input.trim().split(Regex("[,\\s;]+")).filter { it.isNotBlank() }
        if (parts.isEmpty()) {
            return IrParseResult.Error("Enter raw timings, for example 9000, 4500, 560, 560.")
        }
        val values = parts.map { it.toIntOrNull() }
        if (values.any { it == null }) {
            return IrParseResult.Error("Raw timings must be whole numbers in microseconds.")
        }
        val pattern = values.filterNotNull()
        if (pattern.size < 2 || pattern.size % 2 != 0) {
            return IrParseResult.Error("Raw timings need an even number of values: mark, space, mark, space…")
        }
        if (pattern.size > 1024) {
            return IrParseResult.Error("That pattern is too long. Keep it under 1024 timings.")
        }
        if (pattern.any { it !in 1..200_000 }) {
            return IrParseResult.Error("Each timing must be between 1 and 200000 microseconds.")
        }
        return IrParseResult.Success(
            IrSignal(
                frequencyHz = frequencyHz.coerceIn(15_000, 60_000),
                pattern = pattern,
                source = SignalSource.ManualRaw,
                label = "RAW ${pattern.size} pulses"
            )
        )
    }

    fun parseAny(input: String, frequencyHz: Int = DefaultCarrierHz): IrParseResult {
        val text = input.trim()
        if (text.isEmpty()) {
            return IrParseResult.Error("Paste a NEC hex, Pronto hex or raw microsecond pattern.")
        }
        val tokens = text.split(Regex("[,\\s;]+")).filter { it.isNotBlank() }
        val hexTokens = tokens.all { it.matches(Regex("^[0-9A-Fa-f]{4}$")) }
        if (tokens.size >= 4 && hexTokens && tokens.first().equals("0000", ignoreCase = true)) {
            return parsePronto(tokens, frequencyHz)
        }
        val numeric = tokens.mapNotNull { it.toIntOrNull() }
        val looksRaw = tokens.size >= 2 && numeric.size == tokens.size &&
            (text.contains(",") || tokens.size >= 4 || numeric.any { it > 0xFFFF })
        if (looksRaw) return parseRaw(text, frequencyHz)
        return parseHex(text, frequencyHz)
    }

    fun parsePronto(tokens: List<String>, fallbackFrequencyHz: Int): IrParseResult {
        if (tokens.size < 4 || !tokens[0].equals("0000", ignoreCase = true)) {
            return IrParseResult.Error("Pronto hex must start with 0000.")
        }
        val frequencyWord = tokens[1].toIntOrNull(16)
            ?: return IrParseResult.Error("Invalid Pronto frequency word.")
        val pairCount = tokens[2].toIntOrNull(16)
            ?: return IrParseResult.Error("Invalid Pronto burst count.")
        val burst = tokens.drop(3)
        if (pairCount <= 0 || burst.size < pairCount * 2) {
            return IrParseResult.Error("Pronto code is missing burst pairs.")
        }
        val unit = 0.241246f
        val frequency = if (frequencyWord == 0) {
            fallbackFrequencyHz
        } else {
            (1_000_000f / (frequencyWord * unit)).roundToInt()
        }.coerceIn(15_000, 60_000)
        val pattern = burst.take(pairCount * 2).map {
            val value = it.toIntOrNull(16)
                ?: return IrParseResult.Error("Invalid Pronto burst value.")
            (value * unit).roundToInt().coerceIn(1, 200_000)
        }
        return IrParseResult.Success(
            IrSignal(
                frequencyHz = frequency,
                pattern = pattern,
                source = SignalSource.ManualRaw,
                label = "PRONTO ${pattern.size} pulses"
            )
        )
    }

    fun formatPattern(pattern: List<Int>): String = pattern.joinToString(", ")

    fun prettyHex(signal: IrSignal?): String = signal?.hexCode ?: ""
}

object NecCodec {
    private const val HeaderMark = 9000
    private const val HeaderSpace = 4500
    private const val BitMark = 560
    private const val ZeroSpace = 560
    private const val OneSpace = 1690
    private const val TrailMark = 560
    private const val TrailSpace = 40_000

    fun encode(code: Long): List<Int> {
        val result = ArrayList<Int>(68)
        result += HeaderMark
        result += HeaderSpace
        for (bit in 0 until 32) {
            val one = ((code shr bit) and 1L) == 1L
            result += BitMark
            result += if (one) OneSpace else ZeroSpace
        }
        result += TrailMark
        result += TrailSpace
        return result
    }
}

data class IrPreset(
    val brand: String,
    val action: String,
    val frequencyHz: Int = 38_000,
    val hex: String? = null,
    val pattern: List<Int>? = null
) {
    fun toSignal(): IrSignal? {
        pattern?.let {
            return IrSignal(
                frequencyHz = frequencyHz,
                pattern = it,
                source = SignalSource.Preset,
                label = "$brand $action"
            )
        }
        val code = hex ?: return null
        val result = IrCodec.parseHex(code, frequencyHz)
        return (result as? IrParseResult.Success)?.signal?.copy(
            source = SignalSource.Preset,
            label = "$brand $action"
        )
    }
}

object PresetLibrary {
    val brands = listOf("Samsung", "LG", "Sony", "Vizio", "TCL", "Hisense", "Philips", "Roku")
    val actions = listOf("POWER", "VOL +", "VOL −", "MUTE")

    private val nec = mapOf(
        "Samsung" to mapOf(
            "POWER" to "0xE0E040BF",
            "VOL +" to "0xE0E0E01F",
            "VOL −" to "0xE0E0D02F",
            "MUTE" to "0xE0E0F00F"
        ),
        "LG" to mapOf(
            "POWER" to "0x20DF10EF",
            "VOL +" to "0x20DF40BF",
            "VOL −" to "0x20DFC03F",
            "MUTE" to "0x20DF906F"
        ),
        "Vizio" to mapOf(
            "POWER" to "0x20DF10EF",
            "VOL +" to "0x20DF40BF",
            "VOL −" to "0x20DFC03F",
            "MUTE" to "0x20DF906F"
        ),
        "TCL" to mapOf(
            "POWER" to "0xE0E040BF",
            "VOL +" to "0xE0E0E01F",
            "VOL −" to "0xE0E0D02F",
            "MUTE" to "0xE0E0F00F"
        ),
        "Hisense" to mapOf(
            "POWER" to "0x20DF10EF",
            "VOL +" to "0x20DF40BF",
            "VOL −" to "0x20DFC03F",
            "MUTE" to "0x20DF906F"
        ),
        "Philips" to mapOf(
            "POWER" to "0x20DF10EF",
            "VOL +" to "0x20DF40BF",
            "VOL −" to "0x20DFC03F",
            "MUTE" to "0x20DF906F"
        ),
        "Roku" to mapOf(
            "POWER" to "0x20DF10EF",
            "VOL +" to "0x20DF40BF",
            "VOL −" to "0x20DFC03F",
            "MUTE" to "0x20DF906F"
        )
    )

    private val sony = mapOf(
        "POWER" to 0xA90,
        "VOL +" to 0x490,
        "VOL −" to 0xC90,
        "MUTE" to 0x290
    )

    fun preset(brand: String, action: String): IrPreset {
        if (brand == "Sony") {
            val code = sony[action] ?: sony.getValue("POWER")
            return IrPreset(
                brand = brand,
                action = action,
                frequencyHz = 40_000,
                pattern = SircCodec.encode12(code)
            )
        }
        return IrPreset(
            brand = brand,
            action = action,
            hex = nec[brand]?.get(action) ?: nec.getValue("Samsung").getValue("POWER")
        )
    }
}

object SircCodec {
    fun encode12(commandAndDevice: Int): List<Int> {
        val result = ArrayList<Int>()
        result += 2400
        result += 600
        val value = commandAndDevice and 0xFFF
        for (bit in 0 until 12) {
            val one = ((value shr bit) and 1) == 1
            result += 600
            result += if (one) 1200 else 600
        }
        result += 600
        result += 20_000
        return result
    }
}
