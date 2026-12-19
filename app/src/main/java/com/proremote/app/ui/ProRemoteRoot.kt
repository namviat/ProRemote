package com.proremote.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.proremote.app.data.AppSettings
import com.proremote.app.data.ButtonShape
import com.proremote.app.data.ChassisFinish
import com.proremote.app.data.RemoteProfile
import com.proremote.app.ui.components.ProvideTactileFeedback
import com.proremote.app.ui.components.ShapeGlyph
import com.proremote.app.ui.components.TactileSurface
import com.proremote.app.ui.components.remoteIcon
import com.proremote.app.ui.screens.ButtonEditorSheet
import com.proremote.app.ui.screens.HardwareSheet
import com.proremote.app.ui.screens.ProfilesSheet
import com.proremote.app.ui.screens.RemoteSwitcherOverlay
import com.proremote.app.ui.screens.StudioCanvas
import com.proremote.app.ui.screens.StudioCanvasMetrics
import com.proremote.app.ui.theme.Cream
import com.proremote.app.ui.theme.Hairline
import com.proremote.app.ui.theme.Ink
import com.proremote.app.ui.theme.Oxblood
import com.proremote.app.ui.theme.Paper
import com.proremote.app.ui.theme.PaperDeep
import com.proremote.app.ui.theme.PaperLight
import com.proremote.app.ui.theme.SignalOrange
import com.proremote.app.ui.theme.style
import com.proremote.app.updater.UpdateState
import kotlin.math.roundToInt

