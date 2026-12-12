package com.hm.share

import android.Manifest
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.CornerRadius
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.MimeTypeMap
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Size
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.delay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File

private val Blue1 = Color(0xFF1456D6)
private val Blue2 = Color(0xFF3AA8FF)
private val Green = Color(0xFF22A06B)
private val Orange = Color(0xFFF59E0B)
private val Red = Color(0xFFE5484D)
private val headerBrush = Brush.linearGradient(listOf(Blue1, Color(0xFF2B7BFF), Blue2))
private val headerShape = RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp)

private val Purple = Color(0xFF8B5CF6)
private val Teal = Color(0xFF06B6D4)

/** Header background: diagonal gradient with soft translucent circles. */
private fun Modifier.headerBg(): Modifier = this
    .clip(headerShape)
    .background(headerBrush)
    .drawBehind {
        drawCircle(Color.White.copy(alpha = 0.08f), size.height * 0.95f, Offset(size.width * 0.93f, -size.height * 0.12f))
        drawCircle(Color.White.copy(alpha = 0.06f), size.height * 0.6f, Offset(size.width * 0.1f, size.height * 1.05f))
    }

/** Card with a soft blue-tinted shadow. */
@Composable
private fun Modifier.softCard(radius: Dp = 20.dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return this
        .shadow(3.dp, shape, ambientColor = Color(0x201E6FFF), spotColor = Color(0x301E6FFF))
        .clip(shape)
        .background(MaterialTheme.colorScheme.surface)
}

/** Springy press effect. Put it BEFORE clip/background so the whole element scales. */
@Composable
private fun Modifier.bounceClick(onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.94f else 1f, spring(dampingRatio = 0.55f, stiffness = 600f), label = "press"
    )
    return this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = src, indication = null, onClick = onClick)
}

/** Fades and slides an element in when it first appears. */
@Composable
private fun Modifier.appear(delayMs: Int = 0): Modifier {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(delayMs.toLong())
        a.animateTo(1f, tween(420))
    }
    return this.graphicsLayer { alpha = a.value; translationY = (1f - a.value) * 36f }
}

private fun screenDepth(s: String) = when (s) {
    "home" -> 0
    "pick", "transfer" -> 2
    else -> 1
}

class MainActivity : ComponentActivity() {
    override fun onStart() {
        super.onStart()
        ShareState.visible = true
        ShareState.picking = false
    }

    override fun onStop() {
        ShareState.visible = false
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.auto(Color.Transparent.toArgb(), Color.Transparent.toArgb()))
        Lang.init(this)
        Prefs.init(this)
        ShareState.loadHistory(this)
        setContent { AppTheme { Root() } }
    }
}

@Composable
private fun AppTheme(content: @Composable () -> Unit) {
    val dark = when (Prefs.theme) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val scheme = if (dark)
        darkColorScheme(
            primary = Color(0xFF64B5F6), onPrimary = Color(0xFF00213A),
            background = Color(0xFF0E1621), surface = Color(0xFF172433),
            onBackground = Color(0xFFE6EDF6), onSurface = Color(0xFFE6EDF6),
            surfaceVariant = Color(0xFF223246)
        )
    else
        lightColorScheme(
            primary = Color(0xFF1677FF), background = Color(0xFFF4F8FF),
            surface = Color.White, surfaceVariant = Color(0xFFE6ECF8)
        )
    MaterialTheme(colorScheme = scheme) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { content() }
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

// ---------- reusable UI pieces ----------

@Composable
private fun muted() = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)

@Composable
private fun RoundIconButton(icon: ImageVector, onClick: () -> Unit) {
    Box(Modifier.size(42.dp).bounceClick(onClick).softCard(21.dp), contentAlignment = Alignment.Center) {
        Icon(icon, null, modifier = Modifier.size(21.dp))
    }
}

@Composable
private fun TopBar(title: String, onBack: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundIconButton(Ic.Back, onBack)
        Spacer(Modifier.width(12.dp))
        Text(title, Modifier.weight(1f), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        trailing()
    }
}

