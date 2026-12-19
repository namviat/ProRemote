package com.proremote.app.ir

import android.content.Context
import com.proremote.app.data.IrSignal
import com.proremote.app.data.OutputPreference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope

class IrHardwareManager(
    context: Context,
    val builtIn: BuiltInIrHardware,
    val usb: UsbIrHardware,
    val audioJack: AudioJackIrHardware
) {

    fun detect(): HardwareStatus {
        return HardwareStatus(
            builtInEmitter = builtIn.hasEmitter(),
            builtInCarrierRanges = builtIn.carrierRanges(),
            usbDevices = usb.deviceInfos(),
            wiredAudioOutput = audioJack.hasWiredOutput(),
            audioInput = audioJack.hasAudioInput()
        )
    }

    suspend fun transmit(
        signal: IrSignal,
        preference: OutputPreference = OutputPreference.Auto
    ): TransmitOutcome {
        val status = detect()
        val errors = ArrayList<String>()
        val order = when (preference) {
            OutputPreference.Auto -> listOf(
                OutputPreference.BuiltIn,
                OutputPreference.Usb,
                OutputPreference.AudioJack
            )
            else -> listOf(preference)
        }

        for (route in order) {
            when (route) {
                OutputPreference.BuiltIn -> {
                    if (!status.builtInEmitter) {
                        errors += "No built-in IR blaster."
                        continue
                    }
                    try {
                        builtIn.transmit(signal)
                        return TransmitOutcome.Sent("BUILT-IN IR")
                    } catch (error: Exception) {
                        errors += error.message ?: "Built-in IR failed."
                    }
                }

                OutputPreference.Usb -> {
                    if (status.usbTransmitters.isEmpty()) {
                        errors += "No USB-C OTG IR transmitter."
                        continue
                    }
                    try {
                        usb.transmit(signal)
                        return TransmitOutcome.Sent("USB-C OTG")
                    } catch (error: UsbPermissionRequired) {
                        return TransmitOutcome.NeedsPermission(error.message ?: "USB permission is required.")
                    } catch (error: Exception) {
                        errors += error.message ?: "USB IR failed."
                    }
                }

                OutputPreference.AudioJack -> {
                    if (!status.wiredAudioOutput) {
                        errors += "No wired 3.5 mm audio output detected."
                        continue
                    }
                    try {
                        audioJack.transmit(signal)
                        return TransmitOutcome.Sent("3.5 mm AUDIO JACK")
                    } catch (error: Exception) {
                        errors += error.message ?: "Audio jack IR failed."
                    }
                }

                OutputPreference.Auto -> Unit
            }
        }

        return if (errors.isEmpty()) {
            TransmitOutcome.Unavailable(
                "No IR output hardware found. Connect a USB-C OTG IR transmitter, a 3.5 mm emitter, or use a phone with a built-in blaster."
            )
        } else {
            TransmitOutcome.Unavailable(errors.distinct().joinToString(" · "))
        }
    }

    suspend fun learn(timeoutMs: Long = 8_000L): LearnOutcome {
        val status = detect()
        val errors = ArrayList<String>()

        if (status.usbReceivers.isNotEmpty()) {
            try {
                val signal = usb.learn(timeoutMs)
                return if (signal != null) {
                    LearnOutcome.Learned(signal, "USB-C OTG receiver")
                } else {
                    LearnOutcome.Timeout
                }
            } catch (error: UsbPermissionRequired) {
                return LearnOutcome.NeedsPermission(error.message ?: "USB permission is required.")
            } catch (error: Exception) {
                errors += error.message ?: "USB learning failed."
            }
        }

        if (status.audioInput) {
            try {
                val signal = audioJack.learn(timeoutMs)
                return if (signal != null) {
                    LearnOutcome.Learned(signal, "3.5 mm IR receiver")
                } else {
                    LearnOutcome.Timeout
                }
            } catch (error: AudioPermissionRequired) {
                return LearnOutcome.NeedsPermission(
                    error.message ?: "Microphone access is required for learning."
                )
            } catch (error: Exception) {
                errors += error.message ?: "Audio learning failed."
            }
        }

        if (errors.isNotEmpty()) {
            return LearnOutcome.Failed(errors.distinct().joinToString(" · "))
        }

        return LearnOutcome.NoReceiver(
            "No IR receiver detected. This phone has transmit-only IR hardware. Use manual entry or a brand preset instead."
        )
    }

    /**
     * Keeps every connected IR receiver listening at once until the calling
     * coroutine is cancelled. Each decoded frame is handed to [onFrame] with
     * the receiver name; hardware notices go to [onNotice].
     */
    suspend fun captureLoop(
        onFrame: suspend (IrSignal, String) -> Unit,
        onNotice: suspend (String) -> Unit = {}
    ) = supervisorScope {
        val status = detect()
        val jobs = mutableListOf<Job>()

        if (status.usbReceivers.isNotEmpty()) {
            jobs += launch(Dispatchers.IO) {
                var failures = 0
                while (isActive) {
                    try {
                        val signal = usb.learn(timeoutMs = 2_400L)
                        failures = 0
                        if (signal != null) onFrame(signal, "USB-C OTG receiver")
                    } catch (error: UsbPermissionRequired) {
                        onNotice(error.message ?: "USB permission is required.")
                        break
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: IrHardwareUnavailable) {
                        onNotice(error.message ?: "USB IR receiver disconnected.")
                        break
                    } catch (error: Exception) {
                        failures += 1
                        if (failures >= 3) {
                            onNotice(error.message ?: "USB IR receiver stopped responding.")
                            break
                        }
                        delay(350)
                    }
                }
            }
        }

        if (status.audioInput) {
            jobs += launch(Dispatchers.IO) {
                var failures = 0
                while (isActive) {
                    try {
                        val signal = audioJack.learn(timeoutMs = 2_400L)
                        failures = 0
                        if (signal != null) onFrame(signal, "3.5 mm IR receiver")
                    } catch (error: AudioPermissionRequired) {
                        onNotice(error.message ?: "Microphone access is required.")
                        break
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: IrHardwareUnavailable) {
                        onNotice(error.message ?: "Audio IR receiver unavailable.")
                        break
                    } catch (error: Exception) {
                        failures += 1
                        if (failures >= 3) {
                            onNotice(error.message ?: "Audio IR receiver stopped responding.")
                            break
                        }
                        delay(350)
                    }
                }
            }
        }

        if (jobs.isEmpty()) {
            onNotice(
                "No IR receiver detected. Connect a USB-C OTG IR bridge or a 3.5 mm IR receiver."
            )
        } else {
            jobs.joinAll()
        }
    }
}