private val MenuSurface = Color(0xFFF7F5F0)
private val Signal = Color(0xFFFF5500)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ProRemoteRoot(viewModel: RemoteViewModel) {
    val store by viewModel.store.collectAsStateWithLifecycle()
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val hardware by viewModel.hardwareStatus.collectAsStateWithLifecycle()
    val update by viewModel.updateState.collectAsStateWithLifecycle()
    val activeProfile = store.activeProfile
    val settings = store.settings
    var menuOpen by remember { mutableStateOf(false) }
    var canvasMetrics by remember { mutableStateOf(StudioCanvasMetrics()) }
    val density = LocalDensity.current
    val editingButtonId = ui.editingButtonId
    val editorSheetState = remember(editingButtonId, density) {
        ModalBottomSheetState(
            skipPartiallyExpanded = false,
            density = density,
            confirmValueChange = { true }
        )
    }

    LaunchedEffect(ui.editMode) {
        if (ui.editMode) menuOpen = false
    }

    ProvideTactileFeedback {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(listOf(PaperLight, Paper, PaperDeep))
                )
        ) {
            Column(Modifier.fillMaxSize()) {
                StudioCanvas(
                    profile = activeProfile,
                    settings = settings,
                    editMode = ui.editMode,
                    selectedButtonId = ui.selectedButtonId,
                    selectedElementId = ui.selectedElementId,
                    onCreateRemote = { viewModel.createRemote() },
                    onOpenSwitcher = { viewModel.showSwitcher(true) },
                    onSelect = { viewModel.selectButton(it) },
                    onSelectElement = { viewModel.selectElement(it) },
                    onOpenEditor = { viewModel.openButtonEditor(it) },
                    onMove = { id, x, y -> viewModel.moveButton(id, x, y) },
                    onResize = { id, width, height -> viewModel.resizeButton(id, width, height) },
                    onRotate = { id, rotation -> viewModel.rotateButton(id, rotation) },
                    onUpdateElement = { buttonId, elementId, transform ->
                        viewModel.updateElement(buttonId, elementId, transform)
                    },
                    onDeleteElement = { buttonId, elementId ->
                        viewModel.deleteElement(buttonId, elementId)
                    },
                    onDeleteButton = { viewModel.deleteButton(it) },
                    onFire = { button, direction -> viewModel.fire(button, direction) },
                    onFireRepeat = { button, direction ->
                        viewModel.fire(button, direction, repeat = true)
                    },
                    onMetrics = { canvasMetrics = it },
                    modifier = Modifier.weight(1f)
                )

                AnimatedVisibility(
                    visible = ui.editMode,
                    enter = slideInVertically { it / 2 } + fadeIn(),
                    exit = slideOutVertically { it / 2 } + fadeOut()
                ) {
                    StudioDock(
                        settings = settings,
                        activeProfile = activeProfile,
                        selected = ui.selectedButtonId != null,
                        muted = settings.muted,
                        hapticsEnabled = settings.hapticsEnabled,
                        onAddShape = { shape ->
                            viewModel.addButton(
                                shape = shape,
                                canvasWidthDp = canvasMetrics.widthDp,
                                canvasHeightDp = canvasMetrics.heightDp,
                                topInsetDp = canvasMetrics.topInsetDp
                            )
                        },
                        onToggleSnap = { viewModel.toggleSnap() },
                        onToggleGuides = { viewModel.toggleSmartGuides() },
                        onDuplicate = { ui.selectedButtonId?.let { viewModel.duplicateButton(it) } },
                        onLayer = { front -> ui.selectedButtonId?.let { viewModel.layerButton(it, front) } },
                        onDelete = { ui.selectedButtonId?.let { viewModel.deleteButton(it) } },
                        onChassis = { finish ->
                            activeProfile?.id?.let { viewModel.setChassis(it, finish) }
                        },
                        onManage = { viewModel.showProfiles(true) }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(12.dp)
            ) {
                FloatingModeKey(
                    editing = ui.editMode,
                    muted = settings.muted,
                    hapticsEnabled = settings.hapticsEnabled,
                    onClick = {
                        if (ui.editMode) {
                            viewModel.setEditMode(false)
                        } else {
                            menuOpen = true
                        }
                    }
                )
            }

            if (update.info != null && !ui.editMode && !menuOpen) {
                UpdateAvailableCard(
                    state = update,
                    onLater = { viewModel.dismissUpdate() },
                    onUpdate = { viewModel.startUpdate() },
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            if (menuOpen) {
                MenuOverlay(
                    activeProfile = activeProfile,
                    profiles = store.profiles,
                    muted = settings.muted,
                    hapticsEnabled = settings.hapticsEnabled,
                    irReady = hardware.canTransmit,
                    onDismiss = { menuOpen = false },
                    onEditLayout = {
                        menuOpen = false
                        viewModel.setEditMode(true)
                    },
                    onSelectProfile = {
                        viewModel.selectProfile(it)
                        menuOpen = false
                    },
                    onCreateRemote = {
                        menuOpen = false
                        viewModel.createRemote()
                    },
                    onRenameProfile = { id, name -> viewModel.renameProfile(id, name) },
                    onDuplicateProfile = { viewModel.duplicateProfile(it) },
                    onDeleteProfile = { viewModel.deleteProfile(it) },
                    onMute = { viewModel.toggleMuted() },
                    onHardware = {
                        menuOpen = false
                        viewModel.showHardware(true)
                    }
                )
            }
        }

        ui.editingButtonId?.let { id ->
            activeProfile?.buttons?.firstOrNull { it.id == id }?.let { button ->
                ButtonEditorSheet(
                    button = button,
                    sheetState = editorSheetState,
                    hardwareStatus = hardware,
                    muted = settings.muted,
                    hapticsEnabled = settings.hapticsEnabled,
                    onDismiss = { viewModel.closeButtonEditor() },
                    onSave = { button ->
                        activeProfile?.id?.let { viewModel.updateButtonDebounced(it, button) }
                    },
                    onCaptureLoop = { onFrame, onNotice ->
                        viewModel.captureLoop(onFrame, onNotice)
                    }
                )
            }
        }

        if (ui.showHardware) {
            HardwareSheet(
                status = hardware,
                preference = settings.outputPreference,
                muted = settings.muted,
                hapticsEnabled = settings.hapticsEnabled,
                onPreference = { viewModel.setOutputPreference(it) },
                onToggleMute = { viewModel.toggleMuted() },
                onToggleHaptics = { viewModel.toggleHaptics() },
                onRefresh = { viewModel.refreshHardware() },
                onDismiss = { viewModel.showHardware(false) }
            )
        }

        if (ui.showProfiles) {
            ProfilesSheet(
                profiles = store.profiles,
                activeProfileId = activeProfile?.id.orEmpty(),
                settings = settings,
                muted = settings.muted,
                hapticsEnabled = settings.hapticsEnabled,
                onSelect = { viewModel.selectProfile(it) },
                onCreate = { viewModel.createProfile(it) },
                onRename = { id, name -> viewModel.renameProfile(id, name) },
                onDuplicate = { viewModel.duplicateProfile(it) },
                onDelete = { viewModel.deleteProfile(it) },
                onToggleSnap = { viewModel.toggleSnap() },
                onToggleGuides = { viewModel.toggleSmartGuides() },
                onGridSize = { viewModel.setGridSize(it) },
                onChassis = { finish ->
                    activeProfile?.id?.let { viewModel.setChassis(it, finish) }
                },
                onDismiss = { viewModel.showProfiles(false) }
            )
        }

        if (ui.showSwitcher) {
            RemoteSwitcherOverlay(
                profiles = store.profiles,
                activeProfileId = activeProfile?.id.orEmpty(),
                settings = settings,
                onSelectProfile = { viewModel.selectProfile(it) },
                onCreateRemote = { viewModel.createRemote() },
                onDismiss = { viewModel.showSwitcher(false) }
            )
        }
    }
}

@Composable
private fun FloatingModeKey(
    editing: Boolean,
    muted: Boolean,
    hapticsEnabled: Boolean,
    onClick: () -> Unit
) {
    if (editing) {
        TactileSurface(
            modifier = Modifier
                .height(44.dp)
                .wrapContentWidth(),
            shape = RoundedCornerShape(percent = 50),
            color = SignalOrange,
            muted = muted,
            hapticsEnabled = hapticsEnabled,
            pressedScale = 0.94f,
            elevation = 7.dp,
            onClick = onClick
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .wrapContentWidth()
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = remoteIcon("check"),
                        contentDescription = null,
                        tint = Ink,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "DONE",
                        style = MaterialTheme.typography.labelLarge,
                        color = Ink
                    )
                }
            }
        }
    } else {
        TactileSurface(
            modifier = Modifier.size(44.dp),
            shape = CircleShape,
            color = PaperLight,
            muted = muted,
            hapticsEnabled = hapticsEnabled,
            pressedScale = 0.92f,
            elevation = 7.dp,
            onClick = onClick
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = remoteIcon("menu"),
                    contentDescription = "Open menu",
                    tint = Ink,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun UpdateAvailableCard(
    state: UpdateState,
    onLater: () -> Unit,
    onUpdate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val busy = state.downloading || state.installing
    val progress = state.progress.coerceIn(0f, 1f)

    TactileSurface(
        modifier = modifier
            .fillMaxWidth(0.86f)
            .widthIn(max = 330.dp),
        shape = RoundedCornerShape(22.dp),
        color = PaperLight,
        muted = false,
        hapticsEnabled = false,
        pressedScale = 1f,
        elevation = 18.dp
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(SignalOrange)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "UPDATE AVAILABLE",
                    style = MaterialTheme.typography.labelMedium,
                    color = Ink.copy(alpha = 0.52f)
                )
            }
            Spacer(Modifier.height(9.dp))
            Text(
                text = "A newer ProRemote build is ready. Install it in place - your saved remotes stay untouched.",
                style = MaterialTheme.typography.bodySmall,
                color = Ink.copy(alpha = 0.66f)
            )
            Spacer(Modifier.height(14.dp))

            if (busy) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (state.installing) {
                            "LAUNCHING INSTALLER..."
                        } else {
                            "DOWNLOADING UPDATE..."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Ink.copy(alpha = 0.6f),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${(progress * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = Ink
                    )
                }
                Spacer(Modifier.height(7.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(PaperDeep)
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .background(SignalOrange)
                    )
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    UpdateKey(
                        label = "LATER",
                        color = PaperDeep,
                        textColor = Ink,
                        modifier = Modifier.weight(1f),
                        onClick = onLater
                    )
                    UpdateKey(
                        label = "UPDATE",
                        color = SignalOrange,
                        textColor = Ink,
                        modifier = Modifier.weight(1f),
                        onClick = onUpdate
                    )
                }
            }
        }
    }
}

