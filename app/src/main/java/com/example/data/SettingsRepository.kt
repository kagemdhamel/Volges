package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "gesersuara_prefs")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val MASTER_ENABLED = booleanPreferencesKey("master_enabled")
        val USE_OVERLAY_FALLBACK = booleanPreferencesKey("use_overlay_fallback")
        val EDGE_ENABLED = booleanPreferencesKey("edge_enabled")
        val EDGE_SIDE = stringPreferencesKey("edge_side")
        val EDGE_HEIGHT_PERCENT = intPreferencesKey("edge_height_percent")
        val EDGE_WIDTH_DP = intPreferencesKey("edge_width_dp")
        val EDGE_TOP_OFFSET_DP = intPreferencesKey("edge_top_offset_dp")
        val EDGE_SWIPE_THRESHOLD_DP = intPreferencesKey("edge_swipe_threshold_dp")
        val EDGE_INDICATOR_ALPHA = floatPreferencesKey("edge_indicator_alpha")
        val EDGE_INDICATOR_WIDTH_DP = intPreferencesKey("edge_indicator_width_dp")
        val EDGE_SWIPE_ACTION = stringPreferencesKey("edge_swipe_action")

        val STATUS_BAR_ENABLED = booleanPreferencesKey("status_bar_enabled")
        val STATUS_BAR_ACTION = stringPreferencesKey("status_bar_action")
        val STATUS_BAR_SENSITIVITY = floatPreferencesKey("status_bar_sensitivity")
        val STATUS_BAR_TARGET_STREAM = stringPreferencesKey("status_bar_target_stream")
        val STATUS_BAR_SHOW_SYSTEM_UI = booleanPreferencesKey("status_bar_show_hud")
        val STATUS_BAR_PULL_NOTIF = booleanPreferencesKey("status_bar_pull_notif")
        val STATUS_BAR_HEIGHT_EXTRA_DP = intPreferencesKey("status_bar_height_extra_dp")

        val ENABLE_ON_LOCK_SCREEN = booleanPreferencesKey("enable_on_lock_screen")
        val DISABLE_IN_LANDSCAPE = booleanPreferencesKey("disable_in_landscape")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val START_ON_BOOT = booleanPreferencesKey("start_on_boot")
    }

    val settingsFlow: Flow<GestureSettings> = context.settingsDataStore.data
        .catch { ex ->
            if (ex is IOException) emit(emptyPreferences()) else throw ex
        }
        .map { prefs -> readFrom(prefs) }

    suspend fun update(transform: (GestureSettings) -> GestureSettings) {
        context.settingsDataStore.edit { prefs ->
            val next = transform(readFrom(prefs))
            prefs[Keys.MASTER_ENABLED] = next.masterEnabled
            prefs[Keys.USE_OVERLAY_FALLBACK] = next.useOverlayFallback
            prefs[Keys.EDGE_ENABLED] = next.edgeEnabled
            prefs[Keys.EDGE_SIDE] = next.edgeSide.name
            prefs[Keys.EDGE_HEIGHT_PERCENT] = next.edgeHeightPercent
            prefs[Keys.EDGE_WIDTH_DP] = next.edgeWidthDp
            prefs[Keys.EDGE_TOP_OFFSET_DP] = next.edgeTopOffsetDp
            prefs[Keys.EDGE_SWIPE_THRESHOLD_DP] = next.edgeSwipeThresholdDp
            prefs[Keys.EDGE_INDICATOR_ALPHA] = next.edgeIndicatorAlpha
            prefs[Keys.EDGE_INDICATOR_WIDTH_DP] = next.edgeIndicatorWidthDp
            prefs[Keys.EDGE_SWIPE_ACTION] = next.edgeSwipeAction.name

            prefs[Keys.STATUS_BAR_ENABLED] = next.statusBarEnabled
            prefs[Keys.STATUS_BAR_ACTION] = next.statusBarAction.name
            prefs[Keys.STATUS_BAR_SENSITIVITY] = next.statusBarSensitivity
            prefs[Keys.STATUS_BAR_TARGET_STREAM] = next.statusBarTargetStream.name
            prefs[Keys.STATUS_BAR_SHOW_SYSTEM_UI] = next.statusBarShowSystemUi
            prefs[Keys.STATUS_BAR_PULL_NOTIF] = next.statusBarPullDownNotifications
            prefs[Keys.STATUS_BAR_HEIGHT_EXTRA_DP] = next.statusBarHeightExtraDp

            prefs[Keys.ENABLE_ON_LOCK_SCREEN] = next.enableOnLockScreen
            prefs[Keys.DISABLE_IN_LANDSCAPE] = next.disableInLandscape
            prefs[Keys.HAPTIC_FEEDBACK] = next.hapticFeedback
            prefs[Keys.START_ON_BOOT] = next.startOnBoot
        }
    }

    suspend fun resetDefaults() {
        context.settingsDataStore.edit { it.clear() }
    }

    private fun readFrom(prefs: Preferences): GestureSettings = GestureSettings(
        masterEnabled = prefs[Keys.MASTER_ENABLED] ?: true,
        useOverlayFallback = prefs[Keys.USE_OVERLAY_FALLBACK] ?: false,
        edgeEnabled = prefs[Keys.EDGE_ENABLED] ?: true,
        edgeSide = prefs[Keys.EDGE_SIDE]?.let { runCatching { EdgeSide.valueOf(it) }.getOrNull() } ?: EdgeSide.LEFT,
        edgeHeightPercent = (prefs[Keys.EDGE_HEIGHT_PERCENT] ?: 30).coerceIn(15, 35),
        edgeWidthDp = (prefs[Keys.EDGE_WIDTH_DP] ?: 18).coerceIn(10, 32),
        edgeTopOffsetDp = (prefs[Keys.EDGE_TOP_OFFSET_DP] ?: 48).coerceIn(0, 120),
        edgeSwipeThresholdDp = (prefs[Keys.EDGE_SWIPE_THRESHOLD_DP] ?: 26).coerceIn(14, 56),
        edgeIndicatorAlpha = (prefs[Keys.EDGE_INDICATOR_ALPHA] ?: 0.45f).coerceIn(0f, 1f),
        edgeIndicatorWidthDp = (prefs[Keys.EDGE_INDICATOR_WIDTH_DP] ?: 4).coerceIn(2, 8),
        edgeSwipeAction = prefs[Keys.EDGE_SWIPE_ACTION]?.let { runCatching { EdgeSwipeAction.valueOf(it) }.getOrNull() }
            ?: EdgeSwipeAction.OPEN_PANEL,
        statusBarEnabled = prefs[Keys.STATUS_BAR_ENABLED] ?: true,
        statusBarAction = prefs[Keys.STATUS_BAR_ACTION]?.let { runCatching { StatusBarAction.valueOf(it) }.getOrNull() }
            ?: StatusBarAction.SCRUB_VOLUME,
        statusBarSensitivity = (prefs[Keys.STATUS_BAR_SENSITIVITY] ?: 1.0f).coerceIn(0.5f, 2.0f),
        statusBarTargetStream = prefs[Keys.STATUS_BAR_TARGET_STREAM]?.let { runCatching { ScrubTargetStream.valueOf(it) }.getOrNull() }
            ?: ScrubTargetStream.MEDIA,
        statusBarShowSystemUi = prefs[Keys.STATUS_BAR_SHOW_SYSTEM_UI] ?: true,
        statusBarPullDownNotifications = prefs[Keys.STATUS_BAR_PULL_NOTIF] ?: true,
        statusBarHeightExtraDp = (prefs[Keys.STATUS_BAR_HEIGHT_EXTRA_DP] ?: 4).coerceIn(0, 16),
        enableOnLockScreen = prefs[Keys.ENABLE_ON_LOCK_SCREEN] ?: true,
        disableInLandscape = prefs[Keys.DISABLE_IN_LANDSCAPE] ?: true,
        hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
        startOnBoot = prefs[Keys.START_ON_BOOT] ?: true,
    )
}
