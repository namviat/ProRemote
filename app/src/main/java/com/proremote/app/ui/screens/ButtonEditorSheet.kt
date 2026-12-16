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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.proremote.app.data.ButtonShape
import com.proremote.app.data.DPadDirection
import com.proremote.app.data.IrSignal
import com.proremote.app.data.RemoteButton
import com.proremote.app.data.defaultHeight
import com.proremote.app.data.defaultWidth
import com.proremote.app.data.directionKeys
import com.proremote.app.ir.HardwareStatus
import com.proremote.app.ir.IrCodec
import com.proremote.app.ir.IrParseResult
import com.proremote.app.ir.LearnOutcome
import com.proremote.app.ir.PresetLibrary
import com.proremote.app.ui.components.RemoteButtonView
import com.proremote.app.ui.components.RemoteIconLibrary
import com.proremote.app.ui.components.RemoteSymbol
import com.proremote.app.ui.components.SymbolCategory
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
import kotlin.math.roundToInt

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
    onDuplicate: (String) -> Unit,
    onLayer: (String, Boolean) -> Unit,
    onTestFire: (IrSignal) -> Unit,
    onLearn: suspend () -> LearnOutcome
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(button.id) { mutableStateOf(button) }
    var tab by remember(button.id) { mutableStateOf("STYLE") }
    var direction by remember(button.id) { mutableStateOf(defaultDirection(button.shape)) }
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current

    var symbolQuery by remember(button.id) { mutableStateOf("") }
    var symbolCategory by remember(button.id) { mutableStateOf("ALL") }

    var colorTarget by remember(button.id) { mutableStateOf("BODY") }
    var hexText by remember(button.id) { mutableStateOf(colorHex(button.color)) }
    var hue by remember(button.id) { mutableStateOf(hslOf(button.color)[0]) }
    var saturation by remember(button.id) { mutableStateOf(hslOf(button.color)[1]) }
    var lightness by remember(button.id) { mutableStateOf(hslOf(button.color)[2]) }

    var hexSignalText by remember(button.id) { mutableStateOf("") }
    var rawSignalText by remember(button.id) { mutableStateOf("") }
    var carrierText by remember(button.id) { mutableStateOf("38000") }
    var signalMode by remember(button.id) { mutableStateOf("RAW") }
    var parseMessage by remember(button.id) { mutableStateOf<String?>(null) }
    var presetBrand by remember(button.id) { mutableStateOf("Samsung") }
    var presetAction by remember(button.id) { mutableStateOf("POWER") }

    val directions = draft.shape.directionKeys()

    LaunchedEffect(draft.shape) {
        if (direction !in directions) direction = defaultDirection(draft.shape)
    }

    LaunchedEffect(button.id, direction) {
        val signal = directSignal(draft, direction)
        hexSignalText = signal?.hexCode.orEmpty()
        rawSignalText = signal?.pattern?.joinToString(", ").orEmpty()
        carrierText = (signal?.frequencyHz ?: 38_000).toString()
        signalMode = if (signal?.hexCode != null) "HEX" else "RAW"
        parseMessage = null
    }

    fun currentTargetColor(): Int =
        if (colorTarget == "BODY") draft.color else draft.textColor

    fun loadColorState(color: Int) {
        val hsl = hslOf(color)
        hue = hsl[0]
        saturation = hsl[1]
        lightness = hsl[2]
        hexText = colorHex(color)
    }

    fun setTargetColor(color: Int, sync: Boolean = true) {
        draft = if (colorTarget == "BODY") {
            draft.copy(color = color)
        } else {
            draft.copy(textColor = color)
        }
        if (sync) loadColorState(color)
    }

    fun applyHsl() {
        val color = colorFromHsl(hue, saturation, lightness)
        setTargetColor(color, sync = false)
        hexText = colorHex(color)
    }

    fun applySignal(signal: IrSignal?) {
        draft = draft.withSignal(direction, signal)
        if (signal != null) {
            rawSignalText = signal.pattern.joinToString(", ")
            hexSignalText = signal.hexCode.orEmpty()
            carrierText = signal.frequencyHz.toString()
        }
    }

    fun resolveSignal(): IrSignal? {
        val carrier = IrCodec.carrierOrDefault(carrierText)
        if (signalMode == "HEX" && hexSignalText.isNotBlank()) {
            return when (val result = IrCodec.parseHex(hexSignalText, carrier)) {
                is IrParseResult.Success -> result.signal
                is IrParseResult.Error -> {
                    parseMessage = result.message
                    null
                }
            }
        }
        if (signalMode == "RAW" && rawSignalText.isNotBlank()) {
            return when (val result = IrCodec.parseRaw(rawSignalText, carrier)) {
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
        if ((hexSignalText.isNotBlank() || rawSignalText.isNotBlank()) && signal == null) {
            tab = "IR"
            return
        }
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
                    rawSignalText = outcome.signal.pattern.joinToString(", ")
                    hexSignalText = outcome.signal.hexCode.orEmpty()
                    carrierText = outcome.signal.frequencyHz.toString()
                    signalMode = "RAW"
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
                Column(Modifier.weight(1f)) {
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
                    .height(146.dp)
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
                    modifier = Modifier
                        .size(
                            width = draft.width.coerceIn(64f, 230f).dp,
                            height = draft.height.coerceIn(48f, 190f).dp
                        )
                        .rotate(draft.rotation)
                )
            }

            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioTab("STYLE", tab == "STYLE") { tab = "STYLE" }
                StudioTab("IR SIGNAL", tab == "IR") { tab = "IR" }
            }

            if (tab == "STYLE") {
                StyleTab(
                    draft = draft,
                    onDraft = { draft = it },
                    symbolQuery = symbolQuery,
                    onSymbolQuery = { symbolQuery = it },
                    symbolCategory = symbolCategory,
                    onSymbolCategory = { symbolCategory = it },
                    colorTarget = colorTarget,
                    onColorTarget = { target ->
                        colorTarget = target
                        loadColorState(if (target == "BODY") draft.color else draft.textColor)
                    },
                    hexText = hexText,
                    onHexText = { value ->
                        hexText = value
                        parseColor(value)?.let { color ->
                            setTargetColor(color, sync = false)
                            val hsl = hslOf(color)
                            hue = hsl[0]
                            saturation = hsl[1]
                            lightness = hsl[2]
                        }
                    },
                    hue = hue,
                    saturation = saturation,
                    lightness = lightness,
                    onHsl = { h, s, l ->
                        hue = h
                        saturation = s
                        lightness = l
                        applyHsl()
                    },
                    onSwatch = { color -> setTargetColor(color) },
                    onResetCorners = { draft = draft.copy(cornerRadii = emptyList()) }
                )
            } else {
                IrTab(
                    draft = draft,
                    onDraft = { draft = it },
                    direction = direction,
                    directions = directions,
                    onDirection = { direction = it },
                    hardwareStatus = hardwareStatus,
                    learning = learning,
                    parseMessage = parseMessage,
                    signalMode = signalMode,
                    onSignalMode = { signalMode = it },
                    hexSignalText = hexSignalText,
                    onHexSignalText = { hexSignalText = it; parseMessage = null },
                    rawSignalText = rawSignalText,
                    onRawSignalText = { rawSignalText = it; parseMessage = null },
                    carrierText = carrierText,
                    onCarrierText = { carrierText = it.filter { ch -> ch.isDigit() }.take(6) },
                    presetBrand = presetBrand,
                    onPresetBrand = { presetBrand = it },
                    presetAction = presetAction,
                    onPresetAction = { action ->
                        presetAction = action
                        val signal = PresetLibrary.preset(presetBrand, action).toSignal()
                        if (signal != null) {
                            applySignal(signal)
                            parseMessage = "PRESET · $presetBrand $action"
                        } else {
                            parseMessage = "That preset could not be encoded."
                        }
                    },
                    onTestFire = { testFire() },
                    onLearn = { requestLearn() },
                    onClearSignal = {
                        applySignal(null)
                        hexSignalText = ""
                        rawSignalText = ""
                        parseMessage = "SIGNAL CLEARED"
                    }
                )
            }

            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    label = "DUPLICATE",
                    color = PaperDeep,
                    textColor = Ink,
                    muted = muted,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1.2f),
                    onClick = {
                        onDuplicate(draft.id)
                        onDismiss()
                    }
                )
                ActionKey(
                    label = "SAVE KEY",
                    color = SignalOrange,
                    textColor = Ink,
                    muted = muted,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1.4f),
                    onClick = { save() }
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionKey(
                    label = "LAYER BACK",
                    color = PaperDeep,
                    textColor = Ink,
                    muted = muted,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f),
                    onClick = { onLayer(draft.id, false) }
                )
                ActionKey(
                    label = "LAYER FRONT",
                    color = Mustard,
                    textColor = Ink,
                    muted = muted,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f),
                    onClick = { onLayer(draft.id, true) }
                )
            }
        }
    }
}

