package com.proremote.app.ir

import com.proremote.app.data.IrSignal

data class UsbIrDeviceInfo(
    val deviceName: String,
    val vendorId: Int,
    val productId: Int,
    val manufacturer: String?,
    val product: String?,
    val canTransmit: Boolean,
    val canReceive: Boolean,
    val interfaceSummary: String,
    val outEndpoint: String? = null,
    val inEndpoint: String? = null
) {
    val displayName: String
        get() = product?.takeIf { it.isNotBlank() } ?: deviceName

    val vidPid: String
        get() = "VID %04X · PID %04X".format(vendorId, productId)
}

data class HardwareStatus(
    val builtInEmitter: Boolean = false,
    val builtInCarrierRanges: List<IntRange> = emptyList(),
    val usbDevices: List<UsbIrDeviceInfo> = emptyList(),
    val wiredAudioOutput: Boolean = false,
    val audioInput: Boolean = false
) {
    val usbTransmitters: List<UsbIrDeviceInfo> get() = usbDevices.filter { it.canTransmit }
    val usbReceivers: List<UsbIrDeviceInfo> get() = usbDevices.filter { it.canReceive }
    val canTransmit: Boolean get() = builtInEmitter || usbTransmitters.isNotEmpty() || wiredAudioOutput
    val canLearn: Boolean get() = usbReceivers.isNotEmpty() || audioInput
}

sealed interface TransmitOutcome {
    data class Sent(val route: String) : TransmitOutcome
    data class NeedsPermission(val message: String) : TransmitOutcome
    data class Unavailable(val message: String) : TransmitOutcome
    data class Failed(val message: String) : TransmitOutcome
}

sealed interface LearnOutcome {
    data class Learned(val signal: IrSignal, val receiver: String) : LearnOutcome
    data class NeedsPermission(val message: String) : LearnOutcome
    data class NoReceiver(val message: String) : LearnOutcome
    data object Timeout : LearnOutcome
    data class Failed(val message: String) : LearnOutcome
}

open class IrHardwareException(message: String) : Exception(message)

class IrHardwareUnavailable(message: String) : IrHardwareException(message)

class UsbPermissionRequired(val deviceName: String) :
    IrHardwareException("Approve USB access for $deviceName, then try again.")

class AudioPermissionRequired :
    IrHardwareException("Microphone access is needed to learn through the 3.5 mm IR receiver.")
