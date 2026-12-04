package com.pereiranord.ilhadinamica.data

/** Look of the island and of what it shows. */
enum class IslandStyle { GLASS, MATERIAL, AMOLED }

/** What the island looks like when it has nothing to show. */
enum class CollapsedMode { CUTOUT, DOT, HIDDEN }

enum class IslandEffect { NONE, GLOW, HALO, RADAR, WAVES, HOLOGRAM, SPARKLES }

/** Spring presets: the same names the Jelly Motion Kit used, plus a mechanical one. */
enum class MotionPreset(val dampingRatio: Float, val stiffness: Float) {
    WIGGLY(0.62f, 380f),
    SNAPPY(0.86f, 620f),
    GENTLE(1.0f, 260f),
    GOOEY(0.48f, 300f),
    ROBOT(1.0f, 1400f),
}

enum class AppTheme { DARK, LIGHT, SYSTEM }
enum class AppLanguage(val tag: String) { SYSTEM(""), PT("pt-BR"), EN("en"), ES("es") }

/** Accent colors of the app. MONET takes the phone's wallpaper colors (Android 12+). */
enum class Accent { AURORA, SKY, VIOLET, MINT, AMBER, ROSE, MONET }

enum class CardDesign { CLASSIC, EXPRESSIVE }
enum class IconShape { CIRCLE, SQUIRCLE, ROUNDED, SQUARE }
enum class ButtonStyle { FILLED, TONAL, OUTLINE }
enum class TextSize(val scale: Float) { SMALL(0.9f), DEFAULT(1f), LARGE(1.12f) }
enum class AppFilterMode { ALL_EXCEPT, ONLY_SELECTED }
enum class PlayerBackground { NONE, COVER, GLOW, WAVES, RAIN }
enum class SliderKind { BRIGHTNESS, VOLUME, FLASHLIGHT }

enum class GestureAction {
    NONE, EXPAND, OPEN_APP, PLAY_PAUSE, NEXT_TRACK, PREVIOUS_TRACK, NEXT_CARD, HIDE,
    FLASHLIGHT, SCREENSHOT, LOCK_SCREEN, NOTIFICATIONS, QUICK_SETTINGS, RECENTS,
    QR_SCANNER, SHORTCUTS, SLIDER, OPEN_ILHA, LAUNCH_APP,
}

/** Ongoing activities the island can follow, in their default order of priority. */
enum class CardType { CALL, TIMER, MEDIA, NAVIGATION, PROGRESS, CHARGING, FLASHLIGHT, VOLUME }

object Settings {
    // ---------- app ----------
    val onboardingDone = BoolPref("app.onboardingDone", false)
    val migration = IntPref("app.migration", 0)
    val appTheme = enumPref("app.theme", AppTheme.DARK)
    val language = enumPref("app.language", AppLanguage.SYSTEM)
    val accent = enumPref("app.accent", Accent.AURORA)
    /** Multiplies every corner radius of the app (0.5 = squarer, 1.6 = rounder). */
    val cornerScale = FloatPref("app.cornerScale", 1f)
    val appReduceMotion = BoolPref("app.reduceMotion", false)

    // ---------- island position and shape (dp, relative to the top center of the screen) ----------
    val calibrated = BoolPref("island.calibrated", false)
    val offsetX = FloatPref("island.offsetX", 0f)
    val offsetY = FloatPref("island.offsetY", 8f)
    val width = FloatPref("island.width", 30f)
    val height = FloatPref("island.height", 30f)
    /** 0 = square corners, 1 = fully round (pill). */
    val roundness = FloatPref("island.roundness", 1f)
    val expandedCorner = FloatPref("island.expandedCorner", 30f)
    val expandedWidth = FloatPref("island.expandedWidth", 360f)
    val compactWidth = FloatPref("island.compactWidth", 176f)

    // ---------- island look ----------
    val style = enumPref("island.style", IslandStyle.GLASS)
    val collapsedMode = enumPref("island.collapsedMode", CollapsedMode.CUTOUT)
    val borderWidth = FloatPref("island.border", 0f)
    val collapsedAlpha = FloatPref("island.collapsedAlpha", 1f)
    val glassTint = FloatPref("island.glassTint", 0.75f)
    val glassBlur = FloatPref("island.glassBlur", 40f)
    val effect = enumPref("island.effect", IslandEffect.NONE)
    val entryColorFlash = BoolPref("island.entryFlash", false)
    val peekOnStart = BoolPref("island.peekOnStart", true)
    val motion = enumPref("island.motion", MotionPreset.WIGGLY)
    val animSpeed = FloatPref("island.animSpeed", 1f)
    val reduceAnimations = BoolPref("island.reduceAnimations", false)
    val batteryRing = BoolPref("island.batteryRing", false)
    val batteryRingWidth = FloatPref("island.batteryRingWidth", 2.5f)
    val privacyIndicator = BoolPref("island.privacyIndicator", false)
    val sideBubbles = BoolPref("island.sideBubbles", true)

