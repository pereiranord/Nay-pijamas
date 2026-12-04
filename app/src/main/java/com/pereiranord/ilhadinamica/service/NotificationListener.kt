package com.pereiranord.ilhadinamica.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.createBitmap
import com.pereiranord.ilhadinamica.data.AppFilterMode
import com.pereiranord.ilhadinamica.data.CardType
import com.pereiranord.ilhadinamica.data.HistoryDb
import com.pereiranord.ilhadinamica.data.Prefs
import com.pereiranord.ilhadinamica.data.Settings
import com.pereiranord.ilhadinamica.island.CallOngoing
import com.pereiranord.ilhadinamica.island.IslandController
import com.pereiranord.ilhadinamica.island.MediaTracker
import com.pereiranord.ilhadinamica.island.NavigationOngoing
import com.pereiranord.ilhadinamica.island.NotifAction
import com.pereiranord.ilhadinamica.island.NotificationAlert
import com.pereiranord.ilhadinamica.island.ProgressOngoing
import com.pereiranord.ilhadinamica.island.TimerOngoing
import java.util.concurrent.Executors

/**
 * Reads notifications (only on the phone) to show them on the island, follow media/calls/timers/downloads,
 * and, when the user turns it on, keep a local history.
 */
class NotificationListener : NotificationListenerService() {
    private val io = Executors.newSingleThreadExecutor()
    /** Notifications are parsed off the main thread (icons, pictures), in arrival order. */
    private val worker = Executors.newSingleThreadExecutor()
    private val iconCache = HashMap<String, Bitmap?>()
    private val labelCache = HashMap<String, String>()

    override fun onListenerConnected() {
        com.pereiranord.ilhadinamica.util.Diag.log("leitor de notificações conectado")
        Prefs.init(this)
        connected = true
        instance = this
        MediaTracker.start(this, ComponentName(this, NotificationListener::class.java))
        val list = runCatching { activeNotifications?.toList() }.getOrNull().orEmpty()
        worker.execute { list.forEach { sbn -> com.pereiranord.ilhadinamica.util.Diag.guard("notificação inicial") { handle(sbn, initial = true) } } }
    }

    override fun onListenerDisconnected() {
        com.pereiranord.ilhadinamica.util.Diag.log("leitor de notificações desconectado")
        connected = false
        instance = null
        MediaTracker.stop()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        worker.execute { com.pereiranord.ilhadinamica.util.Diag.guard("notificação") { handle(sbn, initial = false) } }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        worker.execute { removed(sbn) }
    }

    private fun removed(sbn: StatusBarNotification) {
        IslandController.dismissNotification(sbn.key)
        IslandController.removeOngoingWhere { o ->
            when (o) {
                is ProgressOngoing -> o.key == "progress:${sbn.key}"
                is CallOngoing, is TimerOngoing, is NavigationOngoing -> ongoingKeys[o.type] == sbn.key
                else -> false
            }
        }
        if (ongoingKeys.values.contains(sbn.key)) ongoingKeys.entries.removeAll { it.value == sbn.key }
    }

    private val ongoingKeys = HashMap<CardType, String>()

