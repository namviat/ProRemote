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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.proremote.app.data.AppSettings
import com.proremote.app.data.ButtonShape
import com.proremote.app.data.ElementKind
import com.proremote.app.data.RemoteProfile
import com.proremote.app.ui.components.InlineName
import com.proremote.app.ui.components.ProvideTactileFeedback
import com.proremote.app.ui.components.TactileSurface
import com.proremote.app.ui.components.remoteIcon
import com.proremote.app.ui.screens.ButtonEditorSheet
import com.proremote.app.ui.screens.HardwareSheet
import com.proremote.app.ui.screens.ProfilesSheet
import com.proremote.app.ui.screens.RemoteSwitcherOverlay
import com.proremote.app.ui.screens.StudioCanvas
import com.proremote.app.ui.theme.Cream
import com.proremote.app.ui.theme.Hairline
import com.proremote.app.ui.theme.Ink
import com.proremote.app.ui.theme.Mustard
import com.proremote.app.ui.theme.Paper
import com.proremote.app.ui.theme.PaperDeep
import com.proremote.app.ui.theme.PaperLight
import com.proremote.app.ui.theme.SignalOrange
import com.proremote.app.ui.theme.style

@Composable
fun ProRemoteRoot(viewModel: RemoteViewModel) {
    val store by viewModel.store.collectAsStateWithLifecycle()
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val hardware by viewModel.hardwareStatus.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val activeProfile = store.activeProfile
    val settings = store.settings
    val message = ui.message

    LaunchedEffect(message?.id) {
        if (message != null) {
            snackbarHostState.showSnackbar(message.text)
            viewModel.clearMessage(message.id)
        }
    }

    ProvideTactileFeedback {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(PaperLight, Paper, PaperDeep)
                    )
                )
                .safeDrawingPadding()
        ) {
            Column(Modifier.fillMaxSize()) {
                ProTopBar(
                    editMode = ui.editMode,
                    muted = settings.muted,
                    hapticsEnabled = settings.hapticsEnabled,
                    activeProfile = activeProfile,
                    onMode = { viewModel.setEditMode(it) },
                    onMute = { viewModel.toggleMuted() },
                    onProfiles = { viewModel.showProfiles(true) },
                    onHardware = { viewModel.showHardware(true) },
                    onRename = { name ->
                        activeProfile?.id?.let { viewModel.renameProfile(it, name) }
                    }
                )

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
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .border(1.dp, Hairline.copy(alpha = 0.7f), RoundedCornerShape(26.dp))
                )

                AnimatedVisibility(
                    visible = ui.editMode,
                    enter = slideInVertically { it / 2 } + fadeIn(),
                    exit = slideOutVertically { it / 2 } + fadeOut()
                ) {
                    StudioToolbar(
                        settings = settings,
                        selected = ui.selectedButtonId != null,
                        onAddShape = { viewModel.addButton(it) },
                        onToggleSnap = { viewModel.toggleSnap() },
                        onToggleGuides = { viewModel.toggleSmartGuides() },
                        onEditSelected = {
                            ui.selectedButtonId?.let { viewModel.openButtonEditor(it) }
                        },
                        onDuplicateSelected = {
                            ui.selectedButtonId?.let { viewModel.duplicateButton(it) }
                        },
                        onLayerSelected = { front ->
                            ui.selectedButtonId?.let { viewModel.layerButton(it, front) }
                        },
                        onAddElement = { kind -> viewModel.addElement(kind) }
                    )
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            )
        }

        ui.editingButtonId?.let { id ->
            activeProfile?.buttons?.firstOrNull { it.id == id }?.let { button ->
                ButtonEditorSheet(
                    button = button,
                    learning = ui.learning,
                    hardwareStatus = hardware,
                    muted = settings.muted,
                    hapticsEnabled = settings.hapticsEnabled,
                    onDismiss = { viewModel.closeButtonEditor() },
                    onSave = { button ->
                        activeProfile?.id?.let { viewModel.updateButtonDebounced(it, button) }
                    },
                    onDuplicate = { viewModel.duplicateButton(it) },
                    onLayer = { buttonId, front -> viewModel.layerButton(buttonId, front) },
                    onLearn = { viewModel.learnSignal() }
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
private fun ProTopBar(
    editMode: Boolean,
    muted: Boolean,
    hapticsEnabled: Boolean,
    activeProfile: RemoteProfile?,
    onMode: (Boolean) -> Unit,
    onMute: () -> Unit,
    onProfiles: () -> Unit,
    onHardware: () -> Unit,
    onRename: (String) -> Unit
) {
    val chassisStyle = activeProfile?.chassis?.style()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .padding(top = 10.dp, bottom = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SignalOrange),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "PR",
                    style = MaterialTheme.typography.labelLarge,
                    color = Ink
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "PROREMOTE",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1
                )
                Text(
                    text = "HARDWARE STUDIO",
                    style = MaterialTheme.typography.labelSmall,
                    color = Ink.copy(alpha = 0.45f)
                )
            }
            ModeSwitch(editMode = editMode, onMode = onMode)
            Spacer(Modifier.width(8.dp))
            TopIconKey(
                icon = if (muted) "mute" else "audio",
                active = muted,
                contentDescription = if (muted) "Unmute clicks" else "Mute clicks",
                muted = muted,
                hapticsEnabled = hapticsEnabled,
                onClick = onMute
            )
        }

        Spacer(Modifier.height(9.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(PaperDeep.copy(alpha = 0.6f))
                    .border(1.dp, Hairline.copy(alpha = 0.7f), RoundedCornerShape(percent = 50))
                    .clickable(onClick = onProfiles)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(chassisStyle?.shell ?: SignalOrange)
                        .border(1.dp, Ink.copy(alpha = 0.35f), CircleShape)
                )
                Spacer(Modifier.width(7.dp))
                if (activeProfile != null && editMode) {
                    InlineName(
                        name = activeProfile.name,
                        onRename = onRename,
                        textStyle = MaterialTheme.typography.labelMedium,
                        color = Ink,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Text(
                        text = activeProfile?.name ?: "NO REMOTE",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = remoteIcon("dropdown"),
                    contentDescription = "Profiles",
                    tint = Ink.copy(alpha = 0.6f),
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            TopIconKey(
                icon = "bolt",
                active = false,
                contentDescription = "IR hardware",
                muted = muted,
                hapticsEnabled = hapticsEnabled,
                onClick = onHardware
            )
        }
    }
}

@Composable
private fun ModeSwitch(editMode: Boolean, onMode: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(Ink)
            .padding(3.dp)
    ) {
        ModeSegment("USE", !editMode) { onMode(false) }
        ModeSegment("STUDIO", editMode) { onMode(true) }
    }
}

@Composable
private fun ModeSegment(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(if (selected) SignalOrange else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) Ink else Cream.copy(alpha = 0.65f)
        )
    }
}