@Composable
private fun FileRow(
    name: String, size: Long, icon: ImageVector = Ic.File, tint: Color = MaterialTheme.colorScheme.primary,
    thumb: ImageBitmap? = null, onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {}
) {
    Row(
        Modifier.fillMaxWidth().softCard(16.dp)
            .let { if (onClick != null) it.clickable { onClick() } else it }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(tint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
                ) {
            if (thumb != null) Image(thumb, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
            Text(fmt(size), style = MaterialTheme.typography.bodySmall, color = muted())
        }
        trailing()
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
}

@Composable
private fun EmptyState(icon: ImageVector, text: String) {
    Column(
        Modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = muted(), modifier = Modifier.size(48.dp))
        Text(text, color = muted(), textAlign = TextAlign.Center)
    }
}

// ---------- screens ----------

@Composable
private fun Root() {
    var screen by remember { mutableStateOf("home") }
    var pickMode by remember { mutableStateOf("send") }
    fun go(t: String) { if (t == "pick") pickMode = "send"; screen = t }
    val context = LocalContext.current
    LaunchedEffect(screen) {
        val forPc = screen == "pick" && pickMode == "pc"
        if (screen != "receive" && !forPc && !ShareState.busy()) {
            context.stopService(Intent(context, ShareService::class.java))
        }
    }
    Column(Modifier.fillMaxSize()) {
    AnimatedContent(
        modifier = Modifier.weight(1f).let { if (screen != "transfer") it.consumeWindowInsets(WindowInsets.navigationBars) else it },
        targetState = screen,
        transitionSpec = {
            val forward = screenDepth(targetState) >= screenDepth(initialState)
            val d = if (forward) 1 else -1
            (slideInHorizontally(tween(320)) { d * it / 4 } + fadeIn(tween(320))) togetherWith
                (slideOutHorizontally(tween(320)) { -d * it / 5 } + fadeOut(tween(200)))
        },
        label = "screen"
    ) { s ->
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    when (s) {
        "home" -> Home(::go)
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
        "settings" -> SettingsScreen(onBack = { screen = "home" })
        "history" -> HistoryScreen(onBack = { screen = "home" })
        else -> MyFiles(onBack = { screen = "home" })
    }
        }
    }
    if (screen != "transfer") BottomBar(screen, ::go)
    }
}

@Composable
private fun BottomBar(current: String, go: (String) -> Unit) {
    val items = listOf(
        Triple("home", Ic.Phone, tr("Home", "হোম")), Triple("pick", Ic.Send, tr("Send", "পাঠান")),
        Triple("receive", Ic.Download, tr("Receive", "গ্রহণ")), Triple("history", Ic.Clock, tr("History", "হিস্ট্রি")),
        Triple("settings", Ic.Gear, tr("Settings", "সেটিংস"))
    )
    Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).navigationBarsPadding().padding(vertical = 8.dp)) {
        items.forEach { (key, icon, label) ->
            val c = if (key == current) MaterialTheme.colorScheme.primary else muted()
            Column(Modifier.weight(1f).clickable { go(key) }, horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(icon, null, tint = c, modifier = Modifier.size(23.dp))
                Text(label, color = c, fontSize = 11.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun Tile(icon: ImageVector, title: String, sub: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.bounceClick(onClick).clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(color.copy(alpha = 0.82f), color))).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(30.dp))
        Spacer(Modifier.height(6.dp))
        Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Text(sub, color = Color.White.copy(alpha = 0.9f), fontSize = 11.sp, maxLines = 1)
    }
}

@Composable
private fun Home(go: (String) -> Unit) {
    val history by ShareState.history.collectAsState()
    val ctx = LocalContext.current
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Ic.Send, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("HM Share", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(tr("Fast & simple file sharing", "দ্রুত ও সহজ ফাইল শেয়ার"), fontSize = 12.sp, color = muted())
            }
            RoundIconButton(Ic.Folder) { go("files") }
        }
        Text(tr("Share files,\nconnect people", "ফাইল শেয়ার করুন,\nযুক্ত থাকুন"), fontSize = 24.sp, lineHeight = 31.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Tile(Ic.Send, tr("Send", "পাঠান"), tr("To other devices", "অন্য ডিভাইসে"), Color(0xFF1677FF), Modifier.weight(1f)) { go("pick") }
            Tile(Ic.Download, tr("Receive", "গ্রহণ"), tr("From other devices", "অন্য ডিভাইস থেকে"), Green, Modifier.weight(1f)) { go("receive") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Tile(Ic.Clock, tr("History", "হিস্ট্রি"), tr("Your transfers", "আপনার ট্রান্সফার"), Purple, Modifier.weight(1f)) { go("history") }
            Tile(Ic.Gear, tr("Settings", "সেটিংস"), tr("Preferences", "পছন্দ"), Orange, Modifier.weight(1f)) { go("settings") }
        }
        FileLink(Ic.Scan, tr("Quick Share", "কুইক শেয়ার"), tr("Pick files, then scan QR", "ফাইল বেছে QR স্ক্যান করুন")) { go("pick") }
        if (history.isNotEmpty()) SectionTitle(tr("Recent Files", "সাম্প্রতিক ফাইল"))
        history.take(3).forEach { h ->
            FileRow(h.name, h.size, onClick = if (h.ok && h.uri.isNotEmpty()) ({ openUri(ctx, h.uri, h.name) }) else null)
        }
    }
}

