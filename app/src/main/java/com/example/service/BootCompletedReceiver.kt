package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.example.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_LOCKED_BOOT_COMPLETED
        ) return

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = runCatching {
                    SettingsRepository(context.applicationContext).settingsFlow.first()
                }.getOrNull() ?: return@launch
                if (settings.masterEnabled &&
                    settings.startOnBoot &&
                    settings.useOverlayFallback &&
                    Settings.canDrawOverlays(context)
                ) {
                    VolumeOverlayService.start(context.applicationContext)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