@Composable
private fun UpdateKey(
    label: String,
    color: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    TactileSurface(
        modifier = modifier.height(44.dp),
        shape = RoundedCornerShape(11.dp),
        color = color,
        muted = false,
        hapticsEnabled = true,
        onClick = onClick
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = textColor
            )
        }
    }
}

@Composable
private fun MenuOverlay(
    activeProfile: RemoteProfile?,
    profiles: List<RemoteProfile>,
    muted: Boolean,
    hapticsEnabled: Boolean,
    irReady: Boolean,
    onDismiss: () -> Unit,
    onEditLayout: () -> Unit,
    onSelectProfile: (String) -> Unit,
    onCreateRemote: () -> Unit,
    onRenameProfile: (String, String) -> Unit,
    onDuplicateProfile: (String) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onMute: () -> Unit,
    onHardware: () -> Unit
) {
    var presetsOpen by remember { mutableStateOf(false) }
    var renamingId by remember { mutableStateOf<String?>(null) }
    var renameText by remember { mutableStateOf("") }

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Ink.copy(alpha = 0.18f))
                .clickable(onClick = onDismiss)
        )
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .displayCutoutPadding()
                .padding(top = 58.dp, start = 12.dp, end = 12.dp)
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .imePadding()
                .shadow(20.dp, RoundedCornerShape(18.dp), clip = false)
                .clip(RoundedCornerShape(18.dp))
                .background(MenuSurface)
                .border(1.dp, Hairline.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                .verticalScroll(rememberScrollState())
                .padding(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(SignalOrange)
                        .border(1.dp, Ink.copy(alpha = 0.3f), CircleShape)
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = activeProfile?.name ?: "NO REMOTE",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "LIVE REMOTE · ${activeProfile?.buttons?.size ?: 0} KEYS",
                        style = MaterialTheme.typography.labelSmall,
                        color = Ink.copy(alpha = 0.42f)
                    )
                }
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Ink.copy(alpha = 0.08f))
            )
            MenuRow(
                icon = "edit",
                title = "EDIT LAYOUT",
                subtitle = if ((activeProfile?.buttons?.size ?: 0) > 0) {
                    "Arrange keys, zones & signals"
                } else {
                    "Start by spawning your first key"
                },
                onClick = onEditLayout
            ) {
                Text(
                    text = "STUDIO",
                    style = MaterialTheme.typography.labelSmall,
                    color = Ink.copy(alpha = 0.5f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, Ink.copy(alpha = 0.14f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                )
            }
            MenuRow(
                icon = "dpad",
                title = "REMOTES / PRESETS",
                subtitle = "Switch, create, rename, duplicate, delete",
                onClick = {
                    presetsOpen = !presetsOpen
                    if (!presetsOpen) renamingId = null
                }
            ) {
                Text(
                    text = profiles.size.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Ink,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Signal)
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                )
            }

            if (presetsOpen) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Ink.copy(alpha = 0.035f))
                        .border(1.dp, Ink.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (profiles.isEmpty()) {
                        Text(
                            text = "NO LAYOUTS YET · CREATE ONE BELOW",
                            style = MaterialTheme.typography.labelSmall,
                            color = Ink.copy(alpha = 0.4f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        )
                    }
                    profiles.forEach { profile ->
                        PresetRow(
                            profile = profile,
                            active = profile.id == activeProfile?.id,
                            renaming = renamingId == profile.id,
                            renameText = renameText,
                            onRenameText = { renameText = it },
                            onOpen = { onSelectProfile(profile.id) },
                            onStartRename = {
                                renamingId = profile.id
                                renameText = profile.name
                            },
                            onCommitRename = {
                                onRenameProfile(profile.id, renameText)
                                renamingId = null
                            },
                            onCancelRename = { renamingId = null },
                            onDuplicate = { onDuplicateProfile(profile.id) },
                            onDelete = { onDeleteProfile(profile.id) }
                        )
                    }
                    TactileSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp),
                        shape = RoundedCornerShape(9.dp),
                        color = PaperLight,
                        muted = muted,
                        hapticsEnabled = hapticsEnabled,
                        pressedScale = 0.96f,
                        elevation = 1.dp,
                        onClick = onCreateRemote
                    ) {
                        Row(
                            Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = remoteIcon("plus"),
                                contentDescription = null,
                                tint = Ink,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "NEW LAYOUT",
                                style = MaterialTheme.typography.labelSmall,
                                color = Ink
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MenuHardwareKey(
                    icon = if (muted) "mute" else "volume",
                    description = if (muted) "Unmute sound" else "Mute sound",
                    active = !muted,
                    modifier = Modifier.weight(1f),
                    onClick = onMute
                )
                MenuHardwareKey(
                    icon = "bolt",
                    description = "IR hardware",
                    active = irReady,
                    modifier = Modifier.weight(1f),
                    onClick = onHardware
                )
            }
        }
    }
}