@Composable
private fun StyleTab(
    draft: RemoteButton,
    onDraft: (RemoteButton) -> Unit,
    symbolQuery: String,
    onSymbolQuery: (String) -> Unit,
    symbolCategory: String,
    onSymbolCategory: (String) -> Unit,
    colorTarget: String,
    onColorTarget: (String) -> Unit,
    hexText: String,
    onHexText: (String) -> Unit,
    hue: Float,
    saturation: Float,
    lightness: Float,
    onHsl: (Float, Float, Float) -> Unit,
    onSwatch: (Int) -> Unit,
    onResetCorners: () -> Unit
) {
    EditorSection("SHAPE LIBRARY") {
        FlowRowSimple {
            ButtonShape.entries.forEach { shape ->
                StudioChip(
                    label = shapeLabel(shape),
                    selected = draft.shape == shape,
                    onClick = {
                        onDraft(
                            draft.copy(
                                shape = shape,
                                width = shape.defaultWidth,
                                height = shape.defaultHeight
                            )
                        )
                    }
                )
            }
        }
    }

    EditorSection("LABEL & TYPOGRAPHY") {
        StudioField(
            value = draft.label,
            onValueChange = { onDraft(draft.copy(label = it.take(28))) },
            label = "PRIMARY LABEL",
            placeholder = "VOL +"
        )
        Spacer(Modifier.height(8.dp))
        StudioField(
            value = draft.secondaryLabel,
            onValueChange = { onDraft(draft.copy(secondaryLabel = it.take(28))) },
            label = "SECONDARY LINE",
            placeholder = "VOL −"
        )
        Spacer(Modifier.height(8.dp))
        StudioSlider(
            label = "TEXT SIZE",
            value = draft.textSize,
            range = 6f..26f,
            suffix = "sp"
        ) { onDraft(draft.copy(textSize = it)) }
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            StudioChip("BOLD", draft.textBold) { onDraft(draft.copy(textBold = !draft.textBold)) }
            StudioChip("MONO", draft.textMono) { onDraft(draft.copy(textMono = !draft.textMono)) }
        }
        Spacer(Modifier.height(8.dp))
        StudioSlider(
            label = "TEXT X",
            value = draft.textOffsetX,
            range = -40f..40f,
            suffix = "dp"
        ) { onDraft(draft.copy(textOffsetX = it)) }
        StudioSlider(
            label = "TEXT Y",
            value = draft.textOffsetY,
            range = -40f..40f,
            suffix = "dp"
        ) { onDraft(draft.copy(textOffsetY = it)) }
        StudioSlider(
            label = "TEXT ROTATION",
            value = draft.textRotation,
            range = 0f..360f,
            suffix = "°"
        ) { onDraft(draft.copy(textRotation = it)) }
    }

    EditorSection("REMOTE SYMBOL LIBRARY") {
        OutlinedTextField(
            value = symbolQuery,
            onValueChange = onSymbolQuery,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("SEARCH SYMBOLS", style = MaterialTheme.typography.labelSmall) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = Ink.copy(alpha = 0.5f)
                )
            },
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors()
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StudioChip("ALL", symbolCategory == "ALL") { onSymbolCategory("ALL") }
            SymbolCategory.all.forEach { category ->
                StudioChip(category, symbolCategory == category) { onSymbolCategory(category) }
            }
        }
        Spacer(Modifier.height(9.dp))
        val filtered = RemoteIconLibrary.filter { symbol ->
            (symbolCategory == "ALL" || symbol.category == symbolCategory) &&
                (symbolQuery.isBlank() || symbol.label.contains(symbolQuery, ignoreCase = true) ||
                    symbol.key.contains(symbolQuery, ignoreCase = true))
        }
        if (filtered.isEmpty()) {
            Text(
                "NO SYMBOLS MATCH THAT SEARCH",
                style = MaterialTheme.typography.labelSmall,
                color = Ink.copy(alpha = 0.4f)
            )
        } else {
            FlowRowSimple {
                filtered.forEach { symbol ->
                    SymbolChoice(
                        symbol = symbol,
                        selected = draft.icon == symbol.key,
                        onClick = { onDraft(draft.copy(icon = symbol.key)) }
                    )
                }
            }
        }
    }

    EditorSection("COLOR & FINISH") {
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            StudioChip("BODY", colorTarget == "BODY") { onColorTarget("BODY") }
            StudioChip("ICON / TEXT", colorTarget == "INK") { onColorTarget("INK") }
            StudioChip("GLOSSY", draft.glossy) { onDraft(draft.copy(glossy = !draft.glossy)) }
        }
        Spacer(Modifier.height(9.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SwatchPalette.forEach { color ->
                Swatch(
                    color = color,
                    selected = currentColor(draft, colorTarget) == color.toArgb(),
                    onClick = { onSwatch(color.toArgb()) }
                )
            }
        }
        Spacer(Modifier.height(9.dp))
        StudioField(
            value = hexText,
            onValueChange = onHexText,
            label = "HEX ${if (colorTarget == "BODY") "BODY" else "INK"}",
            placeholder = "#F2B441"
        )
        Spacer(Modifier.height(6.dp))
        StudioSlider(
            label = "HUE",
            value = hue,
            range = 0f..360f,
            suffix = "°"
        ) { onHsl(it, saturation, lightness) }
        StudioSlider(
            label = "SATURATION",
            value = saturation,
            range = 0f..100f,
            suffix = "%"
        ) { onHsl(hue, it, lightness) }
        StudioSlider(
            label = "LIGHTNESS",
            value = lightness,
            range = 0f..100f,
            suffix = "%"
        ) { onHsl(hue, saturation, it) }
    }

    EditorSection("SHAPE SCULPT") {
        val autoRadii = autoCornerRadii(draft.shape)
        val radii = if (draft.cornerRadii.size == 4) draft.cornerRadii else autoRadii
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            StudioChip("CORNER SCULPT", draft.cornerRadii.size == 4) {
                onDraft(
                    draft.copy(
                        cornerRadii = if (draft.cornerRadii.size == 4) emptyList() else autoRadii
                    )
                )
            }
            StudioChip("RESET", false) { onResetCorners() }
        }
        Spacer(Modifier.height(7.dp))
        listOf("TOP LEFT", "TOP RIGHT", "BOTTOM RIGHT", "BOTTOM LEFT").forEachIndexed { index, label ->
            StudioSlider(
                label = label,
                value = radii[index],
                range = 0f..72f,
                suffix = "dp"
            ) { value ->
                val next = radii.toMutableList()
                next[index] = value
                onDraft(draft.copy(cornerRadii = next))
            }
        }
        StudioSlider(
            label = "EDGE CROP",
            value = draft.cropInset,
            range = 0f..24f,
            suffix = "dp"
        ) { onDraft(draft.copy(cropInset = it)) }
        StudioSlider(
            label = "INNER BEVEL",
            value = draft.bevelDepth,
            range = 0.25f..2.5f,
            suffix = "×"
        ) { onDraft(draft.copy(bevelDepth = it)) }
        StudioSlider(
            label = "ELEVATION",
            value = draft.elevation,
            range = 0.25f..3f,
            suffix = "×"
        ) { onDraft(draft.copy(elevation = it)) }
        StudioSlider(
            label = "ROTATION",
            value = draft.rotation,
            range = 0f..360f,
            suffix = "°"
        ) { onDraft(draft.copy(rotation = it)) }
    }
}