@Composable
private fun FileLink(icon: ImageVector, title: String, sub: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().softCard(18.dp).clickable(onClick = onClick).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(sub, fontSize = 12.sp, color = muted())
        }
        Icon(Ic.Forward, null, tint = muted(), modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun MyFiles(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val ctx = LocalContext.current
    val stat = remember { android.os.StatFs(android.os.Environment.getExternalStorageDirectory().path) }
    val used = stat.totalBytes - stat.availableBytes
    val counts by produceState(listOf(0, 0, 0, 0)) {
        value = withContext(Dispatchers.IO) { listOf(3, 1, 4, 2).map { loadItems(ctx, it).size } }
    }
    Column(Modifier.fillMaxSize()) {
        TopBar(tr("My Files", "আমার ফাইল"), onBack)
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FileRow(tr("Internal Storage used", "ব্যবহৃত স্টোরেজ"), used, Ic.Phone) {
                Text("${used * 100 / stat.totalBytes.coerceAtLeast(1)}%", fontWeight = FontWeight.Bold)
            }
            listOf(tr("Images", "ছবি"), tr("Videos", "ভিডিও"), tr("Audio", "অডিও"), "APKs").forEachIndexed { i, n ->
                FileLink(listOf(Ic.Image, Ic.Video, Ic.Music, Ic.Apps)[i], n, "${counts[i]} items") {}
            }
        }
    }
}