@Composable
private fun MenuRow(
    icon: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    trailing: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Ink.copy(alpha = 0.06f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = remoteIcon(icon),
                contentDescription = null,
                tint = Signal,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Ink.copy(alpha = 0.45f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        trailing()
    }
}

@Composable
private fun PresetRow(
    profile: RemoteProfile,
    active: Boolean,
    renaming: Boolean,
    renameText: String,
    onRenameText: (String) -> Unit,
    onOpen: () -> Unit,
    onStartRename: () -> Unit,
    onCommitRename: () -> Unit,
    onCancelRename: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(renaming) {
        if (renaming) focusRequester.requestFocus()
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) SignalOrange.copy(alpha = 0.10f) else Color.Transparent)
            .padding(horizontal = 4.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (renaming) {
            OutlinedTextField(
                value = renameText,
                onValueChange = onRenameText,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                            onCancelRename()
                            true
                        } else {
                            false
                        }
                    },
                singleLine = true,
                textStyle = MaterialTheme.typography.labelLarge.copy(color = Ink),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onCommitRename() }),
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Signal,
                    unfocusedBorderColor = Hairline,
                    focusedContainerColor = PaperLight,
                    unfocusedContainerColor = PaperLight,
                    cursorColor = Signal
                )
            )
            IconActionKey("check", "Save name") { onCommitRename() }
            IconActionKey("close", "Cancel rename") { onCancelRename() }
        } else {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpen)
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (active) SignalOrange else Ink.copy(alpha = 0.22f))
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = profile.name,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${profile.buttons.size}K",
                    style = MaterialTheme.typography.labelSmall,
                    color = Ink.copy(alpha = 0.4f)
                )
            }
            IconActionKey("edit", "Rename") { onStartRename() }
            IconActionKey("copy", "Duplicate") { onDuplicate() }
            IconActionKey("delete", "Delete", danger = true) { onDelete() }
        }
    }
}

