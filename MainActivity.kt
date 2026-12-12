package com.hm.share

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Size
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF2196F3))) {
                Surface(Modifier.fillMaxSize()) { Root() }
            }
        }
    }
}

// ---------- helpers ----------

private fun startShare(ctx: Context) {
    ShareState.error.value = ""
    ContextCompat.startForegroundService(ctx, Intent(ctx, ShareService::class.java))
}

private fun needsNotifPermission(ctx: Context) =
    Build.VERSION.SDK_INT >= 33 &&
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED

private fun mediaPermissions(): Array<String> =
    if (Build.VERSION.SDK_INT >= 33)
        arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_AUDIO
        )
    else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)

private fun hasMedia(ctx: Context) = mediaPermissions().all {
    ContextCompat.checkSelfPermission(ctx, it) == PackageManager.PERMISSION_GRANTED
}

private fun queryMedia(ctx: Context, collection: Uri): List<SharedFile> {
    val out = mutableListOf<SharedFile>()
    ctx.contentResolver.query(
        collection,
        arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.SIZE),
        null, null, MediaStore.MediaColumns.DATE_ADDED + " DESC"
    )?.use { c ->
        while (c.moveToNext() && out.size < 1000) {
            val id = c.getLong(0)
            out += SharedFile("m$id", c.getString(1) ?: "file", ContentUris.withAppendedId(collection, id), c.getLong(2))
        }
    }
    return out
}

private fun queryApps(ctx: Context): List<SharedFile> {
    val pm = ctx.packageManager
    return pm.getInstalledApplications(0)
        .filter { pm.getLaunchIntentForPackage(it.packageName) != null }
        .map {
            val f = File(it.sourceDir)
            SharedFile("a" + it.packageName, pm.getApplicationLabel(it).toString() + ".apk", Uri.fromFile(f), f.length())
        }
        .sortedBy { it.name.lowercase() }
}