@Composable
private fun Cell(f: SharedFile, fallback: ImageVector, checked: Boolean, onClick: () -> Unit) {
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
    val shape = RoundedCornerShape(16.dp)
    val primary = MaterialTheme.colorScheme.primary
    Column(Modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f).clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .then(if (checked) Modifier.border(3.dp, primary, shape) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            val b = bmp
            if (b != null) Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Icon(fallback, null, tint = muted(), modifier = Modifier.size(32.dp))
            if (checked) {
                Box(
                    Modifier.align(Alignment.TopEnd).padding(6.dp).size(24.dp).clip(CircleShape).background(primary),
                    contentAlignment = Alignment.Center
                ) { Icon(Ic.Check, null, tint = Color.White, modifier = Modifier.size(15.dp)) }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(f.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Text(fmt(f.size), fontSize = 11.sp, color = muted())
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
    var scanning by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        granted = hasMedia(ctx)
    }
    val docLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        ShareState.resolve(ctx, uris).forEach { selected[it.id] = it }
    }
    val treeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        if (tree != null) {
            try {
                ctx.contentResolver.takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {
            }
            msg = tr("Reading folder…", "ফোল্ডার পড়া হচ্ছে…")
            Thread {
                val list = ShareState.listTree(ctx, tree)
                list.forEach { selected[it.id] = it }
                msg = if (list.isEmpty()) tr("The folder has no files", "ফোল্ডারে কোনো ফাইল নেই") else ""
            }.start()
        }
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
        scanning = true
    }

    if (scanning) ScanScreen(
        onClose = { scanning = false },
        onResult = { raw ->
            scanning = false
            val u = Uri.parse(raw)
            val host = if (u.isHierarchical) u.host else null
            val pin = if (u.isHierarchical) u.getQueryParameter("pin") else null
            if (host == null || pin == null) {
                msg = tr("Invalid QR code", "ভুল QR কোড")
            } else {
                Sender.send(ctx, "http://$host:${if (u.port > 0) u.port else 80}", pin, selected.values.toList())
                onDone()
            }
        }
    )

    val tabIcons = listOf(Ic.Folder, Ic.Video, Ic.Apps, Ic.Image, Ic.Music)
    val tabNames = listOf(
        tr("Files", "ফাইল"), tr("Videos", "ভিডিও"), tr("Apps", "অ্যাপ"), tr("Photos", "ছবি"), tr("Music", "গান")
    )
    val primary = MaterialTheme.colorScheme.primary

    Column(Modifier.fillMaxSize()) {
        TopBar(tr("Send Files", "ফাইল পাঠান"), onBack)
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(0, 3, 1, 2, 4).forEach { i ->
                val n = tabNames[i]
                val sel = tab == i
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                        .background(if (sel) primary.copy(alpha = 0.14f) else Color.Transparent)
                        .clickable { tab = i }.padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(tabIcons[i], null, tint = if (sel) primary else muted(), modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(4.dp))
                    Text(
                        n, fontSize = 11.sp, maxLines = 1, color = if (sel) primary else muted(),
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (tab == 0) {
                val line = primary.copy(alpha = 0.5f)
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Column(
                            Modifier.fillMaxWidth().clickable { ShareState.picking = true; docLauncher.launch(arrayOf("*/*")) }.drawBehind {
                                drawRoundRect(line, cornerRadius = CornerRadius(18.dp.toPx()),
                                    style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))))
                            }.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Ic.Folder, null, tint = primary, modifier = Modifier.size(48.dp))
                            Text(tr("Tap to select files", "ফাইল বাছতে চাপুন"), fontWeight = FontWeight.Bold)
                            Text(tr("Supports multiple files", "একাধিক ফাইল বাছা যায়"), fontSize = 12.sp, color = muted())
                        }
                    }
                    item { TextButton(onClick = { ShareState.picking = true; treeLauncher.launch(null) }) { Text(tr("Choose a whole folder", "পুরো ফোল্ডার বাছাই করুন")) } }
                    items(selected.values.toList(), key = { it.id }) { f ->
                        FileRow(f.name, f.size) { RoundTinyClose { selected.remove(f.id) } }
                    }
                }
            } else if (!granted && tab != 2) {
                Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
                ) {
                    Icon(Ic.Lock, null, tint = primary, modifier = Modifier.size(56.dp))
                    Text(
                        tr("Allow access to see photos, videos and music.", "ছবি, ভিডিও ও গান দেখতে অনুমতি দিন।"),
                        textAlign = TextAlign.Center
                    )
                    Button(onClick = { permLauncher.launch(mediaPermissions()) }, shape = CircleShape) {
                        Text(tr("Allow access", "অনুমতি দিন"))
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(items, key = { it.id }) { f ->
                        Cell(f, tabIcons[tab], selected.containsKey(f.id)) {
                            if (selected.containsKey(f.id)) selected.remove(f.id) else selected[f.id] = f
                        }
                    }
                }
            }
        }
        if (msg.isNotEmpty()) {
            Text(
                msg, color = Red, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                fontSize = 13.sp
            )
        }
        val barShape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
        Row(
            Modifier.fillMaxWidth().shadow(12.dp, barShape).background(MaterialTheme.colorScheme.surface, barShape)
                .navigationBarsPadding().padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    tr("Selected (${selected.size})", "নির্বাচিত (${selected.size})"),
                    fontWeight = FontWeight.Bold
                )
                Text(fmt(selected.values.sumOf { it.size }), fontSize = 12.sp, color = muted())
            }
            Button(onClick = { next() }, enabled = selected.isNotEmpty(), shape = CircleShape) {
                Text(if (mode == "pc") tr("Add", "যোগ করুন") else tr("Next", "পরবর্তী"))
                Spacer(Modifier.width(8.dp))
                Icon(Ic.Forward, null, modifier = Modifier.size(18.dp))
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
    val texts by ShareState.receivedTexts.collectAsState()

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

    val pending by ShareState.pending.collectAsState()
    pending.firstOrNull()?.let { ip ->
        AlertDialog(
            onDismissRequest = { ShareState.deny(ip) },
            title = { Text(tr("Allow this device?", "এই ডিভাইসকে অনুমতি দেবেন?")) },
            text = {
                Text(
                    tr(
                        "$ip wants to send files or text to this phone.",
                        "$ip এই ফোনে ফাইল বা লেখা পাঠাতে চায়।"
                    )
                )
            },
            confirmButton = { TextButton(onClick = { ShareState.approve(ip) }) { Text(tr("Allow", "অনুমতি দিন")) } },
            dismissButton = { TextButton(onClick = { ShareState.deny(ip) }) { Text(tr("Deny", "বাতিল")) } }
        )
    }

    Column(Modifier.fillMaxSize()) {
        TopBar(tr("Receive Files", "ফাইল গ্রহণ"), { stopAndBack() }) { RoundIconButton(Ic.Power) { stopAndBack() } }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    Modifier.clip(RoundedCornerShape(50))
                        .background((if (running) Green else Orange).copy(alpha = 0.15f))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
                        0.35f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "pulse-a"
                    )
                    Icon(
                        Ic.Wifi, null, tint = if (running) Green else Orange,
                        modifier = Modifier.size(18.dp).alpha(if (running) pulse else 1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (running) tr("Ready — waiting for connection", "প্রস্তুত — সংযোগের অপেক্ষায়")
                        else tr("Starting…", "চালু হচ্ছে…"),
                        color = if (running) Green else Orange, fontWeight = FontWeight.SemiBold, fontSize = 13.sp
                    )
                }
            }
            if (error.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(error, color = Red)
                        Button(onClick = { begin() }, shape = CircleShape) { Text(tr("Try again", "আবার চেষ্টা করুন")) }
                    }
                }
            }
            if (running) {
                item {
                    val qr = remember(url, pin, Lang.code) { makeQr("$url/?pin=$pin&lang=${Lang.code}") }
                    Column(
                        Modifier.fillMaxWidth().softCard(26.dp).padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(Modifier.clip(RoundedCornerShape(18.dp)).background(Color.White).padding(12.dp)) {
                            Image(qr, contentDescription = null, modifier = Modifier.size(210.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Ic.Scan, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                tr("Scan QR Code from the other phone", "অন্য ফোন: পাঠান চেপে এই QR স্ক্যান করুন"),
                                fontSize = 13.sp, fontWeight = FontWeight.Medium
                            )
                        }
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Ic.Monitor, null, tint = muted(), modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(tr("PC: open in browser", "পিসি: ব্রাউজারে খুলুন"), fontSize = 12.sp, color = muted())
                            }
                            Text(url, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Ic.Lock, null, tint = muted(), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(tr("PIN", "পিন"), fontSize = 12.sp, color = muted())
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    pin, fontWeight = FontWeight.Bold, fontSize = 22.sp,
                                    letterSpacing = 6.sp, color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
            if (running) item {
                val link = "$url/?pin=$pin&lang=${Lang.code}"
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FileLink(Ic.Share, tr("Share Link", "লিংক শেয়ার"), tr("Send to another device", "অন্য ডিভাইসে পাঠান")) {
                        ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, link), "HM Share"))
                    }
                    FileLink(Ic.Globe, tr("Copy Link", "লিংক কপি"), url) {
                        (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("HM Share", link))
                    }
                    FileLink(Ic.Phone, tr("Device name", "ডিভাইসের নাম"), Build.MODEL) {}
                }
            }
            item {
                OutlinedButton(onClick = onPickPc, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Icon(Ic.Monitor, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(tr("Choose files for PC", "পিসিকে পাঠানোর ফাইল বাছাই"))
                }
            }
            item { TextShareCard() }
            items(shared, key = { it.id }) { f ->
                FileRow(f.name, f.size, Ic.Send, Blue1) {
                    RoundTinyClose { ShareState.removeShared(f.id) }
                }
            }
            if (texts.isNotEmpty()) {
                item { SectionTitle(tr("Text from PC", "পিসি থেকে আসা লেখা")) }
                items(texts.take(10)) { txt ->
                    Row(
                        Modifier.fillMaxWidth().softCard(16.dp)
                            .padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(txt, Modifier.weight(1f), maxLines = 4, overflow = TextOverflow.Ellipsis)
                        TextButton(onClick = {
                            (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                                .setPrimaryClip(ClipData.newPlainText("HM Share", txt))
                            Toast.makeText(ctx, tr("Copied", "কপি হয়েছে"), Toast.LENGTH_SHORT).show()
                        }) { Text(tr("Copy", "কপি")) }
                    }
                }
            }
            item {
                SectionTitle(
                    tr("Received files (Download/${Prefs.cleanFolder()})", "পাওয়া ফাইল (Download/${Prefs.cleanFolder()})")
                )
            }
            if (received.isEmpty()) {
                item { EmptyState(Ic.Download, tr("Nothing received yet", "এখনো কিছু পাওয়া যায়নি")) }
            }
            items(received) { f -> FileRow(f.name, f.size, Ic.Check, Green) }
        }
    }
}

