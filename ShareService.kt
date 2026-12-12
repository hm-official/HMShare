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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.IOException

class ShareService : Service() {
    private var server: ShareServer? = null
    private var wake: PowerManager.WakeLock? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_ALLOW, ACTION_DENY -> {
                // Tapped from the "Allow this device?" notification
                val ip = intent.getStringExtra("ip")
                if (ip != null) {
                    if (intent.action == ACTION_ALLOW) ShareState.approve(ip) else ShareState.deny(ip)
                }
                if (server == null) stopSelf()
                return START_NOT_STICKY
            }
        }
        Prefs.init(applicationContext)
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
        nm.createNotificationChannel(
            NotificationChannel(ASK_CHANNEL, tr("Connection requests", "সংযোগের অনুরোধ"), NotificationManager.IMPORTANCE_HIGH)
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
        val first = Prefs.port.coerceIn(1024, 65000)
        for (port in first..(first + 10)) {
            try {
                val s = ShareServer(applicationContext, port)
                s.start(120_000, false)
                server = s
                ShareState.resetSession()
                ShareState.touch()
                ShareState.lastData = 0L
                ShareState.pin.value = Prefs.newPin()
                ShareState.url.value = "http://$ip:$port"
                ShareState.error.value = ""
                ShareState.running.value = true
                wake = (getSystemService(POWER_SERVICE) as PowerManager)
                    .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "hmshare:server")
                    .apply { acquire(6 * 60 * 60 * 1000L) }
                watch()
                return true
            } catch (_: IOException) {
            }
        }
        ShareState.error.value = tr("Could not start the server (port busy).", "সার্ভার চালু করা গেল না (পোর্ট ব্যস্ত)।")
        return false
    }

    /** Shows the allow/deny notification for waiting senders and stops the server when idle. */
    private fun watch() {
        scope.launch {
            ShareState.pending.collect { updateAsk(it) }
        }
        // stop as soon as a transfer is over, or when the app is closed and nothing is moving
        scope.launch {
            while (true) {
                delay(1_000)
                val away = !ShareState.visible && !ShareState.picking
                if (!ShareState.busy() && (ShareState.lastData > 0L || away)) {
                    ShareState.error.value = tr("Sharing stopped.", "শেয়ারিং বন্ধ হয়েছে।")
                    stopSelf()
                    break
                }
            }
        }
        scope.launch {
            while (true) {
                delay(30_000)
                val m = Prefs.idleMin
                val idle = System.currentTimeMillis() - ShareState.lastActivity
                if (m > 0 && ShareState.pending.value.isEmpty() && idle > m * 60_000L) {
                    ShareState.error.value = tr(
                        "Stopped automatically after being idle.",
                        "কিছুক্ষণ ব্যবহার না হওয়ায় নিজে থেকে বন্ধ হয়েছে।"
                    )
                    stopSelf()
                    break
                }
            }
        }
    }

    private fun updateAsk(list: List<String>) {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        val ip = list.firstOrNull()
        if (ip == null) {
            nm.cancel(ASK_ID)
            return
        }
        fun act(action: String, rc: Int) = PendingIntent.getService(
            this, rc, Intent(this, ShareService::class.java).setAction(action).putExtra("ip", ip),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val open = PendingIntent.getActivity(
            this, 13, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(this, ASK_CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(tr("Allow this device?", "এই ডিভাইসকে অনুমতি দেবেন?"))
            .setContentText(tr("$ip wants to send files or text", "$ip ফাইল বা লেখা পাঠাতে চায়"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setContentIntent(open)
            .setTimeoutAfter(45_000)
            .addAction(0, tr("Allow", "অনুমতি দিন"), act(ACTION_ALLOW, 11))
            .addAction(0, tr("Deny", "বাতিল"), act(ACTION_DENY, 12))
            .build()
        nm.notify(ASK_ID, n)
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        stopSelf()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        scope.cancel()
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).cancel(ASK_ID)
        server?.stop()
        server = null
        wake?.let { if (it.isHeld) it.release() }
        ShareState.running.value = false
        ShareState.resetSession()
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.hm.share.STOP"
        const val ACTION_ALLOW = "com.hm.share.ALLOW"
        const val ACTION_DENY = "com.hm.share.DENY"
        private const val CHANNEL = "hmshare"
        private const val ASK_CHANNEL = "hmshare_ask"
        private const val ASK_ID = 2
    }
}