@Composable
private fun IconActionKey(
    icon: String,
    description: String,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    TactileSurface(
        modifier = Modifier.size(40.dp),
        shape = RoundedCornerShape(9.dp),
        color = PaperLight,
        pressedScale = 0.9f,
        elevation = 1.dp,
        onClick = onClick
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = remoteIcon(icon),
                contentDescription = description,
                tint = if (danger) Oxblood else Ink.copy(alpha = 0.65f),
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun MenuHardwareKey(
    icon: String,
    description: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    TactileSurface(
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (active) PaperLight else PaperDeep,
        pressedScale = 0.94f,
        elevation = if (active) 3.dp else 1.dp,
        onClick = onClick
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = remoteIcon(icon),
                contentDescription = description,
                tint = Ink.copy(alpha = if (active) 0.9f else 0.42f),
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun StudioDock(
    settings: AppSettings,
    activeProfile: RemoteProfile?,
    selected: Boolean,
    muted: Boolean,
    hapticsEnabled: Boolean,
    onAddShape: (ButtonShape) -> Unit,
    onToggleSnap: () -> Unit,
    onToggleGuides: () -> Unit,
    onDuplicate: () -> Unit,
    onLayer: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onChassis: (ChassisFinish) -> Unit,
    onManage: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(PaperLight.copy(alpha = 0.94f))
            .border(
                width = 1.dp,
                color = Hairline.copy(alpha = 0.6f),
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
            )
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SHELL",
                style = MaterialTheme.typography.labelSmall,
                color = Ink.copy(alpha = 0.38f),
                modifier = Modifier.width(48.dp)
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChassisFinish.entries.forEach { finish ->
                    val finishStyle = finish.style()
                    val active = activeProfile?.chassis == finish
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(finishStyle.shell)
                            .border(
                                width = if (active) 2.dp else 1.dp,
                                color = if (active) SignalOrange else finishStyle.shellEdge,
                                shape = CircleShape
                            )
                            .clickable { onChassis(finish) }
                    )
                }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(PaperDeep)
                        .clickable(onClick = onManage),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = remoteIcon("settings"),
                        contentDescription = "Studio settings",
                        tint = Ink,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        DockRow(label = "SPAWN") {
            ButtonShape.entries.forEach { shape ->
                TactileSurface(
                    modifier = Modifier
                        .size(46.dp)
                        .semantics { contentDescription = shapeName(shape) },
                    shape = RoundedCornerShape(14.dp),
                    color = PaperLight,
                    muted = muted,
                    hapticsEnabled = hapticsEnabled,
                    pressedScale = 0.92f,
                    elevation = 2.dp,
                    onClick = { onAddShape(shape) }
                ) {
                    ShapeGlyph(
                        shape = shape,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }

        DockRow(label = "TOOLS") {
            DockKey(
                label = "SNAP",
                icon = "grid",
                active = settings.snapToGrid,
                muted = muted,
                hapticsEnabled = hapticsEnabled,
                onClick = onToggleSnap
            )
            DockKey(
                label = "GUIDES",
                icon = "drag",
                active = settings.smartGuides,
                muted = muted,
                hapticsEnabled = hapticsEnabled,
                onClick = onToggleGuides
            )
            if (selected) {
                Box(
                    Modifier
                        .width(1.dp)
                        .height(22.dp)
                        .background(Hairline)
                )
                DockKey("DUP", "copy", false, muted, hapticsEnabled, onDuplicate)
                DockKey("BACK", "down", false, muted, hapticsEnabled, onClick = { onLayer(false) })
                DockKey("FRONT", "up", false, muted, hapticsEnabled, onClick = { onLayer(true) })
                DockKey("DEL", "delete", false, muted, hapticsEnabled, onDelete, danger = true)
            }
        }
    }
}

@Composable
private fun DockRow(
    label: String,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Ink.copy(alpha = 0.38f),
            modifier = Modifier.width(48.dp)
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
private fun DockKey(
    label: String,
    icon: String,
    active: Boolean,
    muted: Boolean,
    hapticsEnabled: Boolean,
    onClick: () -> Unit,
    danger: Boolean = false
) {
    TactileSurface(
        modifier = Modifier.height(38.dp),
        shape = RoundedCornerShape(12.dp),
        color = when {
            danger -> PaperLight
            active -> Ink
            else -> PaperLight
        },
        muted = muted,
        hapticsEnabled = hapticsEnabled,
        pressedScale = 0.93f,
        elevation = if (active) 5.dp else 1.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = remoteIcon(icon),
                contentDescription = label,
                tint = when {
                    danger -> Oxblood
                    active -> Cream
                    else -> Ink
                },
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = when {
                    danger -> Oxblood
                    active -> Cream
                    else -> Ink
                },
                maxLines = 1
            )
        }
    }
}

private fun shapeName(shape: ButtonShape): String = when (shape) {
    ButtonShape.Circle -> "Circle key"
    ButtonShape.Squircle -> "Squircle key"
    ButtonShape.CapsulePill -> "Capsule key"
    ButtonShape.RoundedRectangle -> "Rounded key"
    ButtonShape.WideBar -> "Wide bar"
    ButtonShape.DPad -> "Solid D-pad"
    ButtonShape.RingDPad -> "Ring D-pad"
    ButtonShape.CrossDPad -> "Cross D-pad"
    ButtonShape.VerticalRocker -> "Vertical rocker"
    ButtonShape.HorizontalPill -> "Horizontal rocker"
    ButtonShape.SculptedPlus -> "Plus key"
    ButtonShape.Chevron -> "Chevron"
    ButtonShape.ArcSegment -> "Arc segment"
}