private fun loadItems(ctx: Context, tab: Int): List<SharedFile> = when (tab) {
    1 -> queryMedia(ctx, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
    2 -> queryApps(ctx)
    3 -> queryMedia(ctx, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
    4 -> queryMedia(ctx, MediaStore.Audio.Media.EXTERNAL_CONTENT_URI)
    else -> emptyList()
}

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

// ---------- screens ----------

@Composable
private fun Root() {
    var screen by remember { mutableStateOf("home") }
    var pickMode by remember { mutableStateOf("send") }
    when (screen) {
        "home" -> Home(
            onSend = { pickMode = "send"; screen = "pick" },
            onReceive = { screen = "receive" },
            onFiles = { screen = "files" }
        )
        "pick" -> Pick(
            mode = pickMode,
            onBack = { screen = if (pickMode == "pc") "receive" else "home" },
            onDone = { screen = if (pickMode == "pc") "receive" else "transfer" }
        )
        "receive" -> Receive(
            onBack = { screen = "home" },
            onPickPc = { pickMode = "pc"; screen = "pick" }
        )
        "transfer" -> TransferScreen(onBack = { screen = "home" })
        else -> FilesScreen(onBack = { screen = "home" })
    }
}

@Composable
private fun BigButton(icon: String, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick)) {
        Box(
            Modifier.size(76.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) { Text(icon, fontSize = 30.sp) }
        Spacer(Modifier.height(8.dp))
        Text(label)
    }
}

@Composable
private fun Home(onSend: () -> Unit, onReceive: () -> Unit, onFiles: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text("HM Share", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(48.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            BigButton("📤", "পাঠান", onSend)
            BigButton("📥", "গ্রহণ", onReceive)
            BigButton("📁", "ফাইল", onFiles)
        }
        Spacer(Modifier.height(40.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ফোন → ফোন", fontWeight = FontWeight.Bold)
                Text("একজন \"গ্রহণ\" চাপুন (QR আসবে), অন্যজন \"পাঠান\" → ফাইল বাছাই → পরবর্তী → QR স্ক্যান।")
                Text("পিসি ↔ ফোন", fontWeight = FontWeight.Bold)
                Text("ফোনে \"গ্রহণ\" চাপুন, পিসির ব্রাউজারে দেখানো ঠিকানা খুলুন।")
                Text("দুই ডিভাইস একই Wi-Fi বা একজনের হটস্পটে থাকতে হবে।")
            }
        }
    }
}

@Composable
private fun Cell(f: SharedFile, checked: Boolean, onClick: () -> Unit) {
    val ctx = LocalContext.current
    val bmp by produceState<ImageBitmap?>(null, f.id) {
        value = withContext(Dispatchers.IO) {
            try {
                if (f.id.startsWith("a"))
                    ctx.packageManager.getApplicationIcon(f.id.substring(1)).toBitmap(128, 128).asImageBitmap()
                else
                    ctx.contentResolver.loadThumbnail(f.uri, Size(200, 200), null).asImageBitmap()
            } catch (e: Exception) {
                null
            }
        }
    }
    Column(Modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(10.dp)).background(Color(0xFFE8EEF5)),
            contentAlignment = Alignment.Center
        ) {
            val b = bmp
            if (b != null) Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Text("📄", fontSize = 28.sp)
            if (checked) {
                Box(
                    Modifier.align(Alignment.TopEnd).padding(6.dp).size(22.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) { Text("✓", color = Color.White, fontSize = 14.sp) }
            }
        }
        Text(f.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
        Text(fmt(f.size), style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun Pick(mode: String, onBack: () -> Unit, onDone: () -> Unit) {
    BackHandler(onBack = onBack)
    val ctx = LocalContext.current
    val selected = remember { mutableStateMapOf<String, SharedFile>() }
    var tab by remember { mutableStateOf(0) }
    var granted by remember { mutableStateOf(hasMedia(ctx)) }
    var items by remember { mutableStateOf<List<SharedFile>>(emptyList()) }
    var msg by remember { mutableStateOf("") }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        granted = hasMedia(ctx)
    }
    val docLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        ShareState.resolve(ctx, uris).forEach { selected[it.id] = it }
    }
    LaunchedEffect(Unit) { if (!granted) permLauncher.launch(mediaPermissions()) }
    LaunchedEffect(tab, granted) {
        items = if (tab == 0 || (!granted && tab != 2)) emptyList()
        else withContext(Dispatchers.IO) { loadItems(ctx, tab) }
    }

    fun next() {
        val files = selected.values.toList()
        if (mode == "pc") {
            ShareState.shared.update { it + files }
            onDone()
            return
        }
        val opts = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
        GmsBarcodeScanning.getClient(ctx, opts).startScan()
            .addOnSuccessListener { b ->
                val u = Uri.parse(b.rawValue ?: "")
                val pin = u.getQueryParameter("pin")
                if (u.host == null || pin == null) {
                    msg = "ভুল QR কোড"
                } else {
                    val port = if (u.port > 0) u.port else 80
                    Sender.send(ctx, "http://${u.host}:$port", pin, files)
                    onDone()
                }
            }
            .addOnFailureListener { msg = "স্ক্যান করা যায়নি: ${it.message}" }
    }

    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
            TextButton(onClick = onBack) { Text("←", fontSize = 20.sp) }
            Text("ফাইল বাছাই", style = MaterialTheme.typography.titleLarge)
        }
        TabRow(selectedTabIndex = tab) {
            listOf("ফাইল", "ভিডিও", "অ্যাপ", "ছবি", "গান").forEachIndexed { i, t ->
                Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t, maxLines = 1) })
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (tab == 0) {
                Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("যেকোনো ফোল্ডার থেকে ফাইল বাছাই করুন।")
                    Button(onClick = { docLauncher.launch(arrayOf("*/*")) }) { Text("ফাইল ব্রাউজ করুন") }
                }
            } else if (!granted && tab != 2) {
                Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("ছবি, ভিডিও ও গান দেখতে অনুমতি দিন।")
                    Button(onClick = { permLauncher.launch(mediaPermissions()) }) { Text("অনুমতি দিন") }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(items, key = { it.id }) { f ->
                        Cell(f, selected.containsKey(f.id)) {
                            if (selected.containsKey(f.id)) selected.remove(f.id) else selected[f.id] = f
                        }
                    }
                }
            }
        }
        if (msg.isNotEmpty()) {
            Text(msg, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 16.dp))
        }
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("নির্বাচিত (${selected.size})", Modifier.weight(1f))
            Button(onClick = { next() }, enabled = selected.isNotEmpty()) {
                Text(if (mode == "pc") "যোগ করুন" else "পরবর্তী")
            }
        }
    }
}

