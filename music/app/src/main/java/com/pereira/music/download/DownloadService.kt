package com.pereira.music.download

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.pereira.music.App
import com.pereira.music.MainActivity
import com.pereira.music.R
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/** So existe para o Android nao matar o processo no meio de um download. */
class DownloadService : LifecycleService() {
    private val nm by lazy { getSystemService(NotificationManager::class.java) }

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Downloads", NotificationManager.IMPORTANCE_LOW))
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        ServiceCompat.startForeground(
            this, ID, build("Preparando download", 0f, true),
            if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0,
        )
        val queue = (application as App).downloads
        lifecycleScope.launch {
            queue.tasks.collectLatest { list ->
                val current = list.firstOrNull { it.status == DlStatus.RUNNING || it.status == DlStatus.ENRICHING }
                val waiting = list.count { it.status == DlStatus.QUEUED }
                if (current == null && waiting == 0) {
                    val done = list.count { it.status == DlStatus.DONE }
                    val failed = list.count { it.status == DlStatus.FAILED }
                    ServiceCompat.stopForeground(this@DownloadService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                    if (done + failed > 0) nm.notify(ID + 1, summary(done, failed))
                    stopSelf()
                } else if (current != null) {
                    val title = "${current.track.title} — ${current.stage}" + if (waiting > 0) " (+$waiting)" else ""
                    nm.notify(ID, build(title, current.progress, false))
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun open() = PendingIntent.getActivity(
        this, 0, Intent(this, MainActivity::class.java).putExtra("open", "downloads"),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun build(text: String, progress: Float, indeterminate: Boolean) =
        NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Baixando")
            .setContentText(text)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setContentIntent(open())
            .setProgress(100, (progress * 100).toInt(), indeterminate)
            .build()

    private fun summary(done: Int, failed: Int) =
        NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Downloads concluidos")
            .setContentText("$done prontas" + if (failed > 0) ", $failed com erro" else "")
            .setContentIntent(open())
            .setAutoCancel(true)
            .build()

    companion object {
        const val CHANNEL = "downloads"
        const val ID = 4100
    }
}