    // ---------- behaviour ----------
    val enabled = BoolPref("behavior.enabled", true)
    val hideFullscreen = BoolPref("behavior.hideFullscreen", true)
    val rotateWithDevice = BoolPref("behavior.rotate", false)
    val showOnLockscreen = BoolPref("behavior.lockscreen", false)
    val vibration = BoolPref("behavior.vibration", false)
    val vibrationStrength = IntPref("behavior.vibrationStrength", 2)
    val sound = BoolPref("behavior.sound", false)
    val quietHours = BoolPref("behavior.quiet", false)
    val quietStart = IntPref("behavior.quietStart", 23 * 60)
    val quietEnd = IntPref("behavior.quietEnd", 7 * 60)
    /** Apps in front of which the island hides (games, video players...). */
    val hiddenInApps = SetPref("behavior.hiddenInApps", emptySet())
    val economyMode = BoolPref("behavior.economy", true)
    val economyThreshold = IntPref("behavior.economyThreshold", 20)
    val allowAutomation = BoolPref("behavior.automation", false)

    // ---------- dynamic cards ----------
    val cardsEnabled = SetPref("cards.enabled", setOf(CardType.MEDIA.name, CardType.CHARGING.name, CardType.TIMER.name, CardType.CALL.name))
    val cardsOrder = StringPref("cards.order", CardType.entries.joinToString(",") { it.name })
    val progressApps = SetPref("cards.progressApps", emptySet())
    val playerCoverRotating = BoolPref("player.coverRotating", false)
    val playerCoverColors = BoolPref("player.coverColors", true)
    val playerBackground = enumPref("player.background", PlayerBackground.GLOW)
    val playerEqualizer = BoolPref("player.equalizer", true)
    val playerCloseDelay = IntPref("player.closeDelay", 15)
    val playerShowSlider = BoolPref("player.slider", true)
    val sliderKind = enumPref("cards.sliderKind", SliderKind.BRIGHTNESS)
    /** Shortcuts card: entries "app:<package>" or "tel:<name>|<number>". */
    val shortcuts = StringPref("cards.shortcuts", "")

    // ---------- notifications ----------
    val notificationsEnabled = BoolPref("notif.enabled", true)
    val notifFilterMode = enumPref("notif.filterMode", AppFilterMode.ALL_EXCEPT)
    val notifApps = SetPref("notif.apps", emptySet())
    /** Seconds before an expanded notification collapses; 0 = until opened or dismissed. */
    val notifCollapseDelay = IntPref("notif.collapseDelay", 5)
    val cardDesign = enumPref("notif.design", CardDesign.EXPRESSIVE)
    val iconShape = enumPref("notif.iconShape", IconShape.SQUIRCLE)
    val buttonStyle = enumPref("notif.buttonStyle", ButtonStyle.TONAL)
    val textSize = enumPref("notif.textSize", TextSize.DEFAULT)
    val showAppIcon = BoolPref("notif.appIcon", true)
    val quickReply = BoolPref("notif.quickReply", true)
    val smartReplies = BoolPref("notif.smartReplies", true)
    val hideSystemHeadsUp = BoolPref("notif.hideHeadsUp", false)
    val hideSensitiveOnLock = BoolPref("notif.hideSensitive", true)

    // ---------- notification history (kept only on the phone) ----------
    val historyEnabled = BoolPref("history.enabled", false)
    val historyDays = IntPref("history.days", 7)
    val historyLock = BoolPref("history.lock", false)

    // ---------- gestures ----------
    val gestureTap = enumPref("gesture.tap", GestureAction.EXPAND)
    val gestureLongPress = enumPref("gesture.longPress", GestureAction.OPEN_APP)
    val gestureSwipeLeft = enumPref("gesture.swipeLeft", GestureAction.NEXT_CARD)
    val gestureSwipeRight = enumPref("gesture.swipeRight", GestureAction.NEXT_CARD)
    val gestureDoubleTap = enumPref("gesture.doubleTap", GestureAction.NONE)
    val gestureLaunchApp = StringPref("gesture.launchApp", "")
    val gestureIdleTap = enumPref("gesture.idleTap", GestureAction.NONE)
    val gestureIdleLongPress = enumPref("gesture.idleLongPress", GestureAction.OPEN_ILHA)

    // ---------- updates (GitHub version only) ----------
    val autoCheckUpdates = BoolPref("upd.auto", true)
    val lastUpdateCheck = IntPref("upd.lastCheck", 0)
    val updateCache = StringPref("upd.cache", "")

    fun cardOrder(): List<CardType> {
        val saved = cardsOrder.get().split(",").mapNotNull { n -> CardType.entries.firstOrNull { it.name == n } }
        return saved + CardType.entries.filter { it !in saved }
    }

    fun isCardEnabled(t: CardType) = t.name in cardsEnabled.get()
}
