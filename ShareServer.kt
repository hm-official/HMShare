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

class ShareServer(private val ctx: Context, port: Int) : NanoHTTPD(port) {

    override fun serve(session: IHTTPSession): Response {
        return try {
            route(session)
        } catch (e: Exception) {
            text(Response.Status.INTERNAL_ERROR, "error: ${e.message}")
        }
    }

    private fun route(s: IHTTPSession): Response {
        val path = s.uri
        if (path == "/" || path == "/index.html") {
            val html = ctx.assets.open("index.html").bufferedReader().use { it.readText() }
            return newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", html)
        }
        val pin = s.headers["x-pin"] ?: s.parameters["pin"]?.firstOrNull()
        if (pin != ShareState.pin.value) {
            return json(Response.Status.UNAUTHORIZED, JSONObject().put("error", "pin"))
        }
        return when {
            path == "/api/files" && s.method == Method.GET -> listFiles()
            path == "/api/upload" && s.method == Method.POST -> upload(s)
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

    private fun upload(s: IHTTPSession): Response {
        val name = Uri.decode(s.headers["x-file-name"] ?: "file")
            .substringAfterLast('/').substringAfterLast('\\').ifBlank { "file" }
        val len = s.headers["content-length"]?.toLongOrNull()
            ?: return json(Response.Status.BAD_REQUEST, JSONObject().put("error", "length"))

        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, name)
            put(MediaStore.Downloads.MIME_TYPE, mimeOf(name))
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/HMShare")
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val resolver = ctx.contentResolver
        val target = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: return json(Response.Status.INTERNAL_ERROR, JSONObject().put("error", "storage"))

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
                }
            }
        } catch (e: Exception) {
            resolver.delete(target, null, null)
            throw e
        }
        if (written < len) {
            resolver.delete(target, null, null)
            return json(Response.Status.BAD_REQUEST, JSONObject().put("error", "incomplete"))
        }
        val done = ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }
        resolver.update(target, done, null, null)
        ShareState.received.update { listOf(ReceivedFile(name, written)) + it }
        return json(Response.Status.OK, JSONObject().put("ok", true))
    }

    private fun download(id: String): Response {
        val f = ShareState.shared.value.firstOrNull { it.id == id }
            ?: return text(Response.Status.NOT_FOUND, "not found")
        val stream = ctx.contentResolver.openInputStream(f.uri)
            ?: return text(Response.Status.NOT_FOUND, "not found")
        val mime = mimeOf(f.name)
        val res = if (f.size > 0) newFixedLengthResponse(Response.Status.OK, mime, stream, f.size)
        else newChunkedResponse(Response.Status.OK, mime, stream)
        res.addHeader("Content-Disposition", "attachment; filename*=UTF-8''" + Uri.encode(f.name))
        return res
    }

    private fun text(status: Response.Status, msg: String): Response =
        newFixedLengthResponse(status, "text/plain; charset=utf-8", msg)

    private fun json(status: Response.Status, obj: JSONObject): Response =
        newFixedLengthResponse(status, "application/json; charset=utf-8", obj.toString())
}
