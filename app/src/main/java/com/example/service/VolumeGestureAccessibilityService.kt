package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat
import com.example.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class VolumeGestureAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var overlayManager: VolumeOverlayWindowManager? = null
    private var displayManager: DisplayManager? = null
    private var lastReceiverRegistered = false

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            overlayManager?.onEnvironmentChanged()
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            overlayManager?.onEnvironmentChanged()
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _isRunning.value = true

        val manager = VolumeOverlayWindowManager(
            context = this,
            overlayWindowType = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            onPullDownNotifications = {
                performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
            }
        )
        overlayManager = manager

        val repo = SettingsRepository(applicationContext)
        serviceScope.launch {
            var initialized = false
            repo.settingsFlow.collect { settings ->
                if (!initialized) {
                    initialized = true
                    manager.start(settings)
                } else {
                    manager.updateSettings(settings)
                }
            }
        }

        displayManager = getSystemService(DisplayManager::class.java)
        displayManager?.registerDisplayListener(displayListener, Handler(Looper.getMainLooper()))

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_CONFIGURATION_CHANGED)
        }
        ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        lastReceiverRegistered = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {

    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        cleanup()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        cleanup()
        super.onDestroy()
    }

    private fun cleanup() {
        if (lastReceiverRegistered) {
            runCatching { unregisterReceiver(screenReceiver) }
            lastReceiverRegistered = false
        }
        displayManager?.unregisterDisplayListener(displayListener)
        overlayManager?.stop()
        overlayManager = null
        serviceScope.cancel()
        if (instance === this) instance = null
        _isRunning.value = false
    }

    fun showVolumePanelNow() {
        overlayManager?.showSystemPanel()
    }

    companion object {
        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        @Volatile
        private var instance: VolumeGestureAccessibilityService? = null

        fun requestShowPanel(): Boolean {
            val svc = instance ?: return false
            svc.showVolumePanelNow()
            return true
        }
    }
}
