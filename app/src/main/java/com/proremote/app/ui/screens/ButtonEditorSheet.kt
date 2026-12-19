package com.proremote.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.proremote.app.data.ButtonElement
import com.proremote.app.data.ButtonShape
import com.proremote.app.data.ButtonZone
import com.proremote.app.data.ElementKind
import com.proremote.app.data.IrSignal
import com.proremote.app.data.RemoteButton
import com.proremote.app.data.defaultHeight
import com.proremote.app.data.defaultWidth
import com.proremote.app.data.zoneLayout
import com.proremote.app.ir.HardwareStatus
import com.proremote.app.ir.IrCodec
import com.proremote.app.ir.IrParseResult
import com.proremote.app.ui.components.RemoteButtonView
import com.proremote.app.ui.components.RemoteIconLibrary
import com.proremote.app.ui.components.RemoteSymbol
import com.proremote.app.ui.components.SheetDragHandle
import com.proremote.app.ui.components.SymbolCategory
import com.proremote.app.ui.components.TactileSurface
import com.proremote.app.ui.components.remoteIcon
import com.proremote.app.ui.components.remoteSymbol
import com.proremote.app.ui.theme.Cream
import com.proremote.app.ui.theme.Graphite
import com.proremote.app.ui.theme.Hairline
import com.proremote.app.ui.theme.Ink
import com.proremote.app.ui.theme.Mustard
import com.proremote.app.ui.theme.Oxblood
import com.proremote.app.ui.theme.Paper
import com.proremote.app.ui.theme.PaperDeep
import com.proremote.app.ui.theme.PaperLight
import com.proremote.app.ui.theme.SignalOrange
import com.proremote.app.ui.theme.SwatchPalette
import java.util.UUID
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ButtonEditorSheet(
    button: RemoteButton,
    sheetState: ModalBottomSheetState,
    hardwareStatus: HardwareStatus,
    muted: Boolean,
    hapticsEnabled: Boolean,
    onDismiss: () -> Unit,
    onSave: (RemoteButton) -> Unit,
    onCaptureLoop: suspend (
        onFrame: (IrSignal, String) -> Unit,
        onNotice: (String) -> Unit
    ) -> Unit
) {
    var draft by remember(button.id) { mutableStateOf(button) }
    var tab by remember(button.id) { mutableStateOf("STYLE") }
    var activeZone by remember(button.id) {
        mutableStateOf(defaultZone(button.shape))
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    val haptic = LocalHapticFeedback.current
    var capturing by remember(button.id) { mutableStateOf(false) }
    var captureToken by remember(button.id) { mutableStateOf(0L) }
    var manualSignalText by remember(button.id, activeZone) {
        mutableStateOf(signalText(draft, activeZone))
    }
    var parseMessage by remember(button.id, activeZone) { mutableStateOf<String?>(null) }

    val latestCapturing = rememberUpdatedState(capturing)
    val latestButtonId = rememberUpdatedState(button.id)
    val latestZone = rememberUpdatedState(activeZone)

    fun updateDraft(next: RemoteButton) {
        draft = next
        onSave(next)
    }

    var symbolQuery by remember(button.id) { mutableStateOf("") }
    var symbolCategory by remember(button.id) { mutableStateOf("ALL") }
    var elementId by remember(button.id) { mutableStateOf<String?>(null) }

    var colorTarget by remember(button.id) { mutableStateOf("BODY") }
    var hexText by remember(button.id) { mutableStateOf(colorHex(button.color)) }
    var hue by remember(button.id) { mutableStateOf(hslOf(button.color)[0]) }
    var saturation by remember(button.id) { mutableStateOf(hslOf(button.color)[1]) }
    var lightness by remember(button.id) { mutableStateOf(hslOf(button.color)[2]) }

    val zones = draft.shape.zoneLayout

    LaunchedEffect(draft.shape) {
        if (activeZone !in zones) {
            capturing = false
            activeZone = defaultZone(draft.shape)
        }
    }

    LaunchedEffect(button.id, activeZone) {
        capturing = false
    }

    LaunchedEffect(capturing, button.id, activeZone) {
        if (!capturing) return@LaunchedEffect
        val token = captureToken + 1
        captureToken = token
        val sessionButtonId = button.id
        val sessionZone = activeZone
        try {
            onCaptureLoop(
                { signal, receiver ->
                    if (latestCapturing.value &&
                        latestButtonId.value == sessionButtonId &&
                        latestZone.value == sessionZone
                    ) {
                        manualSignalText = signal.hexCode?.takeIf { it.isNotBlank() }
                            ?: signal.pattern.joinToString(", ")
                        parseMessage =
                            "CAPTURED · $receiver · ${signal.frequencyHz / 1000} kHz"
                    }
                },
                { notice ->
                    if (latestCapturing.value &&
                        latestButtonId.value == sessionButtonId &&
                        latestZone.value == sessionZone
                    ) {
                        parseMessage = notice
                    }
                }
            )
        } finally {
            if (captureToken == token) capturing = false
        }
    }

    fun selectZone(zone: ButtonZone) {
        if (zone == activeZone) return
        capturing = false
        activeZone = zone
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
        updateDraft(
            if (colorTarget == "BODY") {
                draft.copy(color = color)
            } else {
                draft.copy(textColor = color)
            }
        )
        if (sync) loadColorState(color)
    }

    fun applyHsl() {
        val color = colorFromHsl(hue, saturation, lightness)
        setTargetColor(color, sync = false)
        hexText = colorHex(color)
    }

    fun applySignal(signal: IrSignal?) {
        updateDraft(draft.withZoneSignal(activeZone, signal))
        if (signal != null) {
            manualSignalText = signal.hexCode?.takeIf { it.isNotBlank() }
                ?: signal.pattern.joinToString(", ")
        }
    }

    fun assignManual() {
        val text = manualSignalText.trim()
        if (text.isEmpty()) {
            applySignal(null)
            parseMessage = null
            return
        }
        when (val result = IrCodec.parseAny(text)) {
            is IrParseResult.Success -> {
                updateDraft(draft.withZoneSignal(activeZone, result.signal))
                parseMessage =
                    "ASSIGNED · ${activeZone.label} · ${result.signal.frequencyHz / 1000} kHz"
            }
            is IrParseResult.Error -> parseMessage = result.message
        }
    }

    fun stopCapture(message: String? = "CAPTURE STOPPED · LAST CODE KEPT") {
        capturing = false
        if (message != null) parseMessage = message
    }

    fun beginCapture() {
        if (capturing) return
        capturing = true
        parseMessage = "LISTENING · POINT YOUR REMOTE AT THE RECEIVER"
    }

    val recordPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            beginCapture()
        } else {
            parseMessage = "Microphone permission is required for 3.5 mm capture."
        }
    }

    fun requestCapture() {
        if (capturing) {
            stopCapture()
            return
        }
        val needsMic = hardwareStatus.usbReceivers.isEmpty() && hardwareStatus.audioInput
        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (needsMic && !hasMic) {
            recordPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else {
            beginCapture()
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            stopCapture(message = null)
            onSave(draft)
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = PaperLight,
        contentColor = Ink,
        dragHandle = { SheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PaperLight)
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp)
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
                    TactileSurface(
                        modifier = Modifier.size(40.dp),
                        shape = CircleShape,
                        color = SignalOrange,
                        muted = muted,
                        hapticsEnabled = hapticsEnabled,
                        pressedScale = 0.90f,
                        onClick = {
                            stopCapture(message = null)
                            onSave(draft)
                            onDismiss()
                        }
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = remoteIcon("check"),
                                contentDescription = "Done editing",
                                tint = Ink,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(146.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Graphite, Color(0xFF12110E))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(20.dp))
                        .drawBehind {
                            val step = 14.dp.toPx()
                            var x = step / 2f
                            while (x < size.width) {
                                var y = step / 2f
                                while (y < size.height) {
                                    drawCircle(
                                        color = Color.White.copy(alpha = 0.05f),
                                        radius = 0.8f,
                                        center = Offset(x, y)
                                    )
                                    y += step
                                }
                                x += step
                            }
                        },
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
                        zoneSelectionMode = zones.size > 1,
                        onZoneSelected = { selectZone(it) },
                        highlightedZone = if (zones.size > 1) activeZone else null,
                        modifier = Modifier
                            .size(
                                width = draft.width.coerceIn(64f, 230f).dp,
                                height = draft.height.coerceIn(48f, 190f).dp
                            )
                            .rotate(draft.rotation)
                    )
                }

                if (zones.size > 1) {
                    Spacer(Modifier.height(10.dp))
                    ZoneSelector(
                        button = draft,
                        activeZone = activeZone,
                        muted = muted,
                        hapticsEnabled = hapticsEnabled,
                        onZone = { selectZone(it) }
                    )
                }

                Spacer(Modifier.height(12.dp))

                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Hairline.copy(alpha = 0.55f))
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(top = 12.dp, bottom = 24.dp)
            ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(percent = 50))
                    .background(PaperLight)
                    .border(1.dp, Hairline, RoundedCornerShape(percent = 50))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                InspectorSegment(
                    label = "STYLE",
                    icon = "palette",
                    active = tab == "STYLE",
                    modifier = Modifier.weight(1f)
                ) { tab = "STYLE" }
                InspectorSegment(
                    label = "IR SIGNAL",
                    icon = "bolt",
                    active = tab == "IR",
                    modifier = Modifier.weight(1f)
                ) { tab = "IR" }
            }

            if (tab == "STYLE") {
                StyleTab(
                    draft = draft,
                    onDraft = { updateDraft(it) },
                    symbolQuery = symbolQuery,
                    onSymbolQuery = { symbolQuery = it },
                    symbolCategory = symbolCategory,
                    onSymbolCategory = { symbolCategory = it },
                    elementId = elementId,
                    onElementId = { elementId = it },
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
                    onResetCorners = { updateDraft(draft.copy(cornerRadii = emptyList())) },
                    activeZone = activeZone,
                    zoneCount = zones.size
                )
            } else {
                IrTab(
                    zone = activeZone,
                    capturing = capturing,
                    parseMessage = parseMessage,
                    manualText = manualSignalText,
                    onManualText = { text ->
                        manualSignalText = text
                        parseMessage = when (val result = IrCodec.parseAny(text)) {
                            is IrParseResult.Success -> "READY · ${result.signal.summary()}"
                            is IrParseResult.Error -> null
                        }
                    },
                    onClear = {
                        applySignal(null)
                        manualSignalText = ""
                        parseMessage = "SIGNAL CLEARED"
                    },
                    onToggleCapture = { requestCapture() },
                    onAssign = {
                        if (capturing) stopCapture(message = null)
                        assignManual()
                        if (parseMessage?.startsWith("ASSIGNED") == true) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    }
                )
            }
            }
        }
    }
}

