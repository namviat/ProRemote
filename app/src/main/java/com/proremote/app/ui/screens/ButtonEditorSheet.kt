package com.proremote.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.proremote.app.data.ButtonShape
import com.proremote.app.data.DPadDirection
import com.proremote.app.data.IrSignal
import com.proremote.app.data.RemoteButton
import com.proremote.app.data.defaultHeight
import com.proremote.app.data.defaultWidth
import com.proremote.app.ir.HardwareStatus
import com.proremote.app.ir.IrCodec
import com.proremote.app.ir.IrParseResult
import com.proremote.app.ir.LearnOutcome
import com.proremote.app.ir.PresetLibrary
import com.proremote.app.ui.components.RemoteButtonView
import com.proremote.app.ui.components.RemoteIconLibrary
import com.proremote.app.ui.components.TactileSurface
import com.proremote.app.ui.components.remoteIcon
import com.proremote.app.ui.theme.Cream
import com.proremote.app.ui.theme.Hairline
import com.proremote.app.ui.theme.Ink
import com.proremote.app.ui.theme.Mustard
import com.proremote.app.ui.theme.Oxblood
import com.proremote.app.ui.theme.Paper
import com.proremote.app.ui.theme.PaperDeep
import com.proremote.app.ui.theme.PaperLight
import com.proremote.app.ui.theme.SignalOrange
import com.proremote.app.ui.theme.SwatchPalette
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ButtonEditorSheet(
    button: RemoteButton,
    learning: Boolean,
    hardwareStatus: HardwareStatus,
    muted: Boolean,
    hapticsEnabled: Boolean,
    onDismiss: () -> Unit,
    onSave: (RemoteButton) -> Unit,
    onDelete: (String) -> Unit,
    onTestFire: (IrSignal) -> Unit,
    onLearn: suspend () -> LearnOutcome,
    onNotify: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(button.id) { mutableStateOf(button) }
    var direction by remember(button.id) { mutableStateOf(defaultDirection(button.shape)) }
    val directions = directionsFor(draft.shape)
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current

    var hexText by remember(button.id) { mutableStateOf("") }
    var rawText by remember(button.id) { mutableStateOf("") }
    var carrierText by remember(button.id) { mutableStateOf("38000") }
    var inputMode by remember(button.id) { mutableStateOf("RAW") }
    var parseMessage by remember(button.id) { mutableStateOf<String?>(null) }
    var colorText by remember(button.id) { mutableStateOf(colorHex(button.color)) }
    var presetBrand by remember(button.id) { mutableStateOf("Samsung") }
    var presetAction by remember(button.id) { mutableStateOf("POWER") }

    LaunchedEffect(draft.shape) {
        if (direction !in directionsFor(draft.shape)) {
            direction = defaultDirection(draft.shape)
        }
    }

    LaunchedEffect(button.id, direction) {
        val signal = directSignal(draft, direction)
        hexText = signal?.hexCode.orEmpty()
        rawText = signal?.pattern?.joinToString(", ").orEmpty()
        carrierText = (signal?.frequencyHz ?: 38_000).toString()
        inputMode = if (signal?.hexCode != null) "HEX" else "RAW"
        parseMessage = null
    }

    fun applySignal(signal: IrSignal?) {
        draft = draft.withSignal(direction, signal)
        if (signal != null) {
            rawText = signal.pattern.joinToString(", ")
            hexText = signal.hexCode.orEmpty()
            carrierText = signal.frequencyHz.toString()
        }
    }

    fun resolveSignal(): IrSignal? {
        val carrier = IrCodec.carrierOrDefault(carrierText)
        if (inputMode == "HEX" && hexText.isNotBlank()) {
            return when (val result = IrCodec.parseHex(hexText, carrier)) {
                is IrParseResult.Success -> result.signal
                is IrParseResult.Error -> {
                    parseMessage = result.message
                    null
                }
            }
        }
        if (inputMode == "RAW" && rawText.isNotBlank()) {
            return when (val result = IrCodec.parseRaw(rawText, carrier)) {
                is IrParseResult.Success -> result.signal
                is IrParseResult.Error -> {
                    parseMessage = result.message
                    null
                }
            }
        }
        return directSignal(draft, direction)
    }

    fun testFire() {
        val signal = resolveSignal()
        if (signal == null) {
            if (parseMessage == null) parseMessage = "Assign or paste an IR signal first."
            return
        }
        parseMessage = "READY · ${signal.summary()}"
        onTestFire(signal)
    }

    fun save() {
        val signal = resolveSignal()
        if ((hexText.isNotBlank() || rawText.isNotBlank()) && signal == null) return
        onSave(draft.withSignal(direction, signal))
        onDismiss()
    }

    fun launchLearn() {
        val target = direction
        scope.launch {
            val outcome = onLearn()
            when (outcome) {
                is LearnOutcome.Learned -> {
                    draft = draft.withSignal(target, outcome.signal)
                    rawText = outcome.signal.pattern.joinToString(", ")
                    hexText = outcome.signal.hexCode.orEmpty()
                    carrierText = outcome.signal.frequencyHz.toString()
                    inputMode = "RAW"
                    parseMessage = "LEARNED · ${outcome.receiver}"
                }
                is LearnOutcome.NeedsPermission -> parseMessage = outcome.message
                is LearnOutcome.NoReceiver -> parseMessage = outcome.message
                is LearnOutcome.Failed -> parseMessage = outcome.message
                LearnOutcome.Timeout -> parseMessage =
                    "No signal captured. Point your remote at the receiver and try again."
            }
        }
    }

    val recordPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchLearn() else parseMessage = "Microphone permission is required for 3.5 mm learning."
    }

    fun requestLearn() {
        val needsMic = hardwareStatus.usbReceivers.isEmpty() && hardwareStatus.audioInput
        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (needsMic && !hasMic) {
            recordPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else {
            launchLearn()
        }
    }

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
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Eyebrow("BUTTON LAB")
                    Text(
                        text = draft.label.ifBlank { "UNTITLED" },
                        style = MaterialTheme.typography.headlineLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StudioChip("CLOSE", selected = false, onClick = onDismiss)
            }

            Spacer(Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Paper)
                    .border(1.dp, Hairline, RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center
            ) {
                RemoteButtonView(
                    button = draft,
                    muted = muted,
                    hapticsEnabled = hapticsEnabled,
                    editMode = false,
                    selected = false,
                    onFire = {},
                    onSelect = {},
                    modifier = Modifier.size(
                        width = draft.width.coerceIn(64f, 220f).dp,
                        height = draft.height.coerceIn(48f, 190f).dp
                    )
                )
            }

            EditorSection("FORM") {
                FlowRowSimple {
                    ButtonShape.entries.forEach { shape ->
                        StudioChip(
                            label = shapeLabel(shape),
                            selected = draft.shape == shape,
                            onClick = {
                                draft = draft.copy(
                                    shape = shape,
                                    width = shape.defaultWidth,
                                    height = shape.defaultHeight
                                )
                                direction = defaultDirection(shape)
                            }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                StudioField(
                    value = draft.label,
                    onValueChange = { draft = draft.copy(label = it.take(24)) },
                    label = "LABEL",
                    placeholder = "POWER"
                )
            }

            EditorSection("GLYPH") {
                FlowRowSimple {
                    RemoteIconLibrary.forEach { item ->
                        IconChoice(
                            icon = item.vector,
                            label = item.label,
                            selected = draft.icon == item.key,
                            onClick = { draft = draft.copy(icon = item.key) }
                        )
                    }
                    IconChoice(
                        icon = remoteIcon("edit"),
                        label = "TEXT",
                        selected = draft.icon == "text",
                        onClick = { draft = draft.copy(icon = "text") }
                    )
                }
            }

            EditorSection("COLOR") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    SwatchPalette.forEach { color ->
                        Swatch(
                            color = color,
                            selected = draft.color == color.toArgb(),
                            onClick = {
                                draft = draft.copy(color = color.toArgb())
                                colorText = colorHex(color.toArgb())
                            }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StudioField(
                        value = colorText,
                        onValueChange = { value ->
                            colorText = value
                            parseColor(value)?.let { draft = draft.copy(color = it) }
                        },
                        label = "CUSTOM HEX",
                        placeholder = "#F2B441",
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    StudioChip(
                        label = "INK",
                        selected = draft.textColor == Ink.toArgb(),
                        onClick = {
                            draft = draft.copy(
                                textColor = if (draft.textColor == Ink.toArgb()) {
                                    Cream.toArgb()
                                } else {
                                    Ink.toArgb()
                                }
                            )
                        }
                    )
                }
            }

            EditorSection("IR SIGNAL") {
                if (directions.size > 1) {
                    FlowRowSimple {
                        directions.forEach { key ->
                            StudioChip(
                                label = DPadDirection.label(key),
                                selected = direction == key,
                                onClick = { direction = key }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioChip("HEX", inputMode == "HEX") { inputMode = "HEX" }
                    StudioChip("RAW", inputMode == "RAW") { inputMode = "RAW" }
                }

                Spacer(Modifier.height(10.dp))
                if (inputMode == "HEX") {
                    StudioField(
                        value = hexText,
                        onValueChange = { hexText = it; parseMessage = null },
                        label = "HEX CODE",
                        placeholder = "0x20DF10EF"
                    )
                } else {
                    StudioField(
                        value = rawText,
                        onValueChange = { rawText = it; parseMessage = null },
                        label = "RAW MICROSECONDS",
                        placeholder = "9000, 4500, 560, 560"
                    )
                }
                Spacer(Modifier.height(8.dp))
                StudioField(
                    value = carrierText,
                    onValueChange = { carrierText = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = "CARRIER HZ",
                    placeholder = "38000",
                    keyboardType = KeyboardType.Number
                )

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionKey(
                        label = "TEST FIRE",
                        color = Ink,
                        textColor = Cream,
                        muted = muted,
                        hapticsEnabled = hapticsEnabled,
                        modifier = Modifier.weight(1f),
                        onClick = { testFire() }
                    )
                    ActionKey(
                        label = if (learning) "LISTENING…" else "LEARN",
                        color = Mustard,
                        textColor = Ink,
                        muted = muted,
                        hapticsEnabled = hapticsEnabled,
                        enabled = !learning,
                        loading = learning,
                        modifier = Modifier.weight(1f),
                        onClick = { requestLearn() }
                    )
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = parseMessage
                        ?: directSignal(draft, direction)?.summary()
                        ?: "NO SIGNAL ASSIGNED",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (parseMessage?.contains("READY") == true ||
                        parseMessage?.contains("LEARNED") == true
                    ) {
                        Ink
                    } else {
                        Ink.copy(alpha = 0.62f)
                    }
                )

                Spacer(Modifier.height(14.dp))
                Eyebrow("QUICK ASSIGN")
                Spacer(Modifier.height(7.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    PresetLibrary.brands.forEach { brand ->
                        StudioChip(
                            label = brand.uppercase(),
                            selected = presetBrand == brand,
                            onClick = { presetBrand = brand }
                        )
                    }
                }
                Spacer(Modifier.height(7.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    PresetLibrary.actions.forEach { action ->
                        StudioChip(
                            label = action,
                            selected = presetAction == action,
                            onClick = {
                                presetAction = action
                                val signal = PresetLibrary.preset(presetBrand, action).toSignal()
                                if (signal != null) {
                                    applySignal(signal)
                                    parseMessage = "PRESET · $presetBrand $action"
                                } else {
                                    parseMessage = "That preset could not be encoded."
                                }
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionKey(
                    label = "DELETE",
                    color = Oxblood,
                    textColor = Cream,
                    muted = muted,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDelete(draft.id)
                        onDismiss()
                    }
                )
                ActionKey(
                    label = "SAVE BUTTON",
                    color = SignalOrange,
                    textColor = Ink,
                    muted = muted,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(2f),
                    onClick = { save() }
                )
            }
        }
    }
}

private fun defaultDirection(shape: ButtonShape): String = when (shape) {
    ButtonShape.VerticalRocker -> DPadDirection.Up
    ButtonShape.HorizontalPill -> DPadDirection.Left
    else -> DPadDirection.Ok
}

private fun directionsFor(shape: ButtonShape): List<String> = when (shape) {
    ButtonShape.DPad -> DPadDirection.all
    ButtonShape.VerticalRocker -> listOf(DPadDirection.Up, DPadDirection.Down)
    ButtonShape.HorizontalPill -> listOf(DPadDirection.Left, DPadDirection.Right)
    else -> listOf(DPadDirection.Ok)
}

private fun directSignal(button: RemoteButton, direction: String): IrSignal? {
    return if (direction == DPadDirection.Ok) button.signal else button.dpadSignals[direction]
}

private fun shapeLabel(shape: ButtonShape): String = when (shape) {
    ButtonShape.Circle -> "CIRCLE"
    ButtonShape.Squircle -> "SQUIRCLE"
    ButtonShape.VerticalRocker -> "V ROCKER"
    ButtonShape.HorizontalPill -> "H PILL"
    ButtonShape.WideBar -> "WIDE BAR"
    ButtonShape.DPad -> "D-PAD"
}

private fun colorHex(color: Int): String = "#%06X".format(0xFFFFFF and color)

private fun parseColor(value: String): Int? {
    val cleaned = value.trim().let { if (it.startsWith("#")) it else "#$it" }
    if (cleaned.length !in 7..9) return null
    return runCatching { android.graphics.Color.parseColor(cleaned) }.getOrNull()
}

@Composable
private fun EditorSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(Modifier.padding(top = 20.dp)) {
        Eyebrow(title)
        Spacer(Modifier.height(9.dp))
        content()
    }
}

@Composable
private fun Eyebrow(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = Ink.copy(alpha = 0.5f)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRowSimple(content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        content()
    }
}

@Composable
private fun StudioChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(percent = 50)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) Ink else Color.Transparent)
            .border(1.dp, if (selected) Ink else Ink.copy(alpha = 0.22f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) Cream else Ink,
            maxLines = 1
        )
    }
}

@Composable
private fun IconChoice(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(52.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(if (selected) SignalOrange else PaperDeep)
                .border(
                    1.dp,
                    if (selected) Ink else Ink.copy(alpha = 0.10f),
                    RoundedCornerShape(13.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Ink else Ink.copy(alpha = 0.78f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun Swatch(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) SignalOrange else Ink.copy(alpha = 0.16f),
                shape = CircleShape
            )
            .clickable(onClick = onClick)
    )
}

@Composable
private fun StudioField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        placeholder = {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodySmall,
                color = Ink.copy(alpha = 0.38f)
            )
        },
        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Ink,
            unfocusedBorderColor = Hairline,
            focusedContainerColor = Paper,
            unfocusedContainerColor = Paper.copy(alpha = 0.4f),
            cursorColor = SignalOrange,
            focusedLabelColor = Ink,
            unfocusedLabelColor = Ink.copy(alpha = 0.45f)
        )
    )
}

@Composable
private fun ActionKey(
    label: String,
    color: Color,
    textColor: Color,
    muted: Boolean,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    onClick: () -> Unit
) {
    TactileSurface(
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(16.dp),
        color = color,
        muted = muted,
        hapticsEnabled = hapticsEnabled,
        enabled = enabled && !loading,
        onClick = onClick
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = textColor,
                    strokeWidth = 2.dp
                )
            } else {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
