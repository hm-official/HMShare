package com.hm.share

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF1E88E5))) {
                Surface(Modifier.fillMaxSize()) { Screen() }
            }
        }
    }
}

private fun startShare(ctx: Context) {
    ShareState.error.value = ""
    ContextCompat.startForegroundService(ctx, Intent(ctx, ShareService::class.java))
}

private fun needsNotifPermission(ctx: Context) =
    Build.VERSION.SDK_INT >= 33 &&
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED

private fun makeQr(text: String): ImageBitmap {
    val size = 512
    val m = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size)
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    for (x in 0 until size) for (y in 0 until size) {
        bmp.setPixel(x, y, if (m.get(x, y)) 0xFF000000.toInt() else 0xFFFFFFFF.toInt())
    }
    return bmp.asImageBitmap()
}

private fun fmt(b: Long): String = when {
    b < 1024 -> "$b B"
    b < 1024 * 1024 -> "%.1f KB".format(b / 1024.0)
    b < 1024L * 1024 * 1024 -> "%.1f MB".format(b / 1048576.0)
    else -> "%.2f GB".format(b / 1073741824.0)
}

@Composable
private fun Screen() {
    val ctx = LocalContext.current
    val running by ShareState.running.collectAsState()
    val url by ShareState.url.collectAsState()
    val pin by ShareState.pin.collectAsState()
    val error by ShareState.error.collectAsState()
    val shared by ShareState.shared.collectAsState()
    val received by ShareState.received.collectAsState()

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        startShare(ctx)
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) {
        ShareState.addShared(ctx, it)
    }

    LazyColumn(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("HM Share", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("পিসি ↔ ফোন ফাইল আদান-প্রদান")
        }
        item {
            Button(
                onClick = {
                    if (running) ctx.stopService(Intent(ctx, ShareService::class.java))
                    else if (needsNotifPermission(ctx)) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    else startShare(ctx)
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (running) "বন্ধ করুন" else "শুরু করুন") }
            if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
        }
        if (running) {
            item {
                val qr = remember(url, pin) { makeQr("$url/?pin=$pin") }
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(16.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(qr, contentDescription = null, modifier = Modifier.size(220.dp))
                        Text(url, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text("পিন: $pin", style = MaterialTheme.typography.titleMedium)
                        Text("পিসির ব্রাউজারে উপরের ঠিকানা খুলুন (ফোন ও পিসি একই Wi-Fi বা হটস্পটে থাকতে হবে)।")
                    }
                }
            }
        }
        item {
            Text("পিসিতে পাঠানোর ফাইল", fontWeight = FontWeight.Bold)
            OutlinedButton(onClick = { picker.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) {
                Text("ফাইল বাছাই করুন")
            }
        }
        items(shared, key = { it.id }) { f ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("${f.name} (${fmt(f.size)})", Modifier.weight(1f))
                TextButton(onClick = { ShareState.removeShared(f.id) }) { Text("সরান") }
            }
        }
        item { Text("পিসি থেকে পাওয়া ফাইল (Download/HMShare)", fontWeight = FontWeight.Bold) }
        items(received) { f -> Text("${f.name} (${fmt(f.size)})") }
    }
}
