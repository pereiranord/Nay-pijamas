package com.pereiranord.ilhadinamica.island

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import androidx.activity.ComponentDialog
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import com.pereiranord.ilhadinamica.R

/**
 * One floating window of the island. It is a dialog window (so it can blur what is behind it on Android 12+)
 * whose bounds follow the island shape frame by frame: touches outside the island reach the apps below.
 */
@SuppressLint("ClickableViewAccessibility")
class IslandWindow(
    context: Context,
    private val windowType: Int,
    content: @Composable () -> Unit,
) {
    private val dialog = ComponentDialog(context, R.style.Theme_Ilha_Overlay)
    private val window = dialog.window!!
    private val wm = context.getSystemService(WindowManager::class.java)
    private val bg = GradientDrawable().apply { setColor(0) }
    private var lastBlur = -1
    private var lastBg = 0
    private var lastCorner = -1f
    private var shown = false
    private var visible = true
    /** The screen's fastest mode (90/120 Hz where there is one), asked for only while the island animates. */
    private val fastMode: android.view.Display.Mode?
    var onOutsideTouch: (() -> Unit)? = null

    /** True when this phone can blur other apps behind a window right now (Android 12+, enabled by the maker). */
    val crossWindowBlur: Boolean
        get() = Build.VERSION.SDK_INT >= 31 && wm.isCrossWindowBlurEnabled

    init {
        val view = ComposeView(dialog.context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindowOrReleasedFromPool)
            setContent(content)
        }
        dialog.setContentView(view)
        dialog.setCancelable(false)
        dialog.setCanceledOnTouchOutside(false)
        window.setType(windowType)
        window.setBackgroundDrawable(bg)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
        )
        window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        window.setFormat(PixelFormat.TRANSLUCENT)
        window.setWindowAnimations(0)
        val a = window.attributes
        // centred: x is the offset from the screen centre, so a width change keeps the island where it is
        a.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        a.width = 1
        a.height = 1
        a.x = 0
        a.y = 0
        if (Build.VERSION.SDK_INT >= 30) a.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        else if (Build.VERSION.SDK_INT >= 28) a.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        if (Build.VERSION.SDK_INT >= 31) a.isFitInsetsIgnoringVisibility = true
        if (Build.VERSION.SDK_INT >= 30) a.fitInsetsTypes = 0
        a.title = "IlhaDinamica"
        fastMode = runCatching {
            @Suppress("DEPRECATION")
            val display = wm.defaultDisplay
            val cur = display.mode
            display.supportedModes
                .filter { it.physicalWidth == cur.physicalWidth && it.physicalHeight == cur.physicalHeight }
                .maxByOrNull { it.refreshRate }
        }.getOrNull()
        window.attributes = a
        // The island window sits over the status bar and the camera: it must not take their insets as padding,
        // or the content is pushed out of this small window and nothing shows.
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
        window.decorView.setOnApplyWindowInsetsListener { _, i ->
            @Suppress("DEPRECATION")
            if (Build.VERSION.SDK_INT >= 30) android.view.WindowInsets.CONSUMED else i.consumeSystemWindowInsets()
        }
        window.decorView.setPadding(0, 0, 0, 0)
        @Suppress("DEPRECATION")
        run {
            window.statusBarColor = 0
            window.navigationBarColor = 0
        }
        window.decorView.setOnTouchListener { _, ev ->
            if (ev.actionMasked == MotionEvent.ACTION_OUTSIDE) onOutsideTouch?.invoke()
            false
        }
    }

    fun show() {
        if (shown) return
        shown = true
        runCatching { dialog.show() }
            .onSuccess { com.pereiranord.ilhadinamica.util.Diag.log("janela da ilha aberta (tipo $windowType)") }
            .onFailure { shown = false; com.pereiranord.ilhadinamica.util.Diag.error("abrir janela", it) }
    }

    val isShown get() = shown
    val bounds get() = window.attributes.let { "${it.x},${it.y} ${it.width}x${it.height} alpha=${it.alpha}" }

    fun dismiss() {
        if (!shown) return
        shown = false
        runCatching { dialog.dismiss() }
    }

    /**
     * Places the window, in screen pixels: [dx] from the screen centre to the window centre, [top] from the
     * top of the screen. Called once per change of the island's target, never per animation frame: moving
     * a window is slow, so the island animates inside a window big enough for the whole movement.
     */
    fun setFrame(dx: Int, top: Int, w: Int, h: Int, animating: Boolean = false) {
        if (!shown) return
        val a = window.attributes
        val nw = w.coerceAtLeast(1)
        val nh = h.coerceAtLeast(1)
        val mode = if (animating) fastMode else null
        val modeId = mode?.modeId ?: 0
        if (a.width == nw && a.height == nh && a.x == dx && a.y == top && a.preferredDisplayModeId == modeId) return
        a.preferredDisplayModeId = modeId
        a.preferredRefreshRate = mode?.refreshRate ?: 0f
        a.width = nw
        a.height = nh
        a.x = dx
        a.y = top
        runCatching { window.attributes = a }.onFailure { com.pereiranord.ilhadinamica.util.Diag.error("mover janela", it) }
    }

    /** Window background: [color] ARGB, rounded by [cornerPx], blurring what is behind by [blurPx] (0 = none). */
    fun setBackground(color: Int, cornerPx: Float, blurPx: Int) {
        val blur = if (crossWindowBlur) blurPx else 0
        val changed = color != lastBg || cornerPx != lastCorner || blur != lastBlur
        if (!changed) return
        bg.setColor(color)
        bg.cornerRadius = cornerPx
        lastBg = color
        lastCorner = cornerPx
        window.setBackgroundDrawable(bg)
        if (Build.VERSION.SDK_INT >= 31) {
            lastBlur = blur
            // re-applied after every background change so the blurred area keeps the window's rounded corners
            runCatching { window.setBackgroundBlurRadius(blur) }
        }
    }

    fun setVisible(v: Boolean) {
        if (v == visible) return
        visible = v
        val a = window.attributes
        a.alpha = if (v) 1f else 0f
        a.flags = if (v) a.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv() else a.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        runCatching { window.attributes = a }
    }

    /** The window takes the keyboard only while the user types a quick reply. */
    fun setFocusable(focusable: Boolean) {
        val a = window.attributes
        a.flags = if (focusable) a.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv() else a.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        a.softInputMode = if (focusable) WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE else WindowManager.LayoutParams.SOFT_INPUT_STATE_UNSPECIFIED
        runCatching { window.attributes = a }
    }
}