@Composable
private fun ZoneSelector(
    button: RemoteButton,
    activeZone: ButtonZone,
    muted: Boolean,
    hapticsEnabled: Boolean,
    onZone: (ButtonZone) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        button.shape.zoneLayout.forEach { zone ->
            val selected = zone == activeZone
            val assigned = button.signalForZone(zone) != null
            TactileSurface(
                modifier = Modifier.height(34.dp),
                shape = RoundedCornerShape(percent = 50),
                color = if (selected) Ink else PaperLight,
                muted = muted,
                hapticsEnabled = hapticsEnabled,
                pressedScale = 0.94f,
                elevation = if (selected) 4.dp else 1.dp,
                onClick = { onZone(zone) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = zone.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) Cream else Ink
                    )
                    if (assigned) {
                        Spacer(Modifier.width(5.dp))
                        Box(
                            Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(SignalOrange)
                        )
                    }
                }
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
    elementId: String?,
    onElementId: (String?) -> Unit,
    colorTarget: String,
    onColorTarget: (String) -> Unit,
    hexText: String,
    onHexText: (String) -> Unit,
    hue: Float,
    saturation: Float,
    lightness: Float,
    onHsl: (Float, Float, Float) -> Unit,
    onSwatch: (Int) -> Unit,
    onResetCorners: () -> Unit,
    activeZone: ButtonZone,
    zoneCount: Int
) {
    val selectedElement = draft.elements.firstOrNull { it.id == elementId }

    fun addElement(kind: ElementKind, content: String) {
        val element = ButtonElement(
            id = UUID.randomUUID().toString(),
            kind = kind,
            content = content,
            width = if (kind == ElementKind.Text) 62f else 38f,
            height = if (kind == ElementKind.Text) 24f else 38f,
            textSize = draft.textSize.coerceAtLeast(9f)
        )
        onDraft(draft.copy(elements = draft.elements + element))
        onElementId(element.id)
    }

    fun updateSelectedElement(transform: (ButtonElement) -> ButtonElement) {
        val id = elementId ?: return
        onDraft(
            draft.copy(
                elements = draft.elements.map { if (it.id == id) transform(it) else it }
            )
        )
    }

    EditorCard(index = "01", title = "APPEARANCE") {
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

    EditorCard(index = "02", title = "GEOMETRY") {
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
        Spacer(Modifier.height(12.dp))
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

    EditorCard(index = "03", title = "CONTENT & ZONE") {
        if (zoneCount > 1) {
            StudioField(
                value = draft.zones[activeZone]?.label.orEmpty(),
                onValueChange = { onDraft(draft.withZoneLabel(activeZone, it)) },
                label = "ZONE LABEL · ${activeZone.label}",
                placeholder = "OPTIONAL"
            )
            Spacer(Modifier.height(8.dp))
            StudioField(
                value = draft.zones[activeZone]?.symbol.orEmpty(),
                onValueChange = { onDraft(draft.withZoneSymbol(activeZone, it)) },
                label = "ZONE SYMBOL KEY",
                placeholder = "POWER · VOLUME · UP"
            )
            Spacer(Modifier.height(6.dp))
            FlowRowSimple {
                listOf(
                    "power", "up", "down", "left", "right", "ok",
                    "volume", "home", "back", "menu", "play", "pause", "plus"
                ).forEach { key ->
                    val symbol = remoteSymbol(key)
                    val active = draft.zones[activeZone]?.symbol == key
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) SignalOrange else PaperDeep)
                            .border(
                                1.dp,
                                if (active) Ink else Ink.copy(alpha = 0.12f),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onDraft(draft.withZoneSymbol(activeZone, key)) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = symbol?.vector ?: remoteIcon("ok"),
                            contentDescription = key,
                            tint = Ink,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            StudioSlider(
                label = "ZONE MARK SIZE",
                value = draft.zones[activeZone]?.textSize ?: 12f,
                range = 6f..32f,
                suffix = "sp"
            ) { onDraft(draft.withZoneTextSize(activeZone, it)) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SwatchPalette.forEach { color ->
                    Swatch(
                        color = color,
                        selected = draft.zones[activeZone]?.color == color.toArgb(),
                        onClick = { onDraft(draft.withZoneColor(activeZone, color.toArgb())) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            StudioChip("CLEAR ZONE OVERRIDES", false) {
                onDraft(
                    draft.withZoneLabel(activeZone, null)
                        .withZoneSymbol(activeZone, null)
                        .withZoneTextSize(activeZone, null)
                        .withZoneColor(activeZone, null)
                )
            }
        } else {
            FlowRowSimple {
                StudioChip("+ SYMBOL", false) { addElement(ElementKind.Symbol, "power") }
                StudioChip("+ TEXT", false) { addElement(ElementKind.Text, "TEXT") }
                draft.elements.forEach { element ->
                    StudioChip(
                        label = if (element.kind == ElementKind.Symbol) {
                            element.content.uppercase()
                        } else {
                            "T·${element.content.take(10).uppercase()}"
                        },
                        selected = element.id == elementId
                    ) { onElementId(element.id) }
                }
            }
            if (selectedElement != null) {
                Spacer(Modifier.height(8.dp))
                StudioChip("DELETE ELEMENT", false) {
                    onDraft(draft.copy(elements = draft.elements.filterNot { it.id == selectedElement.id }))
                    onElementId(null)
                }
            }
            if (selectedElement?.kind == ElementKind.Text) {
                Spacer(Modifier.height(8.dp))
                StudioField(
                    value = selectedElement.content,
                    onValueChange = { value -> updateSelectedElement { it.copy(content = value) } },
                    label = "TEXT CONTENT",
                    placeholder = "CH +"
                )
                StudioSlider(
                    label = "ELEMENT TEXT SIZE",
                    value = selectedElement.textSize,
                    range = 5f..48f,
                    suffix = "sp"
                ) { value -> updateSelectedElement { it.copy(textSize = value) } }
            }

            Spacer(Modifier.height(12.dp))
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
            val hasText = draft.label.isNotBlank() ||
                draft.secondaryLabel.isNotBlank() ||
                selectedElement?.kind == ElementKind.Text
            if (hasText) {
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

            Spacer(Modifier.height(12.dp))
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
                shape = RoundedCornerShape(12.dp),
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
                            selected = selectedElement?.let {
                                it.kind == ElementKind.Symbol && it.content == symbol.key
                            } == true,
                            onClick = {
                                if (selectedElement?.kind == ElementKind.Symbol) {
                                    updateSelectedElement { it.copy(content = symbol.key) }
                                } else {
                                    addElement(ElementKind.Symbol, symbol.key)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorCard(
    index: String,
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Paper)
            .border(1.dp, Hairline.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(SignalOrange),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = index,
                    style = MaterialTheme.typography.labelSmall,
                    color = Ink
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = Ink.copy(alpha = 0.62f)
            )
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(Hairline.copy(alpha = 0.55f))
            )
        }
        Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun IrTab(
    zone: ButtonZone,
    capturing: Boolean,
    parseMessage: String?,
    manualText: String,
    onManualText: (String) -> Unit,
    onClear: () -> Unit,
    onToggleCapture: () -> Unit,
    onAssign: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(SignalOrange)
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text(
                    text = zone.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Ink
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = "UNIVERSAL IR INPUT",
                style = MaterialTheme.typography.labelSmall,
                color = Ink.copy(alpha = 0.45f)
            )
            Spacer(Modifier.weight(1f))
            if (capturing) LiveCaptureBadge()
        }

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = manualText,
            onValueChange = onManualText,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = {
                Text("NEC HEX · PRONTO HEX · RAW", style = MaterialTheme.typography.labelSmall)
            },
            placeholder = {
                Text(
                    text = "0x20DF10EF · 0000 006D … · 9000, 4500 …",
                    style = MaterialTheme.typography.bodySmall,
                    color = Ink.copy(alpha = 0.38f)
                )
            },
            trailingIcon = {
                if (manualText.isNotEmpty()) {
                    IconButton(onClick = onClear) {
                        Icon(
                            imageVector = remoteIcon("close"),
                            contentDescription = "Clear IR code",
                            tint = Ink.copy(alpha = 0.55f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
            shape = RoundedCornerShape(12.dp),
            colors = fieldColors()
        )

        Spacer(Modifier.height(10.dp))

        CaptureToggle(
            active = capturing,
            modifier = Modifier.fillMaxWidth(),
            onClick = onToggleCapture
        )

        Spacer(Modifier.height(8.dp))

        val canAssign = manualText.isNotBlank()
        ActionKey(
            label = "ASSIGN TO ${zone.label}",
            color = if (canAssign) SignalOrange else PaperDeep,
            textColor = if (canAssign) Ink else Ink.copy(alpha = 0.38f),
            muted = false,
            hapticsEnabled = true,
            enabled = canAssign,
            modifier = Modifier.fillMaxWidth(),
            onClick = onAssign
        )

        if (parseMessage != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = parseMessage,
                style = MaterialTheme.typography.labelMedium,
                color = Ink.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
private fun CaptureToggle(
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    TactileSurface(
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (active) Oxblood else Mustard,
        muted = false,
        hapticsEnabled = true,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (active) {
                LiveDot(color = Cream)
                Spacer(Modifier.width(8.dp))
            } else {
                Icon(
                    imageVector = remoteIcon("sensor"),
                    contentDescription = null,
                    tint = Ink,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(7.dp))
            }
            Text(
                text = if (active) "STOP CAPTURE" else "AUTO CAPTURE",
                style = MaterialTheme.typography.labelLarge,
                color = if (active) Cream else Ink
            )
        }
    }
}

@Composable
private fun LiveDot(color: Color) {
    val transition = rememberInfiniteTransition(label = "capture-pulse")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "capture-alpha"
    )
    Box(
        Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = alpha))
    )
}

@Composable
private fun LiveCaptureBadge() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        LiveDot(color = Oxblood)
        Spacer(Modifier.width(6.dp))
        Text(
            text = "LIVE",
            style = MaterialTheme.typography.labelSmall,
            color = Oxblood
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
private fun InspectorSegment(
    label: String,
    icon: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    TactileSurface(
        modifier = modifier.height(42.dp),
        shape = RoundedCornerShape(percent = 50),
        color = if (active) Ink else PaperLight,
        muted = false,
        hapticsEnabled = true,
        pressedScale = 0.96f,
        elevation = if (active) 5.dp else 1.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = remoteIcon(icon),
                contentDescription = null,
                tint = if (active) SignalOrange else Ink.copy(alpha = 0.7f),
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) Cream else Ink
            )
        }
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
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = fieldColors()
    )
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Ink,
    unfocusedBorderColor = Hairline.copy(alpha = 0.85f),
    focusedContainerColor = PaperLight,
    unfocusedContainerColor = Paper.copy(alpha = 0.42f),
    cursorColor = SignalOrange,
    focusedLabelColor = Ink.copy(alpha = 0.72f),
    unfocusedLabelColor = Ink.copy(alpha = 0.42f),
    focusedTextColor = Ink,
    unfocusedTextColor = Ink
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
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = SignalOrange,
                activeTrackColor = Ink,
                inactiveTrackColor = PaperDeep,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent
            )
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
        shape = RoundedCornerShape(12.dp),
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

private fun defaultZone(shape: ButtonShape): ButtonZone {
    val zones = shape.zoneLayout
    return if (ButtonZone.CENTER in zones) ButtonZone.CENTER
    else zones.firstOrNull() ?: ButtonZone.CENTER
}

private fun signalText(button: RemoteButton, zone: ButtonZone): String {
    val signal = button.signalForZone(zone)
    return signal?.hexCode?.takeIf { it.isNotBlank() }
        ?: signal?.pattern?.joinToString(", ").orEmpty()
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
