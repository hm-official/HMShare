package com.hm.share

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import fi.iki.elonen.NanoHTTPD
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.io.PipedInputStream
import java.io.PipedOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ShareServer(private val ctx: Context, port: Int) : NanoHTTPD(port) {

    private val TOO_MANY = object : Response.IStatus {
        override fun getRequestStatus() = 429
        override fun getDescription() = "429 Too Many Requests"
    }

    // wrong-PIN protection: 5 failures -> 60 second lock per client IP
    private val fails = ConcurrentHashMap<String, IntArray>()
    private val lockUntil = ConcurrentHashMap<String, Long>()

    override fun serve(session: IHTTPSession): Response {
        return try {
            route(session)
        } catch (e: Exception) {
            text(Response.Status.INTERNAL_ERROR, "error: ${e.message}")
        }
    }

    private fun route(s: IHTTPSession): Response {
        val path = s.uri
        ShareState.touch()
        if (path == "/" || path == "/index.html") {
            val html = ctx.assets.open("index.html").bufferedReader().use { it.readText() }
            return newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", html)
        }
        val ip = s.remoteIpAddress ?: "?"
        if ((lockUntil[ip] ?: 0L) > System.currentTimeMillis()) {
            return json(TOO_MANY, JSONObject().put("error", "locked"))
        }
        val pin = s.headers["x-pin"] ?: s.parameters["pin"]?.firstOrNull()
        if (pin != ShareState.pin.value) {
            val c = fails.getOrPut(ip) { IntArray(1) }
            c[0]++
            if (c[0] >= 5) {
                lockUntil[ip] = System.currentTimeMillis() + 60_000
                c[0] = 0
            }
            return json(Response.Status.UNAUTHORIZED, JSONObject().put("error", "pin"))
        }
        fails.remove(ip)
        return when {
            path == "/api/files" && s.method == Method.GET -> listFiles()
            path == "/api/upload" && s.method == Method.POST -> upload(s, ip)
            path == "/zip" && s.method == Method.GET -> zipAll()
            path == "/api/text" && s.method == Method.GET ->
                json(Response.Status.OK, JSONObject().put("text", ShareState.sharedText.value))
            path == "/api/text" && s.method == Method.POST -> receiveText(s, ip)
            path.startsWith("/dl/") -> download(path.removePrefix("/dl/"))
            else -> text(Response.Status.NOT_FOUND, "not found")
        }
    }

    private fun listFiles(): Response {
        val arr = JSONArray()
        ShareState.shared.value.forEach {
            arr.put(JSONObject().put("id", it.id).put("name", it.name).put("size", it.size))
        }
        return json(Response.Status.OK, JSONObject().put("files", arr))
    }

    private fun mimeOf(name: String): String =
        MimeTypeMap.getSingleton()
            .getMimeTypeFromExtension(name.substringAfterLast('.', "").lowercase())
            ?: "application/octet-stream"

    // Ask the phone owner to allow this sender (once per IP per session)
    private fun awaitApproval(ip: String): Boolean {
        if (ip in ShareState.approved) return true
        if ((ShareState.deniedUntil[ip] ?: 0L) > System.currentTimeMillis()) return false
        ShareState.pending.update { if (ip in it) it else it + ip }
        val end = System.currentTimeMillis() + 45_000
        while (System.currentTimeMillis() < end) {
            if (ip in ShareState.approved) return true
            if (ip !in ShareState.pending.value) return false // denied
            ShareState.touch()
            Thread.sleep(300)
        }
        ShareState.pending.update { it - ip }
        return false
    }

    private fun upload(s: IHTTPSession, ip: String): Response {
        if (!awaitApproval(ip)) return json(Response.Status.FORBIDDEN, JSONObject().put("error", "denied"))
        val name = Uri.decode(s.headers["x-file-name"] ?: "file")
            .substringAfterLast('/').substringAfterLast('\\').ifBlank { "file" }
        val len = s.headers["content-length"]?.toLongOrNull()
            ?: return json(Response.Status.BAD_REQUEST, JSONObject().put("error", "length"))

        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, name)
            put(MediaStore.Downloads.MIME_TYPE, mimeOf(name))
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/" + Prefs.cleanFolder())
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val resolver = ctx.contentResolver
        val target = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: return json(Response.Status.INTERNAL_ERROR, JSONObject().put("error", "storage"))

        // MediaStore may rename duplicates ("name (1).jpg"): use the real saved name
        val savedName = try {
            resolver.query(target, arrayOf(MediaStore.Downloads.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) it.getString(0) else null
            }
        } catch (_: Exception) { null } ?: name

        var written = 0L
        try {
            resolver.openOutputStream(target)!!.use { out ->
                val buf = ByteArray(64 * 1024)
                val input = s.inputStream
                while (written < len) {
                    val want = minOf(buf.size.toLong(), len - written).toInt()
                    val n = input.read(buf, 0, want)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    written += n
                    ShareState.touch()
                }
            }
        } catch (e: Exception) {
            resolver.delete(target, null, null)
            ShareState.addHistory(ctx, HistoryItem(savedName, written, "in", System.currentTimeMillis(), false))
            throw e
        }
        if (written < len) {
            resolver.delete(target, null, null)
            ShareState.addHistory(ctx, HistoryItem(savedName, written, "in", System.currentTimeMillis(), false))
            return json(Response.Status.BAD_REQUEST, JSONObject().put("error", "incomplete"))
        }
        val done = ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }
        resolver.update(target, done, null, null)
        ShareState.received.update { listOf(ReceivedFile(savedName, written)) + it }
        ShareState.addHistory(ctx, HistoryItem(savedName, written, "in", System.currentTimeMillis(), true))
        return json(Response.Status.OK, JSONObject().put("ok", true))
    }

    private fun download(id: String): Response {
        val f = ShareState.shared.value.firstOrNull { it.id == id }
            ?: return text(Response.Status.NOT_FOUND, "not found")
        val stream = ctx.contentResolver.openInputStream(f.uri)
            ?: return text(Response.Status.NOT_FOUND, "not found")
        ShareState.addHistory(ctx, HistoryItem(f.name, f.size, "out", System.currentTimeMillis(), true))
        val mime = mimeOf(f.name)
        val res = if (f.size > 0) newFixedLengthResponse(Response.Status.OK, mime, TouchStream(stream), f.size)
        else newChunkedResponse(Response.Status.OK, mime, TouchStream(stream))
        res.addHeader("Content-Disposition", "attachment; filename*=UTF-8''" + Uri.encode(f.name))
        return res
    }

    // Text sent from the PC browser (max 100 KB)
    private fun receiveText(s: IHTTPSession, ip: String): Response {
        val len = s.headers["content-length"]?.toIntOrNull()
            ?: return json(Response.Status.BAD_REQUEST, JSONObject().put("error", "length"))
        if (len <= 0 || len > 100_000) return json(Response.Status.BAD_REQUEST, JSONObject().put("error", "size"))
        if (!awaitApproval(ip)) return json(Response.Status.FORBIDDEN, JSONObject().put("error", "denied"))
        val buf = ByteArray(len)
        var off = 0
        val input = s.inputStream
        while (off < len) {
            val n = input.read(buf, off, len - off)
            if (n < 0) break
            off += n
        }
        if (off < len) return json(Response.Status.BAD_REQUEST, JSONObject().put("error", "incomplete"))
        val txt = String(buf, Charsets.UTF_8)
        ShareState.receivedTexts.update { listOf(txt) + it }
        ShareState.addHistory(
            ctx, HistoryItem("📝 " + txt.replace('\n', ' ').take(40), len.toLong(), "in", System.currentTimeMillis(), true)
        )
        return json(Response.Status.OK, JSONObject().put("ok", true))
    }

    // All shared files as one ZIP, streamed (no temp file); stored without compression for speed
    private fun zipAll(): Response {
        val files = ShareState.shared.value
        if (files.isEmpty()) return text(Response.Status.NOT_FOUND, "not found")
        val pin = PipedInputStream(256 * 1024)
        val pout = PipedOutputStream(pin)
        Thread {
            try {
                ZipOutputStream(pout).use { z ->
                    z.setLevel(0)
                    val used = HashSet<String>()
                    for (f in files) {
                        var n = f.name
                        var i = 1
                        while (!used.add(n)) {
                            val dot = f.name.lastIndexOf('.')
                            n = if (dot > 0) f.name.substring(0, dot) + " (" + i + ")" + f.name.substring(dot)
                            else f.name + " (" + i + ")"
                            i++
                        }
                        z.putNextEntry(ZipEntry(n))
                        ctx.contentResolver.openInputStream(f.uri)?.use { it.copyTo(z) }
                        z.closeEntry()
                    }
                }
                ShareState.addHistory(ctx, HistoryItem("HMShare.zip (" + files.size + ")", files.sumOf { it.size }, "out", System.currentTimeMillis(), true))
            } catch (_: Exception) {
                try { pout.close() } catch (_: Exception) {}
            }
        }.start()
        val res = newChunkedResponse(Response.Status.OK, "application/zip", TouchStream(pin))
        res.addHeader("Content-Disposition", "attachment; filename=\"HMShare.zip\"")
        return res
    }

    private fun text(status: Response.Status, msg: String): Response =
        newFixedLengthResponse(status, "text/plain; charset=utf-8", msg)

    private fun json(status: Response.IStatus, obj: JSONObject): Response =
        newFixedLengthResponse(status, "application/json; charset=utf-8", obj.toString())
}
