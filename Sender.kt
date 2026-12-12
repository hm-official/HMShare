package com.hm.share

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.util.UUID
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong

object Sender {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun change(id: String, block: (Transfer) -> Transfer) {
        ShareState.transfers.update { l -> l.map { if (it.id == id) block(it) else it } }
    }

    fun send(ctx: Context, base: String, pin: String, files: List<SharedFile>) {
        val app = ctx.applicationContext
        ShareState.transfers.value = files.map {
            Transfer(it.id, (if (it.rel.isEmpty()) "" else it.rel + "/") + it.name, it.size, 0L, "waiting")
        }
        scope.launch {
            for (f in files) {
                change(f.id) { it.copy(status = "sending") }
                val ok = try {
                    parallel(app, base, pin, f) ?: upload(app, base, pin, f)
                } catch (e: Exception) {
                    false
                }
                change(f.id) { it.copy(status = if (ok) "done" else "failed") }
                ShareState.addHistory(
                    app,
                    HistoryItem((if (f.rel.isEmpty()) "" else f.rel + "/") + f.name, f.size, "out", System.currentTimeMillis(), ok)
                )
            }
        }
    }

    private const val PIECE = 4L * 1024 * 1024
    private const val THREADS = 4

    /** IDM-style upload. Returns null when this file or receiver can't do it (caller sends it in one stream). */
    private fun parallel(ctx: Context, base: String, pin: String, f: SharedFile): Boolean? {
        if (f.size <= PIECE * 2) return null
        val pfd = try { ctx.contentResolver.openFileDescriptor(f.uri, "r") } catch (_: Exception) { null } ?: return null
        pfd.use {
            val channel = FileInputStream(pfd.fileDescriptor).channel
            try { channel.read(ByteBuffer.allocate(1), f.size - 1) } catch (_: Exception) { return null }
            val id = "m" + UUID.randomUUID().toString().replace("-", "")
            for (round in 0 until 6) {
                val state = try {
                    val c = URL("$base/api/chunks?id=$id").openConnection() as HttpURLConnection
                    c.connectTimeout = 8000
                    c.readTimeout = 15000
                    c.setRequestProperty("X-Pin", pin)
                    when (c.responseCode) {
                        200 -> JSONObject(c.inputStream.bufferedReader().use { r -> r.readText() })
                        404 -> return null
                        401, 403, 429 -> return false
                        else -> null
                    }
                } catch (_: Exception) { null }
                if (state == null) { Thread.sleep(1500); continue }
                if (state.optBoolean("complete")) return true
                val array = state.getJSONArray("done")
                val done = (0 until array.length()).map { i -> array.getLong(i) }.toSet()
                val todo = (0L until f.size step PIECE).filter { o -> o !in done }
                val sent = AtomicLong(done.sumOf { o -> minOf(PIECE, f.size - o) })
                val pool = Executors.newFixedThreadPool(THREADS)
                val results = pool.invokeAll(todo.map { off ->
                    Callable {
                        try {
                            val len = minOf(PIECE, f.size - off).toInt()
                            val data = ByteBuffer.allocate(len)
                            while (data.hasRemaining()) {
                                if (channel.read(data, off + data.position()) < 0) break
                            }
                            val c = URL("$base/api/chunk").openConnection() as HttpURLConnection
                            c.requestMethod = "POST"
                            c.doOutput = true
                            c.connectTimeout = 8000
                            c.readTimeout = 180000
                            mapOf(
                                "X-Pin" to pin, "X-File-Name" to Uri.encode(f.name), "X-Rel-Path" to Uri.encode(f.rel),
                                "X-Upload-Id" to id, "X-Offset" to "$off", "X-Total" to "${f.size}", "X-Chunk" to "$PIECE"
                            ).forEach { (k, v) -> c.setRequestProperty(k, v) }
                            c.setFixedLengthStreamingMode(len)
                            c.outputStream.use { out -> out.write(data.array(), 0, len) }
                            val code = c.responseCode
                            if (code == 200) {
                                val now = sent.addAndGet(len.toLong())
                                change(f.id) { t -> t.copy(sent = maxOf(t.sent, now)) }
                            }
                            code
                        } catch (_: Exception) {
                            -1
                        }
                    }
                }).map { r -> r.get() }
                pool.shutdown()
                if (results.all { code -> code == 200 }) return true
                if (results.any { code -> code == 401 || code == 403 }) return false
                Thread.sleep(1500)
            }
            return false
        }
        return false
    }

    /** Resumable upload: asks the receiver how many bytes it already has, then sends only the rest. */
    private fun upload(ctx: Context, base: String, pin: String, f: SharedFile): Boolean {
        if (f.size <= 0) return false
        val id = "s" + Integer.toHexString((f.rel + "/" + f.name + "|" + f.size + "|" + f.uri).hashCode()) +
            java.lang.Long.toHexString(f.size)
        for (attempt in 0 until 6) {
            val off = queryOffset(base, pin, id)
            if (off == -1L) return false          // wrong PIN / locked
            if (off == -2L) {                     // network problem, try again
                Thread.sleep(1500)
                continue
            }
            when (post(ctx, base, pin, f, id, off)) {
                200 -> return true
                401, 403, 429 -> return false
                409 -> continue                   // receiver's offset changed, ask again
                else -> Thread.sleep(1500)        // connection dropped: resume from where it stopped
            }
        }
        return false
    }

    private fun queryOffset(base: String, pin: String, id: String): Long {
        val conn = URL("$base/api/offset?id=$id").openConnection() as HttpURLConnection
        return try {
            conn.connectTimeout = 8000
            conn.readTimeout = 15000
            conn.setRequestProperty("X-Pin", pin)
            when (conn.responseCode) {
                200 -> JSONObject(conn.inputStream.bufferedReader().use { it.readText() }).optLong("offset", 0L)
                401, 429 -> -1L
                else -> -2L
            }
        } catch (e: Exception) {
            -2L
        } finally {
            conn.disconnect()
        }
    }

    /** Returns the HTTP status code, or -1 if the connection failed. */
    private fun post(ctx: Context, base: String, pin: String, f: SharedFile, id: String, off: Long): Int {
        if (off > f.size) return 409
        val conn = URL("$base/api/upload").openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.connectTimeout = 8000
            conn.readTimeout = 60000
            conn.setRequestProperty("X-Pin", pin)
            conn.setRequestProperty("X-File-Name", Uri.encode(f.name))
            conn.setRequestProperty("X-Rel-Path", Uri.encode(f.rel))
            conn.setRequestProperty("X-Upload-Id", id)
            conn.setRequestProperty("X-Offset", off.toString())
            conn.setRequestProperty("X-Total", f.size.toString())
            conn.setFixedLengthStreamingMode(f.size - off)
            val input = ctx.contentResolver.openInputStream(f.uri) ?: return -1
            input.use { ins ->
                var skip = off
                while (skip > 0) {
                    val k = ins.skip(skip)
                    if (k <= 0) return -1
                    skip -= k
                }
                conn.outputStream.use { out ->
                    val buf = ByteArray(64 * 1024)
                    var sent = off
                    var reported = off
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
            return conn.responseCode
        } catch (e: Exception) {
            return -1
        } finally {
            conn.disconnect()
        }
    }
}
