package com.example.service

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import com.example.MainActivity
import com.example.R
import com.example.data.PowerRescueRepository
import com.example.data.PowerRescueSettings
import com.example.data.TriggerSource
import kotlin.math.abs

/**
 * Programmatic (zero XML layout) edge-snapping draggable floating power pill.
 * Single tap = Lock Screen; Long press (500 ms) = Power Menu.
 */
class FloatingPillManager(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    private var pillContainer: FrameLayout? = null
    private var pillBackground: GradientDrawable? = null
    private var pillIcon: ImageView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var snapAnimator: ValueAnimator? = null

    private var isLongPressTriggered = false
    private var isDragging = false
    private var initialX = 0
    private var initialY = 0
    private var initialTouchX = 0f
    private var initialTouchY = 0f

    private val longPressRunnable = Runnable {
        if (!isDragging && pillContainer != null) {
            isLongPressTriggered = true
            animatePressFeedback(pressed = false)
            val performed = PowerKeyAccessibilityService.triggerPowerMenu(TriggerSource.FLOATING_PILL)
            if (!performed) {
                openMainApp()
            }
        }
    }

    fun isShowing(): Boolean = pillContainer != null

    @SuppressLint("ClickableViewAccessibility")
    fun showOrUpdate(settings: PowerRescueSettings) {
        val wm = windowManager
        if (!Settings.canDrawOverlays(context) || wm == null) {
            remove()
            return
        }

        val sizePx = dpToPx(settings.floatingPillSizeDp)
        val marginPx = dpToPx(EDGE_MARGIN_DP)
        val metrics = currentMetrics()

        if (pillContainer == null) {
            val bg = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#E6131922"))
                setStroke(dpToPx(2), Color.parseColor("#CC22C55E"))
            }
            val icon = ImageView(context).apply {
                setImageResource(R.drawable.ic_power_pill)
                scaleType = ImageView.ScaleType.FIT_CENTER
                contentDescription = context.getString(R.string.cd_floating_pill_preview)
            }
            val container = FrameLayout(context).apply {
                background = bg
                elevation = dpToPx(8).toFloat()
                alpha = settings.floatingPillOpacity
                addView(
                    icon,
                    FrameLayout.LayoutParams(
                        (sizePx * 0.54f).toInt(),
                        (sizePx * 0.54f).toInt(),
                        Gravity.CENTER,
                    ),
                )
            }

            val startX = if (settings.floatingPillEdgeRight) {
                (metrics.widthPixels - sizePx - marginPx).coerceAtLeast(marginPx)
            } else {
                marginPx
            }
            val startY = (metrics.heightPixels * settings.floatingPillYFraction)
                .toInt()
                .coerceIn(dpToPx(TOP_SAFE_DP), (metrics.heightPixels - sizePx - dpToPx(BOTTOM_SAFE_DP)).coerceAtLeast(dpToPx(TOP_SAFE_DP)))

            val params = WindowManager.LayoutParams(
                sizePx,
                sizePx,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = startX
                y = startY
            }

            container.setOnTouchListener { _, event -> handleTouch(event) }

            runCatching {
                wm.addView(container, params)
                pillContainer = container
                pillBackground = bg
                pillIcon = icon
                layoutParams = params
            }
        } else {
            val params = layoutParams ?: return
            val container = pillContainer ?: return
            val icon = pillIcon ?: return

            container.alpha = settings.floatingPillOpacity
            val sizeChanged = params.width != sizePx || params.height != sizePx
            if (sizeChanged) {
                params.width = sizePx
                params.height = sizePx
                icon.layoutParams = FrameLayout.LayoutParams(
                    (sizePx * 0.54f).toInt(),
                    (sizePx * 0.54f).toInt(),
                    Gravity.CENTER,
                )
                if (settings.floatingPillEdgeRight) {
                    params.x = (metrics.widthPixels - sizePx - marginPx).coerceAtLeast(marginPx)
                } else {
                    params.x = marginPx
                }
            }
            params.y = params.y.coerceIn(
                dpToPx(TOP_SAFE_DP),
                (metrics.heightPixels - sizePx - dpToPx(BOTTOM_SAFE_DP)).coerceAtLeast(dpToPx(TOP_SAFE_DP)),
            )
            runCatching { wm.updateViewLayout(container, params) }
        }
    }

    private fun handleTouch(event: MotionEvent): Boolean {
        val params = layoutParams ?: return false
        val container = pillContainer ?: return false
        val wm = windowManager ?: return false

        return when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                snapAnimator?.cancel()
                isDragging = false
                isLongPressTriggered = false
                initialX = params.x
                initialY = params.y
                initialTouchX = event.rawX
                initialTouchY = event.rawY
                animatePressFeedback(pressed = true)
                mainHandler.postDelayed(longPressRunnable, LONG_PRESS_DURATION_MS)
                true
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - initialTouchX
                val dy = event.rawY - initialTouchY
                if (!isDragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                    isDragging = true
                    mainHandler.removeCallbacks(longPressRunnable)
                    animatePressFeedback(pressed = false)
                }
                if (isDragging) {
                    val metrics = currentMetrics()
                    params.x = (initialX + dx.toInt()).coerceIn(0, (metrics.widthPixels - params.width).coerceAtLeast(0))
                    params.y = (initialY + dy.toInt()).coerceIn(
                        dpToPx(TOP_SAFE_DP),
                        (metrics.heightPixels - params.height - dpToPx(BOTTOM_SAFE_DP)).coerceAtLeast(dpToPx(TOP_SAFE_DP)),
                    )
                    runCatching { wm.updateViewLayout(container, params) }
                }
                true
            }

            MotionEvent.ACTION_UP -> {
                mainHandler.removeCallbacks(longPressRunnable)
                animatePressFeedback(pressed = false)
                if (isDragging) {
                    snapToNearestEdge(params, container)
                } else if (!isLongPressTriggered) {
                    val performed = PowerKeyAccessibilityService.triggerLockScreen(TriggerSource.FLOATING_PILL)
                    if (!performed) {
                        openMainApp()
                    }
                }
                true
            }

            MotionEvent.ACTION_CANCEL -> {
                mainHandler.removeCallbacks(longPressRunnable)
                animatePressFeedback(pressed = false)
                if (isDragging) {
                    snapToNearestEdge(params, container)
                }
                true
            }

            else -> false
        }
    }

    private fun snapToNearestEdge(params: WindowManager.LayoutParams, container: FrameLayout) {
        val wm = windowManager ?: return
        val metrics = currentMetrics()
        val marginPx = dpToPx(EDGE_MARGIN_DP)
        val centerX = params.x + params.width / 2
        val snapRight = centerX >= metrics.widthPixels / 2
        val targetX = if (snapRight) {
            (metrics.widthPixels - params.width - marginPx).coerceAtLeast(marginPx)
        } else {
            marginPx
        }
        val yFraction = (params.y.toFloat() / metrics.heightPixels.coerceAtLeast(1)).coerceIn(0.08f, 0.90f)

        PowerRescueRepository.update(context) { current ->
            current.copy(
                floatingPillEdgeRight = snapRight,
                floatingPillYFraction = yFraction,
            )
        }

        snapAnimator?.cancel()
        snapAnimator = ValueAnimator.ofInt(params.x, targetX).apply {
            duration = SNAP_ANIM_DURATION_MS
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                params.x = anim.animatedValue as Int
                runCatching { wm.updateViewLayout(container, params) }
            }
            start()
        }
    }

    private fun animatePressFeedback(pressed: Boolean) {
        val container = pillContainer ?: return
        val targetScale = if (pressed) 0.90f else 1.0f
        container.animate()
            .scaleX(targetScale)
            .scaleY(targetScale)
            .setDuration(90L)
            .start()
        pillBackground?.setStroke(
            dpToPx(2),
            if (pressed) Color.parseColor("#FFF59E0B") else Color.parseColor("#CC22C55E"),
        )
    }

    private fun openMainApp() {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        runCatching { context.startActivity(intent) }
    }

    fun remove() {
        mainHandler.removeCallbacks(longPressRunnable)
        snapAnimator?.cancel()
        snapAnimator = null
        val view = pillContainer ?: return
        runCatching { windowManager?.removeViewImmediate(view) }
        pillContainer = null
        pillBackground = null
        pillIcon = null
        layoutParams = null
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * context.resources.displayMetrics.density).toInt().coerceAtLeast(1)
    }

    @Suppress("DEPRECATION")
    private fun currentMetrics(): DisplayMetrics {
        val dm = DisplayMetrics()
        windowManager?.defaultDisplay?.getRealMetrics(dm) ?: return context.resources.displayMetrics
        return dm
    }

    companion object {
        private const val EDGE_MARGIN_DP = 8
        private const val TOP_SAFE_DP = 44
        private const val BOTTOM_SAFE_DP = 64
        private const val LONG_PRESS_DURATION_MS = 500L
        private const val SNAP_ANIM_DURATION_MS = 220L
    }
}
