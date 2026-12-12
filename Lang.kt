package com.hm.share

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object Lang {
    // "en" = English (default), "bn" = Bengali
    var code by mutableStateOf("en")

    fun init(ctx: Context) {
        code = ctx.getSharedPreferences("hm", Context.MODE_PRIVATE).getString("lang", "en") ?: "en"
    }

    fun set(ctx: Context, c: String) {
        code = c
        ctx.getSharedPreferences("hm", Context.MODE_PRIVATE).edit().putString("lang", c).apply()
    }
}

fun tr(en: String, bn: String): String = if (Lang.code == "bn") bn else en
