package com.hm.share

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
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
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

// ---------- design tokens ----------

private val Blue1 = Color(0xFF3B82F6)
private val Blue2 = Color(0xFF1D4ED8)
private val Green1 = Color(0xFF10B981)
private val Green2 = Color(0xFF059669)
private val Violet1 = Color(0xFF8B5CF6)
private val Violet2 = Color(0xFF6D28D9)
private val Amber1 = Color(0xFFF59E0B)
private val Amber2 = Color(0xFFD97706)
private val Red = Color(0xFFE5484D)

private fun grad(a: Color, b: Color) = Brush.linearGradient(listOf(a, b))
private val BlueG = grad(Blue1, Blue2)
private val GreenG = grad(Green1, Green2)
private val VioletG = grad(Violet1, Violet2)
private val AmberG = grad(Amber1, Amber2)

private val LocalDark = compositionLocalOf { false }

/** Space the floating dock takes at the bottom (add to scroll padding of every tab screen). */
@Composable
private fun dockSpace(): Dp = 100.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

private object UiFlags {
    var hideDock by mutableStateOf(false)
}

// ---------- activity & theme ----------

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
            primary = Color(0xFF60A5FA), onPrimary = Color(0xFF06142B),
            background = Color(0xFF0B1220), surface = Color(0xFF141E30),
            onBackground = Color(0xFFE6EDF6), onSurface = Color(0xFFE6EDF6),
            surfaceVariant = Color(0xFF1B283D), onSurfaceVariant = Color(0xFF9FB0C6),
            outline = Color(0xFF27364D)
        )
    else
        lightColorScheme(
            primary = Blue1, onPrimary = Color.White,
            background = Color(0xFFF4F7FB), surface = Color.White,
            onBackground = Color(0xFF0F172A), onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFF8FAFC), onSurfaceVariant = Color(0xFF475569),
            outline = Color(0xFFE2E8F0)
        )
    CompositionLocalProvider(LocalDark provides dark) {
        MaterialTheme(colorScheme = scheme) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { content() }
        }
    }
}

// ---------- modifiers ----------

/** Off-white page with soft warm-peach and pale-cyan glows. */
@Composable
private fun Modifier.appBg(): Modifier {
    val bg = MaterialTheme.colorScheme.background
    val dark = LocalDark.current
    return this.background(bg).drawBehind {
        if (!dark) {
            drawRect(
                Brush.radialGradient(
                    listOf(Color(0xFFFFEFE6), Color(0x00FFEFE6)),
                    center = Offset(size.width * 0.95f, size.height * 0.04f), radius = size.width * 0.95f
                )
            )
            drawRect(
                Brush.radialGradient(
                    listOf(Color(0xFFEBF4FF), Color(0x00EBF4FF)),
                    center = Offset(size.width * 0.02f, size.height * 0.38f), radius = size.width * 1.0f
                )
            )
        }
    }
}

/** White glass card: micro-shadow + 1px border. */
@Composable
private fun Modifier.glass(radius: Dp = 24.dp): Modifier {
    val shape = RoundedCornerShape(radius)
    val s = MaterialTheme.colorScheme
    return this
        .shadow(2.dp, shape, ambientColor = Color(0x140F172A), spotColor = Color(0x1F0F172A))
        .clip(shape)
        .background(s.surface.copy(alpha = 0.94f))
        .border(1.dp, s.outline, shape)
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

/** prefix keeps ids unique across collections: mi = photo, mv = video, ma = audio. */
private fun queryMedia(ctx: Context, collection: Uri, prefix: String): List<SharedFile> {
    val out = mutableListOf<SharedFile>()
    ctx.contentResolver.query(
        collection,
        arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.SIZE),
        null, null, MediaStore.MediaColumns.DATE_ADDED + " DESC"
    )?.use { c ->
        while (c.moveToNext() && out.size < 1000) {
            val id = c.getLong(0)
            out += SharedFile("$prefix$id", c.getString(1) ?: "file", ContentUris.withAppendedId(collection, id), c.getLong(2))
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

private fun loadLibrary(ctx: Context, granted: Boolean): Map<Int, List<SharedFile>> {
    val photos = if (granted) queryMedia(ctx, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "mi") else emptyList()
    val videos = if (granted) queryMedia(ctx, MediaStore.Video.Media.EXTERNAL_CONTENT_URI, "mv") else emptyList()
    val music = if (granted) queryMedia(ctx, MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, "ma") else emptyList()
    return mapOf(
        0 to (photos.take(6) + videos.take(3) + music.take(3)),
        2 to photos, 3 to videos, 4 to queryApps(ctx), 5 to music
    )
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

private fun gb(b: Long): String = "%.1f GB".format(b / 1073741824.0)

private fun fmtCount(n: Int): String = if (n >= 1000) "%.1fk".format(n / 1000.0) else n.toString()

private fun deviceLabel(): String = Prefs.deviceName.ifBlank { Build.MODEL }

/** Icon + accent colour for a file, picked from its extension. */
private fun kindOf(name: String): Pair<ImageVector, Color> =
    when (name.substringAfterLast('.', "").lowercase()) {
        "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic" -> Ic.Image to Violet1
        "mp4", "mkv", "webm", "mov", "3gp", "avi" -> Ic.Video to Blue1
        "mp3", "m4a", "wav", "aac", "ogg", "flac", "opus" -> Ic.Music to Green1
        "apk" -> Ic.Apps to Amber1
        "pdf" -> Ic.File to Red
        "zip", "rar", "7z" -> Ic.Folder to Amber2
        else -> Ic.File to Blue2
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

private fun copyText(ctx: Context, text: String) {
    (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("HM Share", text))
    Toast.makeText(ctx, tr("Copied", "কপি হয়েছে"), Toast.LENGTH_SHORT).show()
}

// ---------- reusable UI pieces ----------

@Composable
private fun muted() = MaterialTheme.colorScheme.onSurfaceVariant

@Composable
private fun GlassBtn(icon: ImageVector, size: Dp = 42.dp, tint: Color = MaterialTheme.colorScheme.onSurface, onClick: () -> Unit) {
    Box(Modifier.size(size).bounceClick(onClick).glass(size / 2), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.48f))
    }
}

@Composable
private fun ScreenHeader(
    title: String, subtitle: String, onBack: () -> Unit,
    trailing: @Composable RowScope.() -> Unit = {}
) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(92.dp)) { GlassBtn(Ic.Back, onClick = onBack) }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, fontSize = 11.sp, lineHeight = 14.sp, color = muted(), textAlign = TextAlign.Center, maxLines = 2)
        }
        Row(Modifier.width(92.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) { trailing() }
    }
}

@Composable
private fun IconTile(icon: ImageVector, a: Color, b: Color, size: Dp = 46.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.34f)).background(grad(a, b)),
        contentAlignment = Alignment.Center
    ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(size * 0.5f)) }
}