@Composable
private fun TopIconKey(
    icon: String,
    active: Boolean,
    contentDescription: String,
    muted: Boolean,
    hapticsEnabled: Boolean,
    onClick: () -> Unit
) {
    TactileSurface(
        modifier = Modifier.size(38.dp),
        shape = CircleShape,
        color = if (active) Mustard else PaperDeep,
        muted = muted,
        hapticsEnabled = hapticsEnabled,
        onClick = onClick
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = remoteIcon(icon),
                contentDescription = contentDescription,
                tint = Ink,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun StudioToolbar(
    settings: AppSettings,
    selected: Boolean,
    onAddShape: (ButtonShape) -> Unit,
    onToggleSnap: () -> Unit,
    onToggleGuides: () -> Unit,
    onEditSelected: () -> Unit,
    onDuplicateSelected: () -> Unit,
    onLayerSelected: (Boolean) -> Unit,
    onAddElement: (ElementKind) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ButtonShape.entries.forEach { shape ->
            ToolbarKey(
                label = shapeToolbarLabel(shape),
                icon = shapeToolbarIcon(shape),
                selected = false,
                muted = settings.muted,
                hapticsEnabled = settings.hapticsEnabled,
                onClick = { onAddShape(shape) }
            )
        }

        Box(
            Modifier
                .width(1.dp)
                .height(26.dp)
                .background(Hairline)
        )

        ToolbarKey(
            label = null,
            icon = "grid",
            selected = settings.snapToGrid,
            muted = settings.muted,
            hapticsEnabled = settings.hapticsEnabled,
            onClick = onToggleSnap
        )
        ToolbarKey(
            label = null,
            icon = "drag",
            selected = settings.smartGuides,
            muted = settings.muted,
            hapticsEnabled = settings.hapticsEnabled,
            onClick = onToggleGuides
        )

        if (selected) {
            ToolbarKey(
                label = "SYMBOL",
                icon = "star",
                selected = false,
                muted = settings.muted,
                hapticsEnabled = settings.hapticsEnabled,
                onClick = { onAddElement(ElementKind.Symbol) }
            )
            ToolbarKey(
                label = "TEXT",
                icon = "edit",
                selected = false,
                muted = settings.muted,
                hapticsEnabled = settings.hapticsEnabled,
                onClick = { onAddElement(ElementKind.Text) }
            )
            ToolbarKey(
                label = "EDIT",
                icon = "edit",
                selected = true,
                muted = settings.muted,
                hapticsEnabled = settings.hapticsEnabled,
                onClick = onEditSelected
            )
            ToolbarKey(
                label = "DUP",
                icon = "check",
                selected = false,
                muted = settings.muted,
                hapticsEnabled = settings.hapticsEnabled,
                onClick = onDuplicateSelected
            )
            ToolbarKey(
                label = "FRONT",
                icon = "up",
                selected = false,
                muted = settings.muted,
                hapticsEnabled = settings.hapticsEnabled,
                onClick = { onLayerSelected(true) }
            )
            ToolbarKey(
                label = "BACK",
                icon = "down",
                selected = false,
                muted = settings.muted,
                hapticsEnabled = settings.hapticsEnabled,
                onClick = { onLayerSelected(false) }
            )
        }
    }
}

@Composable
private fun ToolbarKey(
    label: String?,
    icon: String,
    selected: Boolean,
    muted: Boolean,
    hapticsEnabled: Boolean,
    onClick: () -> Unit
) {
    TactileSurface(
        modifier = Modifier.height(40.dp),
        shape = RoundedCornerShape(percent = 50),
        color = if (selected) Mustard else PaperLight,
        muted = muted,
        hapticsEnabled = hapticsEnabled,
        pressedScale = 0.93f,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = if (label == null) 12.dp else 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = remoteIcon(icon),
                contentDescription = label,
                tint = Ink,
                modifier = Modifier.size(15.dp)
            )
            if (label != null) {
                Spacer(Modifier.width(5.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Ink,
                    maxLines = 1
                )
            }
        }
    }
}