@Composable
private fun RoundTinyClose(onClick: () -> Unit) {
    Box(
        Modifier.size(34.dp).clip(CircleShape).background(Red.copy(alpha = 0.12f)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(Ic.Close, null, tint = Red, modifier = Modifier.size(18.dp)) }
}

@Composable
private fun TransferScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val list by ShareState.transfers.collectAsState()
    Column(Modifier.fillMaxSize()) {
        TopBar(tr("Sending", "পাঠানো হচ্ছে"), onBack)
        LazyColumn(
            Modifier.weight(1f).navigationBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                val total = list.sumOf { it.size }
                val sent = list.sumOf { it.sent }
                val frac = if (total > 0) (sent.toFloat() / total).coerceIn(0f, 1f) else 0f
                val ring = MaterialTheme.colorScheme.primary
                val track = MaterialTheme.colorScheme.surfaceVariant
                Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(170.dp)) {
                        val st = Stroke(12.dp.toPx(), cap = StrokeCap.Round)
                        drawArc(track, 0f, 360f, false, style = st)
                        drawArc(ring, -90f, 360f * frac, false, style = st)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${(frac * 100).toInt()}%", fontSize = 32.sp, fontWeight = FontWeight.Bold)
                        Text("${fmt(sent)} / ${fmt(total)}", fontSize = 12.sp, color = muted())
                    }
                }
            }
            item {
                val done = list.count { it.status == "done" }
                Text(
                    tr("Done: $done / ${list.size}", "সম্পন্ন: $done / ${list.size}"),
                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary
                )
            }
            items(list, key = { it.id }) { t ->
                val target = if (t.size > 0) (t.sent.toFloat() / t.size).coerceIn(0f, 1f) else 0f
                val p by animateFloatAsState(target, label = "progress")
                val statusColor = when (t.status) {
                    "done" -> Green
                    "failed" -> Red
                    else -> MaterialTheme.colorScheme.primary
                }
                Column(
                    Modifier.fillMaxWidth().softCard(18.dp).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(statusColor.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                when (t.status) {
                                    "done" -> Ic.Check
                                    "failed" -> Ic.Close
                                    else -> Ic.Send
                                },
                                null, tint = statusColor, modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                            Text(fmt(t.size), style = MaterialTheme.typography.bodySmall, color = muted())
                        }
                        Text("${(p * 100).toInt()}%", fontWeight = FontWeight.Bold, color = statusColor)
                    }
                    LinearProgressIndicator(
                        progress = { p },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = statusColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Text(
                        when (t.status) {
                            "waiting" -> tr("Waiting", "অপেক্ষায়")
                            "sending" -> tr("Sending...", "পাঠানো হচ্ছে...")
                            "done" -> tr("✔ Done", "✔ সম্পন্ন")
                            else -> tr(
                                "✘ Failed (check that both devices are on the same network)",
                                "✘ ব্যর্থ (একই নেটওয়ার্কে আছেন কি না দেখুন)"
                            )
                        },
                        fontSize = 12.sp, color = statusColor
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val ctx = LocalContext.current
    val history by ShareState.history.collectAsState()
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    val shown = history.filter { it.name.contains(query, true) && (filter == "all" || (it.dir == "in") == (filter == "in")) }
    Column(Modifier.fillMaxSize()) {
        TopBar(tr("History", "হিস্ট্রি"), onBack) { RoundIconButton(Ic.Close) { ShareState.clearHistory(ctx) } }
        LazyColumn(
            Modifier.weight(1f).navigationBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                    shape = RoundedCornerShape(16.dp), placeholder = { Text(tr("Search files...", "ফাইল খুঁজুন...")) })
            }
            item {
                ChoiceRow(listOf("all" to tr("All", "সব"), "out" to tr("Sent", "পাঠানো"), "in" to tr("Received", "পাওয়া")), filter) { filter = it }
            }
            item {
                Text(
                    tr(
                        "Received files are saved in the phone's Download/${Prefs.cleanFolder()} folder.",
                        "পাওয়া ফাইল ফোনের Download/${Prefs.cleanFolder()} ফোল্ডারে জমা হয়।"
                    ),
                    color = muted(), fontSize = 13.sp
                )
            }
            if (shown.isEmpty()) {
                item { EmptyState(Ic.Folder, tr("No transfers yet", "এখনো কোনো ট্রান্সফার নেই")) }
            }
            items(shown) { h ->
                val ext = h.name.substringAfterLast('.', "").lowercase()
                val isMedia = ext in setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "mp4", "mkv", "webm", "mov", "3gp")
                val thumb by produceState<ImageBitmap?>(null, h.uri) {
                    value = if (h.uri.isNotEmpty() && h.ok && isMedia) withContext(Dispatchers.IO) {
                        try {
                            ctx.contentResolver.loadThumbnail(Uri.parse(h.uri), Size(96, 96), null).asImageBitmap()
                        } catch (_: Exception) {
                            null
                        }
                    } else null
                }
                val stamp = java.text.SimpleDateFormat("dd MMM, hh:mm a", java.util.Locale.getDefault())
                    .format(java.util.Date(h.time))
                val arrow = if (h.dir == "in") "↓ " else "↑ "
                FileRow(
                    arrow + h.name, h.size,
                    if (h.ok) Ic.Check else Ic.Close,
                    if (h.ok) Green else MaterialTheme.colorScheme.error,
                    thumb = thumb,
                    onClick = if (h.uri.isNotEmpty() && h.ok) ({ openUri(ctx, h.uri, h.name) }) else null
                ) { Text(stamp, style = MaterialTheme.typography.bodySmall, color = muted()) }
            }
        }
    }
}


