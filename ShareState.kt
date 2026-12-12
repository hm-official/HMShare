package com.hm.share

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.UUID

data class SharedFile(val id: String, val name: String, val uri: Uri, val size: Long, val rel: String = "")
data class ReceivedFile(val name: String, val size: Long)
data class Transfer(val id: String, val name: String, val size: Long, val sent: Long, val status: String)

class TouchStream(inner: java.io.InputStream) : java.io.FilterInputStream(inner) {
    override fun read(): Int { ShareState.moved(); return super.read() }
    override fun read(b: ByteArray, off: Int, len: Int): Int { ShareState.moved(); return super.read(b, off, len) }
}

data class HistoryItem(val name: String, val size: Long, val dir: String, val time: Long, val ok: Boolean, val uri: String = "")

object ShareState {
    val running = MutableStateFlow(false)
    val url = MutableStateFlow("")
    val pin = MutableStateFlow("")
    val error = MutableStateFlow("")
    val shared = MutableStateFlow<List<SharedFile>>(emptyList())
    val received = MutableStateFlow<List<ReceivedFile>>(emptyList())
    val transfers = MutableStateFlow<List<Transfer>>(emptyList())

    // --- Idle tracking (for auto-stop) ---
    @Volatile var lastActivity: Long = System.currentTimeMillis()
    fun touch() { lastActivity = System.currentTimeMillis() }

    // --- Run only while sharing ---
    @Volatile var lastData = 0L          // last time file bytes moved
    @Volatile var visible = false        // app is on screen
    @Volatile var picking = false        // system file picker is open
    fun moved() { lastData = System.currentTimeMillis(); touch() }
    fun busy() = pending.value.isNotEmpty() || System.currentTimeMillis() - lastData < 8_000

    // --- Text / clipboard sharing ---
    val sharedText = MutableStateFlow("")                       // phone -> PC
    val receivedTexts = MutableStateFlow<List<String>>(emptyList()) // PC -> phone

    // --- Approval of incoming senders (by IP) ---
    val approved: MutableSet<String> = ConcurrentHashMap.newKeySet()
    val deniedUntil = ConcurrentHashMap<String, Long>()
    val pending = MutableStateFlow<List<String>>(emptyList())

    fun resetSession() {
        approved.clear(); deniedUntil.clear(); pending.value = emptyList(); sharedText.value = ""
    }

    fun approve(ip: String) {
        approved.add(ip)
        moved()
        pending.update { it - ip }
    }

    fun deny(ip: String) {
        deniedUntil[ip] = System.currentTimeMillis() + 60_000
        pending.update { it - ip }
    }

    // --- Persistent transfer history (last 100) ---
    val history = MutableStateFlow<List<HistoryItem>>(emptyList())

    fun loadHistory(ctx: Context) {
        val raw = ctx.getSharedPreferences("hm", Context.MODE_PRIVATE).getString("history", "[]") ?: "[]"
        history.value = try {
            val a = JSONArray(raw)
            (0 until a.length()).map {
                val o = a.getJSONObject(it)
                HistoryItem(o.getString("n"), o.getLong("s"), o.getString("d"), o.getLong("t"), o.getBoolean("k"), o.optString("u", ""))
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    @Synchronized
    fun addHistory(ctx: Context, item: HistoryItem) {
        val list = (listOf(item) + history.value).take(100)
        history.value = list
        saveHistory(ctx, list)
    }

    @Synchronized
    fun removeHistory(ctx: Context, item: HistoryItem) {
        val list = history.value.toMutableList().also { it.remove(item) }
        history.value = list
        saveHistory(ctx, list)
    }

    fun clearHistory(ctx: Context) {
        history.value = emptyList()
        saveHistory(ctx, emptyList())
    }

    private fun saveHistory(ctx: Context, list: List<HistoryItem>) {
        val a = JSONArray()
        list.forEach { a.put(JSONObject().put("n", it.name).put("s", it.size).put("d", it.dir).put("t", it.time).put("k", it.ok).put("u", it.uri)) }
        ctx.getSharedPreferences("hm", Context.MODE_PRIVATE).edit().putString("history", a.toString()).apply()
    }

    fun resolve(ctx: Context, uris: List<Uri>): List<SharedFile> = uris.mapNotNull { u ->
        try {
            ctx.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: Exception) {
        }
        ctx.contentResolver.query(
            u, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null
        )?.use { c ->
            if (c.moveToFirst())
                SharedFile("d" + UUID.randomUUID().toString().take(8), c.getString(0) ?: "file", u, c.getLong(1))
            else null
        }
    }

    /** All files inside a folder picked with the system folder picker, keeping sub-folder names. */
    fun listTree(ctx: Context, tree: Uri): List<SharedFile> {
        val root = androidx.documentfile.provider.DocumentFile.fromTreeUri(ctx, tree) ?: return emptyList()
        val out = mutableListOf<SharedFile>()
        fun walk(d: androidx.documentfile.provider.DocumentFile, rel: String) {
            for (c in d.listFiles()) {
                val n = c.name ?: continue
                if (c.isDirectory) {
                    if (out.size < 5000) walk(c, if (rel.isEmpty()) n else "$rel/$n")
                } else if (c.isFile) {
                    out += SharedFile("d" + UUID.randomUUID().toString().take(8), n, c.uri, c.length(), rel)
                }
            }
        }
        walk(root, root.name ?: "folder")
        return out
    }

    fun addShared(ctx: Context, uris: List<Uri>) {
        val added = resolve(ctx, uris)
        shared.update { it + added }
    }

    fun removeShared(id: String) = shared.update { list -> list.filter { it.id != id } }

    fun localIp(): String? {
        val cands = mutableListOf<Pair<String, String>>()
        val ifaces = NetworkInterface.getNetworkInterfaces()?.toList() ?: emptyList()
        for (ni in ifaces) {
            if (!ni.isUp || ni.isLoopback) continue
            for (a in ni.inetAddresses) {
                if (a is Inet4Address && a.isSiteLocalAddress) cands += ni.name to (a.hostAddress ?: continue)
            }
        }
        val preferred = cands.firstOrNull {
            it.first.startsWith("wlan") || it.first.startsWith("ap") || it.first.startsWith("swlan")
        }
        return (preferred ?: cands.firstOrNull())?.second
    }
}