@Composable
private fun IrTab(
    draft: RemoteButton,
    onDraft: (RemoteButton) -> Unit,
    direction: String,
    directions: List<String>,
    onDirection: (String) -> Unit,
    hardwareStatus: HardwareStatus,
    learning: Boolean,
    parseMessage: String?,
    signalMode: String,
    onSignalMode: (String) -> Unit,
    hexSignalText: String,
    onHexSignalText: (String) -> Unit,
    rawSignalText: String,
    onRawSignalText: (String) -> Unit,
    carrierText: String,
    onCarrierText: (String) -> Unit,
    presetBrand: String,
    onPresetBrand: (String) -> Unit,
    presetAction: String,
    onPresetAction: (String) -> Unit,
    onTestFire: () -> Unit,
    onLearn: () -> Unit,
    onClearSignal: () -> Unit
) {
    EditorSection("LIVE LEARN") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(
                        if (hardwareStatus.canLearn) {
                            Color(0xFF3F9B63)
                        } else {
                            Oxblood
                        }
                    )
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = if (hardwareStatus.canLearn) {
                    "RECEIVER READY · ${receiverSummary(hardwareStatus)}"
                } else {
                    "TRANSMIT-ONLY HARDWARE · NO IR RECEIVER"
                },
                style = MaterialTheme.typography.labelSmall,
                color = Ink.copy(alpha = 0.6f)
            )
        }
        Spacer(Modifier.height(8.dp))
        ActionKey(
            label = if (learning) "LISTENING…" else "POINT REMOTE & PRESS TO LEARN",
            color = Mustard,
            textColor = Ink,
            muted = false,
            hapticsEnabled = true,
            enabled = !learning,
            loading = learning,
            modifier = Modifier.fillMaxWidth(),
            onClick = onLearn
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "USB-C OTG and 3.5 mm receivers are detected automatically. A phone with only a built-in blaster can transmit, but cannot capture an incoming signal.",
            style = MaterialTheme.typography.bodySmall,
            color = Ink.copy(alpha = 0.5f)
        )
    }

    EditorSection("MANUAL CODE") {
        if (directions.size > 1) {
            FlowRowSimple {
                directions.forEach { key ->
                    StudioChip(
                        label = DPadDirection.label(key),
                        selected = direction == key,
                        onClick = { onDirection(key) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            StudioChip("HEX", signalMode == "HEX") { onSignalMode("HEX") }
            StudioChip("RAW", signalMode == "RAW") { onSignalMode("RAW") }
            StudioChip("CLEAR", false) { onClearSignal() }
        }
        Spacer(Modifier.height(8.dp))
        if (signalMode == "HEX") {
            StudioField(
                value = hexSignalText,
                onValueChange = onHexSignalText,
                label = "HEX CODE",
                placeholder = "0x20DF10EF"
            )
        } else {
            StudioField(
                value = rawSignalText,
                onValueChange = onRawSignalText,
                label = "RAW MICROSECOND PULSES",
                placeholder = "9000, 4500, 560, 560"
            )
        }
        Spacer(Modifier.height(8.dp))
        StudioField(
            value = carrierText,
            onValueChange = onCarrierText,
            label = "CARRIER FREQUENCY",
            placeholder = "38000",
            keyboardType = KeyboardType.Number
        )
        Spacer(Modifier.height(8.dp))
        ActionKey(
            label = "TEST FIRE",
            color = Ink,
            textColor = Cream,
            muted = false,
            hapticsEnabled = true,
            modifier = Modifier.fillMaxWidth(),
            onClick = onTestFire
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = parseMessage
                ?: directSignal(draft, direction)?.summary()
                ?: "NO SIGNAL ASSIGNED TO ${DPadDirection.label(direction)}",
            style = MaterialTheme.typography.labelMedium,
            color = if (parseMessage?.contains("READY") == true ||
                parseMessage?.contains("LEARNED") == true ||
                parseMessage?.contains("PRESET") == true
            ) {
                Ink
            } else {
                Ink.copy(alpha = 0.58f)
            }
        )
    }

    EditorSection("BRAND QUICK-FILL") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            PresetLibrary.brands.forEach { brand ->
                StudioChip(brand.uppercase(), presetBrand == brand) { onPresetBrand(brand) }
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
                StudioChip(action, presetAction == action) { onPresetAction(action) }
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = "TAP A BRAND, THEN AN ACTION TO FILL THE CURRENT DIRECTION.",
            style = MaterialTheme.typography.labelSmall,
            color = Ink.copy(alpha = 0.4f)
        )
    }
}

@Composable
private fun SymbolChoice(
    symbol: RemoteSymbol,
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
            if (symbol.glyph != null) {
                Text(
                    text = symbol.glyph,
                    style = MaterialTheme.typography.titleLarge,
                    color = Ink
                )
            } else {
                Icon(
                    imageVector = symbol.vector ?: remoteIcon("ok"),
                    contentDescription = symbol.label,
                    tint = if (selected) Ink else Ink.copy(alpha = 0.78f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun StudioTab(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(if (selected) Ink else Color.Transparent)
            .border(
                1.dp,
                if (selected) Ink else Ink.copy(alpha = 0.18f),
                RoundedCornerShape(percent = 50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) Cream else Ink
        )
    }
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
        colors = fieldColors()
    )
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Ink,
    unfocusedBorderColor = Hairline,
    focusedContainerColor = Paper,
    unfocusedContainerColor = Paper.copy(alpha = 0.4f),
    cursorColor = SignalOrange,
    focusedLabelColor = Ink,
    unfocusedLabelColor = Ink.copy(alpha = 0.45f)
)

@Composable
private fun StudioSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    suffix: String = "",
    onChange: (Float) -> Unit
) {
    Column(Modifier.padding(vertical = 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Ink.copy(alpha = 0.5f),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (suffix == "°" || suffix == "dp" || suffix == "sp") {
                    "${value.roundToInt()}$suffix"
                } else {
                    String.format("%.2f%s", value, suffix)
                },
                style = MaterialTheme.typography.labelSmall,
                color = Ink
            )
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range
        )
    }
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

private fun defaultDirection(shape: ButtonShape): String = when (shape) {
    ButtonShape.VerticalRocker -> DPadDirection.Up
    ButtonShape.HorizontalPill -> DPadDirection.Left
    ButtonShape.DPad, ButtonShape.RingDPad, ButtonShape.CrossDPad -> DPadDirection.Ok
    else -> DPadDirection.Ok
}

private fun directSignal(button: RemoteButton, direction: String): IrSignal? {
    return if (direction == DPadDirection.Ok) button.signal else button.dpadSignals[direction]
}

private fun shapeLabel(shape: ButtonShape): String = when (shape) {
    ButtonShape.Circle -> "CIRCLE"
    ButtonShape.Squircle -> "SQUIRCLE"
    ButtonShape.CapsulePill -> "CAPSULE"
    ButtonShape.RoundedRectangle -> "ROUNDED"
    ButtonShape.WideBar -> "WIDE BAR"
    ButtonShape.DPad -> "SOLID D-PAD"
    ButtonShape.RingDPad -> "RING D-PAD"
    ButtonShape.CrossDPad -> "CROSS D-PAD"
    ButtonShape.VerticalRocker -> "V ROCKER"
    ButtonShape.HorizontalPill -> "H ROCKER"
    ButtonShape.SculptedPlus -> "PLUS KEY"
    ButtonShape.Chevron -> "CHEVRON"
    ButtonShape.ArcSegment -> "ARC SEGMENT"
}

private fun autoCornerRadii(shape: ButtonShape): List<Float> = when (shape) {
    ButtonShape.Circle, ButtonShape.DPad, ButtonShape.RingDPad -> List(4) { 48f }
    ButtonShape.Squircle -> List(4) { 28f }
    ButtonShape.CapsulePill, ButtonShape.VerticalRocker, ButtonShape.HorizontalPill ->
        List(4) { 40f }
    ButtonShape.WideBar -> List(4) { 18f }
    else -> List(4) { 20f }
}

private fun currentColor(button: RemoteButton, target: String): Int =
    if (target == "BODY") button.color else button.textColor

private fun colorHex(color: Int): String = "#%06X".format(0xFFFFFF and color)

private fun parseColor(value: String): Int? {
    val cleaned = value.trim().let { if (it.startsWith("#")) it else "#$it" }
    if (cleaned.length !in 7..9) return null
    return runCatching { android.graphics.Color.parseColor(cleaned) }.getOrNull()
}

private fun hslOf(color: Int): List<Float> {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(color, hsl)
    return listOf(hsl[0], hsl[1] * 100f, hsl[2] * 100f)
}

private fun colorFromHsl(hue: Float, saturation: Float, lightness: Float): Int =
    Color.hsl(
        hue = hue.coerceIn(0f, 360f),
        saturation = (saturation / 100f).coerceIn(0f, 1f),
        lightness = (lightness / 100f).coerceIn(0f, 1f)
    ).toArgb()

private fun receiverSummary(status: HardwareStatus): String = when {
    status.usbReceivers.isNotEmpty() -> "USB-C OTG"
    status.audioInput -> "3.5 MM / MIC INPUT"
    else -> "NO RECEIVER"
}