private fun shapeToolbarLabel(shape: ButtonShape): String = when (shape) {
    ButtonShape.Circle -> "CIRCLE"
    ButtonShape.Squircle -> "SQUIRCLE"
    ButtonShape.CapsulePill -> "CAPSULE"
    ButtonShape.RoundedRectangle -> "ROUNDED"
    ButtonShape.WideBar -> "WIDE"
    ButtonShape.DPad -> "SOLID D"
    ButtonShape.RingDPad -> "RING D"
    ButtonShape.CrossDPad -> "CROSS D"
    ButtonShape.VerticalRocker -> "V ROCKER"
    ButtonShape.HorizontalPill -> "H ROCKER"
    ButtonShape.SculptedPlus -> "PLUS"
    ButtonShape.Chevron -> "CHEVRON"
    ButtonShape.ArcSegment -> "ARC"
}

private fun shapeToolbarIcon(shape: ButtonShape): String = when (shape) {
    ButtonShape.Circle -> "ok"
    ButtonShape.Squircle -> "home"
    ButtonShape.CapsulePill -> "source"
    ButtonShape.RoundedRectangle -> "menu"
    ButtonShape.WideBar -> "menu"
    ButtonShape.DPad -> "dpad"
    ButtonShape.RingDPad -> "dpad"
    ButtonShape.CrossDPad -> "dpad"
    ButtonShape.VerticalRocker -> "volume"
    ButtonShape.HorizontalPill -> "left"
    ButtonShape.SculptedPlus -> "plus"
    ButtonShape.Chevron -> "up"
    ButtonShape.ArcSegment -> "up"
}