@Composable
private fun TextShareCard() {
    val ctx = LocalContext.current
    val shared by ShareState.sharedText.collectAsState()
    var draft by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxWidth().softCard(22.dp).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SectionTitle(tr("Text / clipboard", "লেখা / ক্লিপবোর্ড"))
        OutlinedTextField(
            value = draft, onValueChange = { draft = it },
            modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 5,
            placeholder = { Text(tr("Text to show on the PC", "পিসিতে দেখানোর লেখা")) }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = {
                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val t = cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(ctx)?.toString()
                if (!t.isNullOrEmpty()) draft = t
            }) { Text(tr("Paste", "পেস্ট")) }
            Button(onClick = { ShareState.sharedText.value = draft.take(100_000) }, shape = CircleShape) {
                Text(tr("Share to PC", "পিসিতে শেয়ার"))
            }
        }
        if (shared.isNotEmpty()) {
            Text(
                tr("The PC can see this text now (Text tab).", "পিসি এখন এই লেখা দেখতে পাচ্ছে (Text ট্যাব)।"),
                color = muted(), fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun SettingGroup(
    icon: ImageVector, accent: Color, title: String, subtitle: String, delayMs: Int,
    content: @Composable () -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().appear(delayMs).softCard(18.dp).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(Modifier.fillMaxWidth().clickable { open = !open }, verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) { Icon(icon, null, tint = accent, modifier = Modifier.size(22.dp)) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                if (subtitle.isNotEmpty()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = muted())
                }
            }
        }
        if (open) content()
    }
}