@Composable
private fun SoftTile(icon: ImageVector, tint: Color, size: Dp = 44.dp, thumb: ImageBitmap? = null) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.32f)).background(tint.copy(alpha = 0.13f)),
        contentAlignment = Alignment.Center
    ) {
        if (thumb != null) Image(thumb, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
private fun GradientButton(
    text: String, icon: ImageVector?, brush: Brush, spot: Color,
    enabled: Boolean = true, onClick: () -> Unit
) {
    val shape = RoundedCornerShape(50)
    Row(
        Modifier.alpha(if (enabled) 1f else 0.45f)
            .bounceClick { if (enabled) onClick() }
            .shadow(if (enabled) 8.dp else 0.dp, shape, spotColor = spot, ambientColor = spot)
            .clip(shape).background(brush).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
    }
}

@Composable
private fun SmallPill(text: String, brush: Brush, onClick: () -> Unit) {
    Row(
        Modifier.bounceClick(onClick).clip(RoundedCornerShape(50)).background(brush)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Spacer(Modifier.width(4.dp))
        Icon(Ic.Chevron, null, tint = Color.White, modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun SelectCircle(checked: Boolean, onImage: Boolean = false) {
    val line = if (onImage) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.outline
    Box(
        Modifier.size(24.dp).clip(CircleShape)
            .then(if (checked) Modifier.background(BlueG) else Modifier.background(if (onImage) Color.Black.copy(alpha = 0.18f) else Color.Transparent))
            .then(if (checked) Modifier else Modifier.border(1.6.dp, line, CircleShape)),
        contentAlignment = Alignment.Center
    ) { if (checked) Icon(Ic.Check, null, tint = Color.White, modifier = Modifier.size(15.dp)) }
}

@Composable
private fun HmSwitch(checked: Boolean, color: Color, onChange: (Boolean) -> Unit) {
    val x by animateDpAsState(if (checked) 20.dp else 0.dp, tween(200), label = "sw-x")
    val track by animateColorAsState(
        if (checked) color else MaterialTheme.colorScheme.outline, tween(200), label = "sw-bg"
    )
    Box(
        Modifier.width(48.dp).height(28.dp).clip(RoundedCornerShape(50)).background(track)
            .clickable { onChange(!checked) }.padding(3.dp)
    ) {
        Box(Modifier.offset(x = x).size(22.dp).shadow(2.dp, CircleShape).clip(CircleShape).background(Color.White))
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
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

@Composable
private fun FileRow(
    name: String, size: Long, icon: ImageVector = Ic.File, tint: Color = Blue1,
    thumb: ImageBitmap? = null, onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {}
) {
    Row(
        Modifier.fillMaxWidth().glass(18.dp)
            .let { if (onClick != null) it.clickable { onClick() } else it }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SoftTile(icon, tint, 44.dp, thumb)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(fmt(size), fontSize = 12.sp, color = muted())
        }
        trailing()
    }
}

@Composable
private fun LinkRow(icon: ImageVector, tint: Color, title: String, sub: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().glass(18.dp).clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SoftTile(icon, tint, 42.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(sub, fontSize = 12.sp, color = muted(), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Ic.Chevron, null, tint = muted(), modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun RoundTinyClose(onClick: () -> Unit) {
    Box(
        Modifier.size(34.dp).clip(CircleShape).background(Red.copy(alpha = 0.12f)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(Ic.Close, null, tint = Red, modifier = Modifier.size(18.dp)) }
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
            val bg by animateColorAsState(if (on) Blue1 else Color.Transparent, tween(220), label = "seg-bg")
            val fg by animateColorAsState(
                if (on) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                tween(220), label = "seg-fg"
            )
            Box(
                Modifier.weight(1f).bounceClick { onPick(key) }.clip(RoundedCornerShape(12.dp)).background(bg)
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(label, fontSize = 13.sp, maxLines = 1, color = fg, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium)
            }
        }
    }
}

/** Concentric pulsing rings with [content] in the middle. */
@Composable
private fun Radar(dia: Dp, ring: Color, line: Color, content: @Composable BoxScope.() -> Unit) {
    val t by rememberInfiniteTransition(label = "radar").animateFloat(
        0f, 1f, infiniteRepeatable(tween(3200, easing = LinearEasing)), label = "radar-t"
    )
    Box(Modifier.size(dia), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val maxR = this.size.minDimension / 2f
            val minR = maxR * 0.38f
            drawCircle(ring.copy(alpha = 0.10f), maxR * 0.62f)
            for (i in 0 until 3) {
                val p = (t + i / 3f) % 1f
                val r = minR + (maxR - minR) * p
                drawCircle(ring.copy(alpha = (1f - p) * 0.22f), r)
                drawCircle(line.copy(alpha = (1f - p) * 0.55f), r, style = Stroke(1.5.dp.toPx()))
            }
        }
        content()
    }
}

// ---------- root, navigation & dock ----------

@Composable
private fun Root() {
    var screen by remember { mutableStateOf("home") }
    var pickMode by remember { mutableStateOf("send") }
    fun go(t: String) {
        when (t) {
            "pick" -> { pickMode = "send"; screen = "pick" }
            "pc" -> { pickMode = "pc"; screen = "pick" }
            else -> screen = t
        }
    }
    val context = LocalContext.current
    LaunchedEffect(screen) {
        val forPc = screen == "pick" && pickMode == "pc"
        if (screen != "receive" && !forPc && !ShareState.busy()) {
            context.stopService(Intent(context, ShareService::class.java))
        }
    }
    Box(Modifier.fillMaxSize().appBg()) {
        AnimatedContent(
            modifier = Modifier.fillMaxSize(),
            targetState = screen,
            transitionSpec = {
                val forward = screenDepth(targetState) >= screenDepth(initialState)
                val d = if (forward) 1 else -1
                (slideInHorizontally(tween(320)) { d * it / 4 } + fadeIn(tween(320))) togetherWith
                    (slideOutHorizontally(tween(320)) { -d * it / 5 } + fadeOut(tween(200)))
            },
            label = "screen"
        ) { s ->
            Box(Modifier.fillMaxSize()) {
                when (s) {
                    "home" -> Home(::go)
                    "pick" -> Pick(
                        mode = pickMode,
                        onBack = { screen = if (pickMode == "pc") "receive" else "home" },
                        onDone = { screen = if (pickMode == "pc") "receive" else "transfer" }
                    )
                    "receive" -> Receive(
                        onBack = { screen = "home" },
                        onPickPc = { go("pc") }
                    )
                    "transfer" -> TransferScreen(onBack = { screen = "home" })
                    "settings" -> SettingsScreen(onBack = { screen = "home" }, go = ::go)
                    "history" -> HistoryScreen(onBack = { screen = "home" })
                    else -> MyFiles(onBack = { screen = "home" })
                }
            }
        }
        if (screen != "transfer" && !UiFlags.hideDock) {
            Dock(if (screen == "files") "home" else screen, ::go, Modifier.align(Alignment.BottomCenter))
        }
    }
}

private class DockTab(val key: String, val icon: ImageVector, val label: String, val a: Color, val b: Color)

/** Floating frosted-glass dock. The active tab gets a pill in its own theme colour plus a dot. */
@Composable
private fun Dock(current: String, go: (String) -> Unit, modifier: Modifier) {
    val tabs = listOf(
        DockTab("home", Ic.Home, tr("Home", "হোম"), Blue1, Blue2),
        DockTab("pick", Ic.Send, tr("Send", "পাঠান"), Blue1, Blue2),
        DockTab("receive", Ic.Download, tr("Receive", "গ্রহণ"), Green1, Green2),
        DockTab("history", Ic.Clock, tr("History", "হিস্ট্রি"), Violet1, Violet2),
        DockTab("settings", Ic.Gear, tr("Settings", "সেটিংস"), Amber1, Amber2)
    )
    val dark = LocalDark.current
    val shape = RoundedCornerShape(30.dp)
    val s = MaterialTheme.colorScheme
    Row(
        modifier.navigationBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp)
            .shadow(16.dp, shape, ambientColor = Color(0x330F172A), spotColor = Color(0x330F172A))
            .clip(shape)
            .background(s.surface.copy(alpha = if (dark) 0.92f else 0.86f))
            .border(1.dp, if (dark) s.outline else Color.White.copy(alpha = 0.7f), shape)
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        tabs.forEach { t ->
            val on = t.key == current
            val tint by animateColorAsState(if (on) t.a else muted(), tween(220), label = "dock-tint")
            val pill by animateColorAsState(if (on) t.a.copy(alpha = 0.14f) else Color.Transparent, tween(220), label = "dock-pill")
            Column(
                Modifier.weight(1f).bounceClick { go(t.key) }.clip(RoundedCornerShape(24.dp)).background(pill)
                    .padding(top = 8.dp, bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(t.icon, null, tint = tint, modifier = Modifier.size(22.dp))
                Spacer(Modifier.height(2.dp))
                Text(t.label, color = tint, fontSize = 11.sp, maxLines = 1, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium)
                Spacer(Modifier.height(3.dp))
                Box(Modifier.size(4.dp).clip(CircleShape).background(if (on) t.a else Color.Transparent))
            }
        }
    }
}

// ---------- HOME ----------

@Composable
private fun PillAction(
    icon: ImageVector, title: String, sub: String, a: Color, b: Color, modifier: Modifier, onClick: () -> Unit
) {
    val shape = RoundedCornerShape(28.dp)
    Row(
        modifier.bounceClick(onClick)
            .shadow(12.dp, shape, ambientColor = a.copy(alpha = 0.4f), spotColor = a.copy(alpha = 0.6f))
            .clip(shape).background(grad(a, b)).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
            Text(sub, color = Color.White.copy(alpha = 0.9f), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun Home(go: (String) -> Unit) {
    val history by ShareState.history.collectAsState()
    val ctx = LocalContext.current
    val stat = remember { android.os.StatFs(android.os.Environment.getExternalStorageDirectory().path) }
    val total = stat.totalBytes
    val used = total - stat.availableBytes
    val pct = (used * 100 / total.coerceAtLeast(1)).toInt()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = dockSpace()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // header
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(Ic.Share, Blue1, Blue2, 42.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("HM Share", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    tr("Fast & simple file sharing", "দ্রুত ও সহজ ফাইল শেয়ার"),
                    fontSize = 11.sp, color = muted(), maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassBtn(Ic.Search, 40.dp) { go("history") }
                GlassBtn(Ic.Folder, 40.dp) { go("files") }
                Box(Modifier.size(40.dp).bounceClick { go("settings") }) {
                    Box(
                        Modifier.fillMaxSize().clip(CircleShape).background(VioletG).border(2.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) { Text("HM", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                    Box(
                        Modifier.align(Alignment.BottomEnd).size(11.dp).clip(CircleShape).background(Green1)
                            .border(2.dp, MaterialTheme.colorScheme.background, CircleShape)
                    )
                }
            }
        }

        // Instant Share Hub (the two action pills hang over the card's lower edge)
        Box(Modifier.fillMaxWidth().padding(bottom = 30.dp).appear(0)) {
            Column(
                Modifier.fillMaxWidth().glass(28.dp)
                    .drawBehind {
                        drawRect(
                            Brush.radialGradient(
                                listOf(Color(0x223B82F6), Color(0x003B82F6)),
                                center = Offset(size.width * 0.5f, size.height * 0.36f), radius = size.width * 0.7f
                            )
                        )
                    }
                    .padding(top = 18.dp, bottom = 52.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(tr("Instant Share Hub", "ইনস্ট্যান্ট শেয়ার হাব"), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Radar(224.dp, Blue1, Blue1) {
                    val bob by rememberInfiniteTransition(label = "bob").animateFloat(
                        -4f, 4f, infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob-y"
                    )
                    Box(
                        Modifier.size(92.dp).bounceClick { go("pick") }
                            .shadow(18.dp, CircleShape, ambientColor = Blue1, spotColor = Blue2)
                            .clip(CircleShape).background(BlueG),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Ic.Send, null, tint = Color.White,
                            modifier = Modifier.size(40.dp).graphicsLayer { translationY = bob; rotationZ = -8f }
                        )
                    }
                }
                Text(tr("TAP TO SHARE", "শেয়ার করতে চাপুন"), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, letterSpacing = 1.sp)
                Text(tr("Ready to connect", "সংযোগের জন্য প্রস্তুত"), fontSize = 12.sp, color = muted())
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Ic.Wifi, null, tint = Blue1, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Searching nearby...", "কাছাকাছি খোঁজা হচ্ছে..."), fontSize = 12.sp, color = Blue1, fontWeight = FontWeight.Medium)
                }
            }
            Row(
                Modifier.align(Alignment.BottomCenter).offset(y = 30.dp).padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PillAction(Ic.Send, tr("Send Files", "ফাইল পাঠান"), tr("Tap to pick & send", "বেছে পাঠান"), Blue1, Blue2, Modifier.weight(1f)) { go("pick") }
                PillAction(Ic.Download, tr("Receive Files", "ফাইল নিন"), tr("Waiting to receive", "গ্রহণের অপেক্ষায়"), Green1, Green2, Modifier.weight(1f)) { go("receive") }
            }
        }

        // Quick Share via QR
        Row(Modifier.fillMaxWidth().appear(80).glass(24.dp).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile(Ic.Qr, Blue1, Blue2)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("Quick Share via QR", "QR দিয়ে কুইক শেয়ার"), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(tr("Pick files, then scan QR", "ফাইল বেছে QR স্ক্যান করুন"), fontSize = 12.sp, color = muted())
            }
            SmallPill(tr("Scan QR", "স্ক্যান"), BlueG) { go("pick") }
        }

        // Transfer History
        Column(Modifier.fillMaxWidth().appear(140).glass(24.dp).clickable { go("history") }.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(Ic.Clock, Violet1, Violet2)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(tr("Transfer History", "ট্রান্সফার হিস্ট্রি"), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(tr("Recent Transfers", "সাম্প্রতিক ট্রান্সফার"), fontSize = 12.sp, color = muted())
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (history.isEmpty()) Text(tr("No transfers yet", "এখনো কোনো ট্রান্সফার নেই"), fontSize = 12.sp, color = muted())
                    history.take(3).forEach { h ->
                        val (ic, c) = kindOf(h.name)
                        SoftTile(ic, c, 40.dp)
                    }
                }
                Text(
                    tr("${history.size} items", "${history.size} টি") + " • " + tr("View All", "সব দেখুন") + " →",
                    fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Violet1
                )
            }
        }

        // Device Storage
        Column(Modifier.fillMaxWidth().appear(200).glass(24.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(Ic.Phone, Amber1, Amber2)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(tr("Device Storage", "ডিভাইস স্টোরেজ"), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("${gb(used)} ${tr("of", "/")} ${gb(total)} • $pct% ${tr("Used", "ব্যবহৃত")}", fontSize = 12.sp, color = muted())
                }
            }
            Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(MaterialTheme.colorScheme.outline)) {
                val frac by animateFloatAsState((pct / 100f).coerceIn(0.02f, 1f), tween(900), label = "storage")
                Box(Modifier.fillMaxWidth(frac).fillMaxHeight().clip(RoundedCornerShape(5.dp)).background(BlueG))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Row(
                    Modifier.bounceClick {
                        if (ShareState.running.value) {
                            Toast.makeText(ctx, tr("Stop Receive first", "আগে গ্রহণ বন্ধ করুন"), Toast.LENGTH_SHORT).show()
                        } else {
                            val n = ctx.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
                            ctx.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                            Toast.makeText(ctx, tr("Cleared ${fmt(n)}", "${fmt(n)} মোছা হয়েছে"), Toast.LENGTH_SHORT).show()
                        }
                    }.clip(RoundedCornerShape(50)).background(Amber1.copy(alpha = 0.14f)).padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Ic.Broom, null, tint = Amber2, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Clean storage", "ক্লিন স্টোরেজ"), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Amber2)
                }
            }
        }

        // Quick access
        Row(Modifier.fillMaxWidth().appear(260), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(
                Triple(Ic.Users, tr("Group Share", "গ্রুপ শেয়ার"), "pc"),
                Triple(Ic.Globe, tr("Web Share", "ওয়েব শেয়ার"), "receive"),
                Triple(Ic.Gear, tr("Settings", "সেটিংস"), "settings")
            ).forEach { (ic, label, dest) ->
                Column(
                    Modifier.weight(1f).bounceClick { go(dest) }.glass(20.dp).padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(ic, null, tint = Blue1, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(4.dp))
                    Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun MyFiles(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val ctx = LocalContext.current
    val stat = remember { android.os.StatFs(android.os.Environment.getExternalStorageDirectory().path) }
    val used = stat.totalBytes - stat.availableBytes
    val lib by produceState<Map<Int, List<SharedFile>>>(emptyMap()) {
        value = withContext(Dispatchers.IO) { loadLibrary(ctx, hasMedia(ctx)) }
    }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(tr("My Files", "আমার ফাইল"), tr("What is on this phone", "এই ফোনে যা আছে"), onBack)
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = dockSpace()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FileRow(tr("Internal Storage used", "ব্যবহৃত স্টোরেজ"), used, Ic.Phone, Amber1) {
                Text("${used * 100 / stat.totalBytes.coerceAtLeast(1)}%", fontWeight = FontWeight.Bold)
            }
            listOf(
                Triple(Ic.Image, tr("Photos", "ছবি"), 2), Triple(Ic.Video, tr("Videos", "ভিডিও"), 3),
                Triple(Ic.Music, tr("Music", "গান"), 5), Triple(Ic.Apps, "APKs", 4)
            ).forEach { (ic, n, k) ->
                LinkRow(ic, Blue1, n, tr("${lib[k]?.size ?: 0} items", "${lib[k]?.size ?: 0} টি")) {}
            }
        }
    }
}

// ---------- SEND (file selection) ----------

private fun isCell(f: SharedFile) = f.id.startsWith("mi") || f.id.startsWith("mv") || f.id.startsWith("a")

@Composable
private fun Cell(f: SharedFile, checked: Boolean, onClick: () -> Unit) {
    val ctx = LocalContext.current
    val isApp = f.id.startsWith("a")
    val isVideo = f.id.startsWith("mv")
    val bmp by produceState<ImageBitmap?>(null, f.id) {
        value = withContext(Dispatchers.IO) {
            try {
                if (isApp) ctx.packageManager.getApplicationIcon(f.id.substring(1)).toBitmap(128, 128).asImageBitmap()
                else ctx.contentResolver.loadThumbnail(f.uri, Size(280, 280), null).asImageBitmap()
            } catch (e: Exception) {
                null
            }
        }
    }
    val shape = RoundedCornerShape(20.dp)
    Column(Modifier.bounceClick(onClick)) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f).clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(if (checked) 2.5.dp else 1.dp, if (checked) Blue1 else MaterialTheme.colorScheme.outline, shape),
            contentAlignment = Alignment.Center
        ) {
            val b = bmp
            if (b != null) {
                if (isApp) Image(b, null, Modifier.fillMaxSize().padding(18.dp), contentScale = ContentScale.Fit)
                else Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                Icon(kindOf(f.name).first, null, tint = muted(), modifier = Modifier.size(30.dp))
            }
            if (isVideo) {
                Box(
                    Modifier.align(Alignment.BottomStart).padding(8.dp).size(24.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) { Icon(Ic.Play, null, tint = Color.White, modifier = Modifier.size(12.dp)) }
            }
            Box(Modifier.align(Alignment.TopEnd).padding(8.dp)) { SelectCircle(checked, onImage = true) }
        }
        Spacer(Modifier.height(5.dp))
        Text(f.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Text(fmt(f.size), fontSize = 11.sp, color = muted())
    }
}

@Composable
private fun SelectRow(f: SharedFile, checked: Boolean, onClick: () -> Unit) {
    val (ic, c) = kindOf(f.name)
    Row(
        Modifier.fillMaxWidth().glass(18.dp)
            .border(if (checked) 1.5.dp else 0.dp, if (checked) Blue1 else Color.Transparent, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SoftTile(ic, c, 46.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(f.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(fmt(f.size), fontSize = 12.sp, color = muted())
        }
        SelectCircle(checked)
    }
}

@Composable
private fun Pick(mode: String, onBack: () -> Unit, onDone: () -> Unit) {
    BackHandler(onBack = onBack)
    val ctx = LocalContext.current
    val selected = remember { mutableStateMapOf<String, SharedFile>() }
    var tab by remember { mutableStateOf(0) }           // 0 recent, 1 files, 2 photos, 3 videos, 4 apps, 5 music
    var granted by remember { mutableStateOf(hasMedia(ctx)) }
    var lib by remember { mutableStateOf<Map<Int, List<SharedFile>>>(emptyMap()) }
    var msg by remember { mutableStateOf("") }
    var scanning by remember { mutableStateOf(false) }
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf(0) }          // 0 newest, 1 largest, 2 name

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
    LaunchedEffect(granted) { lib = withContext(Dispatchers.IO) { loadLibrary(ctx, granted) } }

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

    val shown = remember(lib, tab, query, sort) {
        lib[tab].orEmpty()
            .filter { query.isBlank() || it.name.contains(query, true) }
            .let {
                when (sort) {
                    1 -> it.sortedByDescending { f -> f.size }
                    2 -> it.sortedBy { f -> f.name.lowercase() }
                    else -> it
                }
            }
    }
    val needsPerm = tab == 0 || tab == 2 || tab == 3 || tab == 5
    val cats = listOf(
        Triple(0, Ic.Clock, tr("Recent", "সাম্প্রতিক") + " (${lib[0]?.size ?: 0})"),
        Triple(1, Ic.File, tr("Files", "ফাইল")),
        Triple(2, Ic.Image, tr("Photos", "ছবি") + " (${fmtCount(lib[2]?.size ?: 0)})"),
        Triple(3, Ic.Video, tr("Videos", "ভিডিও") + " (${fmtCount(lib[3]?.size ?: 0)})"),
        Triple(4, Ic.Apps, tr("Apps", "অ্যাপ") + " (${fmtCount(lib[4]?.size ?: 0)})"),
        Triple(5, Ic.Music, tr("Music", "গান") + " (${fmtCount(lib[5]?.size ?: 0)})")
    )
    val allOn = shown.isNotEmpty() && shown.all { selected.containsKey(it.id) }
    val sortNames = listOf(tr("Newest first", "নতুন আগে"), tr("Largest first", "বড় আগে"), tr("Name A–Z", "নাম A–Z"))
    val sumSize = selected.values.sumOf { it.size }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader(
                tr("Send Files", "ফাইল পাঠান"),
                tr("Select files to share to nearby devices", "কাছের ডিভাইসে শেয়ার করতে ফাইল বাছুন"), onBack
            ) {
                GlassBtn(Ic.Search, 40.dp, tint = if (searching) Blue1 else MaterialTheme.colorScheme.onSurface) {
                    searching = !searching
                    if (!searching) query = ""
                }
                GlassBtn(Ic.Filter, 40.dp) {
                    sort = (sort + 1) % 3
                    Toast.makeText(ctx, sortNames[sort], Toast.LENGTH_SHORT).show()
                }
            }
            AnimatedVisibility(searching, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                OutlinedTextField(
                    query, { query = it }, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    singleLine = true, shape = RoundedCornerShape(18.dp),
                    placeholder = { Text(tr("Search files...", "ফাইল খুঁজুন...")) }
                )
            }
            // category bar
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                cats.forEach { (i, ic, label) ->
                    val on = tab == i
                    val shape = RoundedCornerShape(50)
                    Row(
                        Modifier.bounceClick { tab = i }
                            .then(if (on) Modifier.shadow(8.dp, shape, spotColor = Blue1, ambientColor = Blue1) else Modifier)
                            .clip(shape)
                            .then(if (on) Modifier.background(BlueG) else Modifier.background(MaterialTheme.colorScheme.surface).border(1.dp, MaterialTheme.colorScheme.outline, shape))
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(ic, null, tint = if (on) Color.White else muted(), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(label, fontSize = 13.sp, maxLines = 1, color = if (on) Color.White else muted(), fontWeight = if (on) FontWeight.Bold else FontWeight.Medium)
                    }
                }
            }
            if (msg.isNotEmpty()) Text(msg, color = Red, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp))

            if (tab != 1 && (granted || !needsPerm)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(cats[tab].third.substringBefore(" (").let { if (tab == 0) tr("Recent Files", "সাম্প্রতিক ফাইল") else it }, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    Text(
                        if (allOn) tr("Deselect All", "বাতিল") else tr("Select All", "সব বাছুন"),
                        color = Blue1, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                        modifier = Modifier.clip(RoundedCornerShape(50)).clickable {
                            if (allOn) shown.forEach { selected.remove(it.id) } else shown.forEach { selected[it.id] = it }
                        }.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Box(Modifier.weight(1f).fillMaxWidth()) {
                val listBottom = dockSpace() + 84.dp
                if (tab == 1) {
                    val line = Blue1.copy(alpha = 0.55f)
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = listBottom),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Column(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                                    .background(Blue1.copy(alpha = 0.05f))
                                    .clickable { ShareState.picking = true; docLauncher.launch(arrayOf("*/*")) }
                                    .drawBehind {
                                        drawRoundRect(
                                            line, cornerRadius = CornerRadius(24.dp.toPx()),
                                            style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)))
                                        )
                                    }.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                IconTile(Ic.Folder, Blue1, Blue2, 56.dp)
                                Spacer(Modifier.height(10.dp))
                                Text(tr("Tap to select files", "ফাইল বাছতে চাপুন"), fontWeight = FontWeight.Bold)
                                Text(tr("Supports multiple files", "একাধিক ফাইল বাছা যায়"), fontSize = 12.sp, color = muted())
                            }
                        }
                        item {
                            TextButton(onClick = { ShareState.picking = true; treeLauncher.launch(null) }) {
                                Icon(Ic.Folder, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(tr("Choose a whole folder", "পুরো ফোল্ডার বাছাই করুন"))
                            }
                        }
                        items(selected.values.toList(), key = { it.id }) { f ->
                            val (ic, c) = kindOf(f.name)
                            FileRow(f.name, f.size, ic, c) { RoundTinyClose { selected.remove(f.id) } }
                        }
                    }
                } else if (needsPerm && !granted) {
                    Column(
                        Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
                    ) {
                        IconTile(Ic.Lock, Blue1, Blue2, 64.dp)
                        Text(
                            tr("Allow access to see photos, videos and music.", "ছবি, ভিডিও ও গান দেখতে অনুমতি দিন।"),
                            textAlign = TextAlign.Center
                        )
                        GradientButton(tr("Allow access", "অনুমতি দিন"), null, BlueG, Blue1) { permLauncher.launch(mediaPermissions()) }
                    }
                } else if (shown.isEmpty()) {
                    EmptyState(Ic.Folder, tr("Nothing here", "এখানে কিছু নেই"))
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(if (tab == 0) 2 else 3),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = listBottom),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            shown, key = { it.id },
                            span = { f -> if (tab != 5 && isCell(f)) GridItemSpan(1) else GridItemSpan(maxLineSpan) }
                        ) { f ->
                            val toggle: () -> Unit = {
                                if (selected.containsKey(f.id)) selected.remove(f.id) else selected[f.id] = f
                            }
                            if (tab != 5 && isCell(f)) Cell(f, selected.containsKey(f.id), toggle)
                            else SelectRow(f, selected.containsKey(f.id), toggle)
                        }
                    }
                }
            }
        }

        // floating action bar, sits just above the dock
        Row(
            Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp).padding(bottom = dockSpace() - 6.dp)
                .fillMaxWidth().glass(26.dp).padding(start = 18.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    tr("${selected.size} files selected", "${selected.size} টি ফাইল নির্বাচিত"),
                    fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1
                )
                Text("(${fmt(sumSize)})", fontSize = 12.sp, color = muted())
            }
            GradientButton(
                if (mode == "pc") tr("Add", "যোগ করুন") else tr("Send Now", "এখনই পাঠান"),
                Ic.Send, BlueG, Blue1, enabled = selected.isNotEmpty()
            ) { next() }
        }
    }
}

// ---------- RECEIVE ----------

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
    val pending by ShareState.pending.collectAsState()
    var showQr by remember { mutableStateOf(false) }
    var showDetails by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }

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

    val link = "$url/?pin=$pin&lang=${Lang.code}"
    val senders = remember(pending, received.size) { (pending + ShareState.approved.toList()).distinct().take(3) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader(
                tr("Receive Files", "ফাইল গ্রহণ"),
                tr("Waiting to connect and receive files", "সংযোগ ও ফাইল গ্রহণের অপেক্ষায়"),
                { stopAndBack() }
            ) {
                GlassBtn(Ic.Info, 40.dp, tint = if (showHelp) Green1 else MaterialTheme.colorScheme.onSurface) { showHelp = !showHelp }
                GlassBtn(Ic.Power, 40.dp, tint = Red) { stopAndBack() }
            }
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth().imePadding(),
                contentPadding = PaddingValues(
                    start = 16.dp, end = 16.dp, top = 4.dp,
                    bottom = dockSpace() + if (pending.isNotEmpty()) 130.dp else 0.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    AnimatedVisibility(showHelp) {
                        Text(
                            tr(
                                "1. Other phone: open HM Share > Send, pick files, scan the QR below.\n2. PC: open the address in a browser and enter the PIN.\nBoth devices must be on the same Wi-Fi or hotspot.",
                                "১. অন্য ফোন: HM Share > পাঠান চেপে ফাইল বেছে নিচের QR স্ক্যান করুন।\n২. পিসি: ব্রাউজারে ঠিকানা খুলে পিন দিন।\nদুই ডিভাইস একই Wi-Fi বা হটস্পটে থাকতে হবে।"
                            ),
                            fontSize = 13.sp, color = muted(), lineHeight = 19.sp,
                            modifier = Modifier.fillMaxWidth().glass(18.dp).padding(14.dp)
                        )
                    }
                }
                // radar
                item {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Radar(300.dp, Green1, Green2) {
                            val pulse by rememberInfiniteTransition(label = "orb").animateFloat(
                                1f, 1.07f, infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "orb-s"
                            )
                            senders.forEachIndexed { i, ip ->
                                val a = Math.toRadians(listOf(-45.0, 200.0, 95.0)[i])
                                Column(
                                    Modifier.align(Alignment.Center).offset((cos(a) * 112).dp, (sin(a) * 112).dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(Modifier.size(46.dp).glass(23.dp), contentAlignment = Alignment.Center) {
                                        Icon(Ic.Phone, null, tint = Green2, modifier = Modifier.size(22.dp))
                                    }
                                    Text(ip, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                }
                            }
                            Column(
                                Modifier.size(112.dp).graphicsLayer { scaleX = pulse; scaleY = pulse }
                                    .shadow(20.dp, CircleShape, ambientColor = Green1, spotColor = Green2)
                                    .clip(CircleShape).background(GreenG),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(Ic.Download, null, tint = Color.White, modifier = Modifier.size(34.dp))
                                Spacer(Modifier.height(4.dp))
                                Text(tr("RECEIVING", "গ্রহণ চলছে"), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Ic.Wifi, null, tint = if (running) Green2 else Amber2, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (running) tr("Searching for nearby senders...", "কাছের সেন্ডার খোঁজা হচ্ছে...")
                                else tr("Starting…", "চালু হচ্ছে…"),
                                fontSize = 12.sp, fontWeight = FontWeight.Medium, color = if (running) Green2 else Amber2
                            )
                        }
                    }
                }
                if (error.isNotEmpty()) {
                    item {
                        Column(Modifier.fillMaxWidth().glass(18.dp).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(error, color = Red)
                            GradientButton(tr("Try again", "আবার চেষ্টা করুন"), null, GreenG, Green1) { begin() }
                        }
                    }
                }
                // QR card
                if (running) item {
                    val qr = remember(url, pin, Lang.code) { makeQr(link) }
                    Column(Modifier.fillMaxWidth().glass(24.dp).padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconTile(Ic.Qr, Green1, Green2)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(tr("Show Your QR Code", "আপনার QR কোড দেখান"), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(tr("Sender can scan this to connect instantly", "সেন্ডার স্ক্যান করে সাথে সাথে যুক্ত হবে"), fontSize = 12.sp, color = muted())
                            }
                            SmallPill(if (showQr) tr("Hide", "লুকান") else tr("Open QR Code", "QR খুলুন"), GreenG) { showQr = !showQr }
                        }
                        AnimatedVisibility(showQr) {
                            Column(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.clip(RoundedCornerShape(20.dp)).background(Color.White).border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(20.dp)).padding(12.dp)) {
                                    Image(qr, contentDescription = null, modifier = Modifier.size(210.dp))
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(tr("Other phone: tap Send, then scan this QR", "অন্য ফোন: পাঠান চেপে এই QR স্ক্যান করুন"), fontSize = 12.sp, color = muted())
                            }
                        }
                    }
                }
                // connection details card
                if (running) item {
                    Column(Modifier.fillMaxWidth().glass(24.dp).padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconTile(Ic.Wifi, Blue1, Blue2)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(tr("Connection Details", "সংযোগের তথ্য"), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text("${tr("Address", "ঠিকানা")}: $url • PIN: $pin", fontSize = 12.sp, color = muted(), maxLines = 2)
                            }
                            SmallPill(if (showDetails) tr("Hide", "লুকান") else tr("View Details", "বিস্তারিত"), BlueG) { showDetails = !showDetails }
                        }
                        AnimatedVisibility(showDetails) {
                            Column(
                                Modifier.fillMaxWidth().padding(top = 14.dp).clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant).padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Ic.Monitor, null, tint = muted(), modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(tr("PC: open in browser", "পিসি: ব্রাউজারে খুলুন"), fontSize = 12.sp, color = muted())
                                }
                                Text(url, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.clickable { copyText(ctx, url) })
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Ic.Lock, null, tint = muted(), modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(tr("PIN", "পিন"), fontSize = 12.sp, color = muted())
                                    Spacer(Modifier.width(10.dp))
                                    Text(pin, fontWeight = FontWeight.Bold, fontSize = 22.sp, letterSpacing = 6.sp, color = Green2)
                                }
                            }
                        }
                    }
                }
                if (running) item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LinkRow(Ic.Share, Blue1, tr("Share Link", "লিংক শেয়ার"), tr("Send to another device", "অন্য ডিভাইসে পাঠান")) {
                            ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, link), "HM Share"))
                        }
                        LinkRow(Ic.Globe, Violet1, tr("Copy Link", "লিংক কপি"), url) { copyText(ctx, link) }
                        LinkRow(Ic.Phone, Amber1, tr("Device name", "ডিভাইসের নাম"), deviceLabel()) {}
                    }
                }
                item {
                    OutlinedButton(onClick = onPickPc, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                        Icon(Ic.Monitor, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(tr("Choose files for PC", "পিসিকে পাঠানোর ফাইল বাছাই"))
                    }
                }
                item { TextShareCard() }
                items(shared, key = { it.id }) { f ->
                    val (ic, c) = kindOf(f.name)
                    FileRow(f.name, f.size, ic, c) { RoundTinyClose { ShareState.removeShared(f.id) } }
                }
                if (texts.isNotEmpty()) {
                    item { SectionTitle(tr("Text from PC", "পিসি থেকে আসা লেখা")) }
                    items(texts.take(10)) { txt ->
                        Row(
                            Modifier.fillMaxWidth().glass(18.dp).padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(txt, Modifier.weight(1f), maxLines = 4, overflow = TextOverflow.Ellipsis)
                            TextButton(onClick = { copyText(ctx, txt) }) { Text(tr("Copy", "কপি")) }
                        }
                    }
                }
                item {
                    SectionTitle(tr("Received files (Download/${Prefs.cleanFolder()})", "পাওয়া ফাইল (Download/${Prefs.cleanFolder()})"))
                }
                if (received.isEmpty()) {
                    item { EmptyState(Ic.Download, tr("Nothing received yet", "এখনো কিছু পাওয়া যায়নি")) }
                }
                items(received) { f ->
                    val (ic, c) = kindOf(f.name)
                    FileRow(f.name, f.size, ic, c) {
                        Box(Modifier.size(26.dp).clip(CircleShape).background(Green1.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                            Icon(Ic.Check, null, tint = Green2, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }

        // incoming sender prompt (floats above the dock)
        AnimatedVisibility(
            pending.isNotEmpty(),
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()
        ) {
            val ip = pending.firstOrNull() ?: ""
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = dockSpace() - 6.dp)
                    .glass(26.dp).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconTile(Ic.Phone, Green1, Green2, 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (pending.size == 1) tr("Found 1 sender nearby", "কাছে ১টি সেন্ডার পাওয়া গেছে")
                        else tr("Found ${pending.size} senders nearby", "কাছে ${pending.size}টি সেন্ডার পাওয়া গেছে"),
                        fontWeight = FontWeight.Bold, fontSize = 13.sp
                    )
                    Text(ip, fontSize = 12.sp, color = muted(), maxLines = 1)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    GradientButton(tr("Accept", "অনুমতি"), null, GreenG, Green1) { ShareState.approve(ip) }
                    Text(
                        tr("Decline", "বাতিল"), color = muted(), fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clip(RoundedCornerShape(50)).clickable { ShareState.deny(ip) }.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TextShareCard() {
    val ctx = LocalContext.current
    val shared by ShareState.sharedText.collectAsState()
    var draft by remember { mutableStateOf("") }
    Column(Modifier.fillMaxWidth().glass(24.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle(tr("Text / clipboard", "লেখা / ক্লিপবোর্ড"))
        OutlinedTextField(
            value = draft, onValueChange = { draft = it },
            modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 5, shape = RoundedCornerShape(16.dp),
            placeholder = { Text(tr("Text to show on the PC", "পিসিতে দেখানোর লেখা")) }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = {
                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val t = cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(ctx)?.toString()
                if (!t.isNullOrEmpty()) draft = t
            }) { Text(tr("Paste", "পেস্ট")) }
            GradientButton(tr("Share to PC", "পিসিতে শেয়ার"), null, BlueG, Blue1) { ShareState.sharedText.value = draft.take(100_000) }
        }
        if (shared.isNotEmpty()) {
            Text(
                tr("The PC can see this text now (Text tab).", "পিসি এখন এই লেখা দেখতে পাচ্ছে (Text ট্যাব)।"),
                color = muted(), fontSize = 12.sp
            )
        }
    }
}

// ---------- TRANSFER (progress while sending) ----------

@Composable
private fun TransferScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val list by ShareState.transfers.collectAsState()
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(tr("Sending", "পাঠানো হচ্ছে"), tr("Keep both devices on the same network", "দুই ডিভাইস একই নেটওয়ার্কে রাখুন"), onBack)
        LazyColumn(
            Modifier.weight(1f).navigationBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                val total = list.sumOf { it.size }
                val sent = list.sumOf { it.sent }
                val frac = if (total > 0) (sent.toFloat() / total).coerceIn(0f, 1f) else 0f
                val track = MaterialTheme.colorScheme.outline
                Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(180.dp)) {
                        val st = Stroke(14.dp.toPx(), cap = StrokeCap.Round)
                        drawArc(track, 0f, 360f, false, style = st)
                        drawArc(BlueG, -90f, 360f * frac, false, style = st)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${(frac * 100).toInt()}%", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                        Text("${fmt(sent)} / ${fmt(total)}", fontSize = 12.sp, color = muted())
                    }
                }
            }
            item {
                val done = list.count { it.status == "done" }
                Text(tr("Done: $done / ${list.size}", "সম্পন্ন: $done / ${list.size}"), fontWeight = FontWeight.Bold, color = Blue1)
            }
            items(list, key = { it.id }) { t ->
                val target = if (t.size > 0) (t.sent.toFloat() / t.size).coerceIn(0f, 1f) else 0f
                val p by animateFloatAsState(target, label = "progress")
                val statusColor = when (t.status) {
                    "done" -> Green1
                    "failed" -> Red
                    else -> Blue1
                }
                val barBrush = when (t.status) {
                    "done" -> GreenG
                    "failed" -> grad(Red, Red)
                    else -> BlueG
                }
                Column(Modifier.fillMaxWidth().glass(22.dp).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SoftTile(
                            when (t.status) { "done" -> Ic.Check; "failed" -> Ic.Close; else -> Ic.Send },
                            statusColor, 44.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                            Text(fmt(t.size), fontSize = 12.sp, color = muted())
                        }
                        Text("${(p * 100).toInt()}%", fontWeight = FontWeight.Bold, color = statusColor)
                    }
                    Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.outline)) {
                        Box(Modifier.fillMaxWidth(p.coerceAtLeast(0.01f)).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(barBrush))
                    }
                    Text(
                        when (t.status) {
                            "waiting" -> tr("Waiting", "অপেক্ষায়")
                            "sending" -> tr("Sending...", "পাঠানো হচ্ছে...")
                            "done" -> tr("✔ Done", "✔ সম্পন্ন")
                            else -> tr("✘ Failed (check that both devices are on the same network)", "✘ ব্যর্থ (একই নেটওয়ার্কে আছেন কি না দেখুন)")
                        },
                        fontSize = 12.sp, color = statusColor
                    )
                }
            }
        }
    }
}

