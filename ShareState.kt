package com.hm.share

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.UUID

data class SharedFile(val id: String, val name: String, val uri: Uri, val size: Long)
data class ReceivedFile(val name: String, val size: Long)
data class Transfer(val id: String, val name: String, val size: Long, val sent: Long, val status: String)

object ShareState {
    val running = MutableStateFlow(false)
    val url = MutableStateFlow("")
    val pin = MutableStateFlow("")
    val error = MutableStateFlow("")
    val shared = MutableStateFlow<List<SharedFile>>(emptyList())
    val received = MutableStateFlow<List<ReceivedFile>>(emptyList())
    val transfers = MutableStateFlow<List<Transfer>>(emptyList())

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