/** Pill-shaped segmented control with an animated selection. */
@Composable
private fun ChoiceRow(options: List<Pair<String, String>>, selected: String, onPick: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { (key, label) ->
            val on = key == selected
            val bg by animateColorAsState(
                if (on) MaterialTheme.colorScheme.primary else Color.Transparent, tween(220), label = "seg-bg"
            )
            val fg by animateColorAsState(
                if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                tween(220), label = "seg-fg"
            )
            Box(
                Modifier.weight(1f).bounceClick { onPick(key) }.clip(RoundedCornerShape(12.dp)).background(bg)
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label, fontSize = 13.sp, maxLines = 1, color = fg,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun SettingsScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val ctx = LocalContext.current
    var folder by remember { mutableStateOf(Prefs.folder) }
    var port by remember { mutableStateOf(Prefs.port.toString()) }
    var fixed by remember { mutableStateOf(Prefs.fixedPin) }
    val version = remember {
        try {
            ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: ""
        } catch (_: Exception) {
            ""
        }
    }
    val fieldShape = RoundedCornerShape(14.dp)
    Column(Modifier.fillMaxSize()) {
        TopBar(tr("Settings", "সেটিংস"), onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // hero card
            Row(
                Modifier.fillMaxWidth().appear(0).clip(RoundedCornerShape(24.dp)).background(headerBrush)
                    .drawBehind {
                        drawCircle(Color.White.copy(alpha = 0.10f), size.height * 0.9f, Offset(size.width * 0.95f, -size.height * 0.15f))
                    }
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(54.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) { Icon(Ic.Gear, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("HM Share", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    Text(
                        tr("Make it work your way", "নিজের মতো করে সাজিয়ে নিন") + if (version.isNotEmpty()) "  •  v$version" else "",
                        color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp
                    )
                }
            }

            SettingGroup(Ic.Globe, Blue1, tr("Language", "ভাষা"), if (Lang.code == "en") "English" else "বাংলা", 30) {
                ChoiceRow(listOf("en" to "English", "bn" to "বাংলা"), Lang.code) { Lang.set(ctx, it) }
            }
            FileLink(Ic.Wifi, tr("Notifications", "নোটিফিকেশন"), tr("Open phone settings", "ফোনের সেটিংস খুলুন")) {
                ctx.startActivity(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName))
            }
            var cache by remember { mutableStateOf(ctx.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }) }
            FileLink(Ic.Close, tr("Clear cache", "ক্যাশ মুছুন"), fmt(cache)) {
                if (ShareState.running.value) {
                    Toast.makeText(ctx, tr("Stop Receive first", "আগে গ্রহণ বন্ধ করুন"), Toast.LENGTH_SHORT).show()
                } else {
                    ctx.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                    cache = 0L
                }
            }
            SettingGroup(Ic.Sun, Purple, tr("Theme", "থিম"), tr("Choose how the app looks", "অ্যাপ কেমন দেখাবে বাছুন"), 60) {
                ChoiceRow(
                    listOf("system" to tr("System", "সিস্টেম"), "light" to tr("Light", "লাইট"), "dark" to tr("Dark", "ডার্ক")),
                    Prefs.theme
                ) { Prefs.setTheme(ctx, it) }
            }
            SettingGroup(Ic.Lock, Orange, tr("PIN", "পিন"), tr("Needed on the PC to connect", "পিসি থেকে যুক্ত হতে যা লাগে"), 120) {
                ChoiceRow(
                    listOf(
                        "random4" to tr("Random 4", "র‍্যান্ডম ৪"),
                        "random6" to tr("Random 6", "র‍্যান্ডম ৬"),
                        "fixed" to tr("My own", "নিজের")
                    ),
                    Prefs.pinMode
                ) { Prefs.setPinMode(ctx, it) }
                if (Prefs.pinMode == "fixed") {
                    OutlinedTextField(
                        value = fixed,
                        onValueChange = { v ->
                            val d = v.filter { it.isDigit() }.take(8)
                            fixed = d
                            if (d.length >= 4) Prefs.setFixedPin(ctx, d)
                        },
                        modifier = Modifier.fillMaxWidth(), singleLine = true, shape = fieldShape,
                        isError = fixed.length < 4,
                        label = { Text(tr("4–8 digits", "৪–৮ সংখ্যা")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )
                }
            }
            SettingGroup(
                Ic.Clock, Green, tr("Auto-stop", "অটো-স্টপ"),
                tr("Stop sharing when nothing is happening", "কিছু না চললে শেয়ারিং নিজে বন্ধ হবে"), 180
            ) {
                ChoiceRow(
                    listOf("0" to tr("Off", "বন্ধ"), "15" to "15m", "30" to "30m", "60" to "1h", "120" to "2h"),
                    Prefs.idleMin.toString()
                ) { Prefs.setIdle(ctx, it.toInt()) }
            }
            SettingGroup(
                Ic.Folder, Blue2, tr("Save folder", "সেভ ফোল্ডার"),
                "Download/${Prefs.cleanFolder()}", 240
            ) {
                OutlinedTextField(
                    value = folder,
                    onValueChange = { folder = it.take(40); Prefs.setFolder(ctx, folder) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true, shape = fieldShape
                )
            }
            SettingGroup(
                Ic.Wifi, Teal, tr("Port", "পোর্ট"),
                tr("Change only if another app uses it", "অন্য অ্যাপ ব্যবহার করলে তবেই বদলান"), 300
            ) {
                OutlinedTextField(
                    value = port,
                    onValueChange = { v ->
                        val d = v.filter { it.isDigit() }.take(5)
                        port = d
                        d.toIntOrNull()?.let { if (it in 1024..65000) Prefs.setPort(ctx, it) }
                    },
                    modifier = Modifier.fillMaxWidth(), singleLine = true, shape = fieldShape,
                    isError = port.toIntOrNull()?.let { it !in 1024..65000 } ?: true,
                    label = { Text("1024 – 65000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
            Row(
                Modifier.fillMaxWidth().appear(360).clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Ic.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    tr(
                        "Saved automatically. Changes apply the next time you start Receive.",
                        "নিজে থেকেই সেভ হয়। পরের বার গ্রহণ চালু করলে কার্যকর হবে।"
                    ),
                    color = muted(), fontSize = 12.sp
                )
            }
        }
    }
}

private fun openUri(ctx: Context, uri: String, name: String) {
    val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substringAfterLast('.', "").lowercase()) ?: "*/*"
    val i = Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(uri), mime)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        ctx.startActivity(i)
    } catch (_: Exception) {
        Toast.makeText(ctx, tr("No app can open this file", "এই ফাইল খোলার মতো অ্যাপ নেই"), Toast.LENGTH_SHORT).show()
    }
}
