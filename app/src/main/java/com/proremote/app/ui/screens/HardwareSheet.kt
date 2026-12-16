package com.proremote.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.proremote.app.data.OutputPreference
import com.proremote.app.ir.HardwareStatus
import com.proremote.app.ir.UsbIrDeviceInfo
import com.proremote.app.ui.components.TactileSurface
import com.proremote.app.ui.components.remoteIcon
import com.proremote.app.ui.theme.Cream
import com.proremote.app.ui.theme.Hairline
import com.proremote.app.ui.theme.Ink
import com.proremote.app.ui.theme.Mustard
import com.proremote.app.ui.theme.Paper
import com.proremote.app.ui.theme.PaperDeep
import com.proremote.app.ui.theme.PaperLight
import com.proremote.app.ui.theme.Sage
import com.proremote.app.ui.theme.SignalOrange
import com.proremote.app.ui.theme.Sky

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HardwareSheet(
    status: HardwareStatus,
    preference: OutputPreference,
    muted: Boolean,
    hapticsEnabled: Boolean,
    onPreference: (OutputPreference) -> Unit,
    onToggleMute: () -> Unit,
    onToggleHaptics: () -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PaperLight,
        contentColor = Ink,
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(44.dp)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(Ink.copy(alpha = 0.24f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = "IR HARDWARE",
                        style = MaterialTheme.typography.labelMedium,
                        color = Ink.copy(alpha = 0.5f)
                    )
                    Text("SIGNAL BAY", style = MaterialTheme.typography.headlineLarge)
                }
                HardwareChip("CLOSE", selected = false, onClick = onDismiss)
            }

            Spacer(Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatusTile(
                    title = "TRANSMIT",
                    value = if (status.canTransmit) "READY" else "NONE",
                    active = status.canTransmit,
                    modifier = Modifier.weight(1f)
                )
                StatusTile(
                    title = "LEARN",
                    value = if (status.canLearn) "READY" else "TX ONLY",
                    active = status.canLearn,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "OUTPUT ROUTE",
                style = MaterialTheme.typography.labelMedium,
                color = Ink.copy(alpha = 0.5f)
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                OutputPreference.entries.forEach { preferenceOption ->
                    HardwareChip(
                        label = preferenceLabel(preferenceOption),
                        selected = preference == preferenceOption,
                        onClick = { onPreference(preferenceOption) }
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            HardwareCard(
                icon = remoteIcon("bolt"),
                title = "BUILT-IN BLASTER",
                kicker = "CONSUMER IR",
                active = status.builtInEmitter,
                statusText = if (status.builtInEmitter) "DETECTED" else "NOT FOUND",
                color = SignalOrange
            ) {
                Text(
                    text = if (status.builtInEmitter) {
                        val ranges = status.builtInCarrierRanges
                        if (ranges.isEmpty()) {
                            "Android reports an IR emitter. Carrier range is managed by the device."
                        } else {
                            "Carrier support · " + ranges.joinToString(" / ") {
                                "${it.first}–${it.last} Hz"
                            }
                        }
                    } else {
                        "This phone does not expose an Android ConsumerIrManager emitter. USB-C OTG or a 3.5 mm emitter can still work."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Ink.copy(alpha = 0.68f)
                )
            }

            Spacer(Modifier.height(10.dp))

            HardwareCard(
                icon = remoteIcon("usb"),
                title = "USB-C OTG",
                kicker = "USB HOST",
                active = status.usbDevices.isNotEmpty(),
                statusText = when {
                    status.usbTransmitters.isNotEmpty() && status.usbReceivers.isNotEmpty() -> "TX + RX"
                    status.usbTransmitters.isNotEmpty() -> "TRANSMIT"
                    status.usbReceivers.isNotEmpty() -> "RECEIVE"
                    else -> "NOT FOUND"
                },
                color = Sky
            ) {
                if (status.usbDevices.isEmpty()) {
                    Text(
                        text = "Plug in a USB-C OTG IR transmitter or receiver. Android will ask for USB access the first time you use it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Ink.copy(alpha = 0.68f)
                    )
                } else {
                    status.usbDevices.forEach { device ->
                        UsbDeviceRow(device)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            HardwareCard(
                icon = remoteIcon("headphones"),
                title = "3.5 MM JACK",
                kicker = "AUDIO IR",
                active = status.wiredAudioOutput || status.audioInput,
                statusText = when {
                    status.wiredAudioOutput && status.audioInput -> "TX + RX"
                    status.wiredAudioOutput -> "TRANSMIT"
                    status.audioInput -> "RECEIVE"
                    else -> "NOT FOUND"
                },
                color = Mustard
            ) {
                Text(
                    text = when {
                        status.wiredAudioOutput && status.audioInput ->
                            "Wired audio output and microphone input are available. A 3.5 mm IR emitter can transmit; a 3.5 mm receiver can learn."
                        status.wiredAudioOutput ->
                            "Wired audio output detected. A 3.5 mm IR emitter is available for transmit."
                        status.audioInput ->
                            "Audio input is available. A 3.5 mm IR receiver can be used for learning."
                        else ->
                            "No wired audio accessory detected. Connect a 3.5 mm IR emitter or receiver (or a USB-C audio adapter)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Ink.copy(alpha = 0.68f)
                )
            }

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Paper)
                    .border(1.dp, Hairline, RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("CLICK ACOUSTICS", style = MaterialTheme.typography.labelMedium)
                    Text(
                        text = if (muted) "Muted" else "Synthesized rubber click",
                        style = MaterialTheme.typography.bodySmall,
                        color = Ink.copy(alpha = 0.55f)
                    )
                }
                Switch(
                    checked = !muted,
                    onCheckedChange = { onToggleMute() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Ink,
                        checkedTrackColor = SignalOrange,
                        uncheckedThumbColor = Ink.copy(alpha = 0.6f),
                        uncheckedTrackColor = PaperDeep
                    )
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Paper)
                    .border(1.dp, Hairline, RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("DUAL-STAGE HAPTICS", style = MaterialTheme.typography.labelMedium)
                    Text(
                        text = "Touch-down tick · release snap",
                        style = MaterialTheme.typography.bodySmall,
                        color = Ink.copy(alpha = 0.55f)
                    )
                }
                Switch(
                    checked = hapticsEnabled,
                    onCheckedChange = { onToggleHaptics() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Ink,
                        checkedTrackColor = Mustard,
                        uncheckedThumbColor = Ink.copy(alpha = 0.6f),
                        uncheckedTrackColor = PaperDeep
                    )
                )
            }

            Spacer(Modifier.height(16.dp))
            TactileSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(16.dp),
                color = Ink,
                muted = muted,
                hapticsEnabled = hapticsEnabled,
                onClick = onRefresh
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "RESCAN HARDWARE",
                        style = MaterialTheme.typography.labelLarge,
                        color = Cream
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = "Learning needs a receiver. Phones with only a built-in blaster can transmit, but cannot capture an incoming remote signal. Manual codes and brand presets always work offline.",
                style = MaterialTheme.typography.bodySmall,
                color = Ink.copy(alpha = 0.55f)
            )
        }
    }
}

private fun preferenceLabel(preference: OutputPreference): String = when (preference) {
    OutputPreference.Auto -> "AUTO"
    OutputPreference.BuiltIn -> "BUILT-IN"
    OutputPreference.Usb -> "USB-C"
    OutputPreference.AudioJack -> "3.5 MM"
}

@Composable
private fun StatusTile(
    title: String,
    value: String,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (active) Ink else Paper)
            .border(1.dp, if (active) Ink else Hairline, RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) Cream.copy(alpha = 0.6f) else Ink.copy(alpha = 0.5f)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = if (active) Cream else Ink
        )
    }
}

