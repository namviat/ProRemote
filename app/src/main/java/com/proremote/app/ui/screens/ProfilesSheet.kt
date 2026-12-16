package com.proremote.app.ui.screens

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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.proremote.app.data.AppSettings
import com.proremote.app.data.ChassisFinish
import com.proremote.app.data.RemoteProfile
import com.proremote.app.ui.components.TactileSurface
import com.proremote.app.ui.components.remoteIcon
import com.proremote.app.ui.theme.Cream
import com.proremote.app.ui.theme.Hairline
import com.proremote.app.ui.theme.Ink
import com.proremote.app.ui.theme.Mustard
import com.proremote.app.ui.theme.Paper
import com.proremote.app.ui.theme.PaperDeep
import com.proremote.app.ui.theme.PaperLight
import com.proremote.app.ui.theme.SignalOrange
import com.proremote.app.ui.theme.style

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfilesSheet(
    profiles: List<RemoteProfile>,
    activeProfileId: String,
    settings: AppSettings,
    muted: Boolean,
    hapticsEnabled: Boolean,
    onSelect: (String) -> Unit,
    onCreate: (String) -> Unit,
    onRename: (String, String) -> Unit,
    onDuplicate: (String) -> Unit,
    onDelete: (String) -> Unit,
    onToggleSnap: () -> Unit,
    onToggleGuides: () -> Unit,
    onGridSize: (Float) -> Unit,
    onChassis: (ChassisFinish) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val activeProfile = profiles.firstOrNull { it.id == activeProfileId }
    var newName by remember { mutableStateOf("") }
    var renamingId by remember { mutableStateOf<String?>(null) }
    var renameText by remember { mutableStateOf("") }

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
                        text = "REMOTE WALL",
                        style = MaterialTheme.typography.labelMedium,
                        color = Ink.copy(alpha = 0.5f)
                    )
                    Text("PROFILES", style = MaterialTheme.typography.headlineLarge)
                }
                ProfileChip("CLOSE", false, onDismiss)
            }

            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it.take(24) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    label = { Text("NEW PROFILE", style = MaterialTheme.typography.labelSmall) },
                    placeholder = {
                        Text(
                            "BEDROOM / SOUNDBAR",
                            style = MaterialTheme.typography.bodySmall,
                            color = Ink.copy(alpha = 0.35f)
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Ink,
                        unfocusedBorderColor = Hairline,
                        focusedContainerColor = Paper,
                        unfocusedContainerColor = Paper.copy(alpha = 0.4f),
                        cursorColor = SignalOrange
                    )
                )
                Spacer(Modifier.width(8.dp))
                TactileSurface(
                    modifier = Modifier.size(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = SignalOrange,
                    muted = muted,
                    hapticsEnabled = hapticsEnabled,
                    onClick = {
                        onCreate(newName)
                        newName = ""
                    }
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = remoteIcon("edit"),
                            contentDescription = "Create profile",
                            tint = Ink
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            if (profiles.isEmpty()) {
                Text(
                    text = "NO REMOTES YET · NAME ONE ABOVE AND TAP THE ORANGE KEY",
                    style = MaterialTheme.typography.labelSmall,
                    color = Ink.copy(alpha = 0.45f),
                    modifier = Modifier.padding(bottom = 14.dp)
                )
            }

            profiles.forEachIndexed { index, profile ->
                val active = profile.id == activeProfileId
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Paper)
                        .border(
                            if (active) 2.dp else 1.dp,
                            if (active) SignalOrange else Hairline,
                            RoundedCornerShape(22.dp)
                        )
                        .padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(profile.accentColor)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = (index + 1).toString().padStart(2, '0'),
                                style = MaterialTheme.typography.labelLarge,
                                color = Ink
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            if (renamingId == profile.id) {
                                OutlinedTextField(
                                    value = renameText,
                                    onValueChange = { renameText = it.take(24) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    textStyle = MaterialTheme.typography.bodyMedium,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = SignalOrange,
                                        unfocusedBorderColor = Hairline
                                    )
                                )
                            } else {
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Ink
                                )
                            }
                            Text(
                                text = "${profile.buttons.size} buttons · ${if (active) "ACTIVE" else "STANDBY"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Ink.copy(alpha = 0.45f)
                            )
                        }
                        if (active) {
                            Box(
                                Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(SignalOrange)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!active) {
                            ProfileChip("OPEN", false) { onSelect(profile.id) }
                        }
                        if (renamingId == profile.id) {
                            ProfileChip("SAVE", true) {
                                onRename(profile.id, renameText)
                                renamingId = null
                            }
                            ProfileChip("CANCEL", false) { renamingId = null }
                        } else {
                            ProfileChip("RENAME", false) {
                                renamingId = profile.id
                                renameText = profile.name
                            }
                        }
                        ProfileChip("DUPLICATE", false) { onDuplicate(profile.id) }
                        ProfileChip("DELETE", false) { onDelete(profile.id) }
                    }
                }
            }

            if (activeProfile != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "REMOTE CHASSIS FINISH",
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
                    ChassisFinish.entries.forEach { finish ->
                        val finishStyle = finish.style()
                        val selected = activeProfile.chassis == finish
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(percent = 50))
                                .background(if (selected) Ink else Paper)
                                .border(
                                    1.dp,
                                    if (selected) Ink else Hairline,
                                    RoundedCornerShape(percent = 50)
                                )
                                .clickable { onChassis(finish) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier
                                    .size(13.dp)
                                    .clip(CircleShape)
                                    .background(finishStyle.shell)
                                    .border(1.dp, finishStyle.shellEdge, CircleShape)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = finishStyle.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) Cream else Ink
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = "CANVAS",
                style = MaterialTheme.typography.labelMedium,
                color = Ink.copy(alpha = 0.5f)
            )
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
                    Text("SNAP TO GRID", style = MaterialTheme.typography.labelMedium)
                    Text(
                        text = "${settings.gridSizeDp.toInt()} dp magnetic grid",
                        style = MaterialTheme.typography.bodySmall,
                        color = Ink.copy(alpha = 0.55f)
                    )
                }
                Switch(
                    checked = settings.snapToGrid,
                    onCheckedChange = { onToggleSnap() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Ink,
                        checkedTrackColor = Mustard,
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
                    Text("SMART ALIGNMENT GUIDES", style = MaterialTheme.typography.labelMedium)
                    Text(
                        text = "Magnetic edges, centers and canvas axis",
                        style = MaterialTheme.typography.bodySmall,
                        color = Ink.copy(alpha = 0.55f)
                    )
                }
                Switch(
                    checked = settings.smartGuides,
                    onCheckedChange = { onToggleGuides() },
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
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                listOf(4f, 8f, 12f, 16f, 24f).forEach { size ->
                    ProfileChip(
                        label = "${size.toInt()} DP",
                        selected = settings.gridSizeDp == size
                    ) { onGridSize(size) }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = "PROREMOTE STUDIO 1.0 · OFFLINE FIRST · com.proremote.app",
                style = MaterialTheme.typography.labelSmall,
                color = Ink.copy(alpha = 0.4f)
            )
        }
    }
}

@Composable
private fun ProfileChip(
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