// ---------- HISTORY ----------

@Composable
private fun HistoryRow(h: HistoryItem, todayKey: Int, yesterdayKey: Int, dayKey: (Long) -> Int) {
    val ctx = LocalContext.current
    val (ic, tint) = kindOf(h.name)
    val isMedia = ic == Ic.Image || ic == Ic.Video
    val thumb by produceState<ImageBitmap?>(null, h.uri) {
        value = if (h.uri.isNotEmpty() && h.ok && isMedia) withContext(Dispatchers.IO) {
            try {
                ctx.contentResolver.loadThumbnail(Uri.parse(h.uri), Size(112, 112), null).asImageBitmap()
            } catch (_: Exception) {
                null
            }
        } else null
    }
    var menu by remember { mutableStateOf(false) }
    val incoming = h.dir == "in"
    val badge = if (!h.ok) Red else if (incoming) Green1 else Blue1
    val k = dayKey(h.time)
    val locale = java.util.Locale.getDefault()
    val whenText = when (k) {
        todayKey -> java.text.SimpleDateFormat("hh:mm a", locale).format(java.util.Date(h.time))
        yesterdayKey -> tr("Yesterday, ", "গতকাল, ") + java.text.SimpleDateFormat("h:mm a", locale).format(java.util.Date(h.time))
        else -> java.text.SimpleDateFormat("dd MMM, hh:mm a", locale).format(java.util.Date(h.time))
    }
    val dirText = when {
        !h.ok -> tr("Failed", "ব্যর্থ")
        incoming -> tr("Received", "পাওয়া")
        else -> tr("Sent", "পাঠানো")
    }
    val canOpen = h.uri.isNotEmpty() && h.ok
    Row(
        Modifier.fillMaxWidth().glass(20.dp)
            .let { if (canOpen) it.clickable { openUri(ctx, h.uri, h.name) } else it }
            .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(48.dp)) {
            SoftTile(ic, tint, 48.dp, thumb)
            Box(
                Modifier.align(Alignment.BottomEnd).offset(x = 4.dp, y = 4.dp).size(19.dp).clip(CircleShape).background(badge)
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                contentAlignment = Alignment.Center
            ) { Icon(if (h.ok) Ic.Check else Ic.Close, null, tint = Color.White, modifier = Modifier.size(10.dp)) }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(h.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text("$dirText • ${fmt(h.size)} • $whenText", fontSize = 12.sp, color = muted(), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box {
            Box(Modifier.size(40.dp).clip(CircleShape).clickable { menu = true }, contentAlignment = Alignment.Center) {
                Icon(Ic.Dots, null, tint = muted(), modifier = Modifier.size(20.dp))
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                if (canOpen) DropdownMenuItem(
                    text = { Text(tr("Open", "খুলুন")) },
                    onClick = { menu = false; openUri(ctx, h.uri, h.name) }
                )
                DropdownMenuItem(
                    text = { Text(tr("Remove from history", "হিস্ট্রি থেকে সরান"), color = Red) },
                    onClick = { menu = false; ShareState.removeHistory(ctx, h) }
                )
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
    var searching by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf("all") }
    var confirmClear by remember { mutableStateOf(false) }

    val shown = history.filter {
        it.name.contains(query, true) && (filter == "all" || (it.dir == "in") == (filter == "in"))
    }
    fun dayKey(t: Long): Int {
        val c = java.util.Calendar.getInstance().apply { timeInMillis = t }
        return c.get(java.util.Calendar.YEAR) * 1000 + c.get(java.util.Calendar.DAY_OF_YEAR)
    }
    val now = System.currentTimeMillis()
    val todayKey = dayKey(now)
    val yesterdayKey = dayKey(now - 86_400_000L)
    val groups = shown.groupBy { dayKey(it.time) }
    val monthNow = java.util.Calendar.getInstance()
    val thisMonth = history.count {
        val c = java.util.Calendar.getInstance().apply { timeInMillis = it.time }
        c.get(java.util.Calendar.YEAR) == monthNow.get(java.util.Calendar.YEAR) &&
            c.get(java.util.Calendar.MONTH) == monthNow.get(java.util.Calendar.MONTH)
    }
    val totalBytes = history.filter { it.ok }.sumOf { it.size }
    val nIn = history.count { it.dir == "in" }
    val nOut = history.size - nIn

    if (confirmClear) AlertDialog(
        onDismissRequest = { confirmClear = false },
        title = { Text(tr("Clear history?", "হিস্ট্রি মুছবেন?")) },
        text = { Text(tr("Only the list is cleared. Your files stay on the phone.", "শুধু তালিকা মুছবে। ফাইল ফোনেই থাকবে।")) },
        confirmButton = { TextButton(onClick = { ShareState.clearHistory(ctx); confirmClear = false }) { Text(tr("Clear", "মুছুন"), color = Red) } },
        dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(tr("Cancel", "বাতিল")) } }
    )

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(tr("Transfer History", "ট্রান্সফার হিস্ট্রি"), tr("View past sent and received files", "আগের পাঠানো ও পাওয়া ফাইল দেখুন"), onBack) {
            GlassBtn(Ic.Search, 40.dp, tint = if (searching) Violet1 else MaterialTheme.colorScheme.onSurface) {
                searching = !searching
                if (!searching) query = ""
            }
            GlassBtn(Ic.Trash, 40.dp, tint = Red) { if (history.isNotEmpty()) confirmClear = true }
        }
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = dockSpace()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (searching) item {
                OutlinedTextField(
                    query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                    shape = RoundedCornerShape(18.dp), placeholder = { Text(tr("Search files...", "ফাইল খুঁজুন...")) }
                )
            }
            item {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "all" to tr("All", "সব") + " (${history.size})",
                        "in" to tr("Received", "পাওয়া") + " ($nIn)",
                        "out" to tr("Sent", "পাঠানো") + " ($nOut)"
                    ).forEach { (key, label) ->
                        val on = filter == key
                        val shape = RoundedCornerShape(50)
                        Text(
                            label, fontSize = 13.sp, maxLines = 1,
                            fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                            color = if (on) Color.White else muted(),
                            modifier = Modifier.bounceClick { filter = key }
                                .clip(shape)
                                .then(if (on) Modifier.background(grad(Blue1, Violet1)) else Modifier.background(MaterialTheme.colorScheme.surface).border(1.dp, MaterialTheme.colorScheme.outline, shape))
                                .padding(horizontal = 16.dp, vertical = 9.dp)
                        )
                    }
                }
            }
            item {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(VioletG)
                        .drawBehind { drawCircle(Color.White.copy(alpha = 0.10f), size.height * 0.9f, Offset(size.width * 0.95f, -size.height * 0.1f)) }
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(46.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
                        Icon(Ic.Clock, null, tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("${tr("Total Shared", "মোট শেয়ার")}: ${fmt(totalBytes)}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text(
                            tr("$thisMonth transfers this month", "এই মাসে $thisMonth টি ট্রান্সফার"),
                            color = Color.White.copy(alpha = 0.88f), fontSize = 12.sp
                        )
                    }
                }
            }
            item {
                Text(
                    tr(
                        "Received files are saved in the phone's Download/${Prefs.cleanFolder()} folder.",
                        "পাওয়া ফাইল ফোনের Download/${Prefs.cleanFolder()} ফোল্ডারে জমা হয়।"
                    ),
                    color = muted(), fontSize = 12.sp
                )
            }
            if (shown.isEmpty()) {
                item { EmptyState(Ic.Folder, tr("No transfers yet", "এখনো কোনো ট্রান্সফার নেই")) }
            }
            groups.forEach { (k, list) ->
                item(key = "g$k") {
                    val title = when (k) {
                        todayKey -> tr("Today", "আজ") + " (${list.size})"
                        yesterdayKey -> tr("Yesterday", "গতকাল")
                        else -> java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault()).format(java.util.Date(list.first().time))
                    }
                    Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = muted(), modifier = Modifier.padding(top = 6.dp, start = 4.dp))
                }
                items(list) { h -> HistoryRow(h, todayKey, yesterdayKey, ::dayKey) }
            }
        }
    }
}

