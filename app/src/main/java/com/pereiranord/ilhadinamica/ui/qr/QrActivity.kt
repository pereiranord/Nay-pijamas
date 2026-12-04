package com.pereiranord.ilhadinamica.ui.qr

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.pereiranord.ilhadinamica.R
import com.pereiranord.ilhadinamica.data.Prefs
import com.pereiranord.ilhadinamica.island.QrState
import com.pereiranord.ilhadinamica.ui.components.GhostButton
import com.pereiranord.ilhadinamica.ui.components.GlassPanel
import com.pereiranord.ilhadinamica.ui.components.PrimaryButton
import com.pereiranord.ilhadinamica.ui.theme.IlhaTheme
import com.pereiranord.ilhadinamica.ui.theme.LocalIlha
import com.pereiranord.ilhadinamica.util.AppLocale
import java.util.concurrent.Executors

/** QR code reader opened from an island gesture. Everything is decoded on the phone (ZXing); nothing is sent. */
class QrActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        Prefs.init(newBase)
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        QrState.scanning = true
        setContent { IlhaTheme { QrScreen(onClose = { finish() }) } }
    }

    override fun onDestroy() {
        QrState.scanning = false
        super.onDestroy()
    }
}

@Composable
private fun QrScreen(onClose: () -> Unit) {
    val ctx = LocalContext.current
    val c = LocalIlha.current
    var granted by remember { mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED) }
    var result by remember { mutableStateOf<String?>(null) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it; if (!it) onClose() }
    LaunchedEffect(Unit) { if (!granted) ask.launch(Manifest.permission.CAMERA) }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (granted && result == null) CameraPreview { result = it }
        // viewfinder
        Box(Modifier.align(Alignment.Center).size(250.dp).border(3.dp, c.accent, RoundedCornerShape(36.dp)))
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(18.dp)) {
            GlassPanel(Modifier.fillMaxWidth(), radius = 26.dp) {
                Column(Modifier.padding(18.dp)) {
                    val r = result
                    if (r == null) {
                        Text(stringResource(R.string.qr_point), style = MaterialTheme.typography.titleMedium, color = c.fg)
                        Spacer(Modifier.height(12.dp))
                        GhostButton(stringResource(R.string.close), Modifier.fillMaxWidth(), onClick = onClose)
                    } else {
                        Text(stringResource(R.string.qr_found), style = MaterialTheme.typography.labelLarge, color = c.accent)
                        Spacer(Modifier.height(6.dp))
                        Text(r, style = MaterialTheme.typography.bodyLarge, color = c.fg)
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GhostButton(stringResource(R.string.copy), Modifier.weight(1f)) {
                                ctx.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("QR", r))
                                Toast.makeText(ctx, R.string.copied, Toast.LENGTH_SHORT).show()
                            }
                            val isLink = r.startsWith("http://") || r.startsWith("https://") || r.startsWith("WIFI:").not() && r.contains("://")
                            if (isLink) PrimaryButton(stringResource(R.string.open), Modifier.weight(1f)) {
                                runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(r))) }
                            } else GhostButton(stringResource(R.string.qr_again), Modifier.weight(1f)) { result = null }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraPreview(onResult: (String) -> Unit) {
    val ctx = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val reader = remember {
        MultiFormatReader().apply {
            setHints(mapOf(DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE, BarcodeFormat.DATA_MATRIX, BarcodeFormat.EAN_13, BarcodeFormat.CODE_128), DecodeHintType.TRY_HARDER to true))
        }
    }
    DisposableEffect(Unit) { onDispose { executor.shutdown(); runCatching { ProcessCameraProvider.getInstance(ctx).get().unbindAll() } } }
    AndroidView(factory = { context ->
        val view = PreviewView(context)
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            val provider = future.get()
            val preview = Preview.Builder().build().also { it.surfaceProvider = view.surfaceProvider }
            val analysis = ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
            var done = false
            analysis.setAnalyzer(executor) { img ->
                img.use {
                    if (done) return@use
                    val plane = it.planes[0]
                    val buf = plane.buffer
                    val data = ByteArray(buf.remaining()).also { b -> buf.get(b) }
                    val src = PlanarYUVLuminanceSource(data, plane.rowStride, it.height, 0, 0, it.width, it.height, false)
                    val text = runCatching { reader.decodeWithState(BinaryBitmap(HybridBinarizer(src))).text }.getOrNull()
                    reader.reset()
                    if (text != null) { done = true; view.post { onResult(text) } }
                }
            }
            provider.unbindAll()
            provider.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
        }, ContextCompat.getMainExecutor(context))
        view
    }, modifier = Modifier.fillMaxSize())
}
