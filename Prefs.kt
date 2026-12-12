package com.hm.share

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** User settings, saved in SharedPreferences. Compose-observable so the UI updates instantly. */
object Prefs {
    var theme by mutableStateOf("system")       // system | light | dark
    var folder by mutableStateOf("HMShare")     // sub-folder inside Downloads
    var port by mutableStateOf(8080)            // first port to try
    var pinMode by mutableStateOf("random4")    // random4 | random6 | fixed
    var fixedPin by mutableStateOf("")
    var idleMin by mutableStateOf(30)           // 0 = never auto-stop
    var confirm by mutableStateOf(true)         // ask before a new sender may connect
    var deviceName by mutableStateOf("")        // shown in the app (empty = phone model)

    private fun sp(ctx: Context) = ctx.applicationContext.getSharedPreferences("hm", Context.MODE_PRIVATE)

    fun init(ctx: Context) {
        val p = sp(ctx)
        theme = p.getString("theme", "system") ?: "system"
        folder = p.getString("folder", "HMShare") ?: "HMShare"
        port = p.getInt("port", 8080)
        pinMode = p.getString("pinMode", "random4") ?: "random4"
        fixedPin = p.getString("fixedPin", "") ?: ""
        idleMin = p.getInt("idleMin", 30)
        confirm = p.getBoolean("confirm", true)
        deviceName = p.getString("device", "") ?: ""
    }

    fun setTheme(ctx: Context, v: String) { theme = v; sp(ctx).edit().putString("theme", v).apply() }
    fun setFolder(ctx: Context, v: String) { folder = v; sp(ctx).edit().putString("folder", v).apply() }
    fun setPort(ctx: Context, v: Int) { port = v; sp(ctx).edit().putInt("port", v).apply() }
    fun setPinMode(ctx: Context, v: String) { pinMode = v; sp(ctx).edit().putString("pinMode", v).apply() }
    fun setFixedPin(ctx: Context, v: String) { fixedPin = v; sp(ctx).edit().putString("fixedPin", v).apply() }
    fun setIdle(ctx: Context, v: Int) { idleMin = v; sp(ctx).edit().putInt("idleMin", v).apply() }
    fun setConfirm(ctx: Context, v: Boolean) { confirm = v; sp(ctx).edit().putBoolean("confirm", v).apply() }
    fun setDeviceName(ctx: Context, v: String) { deviceName = v.trim().take(30); sp(ctx).edit().putString("device", deviceName).apply() }

    /** Folder name made safe: letters, digits, space, _ and - only. */
    fun cleanFolder(): String =
        folder.filter { it.isLetterOrDigit() || it == ' ' || it == '_' || it == '-' }.trim().take(40).ifBlank { "HMShare" }

    fun newPin(): String = when {
        pinMode == "fixed" && fixedPin.length in 4..8 && fixedPin.all { it.isDigit() } -> fixedPin
        pinMode == "random6" -> (100000..999999).random().toString()
        else -> (1000..9999).random().toString()
    }
}