@Composable
private fun Receive(onBack: () -> Unit, onPickPc: () -> Unit) {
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
    fun begin() {
        if (needsNotifPermission(ctx)) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        else startShare(ctx)
    }
    fun stopAndBack() {
        ctx.stopService(Intent(ctx, ShareService::class.java))
        onBack()
    }
    BackHandler { stopAndBack() }
    LaunchedEffect(Unit) { if (!ShareState.running.value) begin() }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { stopAndBack() }) { Text("←", fontSize = 20.sp) }
                Text("গ্রহণ", style = MaterialTheme.typography.titleLarge)
            }
        }
        if (error.isNotEmpty()) {
            item {
                Text(error, color = MaterialTheme.colorScheme.error)
                Button(onClick = { begin() }) { Text("আবার চেষ্টা করুন") }
            }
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
                        Text("অন্য ফোন: \"পাঠান\" চেপে এই QR স্ক্যান করুন", fontWeight = FontWeight.Bold)
                        Text("পিসি: ব্রাউজারে খুলুন", fontWeight = FontWeight.Bold)
                        Text(url, style = MaterialTheme.typography.titleMedium)
                        Text("পিন: $pin", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
        item {
            OutlinedButton(onClick = onPickPc, modifier = Modifier.fillMaxWidth()) {
                Text("পিসিকে পাঠানোর ফাইল বাছাই")
            }
        }
        items(shared, key = { it.id }) { f ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("${f.name} (${fmt(f.size)})", Modifier.weight(1f))
                TextButton(onClick = { ShareState.removeShared(f.id) }) { Text("সরান") }
            }
        }
        item { Text("পাওয়া ফাইল (Download/HMShare)", fontWeight = FontWeight.Bold) }
        items(received) { f -> Text("✔ ${f.name} (${fmt(f.size)})") }
    }
}

@Composable
private fun TransferScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val list by ShareState.transfers.collectAsState()
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("←", fontSize = 20.sp) }
                Text("পাঠানো হচ্ছে", style = MaterialTheme.typography.titleLarge)
            }
        }
        items(list, key = { it.id }) { t ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${t.name} (${fmt(t.size)})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                LinearProgressIndicator(
                    progress = { if (t.size > 0) (t.sent.toFloat() / t.size).coerceIn(0f, 1f) else 0f },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    when (t.status) {
                        "waiting" -> "অপেক্ষায়"
                        "sending" -> "পাঠানো হচ্ছে..."
                        "done" -> "✔ সম্পন্ন"
                        else -> "✘ ব্যর্থ (একই নেটওয়ার্কে আছেন কি না দেখুন)"
                    },
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun FilesScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val received by ShareState.received.collectAsState()
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("←", fontSize = 20.sp) }
                Text("পাওয়া ফাইল", style = MaterialTheme.typography.titleLarge)
            }
            Text("সব ফাইল ফোনের Download/HMShare ফোল্ডারে জমা হয়।")
        }
        items(received) { f -> Text("✔ ${f.name} (${fmt(f.size)})") }
    }
}
