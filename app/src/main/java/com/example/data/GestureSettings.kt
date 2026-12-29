package com.example.data

enum class EdgeSide(val label: String) {
    LEFT("Kiri"),
    RIGHT("Kanan"),
    BOTH("Kiri & Kanan")
}

enum class EdgeSwipeAction(val label: String, val desc: String) {
    OPEN_PANEL("Buka Panel Sistem", "Geser ke dalam untuk memunculkan panel volume bawaan Android"),
    DIRECT_SCRUB("Atur Langsung & Ketuk Panel", "Geser naik/turun langsung ubah suara, geser ke dalam buka panel sistem")
}

enum class StatusBarAction(val label: String) {
    SCRUB_VOLUME("Geser kiri/kanan atur suara"),
    OPEN_PANEL("Geser untuk buka panel sistem")
}

enum class ScrubTargetStream(val label: String) {
    MEDIA("Media"),
    RING("Dering"),
    AUTO("Otomatis")
}

data class GestureSettings(
    val masterEnabled: Boolean = true,
    val useOverlayFallback: Boolean = false,
    val edgeEnabled: Boolean = true,
    val edgeSide: EdgeSide = EdgeSide.LEFT,
    val edgeHeightPercent: Int = 30,
    val edgeWidthDp: Int = 18,
    val edgeTopOffsetDp: Int = 48,
    val edgeSwipeThresholdDp: Int = 26,
    val edgeIndicatorAlpha: Float = 0.45f,
    val edgeIndicatorWidthDp: Int = 4,
    val edgeSwipeAction: EdgeSwipeAction = EdgeSwipeAction.OPEN_PANEL,

    val statusBarEnabled: Boolean = true,
    val statusBarAction: StatusBarAction = StatusBarAction.SCRUB_VOLUME,
    val statusBarSensitivity: Float = 1.0f,
    val statusBarTargetStream: ScrubTargetStream = ScrubTargetStream.MEDIA,
    val statusBarShowSystemUi: Boolean = true,
    val statusBarPullDownNotifications: Boolean = true,
    val statusBarHeightExtraDp: Int = 4,

    val enableOnLockScreen: Boolean = true,
    val disableInLandscape: Boolean = true,
    val hapticFeedback: Boolean = true,
    val startOnBoot: Boolean = true,
)
