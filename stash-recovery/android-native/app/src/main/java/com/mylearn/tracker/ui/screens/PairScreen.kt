package com.mylearn.tracker.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.compose.ui.viewinterop.AndroidView
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.platform.SyncSecrets
import com.mylearn.tracker.state.SyncController
import com.mylearn.tracker.sync.OkHttpTransport
import com.mylearn.tracker.sync.SyncClient
import com.mylearn.tracker.sync.SyncError
import com.mylearn.tracker.sync.SyncErrorKind
import com.mylearn.tracker.ui.components.LocalAlerts
import com.mylearn.tracker.ui.components.ButtonKind
import com.mylearn.tracker.ui.components.Card
import com.mylearn.tracker.ui.components.TextInput
import com.mylearn.tracker.ui.components.TomoButton
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import kotlinx.coroutines.launch

@Composable
fun PairScreen() {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val alerts = LocalAlerts.current
    val scope = rememberCoroutineScope()
    var address by remember { mutableStateOf("") }
    var token by remember { mutableStateOf("") }
    var scanning by remember { mutableStateOf(true) }
    var cameraGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        cameraGranted = granted
        if (!granted) alerts.show("Camera permission needed", "Enter the address and token manually instead.")
    }
    var busy by remember { mutableStateOf(false) }

    fun pair(discardUnsent: Boolean) {
        if (address.trim().isEmpty() || token.trim().isEmpty()) {
            alerts.show("Pairing details missing", "Enter the desktop address and pairing token.")
            return
        }
        scope.launch {
            busy = true
            try {
                val url = AppGraph.write { db ->
                    SyncClient.pair(db, OkHttpTransport(), address, token, discardUnsent)
                    SyncClient.normalizeUrl(address)
                }
                SyncSecrets.save(context, url, token.trim())
                SyncController.run()
                navigator.back()
            } catch (e: SyncError) {
                if (e.kind == SyncErrorKind.UNSENT_CHANGES) {
                    alerts.confirm(
                        title = "Pair with another computer?",
                        message = e.message ?: "Unsent changes will be replaced.",
                        action = "Discard and pair",
                        destructive = true,
                        onConfirm = { pair(true) }
                    )
                } else {
                    alerts.show("Pairing failed", e.message ?: "Could not reach the desktop.")
                }
            } catch (e: Exception) {
                alerts.show("Pairing failed", e.message ?: "Could not reach the desktop.")
            } finally {
                busy = false
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Space.lg),
        verticalArrangement = Arrangement.spacedBy(Space.lg)
    ) {
        Text("Pair with your computer", style = Tomo.type.title, color = Tomo.colors.text)
        Text(
            "Scan the QR in Desktop Settings → Phone sync, or enter the address and token below.",
            color = Tomo.colors.muted
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            TomoButton("Scan QR", { scanning = true }, modifier = Modifier.weight(1f), kind = if (scanning) ButtonKind.PRIMARY else ButtonKind.SECONDARY)
            TomoButton("Type", { scanning = false }, modifier = Modifier.weight(1f), kind = if (!scanning) ButtonKind.PRIMARY else ButtonKind.SECONDARY)
        }
        if (scanning) {
            Card {
                if (!cameraGranted) {
                    Text("Camera access is needed to scan the desktop QR code.", color = Tomo.colors.muted)
                    TomoButton("Allow camera", { permission.launch(Manifest.permission.CAMERA) })
                } else {
                    QrScanner(
                        onCode = { code ->
                            val parsed = SyncClient.parsePairingCode(code)
                            if (parsed != null) {
                                address = parsed.first
                                token = parsed.second
                                scanning = false
                            }
                        }
                    )
                }
            }
        }
        Card {
            Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
                Text("Desktop address", style = Tomo.type.title, color = Tomo.colors.text)
                TextInput(address, { address = it }, "http://192.168.0.102:38427", label = "Desktop address")
                Text("Pairing token", style = Tomo.type.title, color = Tomo.colors.text)
                TextInput(token, { token = it }, "Pairing token", label = "Pairing token")
                TomoButton("Pair", { pair(false) }, enabled = !busy, busy = busy)
            }
        }
    }
}

@Composable
private fun QrScanner(onCode: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var seen by remember { mutableStateOf(false) }
    AndroidView(
        modifier = Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(Tomo.design.radius.card.dp)),
        factory = { ctx ->
            val view = PreviewView(ctx)
            val providerFuture = ProcessCameraProvider.getInstance(ctx)
            providerFuture.addListener({
                val provider = providerFuture.get()
                val preview = Preview.Builder().build().also { it.setSurfaceProvider(view.surfaceProvider) }
                val options = BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
                val scanner = BarcodeScanning.getClient(options)
                val analysis = ImageAnalysis.Builder().setTargetResolution(Size(1280, 720))
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
                analysis.setAnalyzer(ContextCompat.getMainExecutor(ctx)) { image ->
                    if (seen) {
                        image.close()
                        return@setAnalyzer
                    }
                    val media = image.image
                    if (media != null) {
                        val input = InputImage.fromMediaImage(media, image.imageInfo.rotationDegrees)
                        scanner.process(input).addOnSuccessListener { codes ->
                            val code = codes.firstOrNull()?.rawValue
                            if (!seen && !code.isNullOrEmpty()) {
                                seen = true
                                onCode(code)
                            }
                        }.addOnCompleteListener { image.close() }
                    } else {
                        image.close()
                    }
                }
                try {
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
                } catch (_: Exception) {
                    // The pairing screen still offers manual entry.
                }
            }, ContextCompat.getMainExecutor(ctx))
            view
        }
    )
}
