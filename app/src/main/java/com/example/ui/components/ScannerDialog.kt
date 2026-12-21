package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.ScanLogEntry
import com.example.ui.theme.RacingBorder
import com.example.ui.theme.RacingCard
import com.example.ui.theme.RacingCard2
import com.example.ui.theme.RacingCyan
import com.example.ui.theme.RacingGreen
import com.example.ui.theme.RacingMuted
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RacingRed
import com.example.ui.theme.RacingText
import com.example.util.BarcodeDecoder
import com.example.util.fmtDT
import java.util.concurrent.Executors

@Composable
fun ScannerDialog(
    scanLog: List<ScanLogEntry>,
    onScanResult: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var lensFacing by remember { mutableStateOf(CameraSelector.LENS_FACING_BACK) }
    var torchOn by remember { mutableStateOf(false) }
    var zoomRatio by remember { mutableFloatStateOf(0f) }
    var continuous by remember { mutableStateOf(true) }
    var vibrateOn by remember { mutableStateOf(true) }
    var manualCode by remember { mutableStateOf("") }
    var statusText by remember { mutableStateOf("Arahkan garis oranye ke barcode produk") }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    var lastScanMs by remember { mutableLongStateOf(0L) }
    var lastScanCode by remember { mutableStateOf("") }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                val decoded = bmp?.let { BarcodeDecoder.decodeBitmap(it) }
                if (decoded != null) {
                    statusText = "Terbaca dari foto: $decoded"
                    triggerVibrate(context, vibrateOn)
                    onScanResult(decoded, "Foto")
                } else {
                    statusText = "Barcode tidak terdeteksi di foto tersebut."
                }
            } catch (_: Exception) {
                statusText = "Gagal membuka foto."
            }
        }
    }

    val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) {
        onDispose { analyzerExecutor.shutdown() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .clip(RoundedCornerShape(20.dp)),
            color = RacingCard,
            border = BorderStroke(1.dp, RacingBorder)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = RacingOrange)
                        Text("Scanner Barcode", style = MaterialTheme.typography.titleLarge, color = RacingText, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_scanner_button")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup Scanner", tint = RacingMuted)
                    }
                }

                // Camera viewport
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black)
                        .border(1.dp, RacingOrange.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (hasCameraPermission) {
                        AndroidView(
                            factory = { ctx ->
                                PreviewView(ctx).apply {
                                    scaleType = PreviewView.ScaleType.FILL_CENTER
                                }
                            },
                            update = { previewView ->
                                val providerFuture = ProcessCameraProvider.getInstance(context)
                                providerFuture.addListener({
                                    try {
                                        val provider = providerFuture.get()
                                        provider.unbindAll()
                                        val preview = Preview.Builder().build().also {
                                            it.setSurfaceProvider(previewView.surfaceProvider)
                                        }
                                        val selector = CameraSelector.Builder()
                                            .requireLensFacing(lensFacing)
                                            .build()
                                        val analysis = ImageAnalysis.Builder()
                                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                            .build()
                                        analysis.setAnalyzer(analyzerExecutor) { image ->
                                            try {
                                                val plane = image.planes[0]
                                                val buf = plane.buffer
                                                val bytes = ByteArray(buf.remaining())
                                                buf.get(bytes)
                                                val code = BarcodeDecoder.decodeLuma(
                                                    bytes, image.width, image.height, plane.rowStride
                                                )
                                                if (code != null) {
                                                    val now = System.currentTimeMillis()
                                                    if (code != lastScanCode || now - lastScanMs > 1800L) {
                                                        lastScanCode = code
                                                        lastScanMs = now
                                                        previewView.post {
                                                            statusText = "Terbaca: $code"
                                                            triggerVibrate(context, vibrateOn)
                                                            onScanResult(code, "Kamera")
                                                            if (!continuous) onDismiss()
                                                        }
                                                    }
                                                }
                                            } catch (_: Exception) {
                                            } finally {
                                                image.close()
                                            }
                                        }
                                        val cam = provider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
                                        cameraRef = cam
                                        cam.cameraControl.enableTorch(torchOn)
                                        cam.cameraControl.setLinearZoom(zoomRatio)
                                    } catch (_: Exception) {
                                        statusText = "Kamera tidak tersedia di perangkat ini."
                                    }
                                }, ContextCompat.getMainExecutor(context))
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        // Aim laser line
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.82f)
                                .height(2.dp)
                                .background(RacingOrange)
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text("Izin kamera diperlukan untuk scan barcode langsung.", color = RacingMuted, style = MaterialTheme.typography.bodySmall)
                            RacingButton(
                                text = "Izinkan Kamera",
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                modifier = Modifier.testTag("grant_camera_button")
                            )
                        }
                    }
                }

                Text(statusText, style = MaterialTheme.typography.labelMedium, color = RacingCyan)

                // Camera Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        torchOn = !torchOn
                        cameraRef?.cameraControl?.enableTorch(torchOn)
                    }) {
                        Icon(
                            if (torchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                            contentDescription = "Lampu Flash",
                            tint = if (torchOn) RacingOrange else RacingMuted
                        )
                    }
                    IconButton(onClick = {
                        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                            CameraSelector.LENS_FACING_FRONT
                        } else CameraSelector.LENS_FACING_BACK
                    }) {
                        Icon(Icons.Rounded.Cameraswitch, contentDescription = "Ganti Kamera", tint = RacingText)
                    }
                    Slider(
                        value = zoomRatio,
                        onValueChange = {
                            zoomRatio = it
                            cameraRef?.cameraControl?.setLinearZoom(it)
                        },
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(thumbColor = RacingOrange, activeTrackColor = RacingOrange)
                    )
                    RacingOutlineButton(
                        text = "Foto",
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        icon = { Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Kontinu", style = MaterialTheme.typography.labelMedium, color = RacingText)
                        Switch(checked = continuous, onCheckedChange = { continuous = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Getar", style = MaterialTheme.typography.labelMedium, color = RacingText)
                        Switch(checked = vibrateOn, onCheckedChange = { vibrateOn = it })
                    }
                }

                // Manual / USB input
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = manualCode,
                        onValueChange = { manualCode = it },
                        label = { Text("Input Manual / USB Scanner") },
                        singleLine = true,
                        colors = racingTextFieldColors(),
                        modifier = Modifier.weight(1f).testTag("manual_barcode_input")
                    )
                    RacingButton(
                        text = "Scan",
                        onClick = {
                            if (manualCode.isNotBlank()) {
                                onScanResult(manualCode.trim(), "Manual")
                                manualCode = ""
                            }
                        },
                        icon = { Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("submit_manual_barcode")
                    )
                }

                // Recent live scan feed
                if (scanLog.isNotEmpty()) {
                    Text("Riwayat Scan Terakhir", style = MaterialTheme.typography.labelSmall, color = RacingMuted)
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(RacingCard2)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(scanLog.take(15)) { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${entry.code} — ${entry.name}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (entry.found) RacingGreen else RacingRed,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(fmtDT(entry.timeIso).takeLast(5), style = MaterialTheme.typography.labelSmall, color = RacingMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun triggerVibrate(context: Context, enabled: Boolean) {
    if (!enabled) return
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator.vibrate(VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            val v = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(45L)
            }
        }
    } catch (_: Exception) {
    }
}
