package com.proremote.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.proremote.app.AppContainer
import com.proremote.app.data.AppSettings
import com.proremote.app.data.ButtonShape
import com.proremote.app.data.DPadDirection
import com.proremote.app.data.IrSignal
import com.proremote.app.data.OutputPreference
import com.proremote.app.data.ProfileRepository
import com.proremote.app.data.ProfileStore
import com.proremote.app.data.RemoteButton
import com.proremote.app.data.RemoteProfile
import com.proremote.app.data.StarterProfiles
import com.proremote.app.ir.HardwareStatus
import com.proremote.app.ir.IrHardwareManager
import com.proremote.app.ir.LearnOutcome
import com.proremote.app.ir.TransmitOutcome
import com.proremote.app.ir.UsbIrHardware
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class UiMessage(val id: Long, val text: String)

data class EditorUiState(
    val editMode: Boolean = false,
    val selectedButtonId: String? = null,
    val editingButtonId: String? = null,
    val showProfiles: Boolean = false,
    val showHardware: Boolean = false,
    val learning: Boolean = false,
    val learningDirection: String? = null,
    val message: UiMessage? = null
)

class RemoteViewModel(
    private val repository: ProfileRepository,
    private val hardware: IrHardwareManager,
    private val usb: UsbIrHardware
) : ViewModel() {

    val store: StateFlow<ProfileStore> = repository.store.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = StarterProfiles.store
    )

    private val _ui = MutableStateFlow(EditorUiState())
    val ui: StateFlow<EditorUiState> = _ui.asStateFlow()

    private val _hardwareStatus = MutableStateFlow(HardwareStatus())
    val hardwareStatus: StateFlow<HardwareStatus> = _hardwareStatus.asStateFlow()

    private var nextMessageId = 0L

    init {
        viewModelScope.launch {
            while (isActive) {
                _hardwareStatus.value = withContext(Dispatchers.IO) { hardware.detect() }
                delay(2_500)
            }
        }
        viewModelScope.launch {
            usb.permissionResults.collect { result ->
                notify(
                    if (result.granted) {
                        "USB IR access granted · ${result.deviceName}"
                    } else {
                        "USB IR access denied · ${result.deviceName}"
                    }
                )
            }
        }
    }

    fun notify(text: String) {
        nextMessageId += 1
        _ui.update { it.copy(message = UiMessage(nextMessageId, text)) }
    }

    fun clearMessage(id: Long) {
        _ui.update { state ->
            if (state.message?.id == id) state.copy(message = null) else state
        }
    }

    fun setEditMode(enabled: Boolean) {
        _ui.update {
            it.copy(
                editMode = enabled,
                selectedButtonId = if (enabled) it.selectedButtonId else null
            )
        }
    }

    fun selectButton(id: String?) {
        _ui.update { it.copy(selectedButtonId = id) }
    }

    fun openButtonEditor(id: String) {
        _ui.update { it.copy(editingButtonId = id, selectedButtonId = id) }
    }

    fun closeButtonEditor() {
        _ui.update { it.copy(editingButtonId = null) }
    }

    fun showProfiles(show: Boolean) {
        _ui.update { it.copy(showProfiles = show) }
    }

    fun showHardware(show: Boolean) {
        _ui.update { it.copy(showHardware = show) }
        if (show) refreshHardware()
    }

    fun addButton(shape: ButtonShape) {
        val id = UUID.randomUUID().toString()
        mutateActive { profile ->
            val index = profile.buttons.size
            val size = when (shape) {
                ButtonShape.Circle -> 84f to 84f
                ButtonShape.Squircle -> 86f to 86f
                ButtonShape.VerticalRocker -> 66f to 176f
                ButtonShape.HorizontalPill -> 180f to 54f
                ButtonShape.WideBar -> 160f to 58f
                ButtonShape.DPad -> 146f to 146f
            }
            val column = index % 4
            val row = index / 4
            profile.copy(
                buttons = profile.buttons + RemoteButton(
                    id = id,
                    label = shape.name.uppercase().replace("_", " "),
                    icon = when (shape) {
                        ButtonShape.DPad -> "dpad"
                        ButtonShape.VerticalRocker -> "volume"
                        ButtonShape.HorizontalPill -> "source"
                        ButtonShape.WideBar -> "menu"
                        else -> "power"
                    },
                    shape = shape,
                    x = 20f + column * 78f,
                    y = 20f + row * 96f,
                    width = size.first,
                    height = size.second,
                    color = when (index % 3) {
                        0 -> 0xFF252522.toInt()
                        1 -> 0xFFF5F1E8.toInt()
                        else -> 0xFFF2B441.toInt()
                    },
                    textColor = if (index % 3 == 1) 0xFF1C1B18.toInt() else 0xFFF5F1E8.toInt()
                )
            )
        }
        _ui.update { it.copy(selectedButtonId = id, editingButtonId = id) }
    }

    fun updateButton(button: RemoteButton) {
        mutateActive { profile ->
            profile.copy(
                buttons = profile.buttons.map { if (it.id == button.id) button else it }
            )
        }
    }

    fun moveButton(id: String, x: Float, y: Float) {
        mutateActive { profile ->
            profile.copy(
                buttons = profile.buttons.map {
                    if (it.id == id) it.copy(x = x, y = y) else it
                }
            )
        }
    }

    fun resizeButton(id: String, width: Float, height: Float) {
        mutateActive { profile ->
            profile.copy(
                buttons = profile.buttons.map {
                    if (it.id == id) it.copy(width = width, height = height) else it
                }
            )
        }
    }

    fun deleteButton(id: String) {
        mutateActive { profile ->
            profile.copy(buttons = profile.buttons.filterNot { it.id == id })
        }
        _ui.update {
            it.copy(
                editingButtonId = if (it.editingButtonId == id) null else it.editingButtonId,
                selectedButtonId = if (it.selectedButtonId == id) null else it.selectedButtonId
            )
        }
    }

    fun selectProfile(id: String) {
        viewModelScope.launch {
            repository.mutate { it.copy(activeProfileId = id) }
        }
        showProfiles(false)
    }

    fun createProfile(name: String) {
        val clean = name.trim().ifBlank { "NEW REMOTE" }
        val profile = RemoteProfile(
            id = UUID.randomUUID().toString(),
            name = clean,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repository.mutate {
                it.copy(
                    profiles = it.profiles + profile,
                    activeProfileId = profile.id
                )
            }
        }
        notify("Created $clean")
    }

    fun duplicateProfile(id: String) {
        val source = store.value.profiles.firstOrNull { it.id == id } ?: return
        val copy = source.copy(
            id = UUID.randomUUID().toString(),
            name = "${source.name} COPY",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repository.mutate {
                it.copy(profiles = it.profiles + copy, activeProfileId = copy.id)
            }
        }
    }

    fun renameProfile(id: String, name: String) {
        val clean = name.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            repository.mutate { store ->
                store.copy(
                    profiles = store.profiles.map {
                        if (it.id == id) it.copy(name = clean, updatedAt = System.currentTimeMillis()) else it
                    }
                )
            }
        }
    }

    fun deleteProfile(id: String) {
        val current = store.value
        if (current.profiles.size <= 1) {
            notify("Keep at least one remote profile.")
            return
        }
        viewModelScope.launch {
            repository.mutate { store ->
                val remaining = store.profiles.filterNot { it.id == id }
                store.copy(
                    profiles = remaining,
                    activeProfileId = if (store.activeProfileId == id) {
                        remaining.first().id
                    } else {
                        store.activeProfileId
                    }
                )
            }
        }
    }

    fun toggleMuted() = updateSettings { it.copy(muted = !it.muted) }
    fun toggleHaptics() = updateSettings { it.copy(hapticsEnabled = !it.hapticsEnabled) }
    fun toggleSnap() = updateSettings { it.copy(snapToGrid = !it.snapToGrid) }
    fun setGridSize(size: Float) = updateSettings { it.copy(gridSizeDp = size.coerceIn(4f, 24f)) }
    fun setOutputPreference(preference: OutputPreference) =
        updateSettings { it.copy(outputPreference = preference) }

    private fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            repository.mutate { it.copy(settings = transform(it.settings)) }
        }
    }

    fun fire(button: RemoteButton, direction: String = DPadDirection.Ok) {
        val signal = button.signalFor(direction)
        if (signal == null) {
            notify("Assign an IR signal to ${button.label} · ${DPadDirection.label(direction)} first.")
            return
        }
        fireSignal(signal, announceSuccess = false)
    }

    fun testFire(signal: IrSignal) {
        fireSignal(signal, announceSuccess = true)
    }

    private fun fireSignal(signal: IrSignal, announceSuccess: Boolean) {
        viewModelScope.launch {
            val preference = store.value.settings.outputPreference
            val outcome = withContext(Dispatchers.IO) { hardware.transmit(signal, preference) }
            when (outcome) {
                is TransmitOutcome.Sent -> if (announceSuccess) {
                    notify("IR fired · ${outcome.route}")
                }
                is TransmitOutcome.NeedsPermission -> notify(outcome.message)
                is TransmitOutcome.Unavailable -> notify(outcome.message)
                is TransmitOutcome.Failed -> notify(outcome.message)
            }
            refreshHardware()
        }
    }

    suspend fun learnSignal(): LearnOutcome {
        _ui.update { it.copy(learning = true) }
        return try {
            withContext(Dispatchers.IO) { hardware.learn() }
        } finally {
            _ui.update { it.copy(learning = false, learningDirection = null) }
        }
    }

    fun setLearningDirection(direction: String?) {
        _ui.update { it.copy(learningDirection = direction) }
    }

    fun refreshHardware() {
        viewModelScope.launch(Dispatchers.IO) {
            _hardwareStatus.value = hardware.detect()
        }
    }

    private fun mutateActive(transform: (RemoteProfile) -> RemoteProfile) {
        viewModelScope.launch {
            repository.mutate { store ->
                val active = store.activeProfile ?: return@mutate store
                val updated = transform(active).copy(updatedAt = System.currentTimeMillis())
                store.copy(
                    profiles = store.profiles.map { if (it.id == active.id) updated else it },
                    activeProfileId = active.id
                )
            }
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(RemoteViewModel::class.java)) {
                return RemoteViewModel(
                    repository = container.profileRepository,
                    hardware = container.hardwareManager,
                    usb = container.usbIrHardware
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
        }
    }
}
