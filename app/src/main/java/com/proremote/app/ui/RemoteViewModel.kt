package com.proremote.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.proremote.app.AppContainer
import com.proremote.app.data.AppSettings
import com.proremote.app.data.ButtonElement
import com.proremote.app.data.ButtonShape
import com.proremote.app.data.ChassisFinish
import com.proremote.app.data.DPadDirection
import com.proremote.app.data.ElementKind
import com.proremote.app.data.IrSignal
import com.proremote.app.data.OutputPreference
import com.proremote.app.data.ProfileRepository
import com.proremote.app.data.ProfileStore
import com.proremote.app.data.RemoteButton
import com.proremote.app.data.RemoteProfile
import com.proremote.app.data.defaultHeight
import com.proremote.app.data.defaultWidth
import com.proremote.app.data.directionKeys
import com.proremote.app.data.zoneForDirection
import com.proremote.app.ir.HardwareStatus
import com.proremote.app.ir.IrHardwareManager
import com.proremote.app.ir.TransmitOutcome
import com.proremote.app.ir.UsbIrHardware
import java.util.UUID
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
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
    val selectedElementId: String? = null,
    val editingButtonId: String? = null,
    val showProfiles: Boolean = false,
    val showHardware: Boolean = false,
    val showSwitcher: Boolean = false,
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
        initialValue = ProfileStore()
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
                selectedButtonId = if (enabled) it.selectedButtonId else null,
                selectedElementId = if (enabled) it.selectedElementId else null,
                showSwitcher = if (enabled) false else it.showSwitcher
            )
        }
    }

    fun selectButton(id: String?) {
        _ui.update { it.copy(selectedButtonId = id, selectedElementId = null) }
    }

    fun selectElement(id: String?) {
        _ui.update { it.copy(selectedElementId = id) }
    }

    fun openButtonEditor(id: String) {
        _ui.update { it.copy(editingButtonId = id, selectedButtonId = id) }
    }

    fun closeButtonEditor() {
        _ui.update { it.copy(editingButtonId = null) }
    }

    fun showProfiles(show: Boolean) {
        _ui.update { it.copy(showProfiles = show, showSwitcher = if (show) false else it.showSwitcher) }
    }

    fun showHardware(show: Boolean) {
        _ui.update { it.copy(showHardware = show) }
        if (show) refreshHardware()
    }

    fun showSwitcher(show: Boolean) {
        _ui.update { it.copy(showSwitcher = show) }
    }

    fun createRemote(name: String? = null) {
        val current = store.value
        val cleanName = name?.trim()?.takeIf { it.isNotBlank() } ?: nextRemoteName(current.profiles)
        val profile = RemoteProfile(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            chassis = ChassisFinish.MatteCream,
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
        _ui.update {
            it.copy(
                editMode = true,
                showSwitcher = false,
                showProfiles = false,
                selectedButtonId = null,
                selectedElementId = null,
                editingButtonId = null
            )
        }
        notify("$cleanName created · spawn your first key")
    }

    private fun nextRemoteName(profiles: List<RemoteProfile>): String {
        var index = profiles.size + 1
        val names = profiles.map { it.name }.toSet()
        while ("REMOTE ${index.toString().padStart(2, '0')}" in names) index += 1
        return "REMOTE ${index.toString().padStart(2, '0')}"
    }

    fun setChassis(profileId: String, finish: ChassisFinish) {
        viewModelScope.launch {
            repository.mutate { store ->
                store.copy(
                    profiles = store.profiles.map {
                        if (it.id == profileId) {
                            it.copy(chassis = finish, updatedAt = System.currentTimeMillis())
                        } else {
                            it
                        }
                    }
                )
            }
        }
    }

    fun addButton(
        shape: ButtonShape,
        canvasWidthDp: Float = 360f,
        canvasHeightDp: Float = 560f,
        topInsetDp: Float = 0f
    ) {
        val id = UUID.randomUUID().toString()
        mutateActive { profile ->
            val grid = store.value.settings.gridSizeDp.takeIf { it > 0f } ?: 8f
            val width = shape.defaultWidth
            val height = shape.defaultHeight
            val canvasWidth = canvasWidthDp.takeIf { it > 0f } ?: 360f
            val canvasHeight = canvasHeightDp.takeIf { it > 0f } ?: 560f
            val visibleTop = topInsetDp.coerceIn(
                0f,
                (canvasHeight - height).coerceAtLeast(0f)
            )
            val centerX = snapToGrid((canvasWidth - width) / 2f, grid)
            val centerY = snapToGrid(
                visibleTop + ((canvasHeight - visibleTop) - height) / 2f,
                grid
            )
            val (spawnX, spawnY) = freeSpawnPosition(
                buttons = profile.buttons,
                baseX = centerX,
                baseY = centerY,
                width = width,
                height = height,
                grid = grid,
                canvasWidth = canvasWidth,
                canvasHeight = canvasHeight
            )
            val index = profile.buttons.size
            profile.copy(
                buttons = profile.buttons + RemoteButton(
                    id = id,
                    shape = shape,
                    x = spawnX,
                    y = spawnY,
                    width = width,
                    height = height,
                    color = when (index % 3) {
                        0 -> 0xFF252522.toInt()
                        1 -> 0xFFF5F1E8.toInt()
                        else -> 0xFFF2B441.toInt()
                    },
                    textColor = if (index % 3 == 1) 0xFF1C1B18.toInt() else 0xFFF5F1E8.toInt(),
                    elements = emptyList(),
                    zones = emptyMap()
                )
            )
        }
        _ui.update { it.copy(selectedButtonId = id, selectedElementId = null, editingButtonId = null) }
    }

    private fun snapToGrid(value: Float, grid: Float): Float =
        if (grid <= 0f) value else (value / grid).roundToInt() * grid

    private fun freeSpawnPosition(
        buttons: List<RemoteButton>,
        baseX: Float,
        baseY: Float,
        width: Float,
        height: Float,
        grid: Float,
        canvasWidth: Float,
        canvasHeight: Float
    ): Pair<Float, Float> {
        val maxX = (canvasWidth - width).coerceAtLeast(0f)
        val maxY = (canvasHeight - height).coerceAtLeast(0f)
        for (step in 0..24) {
            val offsets = if (step == 0) {
                listOf(0 to 0)
            } else {
                listOf(
                    step to step,
                    -step to step,
                    step to -step,
                    0 to step,
                    step to 0,
                    -step to 0,
                    0 to -step,
                    -step to -step
                )
            }
            for ((dx, dy) in offsets) {
                val x = (baseX + dx * grid).coerceIn(0f, maxX)
                val y = (baseY + dy * grid).coerceIn(0f, maxY)
                val occupied = buttons.any { other ->
                    x < other.x + other.width && other.x < x + width &&
                        y < other.y + other.height && other.y < y + height
                }
                if (!occupied) return x to y
            }
        }
        return baseX.coerceIn(0f, maxX) to baseY.coerceIn(0f, maxY)
    }

    fun addElement(kind: ElementKind) {
        val buttonId = _ui.value.selectedButtonId ?: return
        val button = store.value.activeProfile?.buttons?.firstOrNull { it.id == buttonId } ?: return
        val element = ButtonElement(
            id = UUID.randomUUID().toString(),
            kind = kind,
            content = if (kind == ElementKind.Symbol) "power" else "TEXT",
            x = 0f,
            y = 0f,
            width = if (kind == ElementKind.Text) 62f else 38f,
            height = if (kind == ElementKind.Text) 24f else 38f,
            textSize = button.textSize.coerceAtLeast(9f)
        )
        updateButton(button.copy(elements = button.elements + element))
        _ui.update { it.copy(selectedElementId = element.id) }
    }

    fun updateElement(buttonId: String, elementId: String, transform: (ButtonElement) -> ButtonElement) {
        mutateActive { profile ->
            profile.copy(
                buttons = profile.buttons.map { button ->
                    if (button.id != buttonId) {
                        button
                    } else {
                        button.copy(
                            elements = button.elements.map {
                                if (it.id == elementId) transform(it) else it
                            }
                        )
                    }
                }
            )
        }
    }

    fun deleteElement(buttonId: String, elementId: String) {
        mutateActive { profile ->
            profile.copy(
                buttons = profile.buttons.map { button ->
                    if (button.id != buttonId) {
                        button
                    } else {
                        button.copy(elements = button.elements.filterNot { it.id == elementId })
                    }
                }
            )
        }
        _ui.update {
            if (it.selectedElementId == elementId) it.copy(selectedElementId = null) else it
        }
    }

    fun updateButton(button: RemoteButton) {
        mutateActive { profile ->
            profile.copy(
                buttons = profile.buttons.map { if (it.id == button.id) button else it }
            )
        }
    }

    private val pendingButtonSaves = mutableMapOf<String, Job>()

    fun updateButtonDebounced(profileId: String, button: RemoteButton, delayMs: Long = 220) {
        pendingButtonSaves[button.id]?.cancel()
        pendingButtonSaves[button.id] = viewModelScope.launch {
            delay(delayMs)
            repository.mutate { store ->
                store.copy(
                    profiles = store.profiles.map { profile ->
                        if (profile.id != profileId) {
                            profile
                        } else {
                            profile.copy(
                                buttons = profile.buttons.map {
                                    if (it.id == button.id) button else it
                                },
                                updatedAt = System.currentTimeMillis()
                            )
                        }
                    }
                )
            }
            pendingButtonSaves.remove(button.id)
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

    fun rotateButton(id: String, rotation: Float) {
        mutateActive { profile ->
            profile.copy(
                buttons = profile.buttons.map {
                    if (it.id == id) it.copy(rotation = ((rotation % 360f) + 360f) % 360f) else it
                }
            )
        }
    }

    fun duplicateButton(id: String) {
        val copyId = UUID.randomUUID().toString()
        mutateActive { profile ->
            val index = profile.buttons.indexOfFirst { it.id == id }
            if (index < 0) return@mutateActive profile
            val source = profile.buttons[index]
            val copy = source.copy(
                id = copyId,
                x = (source.x + 16f).coerceAtMost(300f),
                y = (source.y + 16f).coerceAtMost(460f),
                elements = source.elements.map { it.copy(id = UUID.randomUUID().toString()) }
            )
            val next = profile.buttons.toMutableList()
            next.add(index + 1, copy)
            profile.copy(buttons = next)
        }
        _ui.update { it.copy(selectedButtonId = copyId, selectedElementId = null, editingButtonId = copyId) }
    }

    fun layerButton(id: String, toFront: Boolean) {
        mutateActive { profile ->
            val button = profile.buttons.firstOrNull { it.id == id } ?: return@mutateActive profile
            val remaining = profile.buttons.filterNot { it.id == id }
            profile.copy(
                buttons = if (toFront) remaining + button else listOf(button) + remaining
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
                selectedButtonId = if (it.selectedButtonId == id) null else it.selectedButtonId,
                selectedElementId = if (it.selectedButtonId == id) null else it.selectedElementId
            )
        }
    }

    fun selectProfile(id: String) {
        viewModelScope.launch {
            repository.mutate { it.copy(activeProfileId = id) }
        }
        _ui.update {
            it.copy(
                showProfiles = false,
                showSwitcher = false,
                editMode = false,
                selectedButtonId = null,
                selectedElementId = null,
                editingButtonId = null
            )
        }
    }

    fun createProfile(name: String) {
        createRemote(name)
    }

    fun duplicateProfile(id: String) {
        val source = store.value.profiles.firstOrNull { it.id == id } ?: return
        val copy = source.copy(
            id = UUID.randomUUID().toString(),
            name = "${source.name} COPY",
            buttons = source.buttons.map {
                it.copy(id = UUID.randomUUID().toString())
            },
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
                        if (it.id == id) {
                            it.copy(name = clean, updatedAt = System.currentTimeMillis())
                        } else {
                            it
                        }
                    }
                )
            }
        }
    }

    fun deleteProfile(id: String) {
        viewModelScope.launch {
            repository.mutate { store ->
                val remaining = store.profiles.filterNot { it.id == id }
                store.copy(
                    profiles = remaining,
                    activeProfileId = when {
                        store.activeProfileId != id -> store.activeProfileId
                        else -> remaining.firstOrNull()?.id.orEmpty()
                    }
                )
            }
        }
        _ui.update {
            it.copy(
                editMode = if (store.value.profiles.size <= 1) false else it.editMode,
                selectedButtonId = null,
                editingButtonId = null
            )
        }
    }

    fun toggleMuted() = updateSettings { it.copy(muted = !it.muted) }
    fun toggleHaptics() = updateSettings { it.copy(hapticsEnabled = !it.hapticsEnabled) }
    fun toggleSnap() = updateSettings { it.copy(snapToGrid = !it.snapToGrid) }
    fun toggleSmartGuides() = updateSettings { it.copy(smartGuides = !it.smartGuides) }
    fun setGridSize(size: Float) = updateSettings { it.copy(gridSizeDp = size.coerceIn(4f, 24f)) }
    fun setOutputPreference(preference: OutputPreference) =
        updateSettings { it.copy(outputPreference = preference) }

    private fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            repository.mutate { it.copy(settings = transform(it.settings)) }
        }
    }

    fun fire(button: RemoteButton, direction: String = DPadDirection.Ok, repeat: Boolean = false) {
        val signal = button.signalForZone(zoneForDirection(direction))
        if (signal == null) {
            if (!repeat) {
                notify("Assign an IR signal to ${button.label} · ${DPadDirection.label(direction)} first.")
            }
            return
        }
        fireSignal(signal, announceSuccess = false, silent = repeat)
    }

    fun testFire(signal: IrSignal) {
        fireSignal(signal, announceSuccess = true)
    }

    private fun fireSignal(
        signal: IrSignal,
        announceSuccess: Boolean,
        silent: Boolean = false
    ) {
        viewModelScope.launch {
            val preference = store.value.settings.outputPreference
            val outcome = withContext(Dispatchers.IO) { hardware.transmit(signal, preference) }
            if (!silent) {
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
    }

    suspend fun captureLoop(
        onFrame: (IrSignal, String) -> Unit,
        onNotice: (String) -> Unit
    ) {
        withContext(Dispatchers.IO) {
            hardware.captureLoop(
                onFrame = { signal, source ->
                    withContext(Dispatchers.Main) { onFrame(signal, source) }
                },
                onNotice = { message ->
                    withContext(Dispatchers.Main) { onNotice(message) }
                }
            )
        }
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
