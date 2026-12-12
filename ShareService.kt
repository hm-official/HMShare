package com.hm.share

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import fi.iki.elonen.NanoHTTPD
import java.io.IOException

class ShareService : Service() {
    private var server: ShareServer? = null
    private var wake: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        startFg()
        if (server == null && !startServer()) {
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun startFg() {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "HM Share", NotificationManager.IMPORTANCE_LOW)
        )
        val stop = PendingIntent.getService(
            this, 0, Intent(this, ShareService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        val n: Notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_upload)
            .setContentTitle(tr("HM Share is running", "HM Share চালু আছে"))
            .setContentText(tr("Files can be exchanged with a PC or another phone", "পিসি থেকে ফাইল আদান-প্রদান করা যাবে"))
            .setOngoing(true)
            .addAction(0, tr("Stop", "বন্ধ করুন"), stop)
            .build()
        startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
    }

    private fun startServer(): Boolean {
        val ip = ShareState.localIp()
        if (ip == null) {
            ShareState.error.value = tr("Not connected to Wi-Fi or a hotspot. Connect first and try again.", "Wi-Fi বা হটস্পটে যুক্ত নন। আগে যুক্ত হয়ে আবার চেষ্টা করুন।")
            return false
        }
        for (port in 8080..8090) {
            try {
                val s = ShareServer(applicationContext, port)
                s.start(120_000, false)
                server = s
                ShareState.resetSession()
                ShareState.pin.value = (1000..9999).random().toString()
                ShareState.url.value = "http://$ip:$port"
                ShareState.error.value = ""
                ShareState.running.value = true
                wake = (getSystemService(POWER_SERVICE) as PowerManager)
                    .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "hmshare:server")
                    .apply { acquire(6 * 60 * 60 * 1000L) }
                return true
            } catch (_: IOException) {
            }
        }
        ShareState.error.value = tr("Could not start the server (port busy).", "সার্ভার চালু করা গেল না (পোর্ট ব্যস্ত)।")
        return false
    }

    override fun onDestroy() {
        server?.stop()
        server = null
        wake?.let { if (it.isHeld) it.release() }
        ShareState.running.value = false
        ShareState.resetSession()
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.hm.share.STOP"
        private const val CHANNEL = "hmshare"
    }
}
