package com.proremote.app.ir

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.proremote.app.data.IrSignal
import com.proremote.app.data.SignalSource
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.withContext

data class UsbPermissionResult(val deviceName: String, val granted: Boolean)

class UsbIrHardware(context: Context) {

    companion object {
        const val ACTION_USB_PERMISSION = "com.proremote.app.USB_PERMISSION"
    }

    private val appContext = context.applicationContext
    private val usbManager = appContext.getSystemService(Context.USB_SERVICE) as UsbManager
    private val _permissionResults = MutableSharedFlow<UsbPermissionResult>(extraBufferCapacity = 8)
    val permissionResults: SharedFlow<UsbPermissionResult> = _permissionResults

    private val permissionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != ACTION_USB_PERMISSION) return
            val device = intent.usbDeviceExtra()
            val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
            _permissionResults.tryEmit(
                UsbPermissionResult(device?.friendlyName() ?: "USB IR hardware", granted)
            )
        }
    }

    init {
        ContextCompat.registerReceiver(
            appContext,
            permissionReceiver,
            IntentFilter(ACTION_USB_PERMISSION),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    fun deviceInfos(): List<UsbIrDeviceInfo> = scanDevices().mapNotNull { paths ->
        val device = paths.device
        val transmitter = paths.transmitter
        val receiver = paths.receiver
        val canTransmit = transmitter != null || paths.hidInterface != null
        val canReceive = receiver != null
        if (!canTransmit && !canReceive) return@mapNotNull null

        val summary = buildList {
            add("USB host")
            if (transmitter != null) add("OUT ${transmitter.endpoint.describe()}")
            if (receiver != null) add("IN ${receiver.endpoint.describe()}")
            if (paths.hidInterface != null && transmitter == null) add("HID control OUT")
        }.joinToString(" · ")

        UsbIrDeviceInfo(
            deviceName = device.deviceName,
            vendorId = device.vendorId,
            productId = device.productId,
            manufacturer = device.manufacturerName,
            product = device.productName,
            canTransmit = canTransmit,
            canReceive = canReceive,
            interfaceSummary = summary,
            outEndpoint = transmitter?.endpoint?.describe(),
            inEndpoint = receiver?.endpoint?.describe()
        )
    }

    suspend fun transmit(signal: IrSignal) = withContext(Dispatchers.IO) {
        if (signal.pattern.isEmpty()) throw IrHardwareException("This button has no IR signal yet.")
        val target = scanDevices().firstOrNull { it.transmitter != null || it.hidInterface != null }
            ?: throw IrHardwareUnavailable("No USB-C OTG IR transmitter detected.")
        val transmitter = target.transmitter
        val device = target.device
        ensurePermission(device)

        val connection = usbManager.openDevice(device)
            ?: throw IrHardwareException("Android could not open ${device.friendlyName()}.")
        val usbInterface = transmitter?.usbInterface ?: target.hidInterface
            ?: throw IrHardwareUnavailable("No writable USB interface found.")
        if (!connection.claimInterface(usbInterface, true)) {
            connection.close()
            throw IrHardwareException("Could not claim the USB IR interface. Unplug and reconnect it.")
        }

        try {
            val payload = encodeFrame(signal)
            val result = when {
                transmitter != null -> connection.bulkTransfer(
                    transmitter.endpoint,
                    payload,
                    payload.size,
                    2500
                )

                usbInterface.interfaceClass == UsbConstants.USB_CLASS_HID -> connection.controlTransfer(
                    0x21,
                    0x09,
                    0x0200,
                    usbInterface.id,
                    payload,
                    payload.size,
                    2500
                )

                else -> -1
            }
            if (result < 0) {
                throw IrHardwareException("The USB IR bridge did not accept the signal.")
            }
        } finally {
            connection.releaseInterface(usbInterface)
            connection.close()
        }
    }

    suspend fun learn(timeoutMs: Long = 8_000L): IrSignal? = withContext(Dispatchers.IO) {
        val target = scanDevices().firstOrNull { it.receiver != null }
            ?: throw IrHardwareUnavailable("No USB-C OTG IR receiver detected.")
        val receiver = target.receiver
            ?: throw IrHardwareUnavailable("No USB-C OTG IR receiver detected.")
        ensurePermission(target.device)

        val connection = usbManager.openDevice(target.device)
            ?: throw IrHardwareException("Android could not open ${target.device.friendlyName()}.")
        val usbInterface = receiver.usbInterface
        if (!connection.claimInterface(usbInterface, true)) {
            connection.close()
            throw IrHardwareException("Could not claim the USB IR receiver interface.")
        }

        val collected = ByteArrayOutputStream()
        val buffer = ByteArray(64)
        val started = SystemClock.elapsedRealtime()
        try {
            while (SystemClock.elapsedRealtime() - started < timeoutMs) {
                ensureActive()
                val read = connection.bulkTransfer(receiver.endpoint, buffer, buffer.size, 450)
                if (read > 0) {
                    collected.write(buffer, 0, read)
                    decodeFrame(collected.toByteArray())?.let { return@withContext it }
                }
            }
            null
        } finally {
            connection.releaseInterface(usbInterface)
            connection.close()
        }
    }

    fun requestPermission(device: UsbDevice): Boolean {
        if (usbManager.hasPermission(device)) return true
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or (
            if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
            )
        val intent = Intent(ACTION_USB_PERMISSION).setPackage(appContext.packageName)
        val pendingIntent = PendingIntent.getBroadcast(appContext, device.deviceId, intent, flags)
        usbManager.requestPermission(device, pendingIntent)
        return false
    }

    private fun ensurePermission(device: UsbDevice) {
        if (!requestPermission(device)) {
            throw UsbPermissionRequired(device.friendlyName())
        }
    }

    private data class EndpointPath(
        val device: UsbDevice,
        val usbInterface: UsbInterface,
        val endpoint: UsbEndpoint
    )

    private data class DevicePaths(
        val device: UsbDevice,
        val transmitter: EndpointPath?,
        val receiver: EndpointPath?,
        val hidInterface: UsbInterface?
    )

    private fun scanDevices(): List<DevicePaths> {
        val result = ArrayList<DevicePaths>()
        val devices = runCatching { usbManager.deviceList.values }.getOrDefault(emptyList())
        for (device in devices) {
            var transmitter: EndpointPath? = null
            var receiver: EndpointPath? = null
            var hidInterface: UsbInterface? = null
            for (index in 0 until device.interfaceCount) {
                val usbInterface = device.getInterface(index)
                val interfaceClass = usbInterface.interfaceClass
                val plausibleIrInterface = interfaceClass == UsbConstants.USB_CLASS_HID ||
                    interfaceClass == UsbConstants.USB_CLASS_COMM ||
                    interfaceClass == UsbConstants.USB_CLASS_CDC_DATA ||
                    interfaceClass == UsbConstants.USB_CLASS_VENDOR_SPEC ||
                    interfaceClass == UsbConstants.USB_CLASS_APP_SPEC
                if (!plausibleIrInterface) continue

                val bootKeyboardOrMouse = interfaceClass == UsbConstants.USB_CLASS_HID &&
                    usbInterface.interfaceSubclass == 1 &&
                    usbInterface.interfaceProtocol in 1..2
                if (bootKeyboardOrMouse) continue

                if (interfaceClass == UsbConstants.USB_CLASS_HID && hidInterface == null) {
                    hidInterface = usbInterface
                }
                for (endpointIndex in 0 until usbInterface.endpointCount) {
                    val endpoint = usbInterface.getEndpoint(endpointIndex)
                    if (endpoint.direction == UsbConstants.USB_DIR_OUT && transmitter == null) {
                        transmitter = EndpointPath(device, usbInterface, endpoint)
                    }
                    if (endpoint.direction == UsbConstants.USB_DIR_IN && receiver == null) {
                        receiver = EndpointPath(device, usbInterface, endpoint)
                    }
                }
            }
            result += DevicePaths(device, transmitter, receiver, hidInterface)
        }
        return result
    }

    private fun encodeFrame(signal: IrSignal): ByteArray {
        val pattern = signal.pattern.take(4096)
        val buffer = ByteBuffer.allocate(10 + pattern.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        buffer.put('P'.code.toByte())
        buffer.put('I'.code.toByte())
        buffer.put('R'.code.toByte())
        buffer.put('1'.code.toByte())
        buffer.putInt(signal.frequencyHz)
        buffer.putShort(pattern.size.toShort())
        pattern.forEach { buffer.putShort(it.coerceIn(1, 65_535).toShort()) }
        return buffer.array()
    }

    private fun decodeFrame(bytes: ByteArray): IrSignal? {
        if (bytes.size >= 10 &&
            bytes[0] == 'P'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'R'.code.toByte() &&
            bytes[3] == '1'.code.toByte()
        ) {
            val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            buffer.position(4)
            val frequency = buffer.int
            val count = buffer.short.toInt() and 0xFFFF
            if (count in 4..4096 && bytes.size >= 10 + count * 2) {
                val pattern = ArrayList<Int>(count)
                repeat(count) {
                    val value = buffer.short.toInt() and 0xFFFF
                    if (value in 1..65_535) pattern += value
                }
                if (pattern.size >= 4) {
                    return IrSignal(
                        frequencyHz = frequency.coerceIn(15_000, 60_000),
                        pattern = pattern,
                        source = SignalSource.LearnedUsb,
                        label = "LEARNED · USB"
                    )
                }
            }
        }

        val fallback = ArrayList<Int>()
        var index = 0
        while (index + 1 < bytes.size) {
            val value = ((bytes[index].toInt() and 0xFF) shl 8) or (bytes[index + 1].toInt() and 0xFF)
            if (value in 80..40_000) fallback += value
            index += 2
        }
        return if (fallback.size >= 4) {
            IrSignal(
                frequencyHz = 38_000,
                pattern = fallback,
                source = SignalSource.LearnedUsb,
                label = "LEARNED · USB"
            )
        } else {
            null
        }
    }
}

private fun UsbDevice.friendlyName(): String =
    productName?.takeIf { it.isNotBlank() } ?: deviceName

private fun UsbEndpoint.describe(): String {
    val kind = when (type) {
        UsbConstants.USB_ENDPOINT_XFER_BULK -> "BULK"
        UsbConstants.USB_ENDPOINT_XFER_INT -> "INT"
        UsbConstants.USB_ENDPOINT_XFER_ISOC -> "ISOC"
        else -> "CTRL"
    }
    return "$kind/${maxPacketSize}B"
}

@Suppress("DEPRECATION")
private fun Intent.usbDeviceExtra(): UsbDevice? {
    return if (Build.VERSION.SDK_INT >= 33) {
        getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
    } else {
        getParcelableExtra(UsbManager.EXTRA_DEVICE)
    }
}
