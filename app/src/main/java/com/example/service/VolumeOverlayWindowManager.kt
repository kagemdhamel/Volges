package com.example.service

import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.util.TypedValue
import android.view.Display
import android.view.Gravity
import android.view.MotionEvent
import android.view.Surface
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.core.view.ViewCompat
import com.example.audio.VolumeController
import com.example.data.EdgeSide
import com.example.data.EdgeSwipeAction
import com.example.data.GestureSettings
import com.example.data.StatusBarAction
import kotlin.math.abs

class VolumeOverlayWindowManager(
    private val context: Context,
    private val overlayWindowType: Int,
    private val onPullDownNotifications: (() -> Unit)? = null
) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
    private val displayManager = context.getSystemService(DisplayManager::class.java)
    private val volumeController = VolumeController(context)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var currentSettings: GestureSettings = GestureSettings()
    private val edgeViews = mutableListOf<View>()
    private var statusBarView: View? = null
    private var isStarted = false

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        context.resources.displayMetrics
    ).toInt()

    private fun getScreenBounds(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val metrics = windowManager.currentWindowMetrics
            metrics.bounds.width() to metrics.bounds.height()
        } else {
            val dm = DisplayMetrics()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getRealMetrics(dm)
            dm.widthPixels to dm.heightPixels
        }
    }

    private fun isLandscape(): Boolean {
        val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
        return rotation == Surface.ROTATION_90 || rotation == Surface.ROTATION_270
    }

    private fun statusBarHeightPx(): Int {
        val resId = context.resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resId > 0) context.resources.getDimensionPixelSize(resId) else dp(28)
    }

    fun start(settings: GestureSettings) {
        currentSettings = settings
        isStarted = true
        rebuildTriggers()
    }

    fun updateSettings(settings: GestureSettings) {
        currentSettings = settings
        if (isStarted) {
            rebuildTriggers()
        }
    }

    fun onEnvironmentChanged() {
        if (!isStarted) return
        rebuildTriggers()
    }

    fun stop() {
        isStarted = false
        mainHandler.removeCallbacksAndMessages(null)
        removeTriggerViews()
    }

    fun showSystemPanel() {
        val streamType = volumeController.resolveTargetStream(currentSettings.statusBarTargetStream)
        volumeController.showSystemVolumePanel(streamType)
    }

    private fun baseOverlayFlags(): Int {
        return WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
    }

    private fun removeTriggerViews() {
        edgeViews.forEach { safeRemove(it) }
        edgeViews.clear()
        statusBarView?.let { safeRemove(it) }
        statusBarView = null
    }

    private fun safeRemove(view: View) {
        runCatching {
            if (view.isAttachedToWindow) {
                windowManager.removeViewImmediate(view)
            }
        }
    }

    private fun rebuildTriggers() {
        mainHandler.post {
            removeTriggerViews()
            if (!isStarted || !currentSettings.masterEnabled) return@post

            val locked = keyguardManager.isKeyguardLocked
            if (locked && !currentSettings.enableOnLockScreen) return@post
            if (currentSettings.disableInLandscape && isLandscape()) return@post

            val (screenW, screenH) = getScreenBounds()
            if (screenW <= 0 || screenH <= 0) return@post

            if (currentSettings.edgeEnabled) {
                val zoneHeightPx = (screenH * (currentSettings.edgeHeightPercent / 100f))
                    .toInt()
                    .coerceAtLeast(dp(64))
                val zoneWidthPx = dp(currentSettings.edgeWidthDp).coerceAtLeast(dp(12))
                val topOffsetPx = dp(currentSettings.edgeTopOffsetDp).coerceAtLeast(0)

                val sides = when (currentSettings.edgeSide) {
                    EdgeSide.LEFT -> listOf(true)
                    EdgeSide.RIGHT -> listOf(false)
                    EdgeSide.BOTH -> listOf(true, false)
                }

                sides.forEach { isLeft ->
                    val handle = createEdgeHandleView(isLeft, zoneHeightPx)
                    val gravity = Gravity.TOP or if (isLeft) Gravity.START else Gravity.END
                    val params = WindowManager.LayoutParams(
                        zoneWidthPx,
                        zoneHeightPx,
                        overlayWindowType,
                        baseOverlayFlags(),
                        PixelFormat.TRANSLUCENT
                    ).apply {
                        this.gravity = gravity
                        x = 0
                        y = topOffsetPx
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            layoutInDisplayCutoutMode =
                                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                        }
                    }
                    runCatching {
                        windowManager.addView(handle, params)
                        edgeViews.add(handle)
                    }
                }
            }

            if (currentSettings.statusBarEnabled) {
                val stripHeightPx = statusBarHeightPx() + dp(currentSettings.statusBarHeightExtraDp)
                val stripView = createStatusBarScrubView()
                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    stripHeightPx,
                    overlayWindowType,
                    baseOverlayFlags(),
                    PixelFormat.TRANSLUCENT
                ).apply {
                    gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                    x = 0
                    y = 0
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        layoutInDisplayCutoutMode =
                            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                }
                runCatching {
                    windowManager.addView(stripView, params)
                    statusBarView = stripView
                }
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createEdgeHandleView(isLeft: Boolean, heightPx: Int): View {
        val container = FrameLayout(context).apply {
            setBackgroundColor(Color.TRANSPARENT)
        }

        val indicatorAlpha = (currentSettings.edgeIndicatorAlpha.coerceIn(0f, 1f) * 255).toInt()
        if (indicatorAlpha > 4) {
            val pill = View(context).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(6).toFloat()
                    setColor(Color.argb(indicatorAlpha, 0, 209, 178))
                }
            }
            val pillLp = FrameLayout.LayoutParams(
                dp(currentSettings.edgeIndicatorWidthDp).coerceAtLeast(dp(2)),
                (heightPx * 0.42f).toInt().coerceAtLeast(dp(28))
            ).apply {
                gravity = Gravity.CENTER_VERTICAL or if (isLeft) Gravity.START else Gravity.END
                if (isLeft) leftMargin = dp(2) else rightMargin = dp(2)
            }
            container.addView(pill, pillLp)
        }

        container.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val clampedH = v.height.coerceAtMost(dp(200))
                if (v.width > 0 && clampedH > 0) {
                    ViewCompat.setSystemGestureExclusionRects(v, listOf(Rect(0, 0, v.width, clampedH)))
                }
            }
        }

        val thresholdPx = dp(currentSettings.edgeSwipeThresholdDp).toFloat()
        val stepDistancePx = dp(20).toFloat()
        var downX = 0f
        var downY = 0f
        var lastScrubY = 0f
        var triggeredPanel = false
        var scrubbingVertical = false

        container.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    lastScrubY = event.rawY
                    triggeredPanel = false
                    scrubbingVertical = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downX
                    val dy = event.rawY - downY
                    val inwardDx = if (isLeft) dx else -dx

                    if (currentSettings.edgeSwipeAction == EdgeSwipeAction.DIRECT_SCRUB) {
                        if (!scrubbingVertical && abs(dy) > dp(16) && abs(dy) > abs(dx)) {
                            scrubbingVertical = true
                        }
                        if (scrubbingVertical) {
                            val deltaY = lastScrubY - event.rawY
                            if (abs(deltaY) >= stepDistancePx) {
                                val direction = if (deltaY > 0) 1 else -1
                                lastScrubY = event.rawY
                                val streamType = volumeController.resolveTargetStream(currentSettings.statusBarTargetStream)
                                volumeController.adjustStreamByDelta(
                                    streamType,
                                    direction,
                                    showSystemUi = currentSettings.statusBarShowSystemUi
                                )
                                if (currentSettings.hapticFeedback) volumeController.performTickHaptic()
                            }
                            return@setOnTouchListener true
                        }
                    }

                    if (!triggeredPanel && inwardDx >= thresholdPx && abs(dx) >= abs(dy) * 0.7f) {
                        triggeredPanel = true
                        if (currentSettings.hapticFeedback) volumeController.performTickHaptic(strong = true)
                        showSystemPanel()
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (!triggeredPanel && !scrubbingVertical) {
                        val moved = abs(event.rawX - downX) + abs(event.rawY - downY)
                        if (moved < dp(12) && currentSettings.edgeSwipeAction == EdgeSwipeAction.DIRECT_SCRUB) {
                            if (currentSettings.hapticFeedback) volumeController.performTickHaptic(strong = true)
                            showSystemPanel()
                        }
                    }
                    true
                }
                else -> false
            }
        }

        return container
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createStatusBarScrubView(): View {
        val strip = FrameLayout(context).apply {
            setBackgroundColor(Color.TRANSPARENT)
        }

        val minHorizontalSlop = dp(18).toFloat()
        val minVerticalSlop = dp(28).toFloat()
        var downX = 0f
        var downY = 0f
        var lastScrubX = 0f
        var mode = 0

        strip.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    lastScrubX = event.rawX
                    mode = 0
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downX
                    val dy = event.rawY - downY

                    if (mode == 0) {
                        if (abs(dx) >= minHorizontalSlop && abs(dx) > abs(dy) * 1.25f) {
                            mode = 1
                            if (currentSettings.statusBarAction == StatusBarAction.OPEN_PANEL) {
                                if (currentSettings.hapticFeedback) volumeController.performTickHaptic(strong = true)
                                showSystemPanel()
                                return@setOnTouchListener true
                            }
                        } else if (dy >= minVerticalSlop && abs(dy) > abs(dx) * 1.3f) {
                            mode = 2
                            if (currentSettings.statusBarPullDownNotifications) {
                                onPullDownNotifications?.invoke()
                            }
                            return@setOnTouchListener true
                        }
                    }

                    if (mode == 1 && currentSettings.statusBarAction == StatusBarAction.SCRUB_VOLUME) {
                        val sens = currentSettings.statusBarSensitivity.coerceIn(0.5f, 2.0f)
                        val stepPx = (dp(28) / sens).coerceAtLeast(dp(12).toFloat())
                        val deltaX = event.rawX - lastScrubX
                        if (abs(deltaX) >= stepPx) {
                            val dir = if (deltaX > 0) 1 else -1
                            lastScrubX = event.rawX
                            val streamType = volumeController.resolveTargetStream(currentSettings.statusBarTargetStream)
                            volumeController.adjustStreamByDelta(
                                streamType,
                                dir,
                                showSystemUi = currentSettings.statusBarShowSystemUi
                            )
                            if (currentSettings.hapticFeedback) volumeController.performTickHaptic()
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    mode = 0
                    true
                }
                else -> false
            }
        }

        return strip
    }
}
