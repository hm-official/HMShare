package com.hm.share

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.google.zxing.*
import com.google.zxing.common.HybridBinarizer
import java.util.concurrent.Executors

private fun decode(src: LuminanceSource): String? = try {
    MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(src))).text
} catch (_: Exception) {
    null
}

private fun decodeFrame(img: ImageProxy): String? {
    val p = img.planes[0]
    val data = ByteArray(p.rowStride * img.height)
    p.buffer.get(data, 0, minOf(data.size, p.buffer.remaining()))
    return decode(PlanarYUVLuminanceSource(data, p.rowStride, img.height, 0, 0, img.width, img.height, false))
}

@Composable
fun ScanScreen(onResult: (String) -> Unit, onClose: () -> Unit) {
    val activity = LocalContext.current as ComponentActivity
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(activity, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var torch by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf("") }
    var done by remember { mutableStateOf(false) }
    fun finish(text: String) {
        if (!done) { done = true; onResult(text) }
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val bmp = try {
                activity.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 2 })
                }
            } catch (_: Exception) { null }
            val text = bmp?.let {
                val px = IntArray(it.width * it.height)
                it.getPixels(px, 0, it.width, 0, 0, it.width, it.height)
                decode(RGBLuminanceSource(it.width, it.height, px))
            }
            if (text != null) finish(text) else msg = tr("No QR code found", "কোনো QR কোড পাওয়া যায়নি")
        }
    }
    LaunchedEffect(Unit) { if (!granted) ask.launch(Manifest.permission.CAMERA) }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            if (granted) {
                val executor = remember { Executors.newSingleThreadExecutor() }
                val view = remember { PreviewView(activity).apply { implementationMode = PreviewView.ImplementationMode.COMPATIBLE } }
                AndroidView({ view }, Modifier.fillMaxSize())
                DisposableEffect(Unit) {
                    val future = ProcessCameraProvider.getInstance(activity)
                    val main = ContextCompat.getMainExecutor(activity)
                    var closed = false
                    future.addListener({
                        if (!closed) try {
                            val provider = future.get()
                            val preview = Preview.Builder().build().also { it.setSurfaceProvider(view.surfaceProvider) }
                            val analysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
                            analysis.setAnalyzer(executor) { img ->
                                val text = decodeFrame(img)
                                img.close()
                                if (text != null) main.execute { finish(text) }
                            }
                            provider.unbindAll()
                            camera = provider.bindToLifecycle(activity, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
                        } catch (_: Exception) {
                            msg = tr("Camera could not start", "ক্যামেরা চালু করা যায়নি")
                        }
                    }, main)
                    onDispose {
                        closed = true
                        if (future.isDone) future.get().unbindAll()
                        executor.shutdown()
                    }
                }
            }
            Column(
                Modifier.fillMaxSize().systemBarsPadding().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onClose) { Text("←", color = Color.White) }
                    Text(tr("Scan QR Code", "QR কোড স্ক্যান"), color = Color.White)
                }
                Box(Modifier.size(260.dp).border(3.dp, Color(0xFF3AA8FF), RoundedCornerShape(20.dp)))
                Text(
                    msg.ifEmpty { tr("Place the QR code inside the frame", "QR কোডটি ফ্রেমের ভেতরে রাখুন") },
                    color = Color.White
                )
                if (!granted) Button(onClick = {
                    activity.startActivity(
                        android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                            .setData(android.net.Uri.fromParts("package", activity.packageName, null))
                    )
                    onClose()
                }) { Text(tr("Allow camera in settings", "সেটিংস থেকে ক্যামেরার অনুমতি দিন")) }
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Button(onClick = { gallery.launch("image/*") }) { Text(tr("Gallery", "গ্যালারি")) }
                    Button(onClick = { torch = !torch; camera?.cameraControl?.enableTorch(torch) }) {
                        Text(tr("Flashlight", "ফ্ল্যাশলাইট"))
                    }
                }
            }
        }
    }
}