// ---------- SETTINGS ----------

@Composable
private fun SettingsGroup(title: String, delayMs: Int, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().appear(delayMs)) {
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = muted(), modifier = Modifier.padding(start = 8.dp, bottom = 8.dp))
        Column(Modifier.fillMaxWidth().glass(24.dp).padding(vertical = 4.dp)) { content() }
    }
}

@Composable
private fun SettingRow(
    icon: ImageVector, tint: Color, title: String, value: String = "", chevron: Boolean = true,
    onClick: (() -> Unit)? = null, trailing: (@Composable () -> Unit)? = null
) {
    Row(
        Modifier.fillMaxWidth().let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SoftTile(icon, tint, 38.dp)
        Spacer(Modifier.width(12.dp))
        Text(title, Modifier.weight(1f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        if (value.isNotEmpty()) {
            Text(value, fontSize = 12.sp, color = muted(), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 150.dp))
            Spacer(Modifier.width(6.dp))
        }
        if (trailing != null) trailing()
        else if (chevron) Icon(Ic.Chevron, null, tint = muted(), modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun RowDivider() {
    Box(Modifier.fillMaxWidth().padding(start = 64.dp).height(1.dp).background(MaterialTheme.colorScheme.outline))
}

@Composable
private fun TextDialog(
    title: String, initial: String, number: Boolean, valid: (String) -> Boolean,
    onSave: (String) -> Unit, onClose: () -> Unit
) {
    var v by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                v, { v = if (number) it.filter { c -> c.isDigit() }.take(5) else it.take(40) },
                singleLine = true, isError = !valid(v), shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Text)
            )
        },
        confirmButton = { TextButton(enabled = valid(v), onClick = { onSave(v); onClose() }) { Text(tr("Save", "সেভ")) } },
        dismissButton = { TextButton(onClick = onClose) { Text(tr("Cancel", "বাতিল")) } }
    )
}

