package com.pereiranord.ilhadinamica

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.pereiranord.ilhadinamica.data.Prefs
import com.pereiranord.ilhadinamica.data.Settings
import com.pereiranord.ilhadinamica.ui.LocalNav
import com.pereiranord.ilhadinamica.ui.Nav
import com.pereiranord.ilhadinamica.ui.Route
import com.pereiranord.ilhadinamica.ui.screens.CalibrationScreen
import com.pereiranord.ilhadinamica.ui.screens.MainScreen
import com.pereiranord.ilhadinamica.ui.screens.PermissionsScreen
import com.pereiranord.ilhadinamica.ui.screens.WelcomeScreen
import com.pereiranord.ilhadinamica.ui.theme.IlhaTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Renders the main screens to PNG files (build/outputs/roborazzi) for the README and progress reviews. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-xxhdpi", application = android.app.Application::class)
class ScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val out = System.getProperty("shots.dir") ?: "build/shots"

    @Before fun setup() {
        Prefs.init(rule.activity)
        Prefs.store.edit().clear().commit()
        rule.mainClock.autoAdvance = false
    }

    private fun shoot(name: String, lang: String = "pt", start: Route, clickTab: String? = null, advance: Long = 3200) {
        rule.setContent {
            IlhaTheme {
                CompositionLocalProvider(LocalNav provides Nav(start)) {
                    when (start) {
                        Route.Welcome -> WelcomeScreen()
                        is Route.Calibration -> CalibrationScreen(start.onboarding)
                        is Route.Permissions -> PermissionsScreen(start.onboarding)
                        else -> MainScreen()
                    }
                }
            }
        }
        rule.mainClock.advanceTimeBy(600)
        if (clickTab != null) { rule.onNodeWithText(clickTab).performClick(); rule.mainClock.advanceTimeBy(900) }
        rule.mainClock.advanceTimeBy(advance)
        rule.onRoot().captureRoboImage("$out/$name.png")
    }

    @Test @Config(qualifiers = "+pt") fun welcome() = shoot("01-boas-vindas", start = Route.Welcome)
    @Test @Config(qualifiers = "+pt") fun calibration() { Settings.calibrated.set(true); shoot("02-calibracao", start = Route.Calibration(true)) }
    @Test @Config(qualifiers = "+pt") fun permissions() = shoot("03-permissoes", start = Route.Permissions(true))
    @Test @Config(qualifiers = "+pt") fun home() = shoot("04-inicio", start = Route.Main, advance = 6000)
    @Test @Config(qualifiers = "+pt") fun island() = shoot("05-ilha", start = Route.Main, clickTab = "Ilha", advance = 9000)
    @Test @Config(qualifiers = "+pt") fun cards() = shoot("06-cartoes", start = Route.Main, clickTab = "Cartões")
    @Test @Config(qualifiers = "+pt") fun events() = shoot("07-eventos", start = Route.Main, clickTab = "Eventos")
    @Test @Config(qualifiers = "+pt") fun settings() = shoot("08-ajustes", start = Route.Main, clickTab = "Ajustes")
    @Test @Config(qualifiers = "+pt-night") fun light() { Settings.appTheme.set(com.pereiranord.ilhadinamica.data.AppTheme.LIGHT); shoot("09-tema-claro", start = Route.Main) }
}