@Composable
private fun HardwareCard(
    icon: ImageVector,
    title: String,
    kicker: String,
    active: Boolean,
    statusText: String,
    color: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Paper)
            .border(1.dp, Hairline, RoundedCornerShape(22.dp))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(color),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = Ink, modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    kicker,
                    style = MaterialTheme.typography.labelSmall,
                    color = Ink.copy(alpha = 0.45f)
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(percent = 50))
                    .background(if (active) Sage else PaperDeep)
                    .padding(horizontal = 9.dp, vertical = 5.dp)
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = Ink
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun UsbDeviceRow(device: UsbIrDeviceInfo) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = remoteIcon("usb"),
            contentDescription = null,
            tint = Ink.copy(alpha = 0.55f),
            modifier = Modifier
                .padding(top = 2.dp)
                .size(17.dp)
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(device.displayName, style = MaterialTheme.typography.bodyMedium)
            Text(
                device.vidPid,
                style = MaterialTheme.typography.labelSmall,
                color = Ink.copy(alpha = 0.48f)
            )
            Text(
                device.interfaceSummary,
                style = MaterialTheme.typography.labelSmall,
                color = Ink.copy(alpha = 0.48f)
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            if (device.canTransmit) MiniBadge("TX", SignalOrange)
            if (device.canReceive) {
                Spacer(Modifier.height(3.dp))
                MiniBadge("RX", Sky)
            }
        }
    }
}

@Composable
private fun MiniBadge(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = Ink)
    }
}

@Composable
private fun HardwareChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(percent = 50)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) Ink else Color.Transparent)
            .border(1.dp, if (selected) Ink else Ink.copy(alpha = 0.22f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) Cream else Ink
        )
    }
}
