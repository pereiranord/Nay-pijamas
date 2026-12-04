package com.pereiranord.ilhadinamica.island

import android.Manifest
import android.annotation.SuppressLint
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Build
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import com.pereiranord.ilhadinamica.R
import com.pereiranord.ilhadinamica.util.AppLocale
import android.os.Bundle
import android.view.Display
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import com.pereiranord.ilhadinamica.data.GestureAction
import com.pereiranord.ilhadinamica.data.Prefs
import com.pereiranord.ilhadinamica.data.Settings
import com.pereiranord.ilhadinamica.data.SliderKind
import com.pereiranord.ilhadinamica.island.ui.IslandCallbacks
import com.pereiranord.ilhadinamica.island.ui.IslandMode
import com.pereiranord.ilhadinamica.island.ui.MediaCmd
import com.pereiranord.ilhadinamica.island.ui.Swipe
import com.pereiranord.ilhadinamica.island.ui.BubbleHost
import com.pereiranord.ilhadinamica.island.ui.MainIslandHost
import com.pereiranord.ilhadinamica.service.NotificationListener
import com.pereiranord.ilhadinamica.util.HeadsUp
import com.pereiranord.ilhadinamica.util.Diag
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Runs the island inside a host service: the accessibility service (above the status bar, also on the lock
 * screen) or, without it, the overlay service (needs "display over other apps").
 */
object IslandRuntime {
    var hostType: Int = 0
        private set
    private var host: Context? = null
    private var main: IslandWindow? = null
    private var bubble: IslandWindow? = null
    private var monitor: SystemMonitor? = null
    private var probe: View? = null
    private var scope: CoroutineScope? = null

    /** The user is typing a quick reply in the island. */
    val replying = mutableStateOf(false)
    /** Current width (dp) and centre (px) of the main island, for placing the side bubble. */
    val mainWidth = mutableFloatStateOf(0f)
    val mainCenterPx = mutableFloatStateOf(0f)
    val mainTopPx = mutableFloatStateOf(0f)
    @Volatile var lastInsideTouch = 0L

    val running get() = host != null

    /** Set when the probe said "full screen" while our own app (which shows the status bar) was open. */
    @Volatile var probeUnreliable = false

    /** What the island is showing now (for diagnostics). */
    @Volatile var lastMode = "-"

    /** Called by our activity on resume: the status bar is visible now, so a "full screen" reading is wrong. */
    fun sanityCheckFullscreen() {
        if (IslandController.env.value.fullscreen) {
            probeUnreliable = true
            Diag.log("detector de tela cheia não confiável neste celular: desativado")
            IslandController.updateEnv { it.copy(fullscreen = false) }
        }
    }
    val viaAccessibility get() = hostType == WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY

    val mainWindow get() = main
    val bubbleWindow get() = bubble

    fun start(service: Context, windowType: Int) {
        if (host != null) {
            if (hostType == windowType) return
            // the accessibility service wins over the overlay service
            if (hostType == WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY) return
            stop(host!!)
        }
        Prefs.init(service)
        IslandFeedback.init(service)
        Diag.log("iniciando a ilha via " + if (windowType == WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY) "acessibilidade" else "sobreposição")
        host = service
        hostType = windowType
        val ctx = Diag.guard("contexto da janela") { windowContext(service, windowType) } ?: service

        main = Diag.guard("janela principal") {
            IslandWindow(ctx, windowType) { MainIslandHost() }.also {
                it.onOutsideTouch = {
                    // a touch right after tapping the island is the same gesture seen from outside: ignore it
                    if (!replying.value && android.os.SystemClock.uptimeMillis() - lastInsideTouch > 450) {
                        if (IslandController.expanded.value) Diag.log("toque fora: recolhe")
                        IslandController.setExpanded(false)
                    }
                }
                it.show()
            }
        }
        bubble = Diag.guard("janela da bolha") { IslandWindow(ctx, windowType) { BubbleHost() }.also { it.show() } }

        monitor = Diag.guard("monitor do sistema") { SystemMonitor(service).also { it.start() } }
        Diag.guard("detector de tela cheia") { addFullscreenProbe(ctx, windowType) }
        IslandController.updateEnv {
            it.copy(landscape = service.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE)
        }

        scope = CoroutineScope(SupervisorJob() + Dispatchers.Main).also { s ->
            s.launch {
                Prefs.changes().collect { key ->
                    IslandController.settingsChanged()
                    if (key == Settings.hideSystemHeadsUp.key) HeadsUp.apply(service)
                }
            }
        }
        HeadsUp.apply(service)
        Diag.log("ilha iniciada")
    }

