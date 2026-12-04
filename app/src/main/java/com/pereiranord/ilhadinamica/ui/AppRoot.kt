package com.pereiranord.ilhadinamica.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import com.pereiranord.ilhadinamica.data.Settings
import com.pereiranord.ilhadinamica.ui.screens.AboutScreen
import com.pereiranord.ilhadinamica.ui.screens.AppPickerScreen
import com.pereiranord.ilhadinamica.ui.screens.CalibrationScreen
import com.pereiranord.ilhadinamica.ui.screens.GesturesScreen
import com.pereiranord.ilhadinamica.ui.screens.HistoryScreen
import com.pereiranord.ilhadinamica.ui.screens.MainScreen
import com.pereiranord.ilhadinamica.ui.screens.NotificationStyleScreen
import com.pereiranord.ilhadinamica.ui.screens.PermissionsScreen
import com.pereiranord.ilhadinamica.ui.screens.PickerKind
import com.pereiranord.ilhadinamica.ui.screens.PlayerScreen
import com.pereiranord.ilhadinamica.ui.screens.ShortcutsScreen
import com.pereiranord.ilhadinamica.ui.screens.WelcomeScreen
import com.pereiranord.ilhadinamica.ui.screens.WhatsNewScreen

sealed interface Route {
    data object Welcome : Route
    data class Calibration(val onboarding: Boolean) : Route
    data class Permissions(val onboarding: Boolean) : Route
    data object Main : Route
    data object NotificationStyle : Route
    data class Picker(val kind: PickerKind) : Route
    data object History : Route
    data object WhatsNew : Route
    data object Gestures : Route
    data object Player : Route
    data object Shortcuts : Route
    data object About : Route
    data object Diagnostics : Route
}

class Nav(initial: Route) {
    val stack = mutableStateListOf(initial)
    val current get() = stack.last()
    var forward = true
        private set

    fun push(r: Route) { forward = true; stack.add(r) }
    fun pop(): Boolean {
        if (stack.size <= 1) return false
        forward = false
        stack.removeAt(stack.lastIndex)
        return true
    }
    fun replaceAll(r: Route) { forward = true; stack.clear(); stack.add(r) }
}

val LocalNav = staticCompositionLocalOf<Nav> { error("no nav") }

@Composable
fun AppRoot() {
    val nav = remember { Nav(if (Settings.onboardingDone.get()) Route.Main else Route.Welcome) }
    BackHandler(enabled = nav.stack.size > 1) { nav.pop() }
    CompositionLocalProvider(LocalNav provides nav) {
        AnimatedContent(
            targetState = nav.current,
            transitionSpec = {
                if (Settings.appReduceMotion.get()) fadeIn(tween(120)) togetherWith fadeOut(tween(90))
                else if (nav.forward) {
                    (slideInHorizontally(spring(0.86f, 420f)) { it / 3 } + fadeIn(tween(220)) + scaleIn(spring(0.86f, 420f), 0.96f))
                        .togetherWith(slideOutHorizontally(tween(260)) { -it / 6 } + fadeOut(tween(200)))
                } else {
                    (slideInHorizontally(spring(0.86f, 420f)) { -it / 6 } + fadeIn(tween(220)))
                        .togetherWith(slideOutHorizontally(tween(240)) { it / 3 } + fadeOut(tween(180)) + scaleOut(tween(240), 0.96f))
                }
            },
            label = "nav",
            modifier = Modifier.fillMaxSize(),
        ) { route ->
            Box(Modifier.fillMaxSize()) {
                when (route) {
                    Route.Welcome -> WelcomeScreen()
                    is Route.Calibration -> CalibrationScreen(route.onboarding)
                    is Route.Permissions -> PermissionsScreen(route.onboarding)
                    Route.Main -> MainScreen()
                    Route.NotificationStyle -> NotificationStyleScreen()
                    is Route.Picker -> AppPickerScreen(route.kind)
                    Route.History -> HistoryScreen()
                    Route.WhatsNew -> WhatsNewScreen()
                    Route.Gestures -> GesturesScreen()
                    Route.Player -> PlayerScreen()
                    Route.Shortcuts -> ShortcutsScreen()
                    Route.About -> AboutScreen()
                    Route.Diagnostics -> com.pereiranord.ilhadinamica.ui.screens.DiagnosticsScreen()
                }
            }
        }
    }
}
