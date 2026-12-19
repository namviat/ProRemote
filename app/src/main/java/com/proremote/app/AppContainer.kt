package com.proremote.app

import android.content.Context
import com.proremote.app.data.ProfileRepository
import com.proremote.app.ir.AudioJackIrHardware
import com.proremote.app.ir.BuiltInIrHardware
import com.proremote.app.ir.IrHardwareManager
import com.proremote.app.ir.UsbIrHardware
import com.proremote.app.updater.AppUpdater

class AppContainer(context: Context) {
    val profileRepository = ProfileRepository(context)
    val usbIrHardware = UsbIrHardware(context)
    val builtInIrHardware = BuiltInIrHardware(context)
    val audioJackIrHardware = AudioJackIrHardware(context)
    val hardwareManager = IrHardwareManager(
        context = context,
        builtIn = builtInIrHardware,
        usb = usbIrHardware,
        audioJack = audioJackIrHardware
    )
    val appUpdater = AppUpdater(context)
}