    private fun handle(sbn: StatusBarNotification, initial: Boolean) {
        if (sbn.packageName == packageName) return
        val n = sbn.notification ?: return
        val ex = n.extras ?: return
        val title = (ex.getCharSequence(Notification.EXTRA_TITLE_BIG) ?: ex.getCharSequence(Notification.EXTRA_TITLE))?.toString()?.trim().orEmpty()
        val text = (ex.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: ex.getCharSequence(Notification.EXTRA_TEXT))?.toString()?.trim().orEmpty()
        val ongoing = (n.flags and Notification.FLAG_ONGOING_EVENT) != 0 || (n.flags and Notification.FLAG_FOREGROUND_SERVICE) != 0
        val template = ex.getString(Notification.EXTRA_TEMPLATE).orEmpty()

        // media players are followed through their media session, not their notification
        if (template.contains("MediaStyle")) return

        // ---- calls ----
        if (n.category == Notification.CATEGORY_CALL || template.contains("CallStyle")) {
            val ringing = (n.flags and Notification.FLAG_INSISTENT) != 0 || n.fullScreenIntent != null && !ex.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER)
            val person = if (Build.VERSION.SDK_INT >= 31) ex.getParcelable(Notification.EXTRA_CALL_PERSON, android.app.Person::class.java) else null
            val avatar = person?.icon?.let { loadIcon(it) } ?: largeIcon(n)
            ongoingKeys[CardType.CALL] = sbn.key
            IslandController.setOngoing(
                CallOngoing(
                    name = person?.name?.toString() ?: title,
                    subtitle = text,
                    startedAt = if (ex.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER) || n.`when` in 1 until System.currentTimeMillis() && !ringing) n.`when` else 0,
                    ringing = ringing,
                    avatar = avatar,
                    actions = actions(null, n),
                    contentIntent = n.contentIntent,
                    pkg = sbn.packageName,
                )
            )
            return
        }

        // ---- navigation ----
        if (n.category == Notification.CATEGORY_NAVIGATION && ongoing) {
            ongoingKeys[CardType.NAVIGATION] = sbn.key
            IslandController.setOngoing(NavigationOngoing(title, text, largeIcon(n), appIcon(sbn), n.contentIntent, sbn.packageName))
            return
        }

        // ---- timers and stopwatches ----
        if (ongoing && ex.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER) && n.category != Notification.CATEGORY_CALL) {
            val countDown = ex.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN)
            ongoingKeys[CardType.TIMER] = sbn.key
            IslandController.setOngoing(
                TimerOngoing(
                    title = title.ifBlank { appLabel(sbn.packageName) },
                    base = n.`when`,
                    countDown = countDown,
                    running = true,
                    staticText = null,
                    actions = actions(null, n),
                    contentIntent = n.contentIntent,
                    pkg = sbn.packageName,
                )
            )
            return
        }
        if (ongoing && isClock(sbn.packageName) && (n.category == Notification.CATEGORY_STOPWATCH || n.category == Notification.CATEGORY_ALARM || title.isNotBlank())) {
            // paused timers: the clock shows the remaining time as plain text
            if (TIME_TEXT.containsMatchIn(title) || TIME_TEXT.containsMatchIn(text)) {
                ongoingKeys[CardType.TIMER] = sbn.key
                IslandController.setOngoing(
                    TimerOngoing(title, 0, countDown = true, running = false, staticText = (TIME_TEXT.find(title) ?: TIME_TEXT.find(text))?.value,
                        actions = actions(null, n), contentIntent = n.contentIntent, pkg = sbn.packageName)
                )
                return
            }
        }

        // ---- progress (downloads, uploads, installs, live updates) ----
        val max = ex.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val indeterminate = ex.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE)
        if ((max > 0 || indeterminate) && ongoing) {
            val apps = Settings.progressApps.get()
            if (apps.isEmpty() || sbn.packageName in apps) {
                val p = if (max > 0) ex.getInt(Notification.EXTRA_PROGRESS, 0).toFloat() / max else null
                IslandController.setOngoing(
                    ProgressOngoing(title.ifBlank { appLabel(sbn.packageName) }, text, p, appIcon(sbn), appLabel(sbn.packageName), n.contentIntent, sbn.packageName, "progress:${sbn.key}")
                )
            }
            return
        }

        if (ongoing || initial) return
        if ((n.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
        if (title.isBlank() && text.isBlank()) return
        if (!allowed(sbn.packageName)) return
        if (Build.VERSION.SDK_INT >= 26 && isSilent(sbn)) return

        val label = appLabel(sbn.packageName)
        if (Settings.historyEnabled.get()) {
            val at = sbn.postTime
            io.execute { runCatching { HistoryDb.get(this).add(sbn.packageName, label, title, text, at) } }
        }
        if (!Settings.notificationsEnabled.get()) return

        val env = IslandController.env.value
        val hideContent = env.locked && Settings.hideSensitiveOnLock.get() && n.visibility != Notification.VISIBILITY_PUBLIC
        val delay = Settings.notifCollapseDelay.get()
        IslandController.alert(
            NotificationAlert(
                key = sbn.key,
                pkg = sbn.packageName,
                appLabel = label,
                title = if (hideContent) label else title.ifBlank { label },
                text = if (hideContent) "" else text,
                appIcon = appIcon(sbn),
                largeIcon = if (hideContent) null else largeIcon(n),
                color = if (n.color != 0 && n.color != Notification.COLOR_DEFAULT) Color(n.color) else Color(0xFF8FB8FF),
                actions = if (hideContent) emptyList() else actions(sbn, n),
                contentIntent = n.contentIntent,
                postedAt = sbn.postTime,
                autoCancel = (n.flags and Notification.FLAG_AUTO_CANCEL) != 0,
                durationMs = if (delay <= 0) 0 else delay * 1000L,
                suggestions = if (hideContent) emptyList() else suggestions(sbn, n),
            )
        )
    }

    /**
     * One-tap answers for a message: the choices the app ships with its reply action, then the replies
     * Android suggests for this conversation (Android 10+, worked out on the phone itself).
     */
    private fun suggestions(sbn: StatusBarNotification, n: Notification): List<String> {
        if (!Settings.smartReplies.get()) return emptyList()
        val reply = n.actions?.firstOrNull { a -> a.remoteInputs?.any { it.allowFreeFormInput } == true } ?: return emptyList()
        val out = LinkedHashSet<String>()
        reply.remoteInputs?.forEach { ri -> ri.choices?.forEach { c -> c?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(out::add) } }
        if (Build.VERSION.SDK_INT >= 29) runCatching {
            val r = Ranking()
            if (currentRanking.getRanking(sbn.key, r)) r.smartReplies.forEach { c -> c?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(out::add) }
        }
        return out.filter { it.length <= 40 }.take(4)
    }

    private fun allowed(pkg: String): Boolean {
        val set = Settings.notifApps.get()
        return when (Settings.notifFilterMode.get()) {
            AppFilterMode.ALL_EXCEPT -> pkg !in set
            AppFilterMode.ONLY_SELECTED -> pkg in set
        }
    }

    private fun isSilent(sbn: StatusBarNotification): Boolean {
        val ranking = Ranking()
        if (!currentRanking.getRanking(sbn.key, ranking)) return false
        return ranking.importance < android.app.NotificationManager.IMPORTANCE_DEFAULT
    }

    private fun isClock(pkg: String) = pkg in CLOCK_APPS

    /** The app's buttons, then Android's smart actions (open the address, call the number...) up to three. */
    private fun actions(sbn: StatusBarNotification?, n: Notification): List<NotifAction> {
        val own = n.actions.orEmpty().toList()
        val smart = if (sbn != null && Build.VERSION.SDK_INT >= 29 && own.size < 3 && Settings.smartReplies.get()) runCatching {
            val r = Ranking()
            if (currentRanking.getRanking(sbn.key, r)) r.smartActions.orEmpty() else emptyList()
        }.getOrDefault(emptyList()) else emptyList()
        return (own + smart).filter { !it.title.isNullOrBlank() }.take(3).map { a ->
            val ri = a.remoteInputs?.firstOrNull { it.allowFreeFormInput }
            NotifAction(a.title?.toString().orEmpty(), a.actionIntent, ri, a.remoteInputs)
        }
    }

    private fun appLabel(pkg: String): String = labelCache.getOrPut(pkg) {
        runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
    }

    private fun appIcon(sbn: StatusBarNotification): Bitmap? = iconCache.getOrPut(sbn.packageName) {
        runCatching { packageManager.getApplicationIcon(sbn.packageName).toBitmap(96) }.getOrNull()
    }

    private fun largeIcon(n: Notification): Bitmap? {
        val icon: Icon? = n.getLargeIcon()
        return icon?.let { loadIcon(it) }
    }

    private fun loadIcon(icon: Icon): Bitmap? = runCatching { icon.loadDrawable(this)?.toBitmap(144) }.getOrNull()

    companion object {
        @Volatile var connected = false
            private set
        @Volatile var instance: NotificationListener? = null
            private set

        fun cancel(key: String) { runCatching { instance?.cancelNotification(key) } }

        private val TIME_TEXT = Regex("\\b\\d{1,2}:\\d{2}(:\\d{2})?\\b")
        private val CLOCK_APPS = setOf(
            "com.sec.android.app.clockpackage", "com.google.android.deskclock", "com.android.deskclock",
            "com.oneplus.deskclock", "com.coloros.alarmclock", "com.miui.clock", "com.huawei.deskclock",
        )

        fun isEnabled(context: Context): Boolean {
            val flat = android.provider.Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
            val me = ComponentName(context, NotificationListener::class.java)
            return flat.split(":").any { ComponentName.unflattenFromString(it) == me }
        }
    }
}

fun Drawable.toBitmap(size: Int): Bitmap {
    if (this is android.graphics.drawable.BitmapDrawable && bitmap != null && bitmap.width <= size * 2) return bitmap
    val w = if (intrinsicWidth > 0) minOf(intrinsicWidth, size) else size
    val h = if (intrinsicHeight > 0) minOf(intrinsicHeight, size) else size
    val b = createBitmap(w, h)
    val c = Canvas(b)
    setBounds(0, 0, w, h)
    draw(c)
    return b
}

@Suppress("unused")
private fun PackageManager.safeLabel(pkg: String) = runCatching { getApplicationLabel(getApplicationInfo(pkg, 0)).toString() }.getOrNull()
