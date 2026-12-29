package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioSnapshot
import com.example.audio.VolumeController
import com.example.data.GestureSettings
import com.example.data.SettingsRepository
import com.example.service.PermissionHelper
import com.example.service.PermissionStatus
import com.example.service.VolumeGestureAccessibilityService
import com.example.service.VolumeOverlayService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application.applicationContext)
    val volumeController = VolumeController(application.applicationContext)

    val settings: StateFlow<GestureSettings> = settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = GestureSettings()
        )

    val audioSnapshot: StateFlow<AudioSnapshot> = volumeController.snapshot

    val isAccessibilityRunning: StateFlow<Boolean> = VolumeGestureAccessibilityService.isRunning
    val isOverlayServiceRunning: StateFlow<Boolean> = VolumeOverlayService.isRunning

    private val _permissions = MutableStateFlow(PermissionHelper.getStatus(application.applicationContext))
    val permissions: StateFlow<PermissionStatus> = _permissions.asStateFlow()

    init {
        volumeController.registerReceiver()
        refreshPermissions()
    }

    override fun onCleared() {
        volumeController.unregisterReceiver()
        super.onCleared()
    }

    fun refreshPermissions() {
        val ctx = getApplication<Application>()
        _permissions.value = PermissionHelper.getStatus(ctx)
        volumeController.refresh()
    }

    fun updateSettings(transform: (GestureSettings) -> GestureSettings) {
        viewModelScope.launch {
            settingsRepository.update(transform)
        }
    }

    fun resetDefaults() {
        viewModelScope.launch {
            settingsRepository.resetDefaults()
        }
    }

    fun setStreamVolume(streamType: Int, value: Int) {
        volumeController.setStreamVolume(streamType, value)
    }

    fun setRingerMode(mode: Int): Boolean {
        val ok = volumeController.setRingerMode(mode)
        if (settings.value.hapticFeedback) volumeController.performTickHaptic(strong = true)
        return ok
    }

    fun openSystemVolumePanel() {
        val streamType = volumeController.resolveTargetStream(settings.value.statusBarTargetStream)
        volumeController.showSystemVolumePanel(streamType)
    }

    fun toggleFallbackOverlayService(enable: Boolean) {
        val ctx = getApplication<Application>()
        updateSettings { it.copy(useOverlayFallback = enable) }
        if (enable) {
            VolumeOverlayService.start(ctx)
        } else {
            VolumeOverlayService.stop(ctx)
        }
    }
}
