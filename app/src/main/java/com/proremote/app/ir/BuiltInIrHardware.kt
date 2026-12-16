package com.proremote.app.ir

import android.content.Context
import android.hardware.ConsumerIrManager
import com.proremote.app.data.IrSignal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BuiltInIrHardware(context: Context) {

    private val consumerIr = context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager

    fun hasEmitter(): Boolean = runCatching { consumerIr?.hasIrEmitter() == true }.getOrDefault(false)

    fun carrierRanges(): List<IntRange> = runCatching {
        consumerIr?.carrierFrequencies?.map { it.minFrequency..it.maxFrequency } ?: emptyList()
    }.getOrDefault(emptyList())

    fun supports(frequencyHz: Int): Boolean {
        val ranges = carrierRanges()
        if (ranges.isEmpty()) return hasEmitter()
        return ranges.any { frequencyHz in it }
    }

    suspend fun transmit(signal: IrSignal) = withContext(Dispatchers.Default) {
        val manager = consumerIr ?: throw IrHardwareUnavailable("This device has no built-in IR blaster.")
        if (!hasEmitter()) throw IrHardwareUnavailable("This device has no built-in IR blaster.")
        if (signal.pattern.isEmpty()) throw IrHardwareException("This button has no IR signal yet.")
        try {
            manager.transmit(signal.frequencyHz, signal.pattern.toIntArray())
        } catch (error: Exception) {
            throw IrHardwareException("The built-in blaster rejected that signal: ${error.message ?: "unknown error"}")
        }
    }
}
