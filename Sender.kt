package com.hm.share

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.net.HttpURLConnection
import java.net.URL

object Sender {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun change(id: String, block: (Transfer) -> Transfer) {
        ShareState.transfers.update { l -> l.map { if (it.id == id) block(it) else it } }
    }

    fun send(ctx: Context, base: String, pin: String, files: List<SharedFile>) {
        val app = ctx.applicationContext
        ShareState.transfers.value = files.map { Transfer(it.id, it.name, it.size, 0L, "waiting") }
        scope.launch {
            for (f in files) {
                change(f.id) { it.copy(status = "sending") }
                val ok = try {
                    upload(app, base, pin, f)
                } catch (e: Exception) {
                    false
                }
                change(f.id) { it.copy(status = if (ok) "done" else "failed") }
                ShareState.addHistory(app, HistoryItem(f.name, f.size, "out", System.currentTimeMillis(), ok))
            }
        }
    }

    private fun upload(ctx: Context, base: String, pin: String, f: SharedFile): Boolean {
        if (f.size <= 0) return false
        val conn = URL("$base/api/upload").openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.connectTimeout = 8000
            conn.readTimeout = 60000
            conn.setRequestProperty("X-Pin", pin)
            conn.setRequestProperty("X-File-Name", Uri.encode(f.name))
            conn.setFixedLengthStreamingMode(f.size)
            val input = ctx.contentResolver.openInputStream(f.uri) ?: return false
            input.use { ins ->
                conn.outputStream.use { out ->
                    val buf = ByteArray(64 * 1024)
                    var sent = 0L
                    var reported = 0L
                    while (true) {
                        val n = ins.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        sent += n
                        if (sent - reported >= 256 * 1024 || sent == f.size) {
                            reported = sent
                            val s = sent
                            change(f.id) { it.copy(sent = s) }
                        }
                    }
                }
            }
            return conn.responseCode == 200
        } finally {
            conn.disconnect()
        }
    }
}
