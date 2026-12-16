package com.proremote.app.data

import com.proremote.app.ir.IrCodec
import com.proremote.app.ir.IrParseResult
import com.proremote.app.ir.PresetLibrary

object StarterProfiles {

    private const val Rubber = 0xFF252522.toInt()
    private const val Cream = 0xFFF5F1E8.toInt()
    private const val SignalOrange = 0xFFF25C2A.toInt()
    private const val Mustard = 0xFFF2B441.toInt()
    private const val Sage = 0xFFA8B5A0.toInt()
    private const val Sky = 0xFF9DB4C0.toInt()
    private const val Oxblood = 0xFF7B332F.toInt()

    private fun nec(hex: String, label: String): IrSignal {
        val result = IrCodec.parseHex(hex, 38_000)
        check(result is IrParseResult.Success) { "Starter IR code failed: $hex" }
        return result.signal.copy(label = label)
    }

    private fun preset(brand: String, action: String): IrSignal =
        checkNotNull(PresetLibrary.preset(brand, action).toSignal()) {
            "Starter preset failed: $brand $action"
        }

    val starterProfile: RemoteProfile = RemoteProfile(
        id = "starter-lounge",
        name = "LOUNGE / TV",
        accentColor = SignalOrange,
        buttons = listOf(
            RemoteButton(
                id = "starter-power",
                label = "POWER",
                icon = "power",
                shape = ButtonShape.Circle,
                x = 22f,
                y = 20f,
                width = 70f,
                height = 70f,
                color = SignalOrange,
                textColor = 0xFF1C1B18.toInt(),
                signal = preset("Samsung", "POWER")
            ),
            RemoteButton(
                id = "starter-input",
                label = "INPUT",
                icon = "input",
                shape = ButtonShape.WideBar,
                x = 112f,
                y = 28f,
                width = 118f,
                height = 54f,
                color = Rubber,
                textColor = Cream,
                signal = nec("0xE0E0DCE3", "INPUT")
            ),
            RemoteButton(
                id = "starter-mute",
                label = "MUTE",
                icon = "mute",
                shape = ButtonShape.Circle,
                x = 266f,
                y = 23f,
                width = 64f,
                height = 64f,
                color = Mustard,
                textColor = 0xFF1C1B18.toInt(),
                signal = preset("Samsung", "MUTE")
            ),
            RemoteButton(
                id = "starter-ch",
                label = "CH",
                icon = "channels",
                shape = ButtonShape.VerticalRocker,
                x = 20f,
                y = 108f,
                width = 66f,
                height = 164f,
                color = Rubber,
                textColor = Cream,
                dpadSignals = mapOf(
                    DPadDirection.Up to nec("0xE0E048B7", "CH +"),
                    DPadDirection.Down to nec("0xE0E008F7", "CH −")
                )
            ),
            RemoteButton(
                id = "starter-dpad",
                label = "NAV",
                icon = "dpad",
                shape = ButtonShape.DPad,
                x = 108f,
                y = 117f,
                width = 146f,
                height = 146f,
                color = Rubber,
                textColor = Cream,
                signal = nec("0xE0E09E61", "OK"),
                dpadSignals = mapOf(
                    DPadDirection.Up to nec("0xE0E006F9", "UP"),
                    DPadDirection.Down to nec("0xE0E08679", "DOWN"),
                    DPadDirection.Left to nec("0xE0E0A659", "LEFT"),
                    DPadDirection.Right to nec("0xE0E046B9", "RIGHT")
                )
            ),
            RemoteButton(
                id = "starter-vol",
                label = "VOL",
                icon = "volume",
                shape = ButtonShape.VerticalRocker,
                x = 274f,
                y = 108f,
                width = 66f,
                height = 164f,
                color = Mustard,
                textColor = 0xFF1C1B18.toInt(),
                dpadSignals = mapOf(
                    DPadDirection.Up to preset("Samsung", "VOL +"),
                    DPadDirection.Down to preset("Samsung", "VOL −")
                )
            ),
            RemoteButton(
                id = "starter-home",
                label = "HOME",
                icon = "home",
                shape = ButtonShape.Squircle,
                x = 20f,
                y = 290f,
                width = 70f,
                height = 70f,
                color = Sage,
                textColor = 0xFF1C1B18.toInt(),
                signal = nec("0xE0E09E61", "HOME")
            ),
            RemoteButton(
                id = "starter-back",
                label = "BACK",
                icon = "back",
                shape = ButtonShape.Squircle,
                x = 104f,
                y = 290f,
                width = 70f,
                height = 70f,
                color = Cream,
                textColor = 0xFF1C1B18.toInt(),
                signal = nec("0xE0E0A25D", "BACK")
            ),
            RemoteButton(
                id = "starter-menu",
                label = "MENU",
                icon = "menu",
                shape = ButtonShape.Squircle,
                x = 188f,
                y = 290f,
                width = 70f,
                height = 70f,
                color = Sky,
                textColor = 0xFF1C1B18.toInt(),
                signal = nec("0xE0E058A7", "MENU")
            ),
            RemoteButton(
                id = "starter-settings",
                label = "SETUP",
                icon = "settings",
                shape = ButtonShape.Squircle,
                x = 272f,
                y = 290f,
                width = 70f,
                height = 70f,
                color = Oxblood,
                textColor = Cream,
                signal = nec("0xE0E0D02F", "SETUP")
            ),
            RemoteButton(
                id = "starter-play",
                label = "PLAY / PAUSE",
                icon = "play",
                shape = ButtonShape.WideBar,
                x = 20f,
                y = 374f,
                width = 162f,
                height = 54f,
                color = Cream,
                textColor = 0xFF1C1B18.toInt(),
                signal = nec("0xE0E0E21D", "PLAY / PAUSE")
            ),
            RemoteButton(
                id = "starter-guide",
                label = "GUIDE",
                icon = "guide",
                shape = ButtonShape.WideBar,
                x = 194f,
                y = 374f,
                width = 150f,
                height = 54f,
                color = Rubber,
                textColor = Cream,
                signal = nec("0xE0E0F20D", "GUIDE")
            ),
            RemoteButton(
                id = "starter-source",
                label = "SOURCE  ·  HDMI",
                icon = "source",
                shape = ButtonShape.HorizontalPill,
                x = 20f,
                y = 444f,
                width = 324f,
                height = 48f,
                color = Mustard,
                textColor = 0xFF1C1B18.toInt(),
                dpadSignals = mapOf(
                    DPadDirection.Left to nec("0xE0E0DCE3", "SOURCE −"),
                    DPadDirection.Right to nec("0xE0E0DCE3", "SOURCE +")
                )
            )
        ),
        createdAt = 0L,
        updatedAt = 0L
    )

    val store: ProfileStore = ProfileStore(
        profiles = listOf(starterProfile),
        activeProfileId = starterProfile.id,
        settings = AppSettings()
    )
}