    fun stop(service: Context) {
        if (host == null) return
        Diag.log("parando a ilha")
        scope?.cancel(); scope = null
        monitor?.stop(); monitor = null
        main?.dismiss(); main = null
        bubble?.dismiss(); bubble = null
        probe?.let { v -> runCatching { (v.context.getSystemService(WindowManager::class.java)).removeView(v) } }
        probe = null
        HeadsUp.restore(service)
        host = null
        hostType = 0
    }

    /** Stops and starts the island again (diagnostics button). */
    fun restart(ctx: Context) {
        Diag.log("reiniciar pedido pelo usuário")
        host?.let { stop(it) }
        val a = com.pereiranord.ilhadinamica.service.IslandAccessibilityService.instance
        if (a != null) start(a, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY)
        else com.pereiranord.ilhadinamica.service.IslandOverlayService.startIfAllowed(ctx)
    }

    fun onConfigurationChanged(cfg: Configuration) {
        monitor?.onConfigurationChanged(cfg)
        IslandController.settingsChanged()
    }

    fun onForegroundApp(pkg: String?) {
        if (pkg == null) return
        IslandController.updateEnv { it.copy(foregroundPkg = pkg) }
    }

    private fun windowContext(service: Context, type: Int): Context {
        // the accessibility service's own context carries the token its overlay windows need
        if (type == WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY) return service
        if (Build.VERSION.SDK_INT >= 30) {
            val display = service.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)
            return service.createDisplayContext(display).createWindowContext(type, null)
        }
        return service
    }

    /**
     * An invisible 1-pixel window that tells whether the status bar is showing: when an app goes full screen
     * (videos, games) the island can step aside.
     */
    @SuppressLint("ClickableViewAccessibility")
    private fun addFullscreenProbe(ctx: Context, type: Int) {
        val wm = ctx.getSystemService(WindowManager::class.java)
        val v = View(ctx)
        val lp = WindowManager.LayoutParams(
            1, WindowManager.LayoutParams.MATCH_PARENT, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSPARENT,
        ).apply { gravity = Gravity.START or Gravity.TOP; title = "IlhaProbe" }
        if (Build.VERSION.SDK_INT >= 30) {
            v.setOnApplyWindowInsetsListener { _, insets ->
                // full screen only when the status bar is really gone: hidden AND taking no space at the top
                val hidden = !insets.isVisible(WindowInsets.Type.statusBars())
                val noSpace = insets.getInsets(WindowInsets.Type.statusBars()).top == 0
                val full = hidden && noSpace && !probeUnreliable
                if (full != IslandController.env.value.fullscreen) Diag.log("tela cheia = $full")
                IslandController.updateEnv { it.copy(fullscreen = full) }
                insets
            }
        } else {
            @Suppress("DEPRECATION")
            v.setOnSystemUiVisibilityChangeListener { vis ->
                IslandController.updateEnv { it.copy(fullscreen = (vis and View.SYSTEM_UI_FLAG_FULLSCREEN) != 0) }
            }
        }
        runCatching { wm.addView(v, lp); probe = v }
    }

    // ------------------------------------------------------------------ what touches do

    val callbacks = object : IslandCallbacks {
        private val ctx get() = host

        override val doubleTapEnabled: Boolean get() = Settings.gestureDoubleTap.get() != GestureAction.NONE

        private fun item(mode: IslandMode): Ongoing? = when (mode) {
            is IslandMode.Compact -> mode.item
            is IslandMode.Expanded -> mode.item
            else -> null
        }

        override fun tap(mode: IslandMode) {
            lastInsideTouch = android.os.SystemClock.uptimeMillis()
            Diag.log("toque na ilha: ${mode::class.simpleName} -> ${Settings.gestureTap.get()}")
            val c = ctx ?: return
            IslandFeedback.tick()
            when (mode) {
                is IslandMode.Alerting -> when (val a = mode.alert) {
                    is NotificationAlert -> notifOpen(a)
                    is EventAlert -> IslandController.dismissAlert()
                    else -> Unit
                }
                is IslandMode.Compact -> IslandActions.run(c, Settings.gestureTap.get(), mode.item)
                is IslandMode.Expanded -> IslandController.setExpanded(false)
                IslandMode.Idle -> IslandActions.run(c, Settings.gestureIdleTap.get(), null)
                IslandMode.Hidden -> Unit
            }
        }

        override fun doubleTap(mode: IslandMode) {
            val c = ctx ?: return
            IslandActions.run(c, Settings.gestureDoubleTap.get(), item(mode))
        }

        override fun longPress(mode: IslandMode) {
            lastInsideTouch = android.os.SystemClock.uptimeMillis()
            Diag.log("toque longo na ilha: ${mode::class.simpleName}")
            val c = ctx ?: return
            IslandFeedback.vibrate(2)
            when (mode) {
                is IslandMode.Alerting -> (mode.alert as? NotificationAlert)?.let { notifOpen(it) }
                IslandMode.Idle -> IslandActions.run(c, Settings.gestureIdleLongPress.get(), null)
                else -> IslandActions.run(c, Settings.gestureLongPress.get(), item(mode))
            }
        }

        override fun swipe(mode: IslandMode, dir: Swipe) {
            val c = ctx ?: return
            when {
                mode is IslandMode.Alerting && dir != Swipe.DOWN -> { replying.value = false; main?.setFocusable(false); IslandController.dismissAlert() }
                dir == Swipe.UP -> IslandController.setExpanded(false)
                dir == Swipe.DOWN -> IslandController.setExpanded(true)
                dir == Swipe.LEFT -> IslandActions.run(c, Settings.gestureSwipeLeft.get(), item(mode))
                dir == Swipe.RIGHT -> IslandActions.run(c, Settings.gestureSwipeRight.get(), item(mode))
            }
        }

        override fun media(cmd: MediaCmd) {
            IslandFeedback.tick()
            when (cmd) {
                MediaCmd.PLAY_PAUSE -> MediaTracker.playPause()
                MediaCmd.NEXT -> MediaTracker.next()
                MediaCmd.PREVIOUS -> MediaTracker.previous()
            }
        }

        override fun seek(ms: Long) = MediaTracker.seekTo(ms)

        override fun notifOpen(n: NotificationAlert) {
            val c = ctx ?: return
            n.contentIntent?.let { IslandActions.send(c, it) } ?: IslandActions.launchPackage(c, n.pkg)
            if (n.autoCancel) NotificationListener.cancel(n.key)
            IslandController.dismissAlert()
        }

        override fun notifAction(n: NotificationAlert, a: NotifAction) {
            val c = ctx ?: return
            a.intent?.let { IslandActions.send(c, it) }
            IslandController.dismissAlert()
        }

        override fun startReply(n: NotificationAlert) {
            replying.value = true
            IslandController.holdAlert = true
            main?.setFocusable(true)
        }

        override fun sendReply(n: NotificationAlert, text: String) {
            val c = ctx ?: return
            val a = n.replyAction ?: return
            val ri = a.remoteInput ?: return
            val intent = Intent().addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
            val results = Bundle().apply { putCharSequence(ri.resultKey, text) }
            RemoteInput.addResultsToIntent(a.allInputs ?: arrayOf(ri), intent, results)
            if (Build.VERSION.SDK_INT >= 28 && text in n.suggestions) RemoteInput.setResultsSource(intent, RemoteInput.SOURCE_CHOICE)
            val ok = a.intent?.let { runCatching { IslandActions.send(c, it, intent) }.isSuccess } ?: false
            Diag.log("resposta para ${n.pkg}: ${if (ok) "enviada" else "falhou"}")
            cancelReply()
            IslandFeedback.tick()
            IslandController.dismissAlert()
            if (ok) IslandController.alert(
                EventAlert(null, AppLocale.wrap(c).getString(R.string.sent) + " · " + n.title, Icons.AutoMirrored.Rounded.Send, n.color, durationMs = 1600)
            )
        }

        override fun cancelReply() {
            replying.value = false
            main?.setFocusable(false)
            IslandController.holdAlert = false
        }

        override fun ongoingAction(item: Ongoing, a: NotifAction) {
            val c = ctx ?: return
            a.intent?.let { IslandActions.send(c, it) }
        }

        override fun slider(kind: SliderKind, value: Float) {
            val c = ctx ?: return
            IslandActions.setSlider(c, kind, value)
        }

        override fun sliderValue(kind: SliderKind): Float = ctx?.let { IslandActions.sliderValue(it, kind) } ?: 0.5f

        override fun flashlightOff() {
            val c = ctx ?: return
            if (FlashlightControl.isTorchOn || IslandController.hasCard(com.pereiranord.ilhadinamica.data.CardType.FLASHLIGHT)) FlashlightControl.setLevel(c, 0f)
        }

        override fun shortcut(entry: String) {
            val c = ctx ?: return
            IslandController.dismissAlert()
            if (entry.startsWith("app:")) {
                IslandActions.launchPackage(c, entry.removePrefix("app:"))
            } else if (entry.startsWith("tel:")) {
                val number = entry.substringAfter("|")
                val canCall = c.checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
                IslandActions.start(c, Intent(if (canCall) Intent.ACTION_CALL else Intent.ACTION_DIAL, Uri.parse("tel:$number")))
            }
        }
    }
}
