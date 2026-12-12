package com.hm.share

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.util.Size
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import fi.iki.elonen.NanoHTTPD
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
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

    private val CONFLICT = object : Response.IStatus {
        override fun getRequestStatus() = 409
        override fun getDescription() = "409 Conflict"
    }

    init {
        // remove abandoned partial uploads older than 24 hours
        try {
            File(ctx.cacheDir, "hm_parts").listFiles()?.forEach {
                if (System.currentTimeMillis() - it.lastModified() > 24 * 3600_000L) it.delete()
            }
        } catch (_: Exception) {
        }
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
            path == "/api/offset" && s.method == Method.GET -> offset(s)
            path == "/api/chunks" && s.method == Method.GET -> chunks(s)
            path == "/api/chunk" && s.method == Method.POST -> chunk(s, ip)
            path.startsWith("/thumb/") -> thumb(path.removePrefix("/thumb/"))
            path == "/api/text" && s.method == Method.GET ->
                json(Response.Status.OK, JSONObject().put("text", ShareState.sharedText.value))
            path == "/api/text" && s.method == Method.POST -> receiveText(s, ip)
            path.startsWith("/dl/") -> download(path.removePrefix("/dl/"), s.parameters["inline"] != null)
            else -> text(Response.Status.NOT_FOUND, "not found")
        }
    }

    private fun listFiles(): Response {
        val arr = JSONArray()
        ShareState.shared.value.forEach {
            arr.put(JSONObject().put("id", it.id).put("name", it.name).put("size", it.size).put("rel", it.rel))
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
        if (!Prefs.confirm) { ShareState.approve(ip); return true }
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

    private fun partsDir(): File = File(ctx.cacheDir, "hm_parts").also { it.mkdirs() }

    private fun safeId(raw: String?): String {
        val c = (raw ?: "").filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(64)
        return c.ifBlank { java.util.UUID.randomUUID().toString().replace("-", "") }
    }

    /** Sub-folder path sent by the sender, cleaned so it can never leave the save folder. */
    private fun safeRel(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return Uri.decode(raw).replace('\\', '/').split('/')
            .map { seg -> seg.filter { it != ':' && it != '*' && it != '?' && it != '"' && it != '<' && it != '>' && it != '|' }.trim() }
            .filter { it.isNotEmpty() && it != "." && it != ".." }
            .take(12)
            .joinToString("/") { it.take(80) }
    }

    // How many bytes of this upload are already stored (so the sender can resume)
    private fun offset(s: IHTTPSession): Response {
        val id = safeId(s.parameters["id"]?.firstOrNull())
        val f = File(partsDir(), "$id.part")
        return json(Response.Status.OK, JSONObject().put("offset", if (f.exists()) f.length() else 0L))
    }

    private fun saveToDownloads(name: String, rel: String, part: File): Pair<String, String>? {
        val path = Environment.DIRECTORY_DOWNLOADS + "/" + Prefs.cleanFolder() + (if (rel.isEmpty()) "" else "/$rel")
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, name)
            put(MediaStore.Downloads.MIME_TYPE, mimeOf(name))
            put(MediaStore.Downloads.RELATIVE_PATH, path)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val resolver = ctx.contentResolver
        val target = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
        try {
            resolver.openOutputStream(target)!!.use { out ->
                part.inputStream().use { ins ->
                    val buf = ByteArray(128 * 1024)
                    while (true) {
                        val n = ins.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        ShareState.moved()
                    }
                }
            }
        } catch (e: Exception) {
            resolver.delete(target, null, null)
            return null
        }
        resolver.update(target, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
        // MediaStore may rename duplicates ("name (1).jpg"): use the real saved name
        val savedName = try {
            resolver.query(target, arrayOf(MediaStore.Downloads.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) it.getString(0) else null
            }
        } catch (_: Exception) { null } ?: name
        part.delete()
        return savedName to target.toString()
    }

    // Parallel upload: the file arrives as fixed-size pieces, in any order
    private val pieces = ConcurrentHashMap<String, MutableSet<Long>>()
    private val finished: MutableSet<String> = ConcurrentHashMap.newKeySet()

    private fun chunks(s: IHTTPSession): Response {
        val id = safeId(s.parameters["id"]?.firstOrNull())
        val set = pieces[id]
        val done = JSONArray()
        if (set != null) synchronized(set) { set.forEach { done.put(it) } }
        return json(Response.Status.OK, JSONObject().put("done", done).put("complete", id in finished))
    }

    private fun chunk(s: IHTTPSession, ip: String): Response {
        fun bad() = json(Response.Status.BAD_REQUEST, JSONObject().put("error", "chunk"))
        val len = s.headers["content-length"]?.toLongOrNull() ?: return bad()
        val total = s.headers["x-total"]?.toLongOrNull() ?: return bad()
        val offset = s.headers["x-offset"]?.toLongOrNull() ?: return bad()
        val size = s.headers["x-chunk"]?.toLongOrNull() ?: return bad()
        if (size <= 0 || offset < 0 || offset % size != 0L || len != minOf(size, total - offset) || len <= 0) return bad()
        if (!awaitApproval(ip)) return json(Response.Status.FORBIDDEN, JSONObject().put("error", "denied"))
        val id = safeId(s.headers["x-upload-id"])
        val part = File(partsDir(), "$id.multi")
        java.io.RandomAccessFile(part, "rw").use { out ->
            out.seek(offset)
            val buf = ByteArray(64 * 1024)
            var written = 0L
            while (written < len) {
                val n = s.inputStream.read(buf, 0, minOf(buf.size.toLong(), len - written).toInt())
                if (n < 0) break
                out.write(buf, 0, n)
                written += n
                ShareState.moved()
            }
            if (written < len) return bad()
        }
        val set = pieces.getOrPut(id) { mutableSetOf() }
        synchronized(set) {
            set.add(offset)
            if (set.size.toLong() == (total + size - 1) / size && id !in finished) {
                val name = Uri.decode(s.headers["x-file-name"] ?: "file")
                    .substringAfterLast('/').substringAfterLast('\\').ifBlank { "file" }
                val rel = safeRel(s.headers["x-rel-path"])
                val saved = saveToDownloads(name, rel, part)
                    ?: return json(Response.Status.INTERNAL_ERROR, JSONObject().put("error", "storage"))
                finished.add(id)
                val label = (if (rel.isEmpty()) "" else "$rel/") + saved.first
                ShareState.received.update { listOf(ReceivedFile(label, total)) + it }
                ShareState.addHistory(ctx, HistoryItem(label, total, "in", System.currentTimeMillis(), true, saved.second))
            }
        }
        return json(Response.Status.OK, JSONObject().put("ok", true))
    }

    // Resumable upload: the body holds the bytes from X-Offset to the end (X-Total = full size)
    private fun upload(s: IHTTPSession, ip: String): Response {
        val len = s.headers["content-length"]?.toLongOrNull()
            ?: return json(Response.Status.BAD_REQUEST, JSONObject().put("error", "length"))
        if (!awaitApproval(ip)) return json(Response.Status.FORBIDDEN, JSONObject().put("error", "denied"))
        val name = Uri.decode(s.headers["x-file-name"] ?: "file")
            .substringAfterLast('/').substringAfterLast('\\').ifBlank { "file" }
        val rel = safeRel(s.headers["x-rel-path"])
        val total = s.headers["x-total"]?.toLongOrNull() ?: len
        val offset = s.headers["x-offset"]?.toLongOrNull() ?: 0L
        val part = File(partsDir(), safeId(s.headers["x-upload-id"]) + ".part")
        val have = if (part.exists()) part.length() else 0L
        if (offset != have) {
            return json(CONFLICT, JSONObject().put("error", "offset").put("offset", have))
        }
        if (len < 0 || total < 0 || offset + len > total) {
            return json(Response.Status.BAD_REQUEST, JSONObject().put("error", "size"))
        }

        var written = 0L
        FileOutputStream(part, true).use { out ->
            val buf = ByteArray(64 * 1024)
            val input = s.inputStream
            while (written < len) {
                val want = minOf(buf.size.toLong(), len - written).toInt()
                val n = input.read(buf, 0, want)
                if (n < 0) break
                out.write(buf, 0, n)
                written += n
                ShareState.moved()
            }
        }
        // Connection dropped: keep the partial file so the sender can resume
        if (written < len) return json(Response.Status.BAD_REQUEST, JSONObject().put("error", "incomplete"))
        if (part.length() < total) {
            return json(Response.Status.OK, JSONObject().put("ok", true).put("partial", true).put("offset", part.length()))
        }

        val saved = saveToDownloads(name, rel, part)
            ?: return json(Response.Status.INTERNAL_ERROR, JSONObject().put("error", "storage"))
        val label = (if (rel.isEmpty()) "" else "$rel/") + saved.first
        ShareState.received.update { listOf(ReceivedFile(label, total)) + it }
        ShareState.addHistory(ctx, HistoryItem(label, total, "in", System.currentTimeMillis(), true, saved.second))
        return json(Response.Status.OK, JSONObject().put("ok", true))
    }

    private val thumbCache = object : LinkedHashMap<String, ByteArray>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ByteArray>?): Boolean = size > 80
    }

    // Small JPEG preview of a shared photo/video, made by the phone
    private fun thumb(id: String): Response {
        val f = ShareState.shared.value.firstOrNull { it.id == id }
            ?: return text(Response.Status.NOT_FOUND, "not found")
        val cached = synchronized(thumbCache) { thumbCache[id] }
        val bytes: ByteArray = cached ?: run {
            val bmp = try {
                ctx.contentResolver.loadThumbnail(f.uri, Size(220, 220), null)
            } catch (_: Exception) {
                null
            } ?: return text(Response.Status.NOT_FOUND, "no preview")
            val out = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 78, out)
            val b = out.toByteArray()
            synchronized(thumbCache) { thumbCache[id] = b }
            b
        }
        val res = newFixedLengthResponse(Response.Status.OK, "image/jpeg", ByteArrayInputStream(bytes), bytes.size.toLong())
        res.addHeader("Cache-Control", "max-age=300")
        return res
    }

    private fun download(id: String, inline: Boolean): Response {
        val f = ShareState.shared.value.firstOrNull { it.id == id }
            ?: return text(Response.Status.NOT_FOUND, "not found")
        val stream = ctx.contentResolver.openInputStream(f.uri)
            ?: return text(Response.Status.NOT_FOUND, "not found")
        if (!inline) ShareState.addHistory(ctx, HistoryItem(f.name, f.size, "out", System.currentTimeMillis(), true))
        val mime = mimeOf(f.name)
        val res = if (f.size > 0) newFixedLengthResponse(Response.Status.OK, mime, TouchStream(stream), f.size)
        else newChunkedResponse(Response.Status.OK, mime, TouchStream(stream))
        res.addHeader("Content-Disposition", (if (inline) "inline" else "attachment") + "; filename*=UTF-8''" + Uri.encode(f.name))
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
                        val base = if (f.rel.isEmpty()) f.name else f.rel + "/" + f.name
                        var n = base
                        var i = 1
                        while (!used.add(n)) {
                            val dot = base.lastIndexOf('.')
                            n = if (dot > 0 && dot > base.lastIndexOf('/') + 1)
                                base.substring(0, dot) + " (" + i + ")" + base.substring(dot)
                            else base + " (" + i + ")"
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