@Composable
private fun SettingsScreen(onBack: () -> Unit, go: (String) -> Unit) {
    BackHandler(onBack = onBack)
    val ctx = LocalContext.current
    var dialog by remember { mutableStateOf("") }
    var cache by remember { mutableStateOf(ctx.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }) }
    val stat = remember { android.os.StatFs(android.os.Environment.getExternalStorageDirectory().path) }
    val total = stat.totalBytes
    val used = total - stat.availableBytes
    val version = remember {
        try {
            ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: ""
        } catch (_: Exception) {
            ""
        }
    }
    val themeName = when (Prefs.theme) {
        "dark" -> tr("Dark", "ডার্ক")
        "light" -> tr("Light", "লাইট")
        else -> tr("System", "সিস্টেম")
    }
    val pinName = when (Prefs.pinMode) {
        "random6" -> tr("Random 6", "র‍্যান্ডম ৬")
        "fixed" -> tr("My own", "নিজের")
        else -> tr("Random 4", "র‍্যান্ডম ৪")
    }

    when (dialog) {
        "name" -> TextDialog(tr("Device name", "ডিভাইসের নাম"), deviceLabel(), false, { it.isNotBlank() }, { Prefs.setDeviceName(ctx, it) }) { dialog = "" }
        "folder" -> TextDialog(tr("Save folder (inside Download)", "সেভ ফোল্ডার (Download-এর ভিতরে)"), Prefs.folder, false, { it.isNotBlank() }, { Prefs.setFolder(ctx, it) }) { dialog = "" }
        "port" -> TextDialog(tr("Port (1024 – 65000)", "পোর্ট (১০২৪ – ৬৫০০০)"), Prefs.port.toString(), true, { (it.toIntOrNull() ?: 0) in 1024..65000 }, { Prefs.setPort(ctx, it.toInt()) }) { dialog = "" }
        "pin" -> {
            var fixed by remember { mutableStateOf(Prefs.fixedPin) }
            AlertDialog(
                onDismissRequest = { dialog = "" },
                title = { Text(tr("PIN", "পিন")) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ChoiceRow(
                            listOf("random4" to tr("Random 4", "র‍্যান্ডম ৪"), "random6" to tr("Random 6", "র‍্যান্ডম ৬"), "fixed" to tr("My own", "নিজের")),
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
                                singleLine = true, shape = RoundedCornerShape(14.dp), isError = fixed.length < 4,
                                label = { Text(tr("4–8 digits", "৪–৮ সংখ্যা")) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                            )
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { dialog = "" }) { Text(tr("Done", "ঠিক আছে")) } }
            )
        }
        "help" -> AlertDialog(
            onDismissRequest = { dialog = "" },
            title = { Text(tr("Help & FAQ", "সাহায্য ও FAQ")) },
            text = {
                Text(
                    tr(
                        "Phone to phone: Receive > show QR; on the other phone Send > pick files > scan.\n\nPC: Receive > open the address in a browser and enter the PIN.\n\nBoth devices must be on the same Wi-Fi/hotspot. If a transfer fails, check that network first.",
                        "ফোন থেকে ফোন: গ্রহণ > QR দেখান; অন্য ফোনে পাঠান > ফাইল বাছুন > স্ক্যান।\n\nপিসি: গ্রহণ > ব্রাউজারে ঠিকানা খুলে পিন দিন।\n\nদুই ডিভাইস একই Wi-Fi/হটস্পটে থাকতে হবে। ট্রান্সফার ব্যর্থ হলে আগে নেটওয়ার্ক দেখুন।"
                    ),
                    fontSize = 14.sp, lineHeight = 20.sp
                )
            },
            confirmButton = { TextButton(onClick = { dialog = "" }) { Text(tr("Close", "বন্ধ")) } }
        )
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(tr("Settings", "সেটিংস"), tr("Manage app preferences and device storage", "অ্যাপের পছন্দ ও স্টোরেজ ম্যানেজ করুন"), onBack) {
            GlassBtn(Ic.Help, 40.dp) { dialog = "help" }
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = dockSpace()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // profile card
            Box(Modifier.fillMaxWidth().appear(0).glass(26.dp)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(60.dp).clip(CircleShape).background(BlueG), contentAlignment = Alignment.Center) {
                        Text("HM", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("HM User", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${tr("Device Name", "ডিভাইসের নাম")}: ${deviceLabel()}",
                                fontSize = 12.sp, color = muted(), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)
                            )
                            Text(
                                " (${tr("Edit", "বদলান")})", fontSize = 12.sp, color = Blue1, fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { dialog = "name" }
                            )
                        }
                    }
                }
                Text(
                    "Pro Version", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 12.dp)
                        .clip(RoundedCornerShape(50)).background(AmberG).padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            SettingsGroup(tr("General Preferences", "সাধারণ পছন্দ"), 40) {
                SettingRow(Ic.Globe, Blue1, tr("Language", "ভাষা"), if (Lang.code == "en") "English" else "বাংলা", onClick = {
                    Lang.set(ctx, if (Lang.code == "en") "bn" else "en")
                })
                RowDivider()
                SettingRow(Ic.Folder, Amber1, tr("Storage Destination", "সেভ ফোল্ডার"), "Download/${Prefs.cleanFolder()}", onClick = { dialog = "folder" })
                RowDivider()
                SettingRow(
                    Ic.Clock, Green1, tr("Auto-Stop When Idle", "অলস থাকলে অটো-স্টপ"),
                    if (Prefs.idleMin > 0) "${Prefs.idleMin} min" else "",
                    onClick = {
                        val next = when (Prefs.idleMin) { 0 -> 30; 15 -> 30; 30 -> 60; 60 -> 120; else -> 15 }
                        Prefs.setIdle(ctx, next)
                    },
                    trailing = { HmSwitch(Prefs.idleMin > 0, Green1) { Prefs.setIdle(ctx, if (it) 30 else 0) } }
                )
                RowDivider()
                SettingRow(
                    Ic.Sun, Violet1, tr("Dark Mode", "ডার্ক মোড"), themeName,
                    onClick = {
                        Prefs.setTheme(ctx, when (Prefs.theme) { "system" -> "light"; "light" -> "dark"; else -> "system" })
                    },
                    trailing = { HmSwitch(Prefs.theme == "dark", Violet1) { Prefs.setTheme(ctx, if (it) "dark" else "light") } }
                )
            }

            SettingsGroup(tr("Network & Security", "নেটওয়ার্ক ও নিরাপত্তা"), 100) {
                SettingRow(Ic.Wifi, Blue1, tr("Server Port", "সার্ভার পোর্ট"), Prefs.port.toString(), onClick = { dialog = "port" })
                RowDivider()
                SettingRow(Ic.Lock, Amber1, tr("PIN", "পিন"), pinName, onClick = { dialog = "pin" })
                RowDivider()
                SettingRow(
                    Ic.Shield, Green1, tr("Receive Confirmation", "গ্রহণের আগে অনুমতি"), "",
                    onClick = null,
                    trailing = {
                        HmSwitch(Prefs.confirm, Green1) {
                            Prefs.setConfirm(ctx, it)
                            if (!it) Toast.makeText(
                                ctx, tr("Anyone with the PIN can now connect without asking", "এখন PIN জানা যে কেউ জিজ্ঞাসা ছাড়াই যুক্ত হতে পারবে"),
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                )
                RowDivider()
                SettingRow(Ic.Broom, Red, tr("Clear Cache", "ক্যাশ মুছুন"), fmt(cache), onClick = {
                    if (ShareState.running.value) {
                        Toast.makeText(ctx, tr("Stop Receive first", "আগে গ্রহণ বন্ধ করুন"), Toast.LENGTH_SHORT).show()
                    } else {
                        ctx.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                        cache = 0L
                    }
                })
            }

            SettingsGroup(tr("About & Support", "পরিচিতি ও সাহায্য"), 160) {
                SettingRow(Ic.Help, Blue1, tr("Help & FAQ", "সাহায্য ও FAQ"), onClick = { dialog = "help" })
                RowDivider()
                SettingRow(Ic.Info, Violet1, tr("Notifications", "নোটিফিকেশন"), tr("Phone settings", "ফোনের সেটিংস"), onClick = {
                    ctx.startActivity(
                        Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                    )
                })
                RowDivider()
                SettingRow(Ic.Check, Green1, tr("Version", "ভার্সন"), if (version.isNotEmpty()) "v$version" else "", chevron = false)
            }

            // storage status
            Column(Modifier.fillMaxWidth().appear(220).glass(24.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${tr("Storage", "স্টোরেজ")}: ${gb(used)} ${tr("of", "/")} ${gb(total)} ${tr("used", "ব্যবহৃত")}",
                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f)
                    )
                    Text(
                        tr("Manage Storage", "ম্যানেজ"), color = Amber2, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                        modifier = Modifier.clip(RoundedCornerShape(50)).clickable { go("files") }.padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
                Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.outline)) {
                    Box(Modifier.fillMaxWidth((used.toFloat() / total.coerceAtLeast(1)).coerceIn(0.02f, 1f)).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(AmberG))
                }
            }
            Text(
                tr("Saved automatically. Port, PIN and confirmation apply the next time you start Receive.", "নিজে থেকেই সেভ হয়। পোর্ট, পিন ও অনুমতির পরিবর্তন পরের বার গ্রহণ চালু করলে কার্যকর হবে।"),
                color = muted(), fontSize = 12.sp, modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
    }
}
