package com.mylearn.tracker.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.mylearn.tracker.AppGraph
import com.mylearn.tracker.state.SyncController
import com.mylearn.tracker.sync.OkHttpTransport
import com.mylearn.tracker.sync.SyncClient
import com.mylearn.tracker.sync.SyncError
import com.mylearn.tracker.sync.SyncErrorKind
import com.mylearn.tracker.ui.components.AlertButton
import com.mylearn.tracker.ui.components.ButtonKind
import com.mylearn.tracker.ui.components.Card
import com.mylearn.tracker.ui.components.ErrorText
import com.mylearn.tracker.ui.components.LocalAlerts
import com.mylearn.tracker.ui.components.TextInput
import com.mylearn.tracker.ui.components.TomoButton
import com.mylearn.tracker.ui.nav.LocalNavigator
import com.mylearn.tracker.ui.theme.Space
import com.mylearn.tracker.ui.theme.Tomo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * Pairs with the desktop (mobile/src/app/pair.tsx): scan the QR code from its Settings → Phone sync, or type the
 * address and token shown there. On success the first sync starts right away. The address and token are kept in
 * app_meta, as in the RN app, so a pairing survives the upgrade from it.
 */
@Composable
fun PairScreen() {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val alerts = LocalAlerts.current
    val scope = rememberCoroutineScope()
    val c = Tomo.colors
    var scanning by remember { mutableStateOf(false) }
    var url by remember { mutableStateOf("") }
    var token by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    // one scanned code at a time: the camera keeps reporting the same code while it is in view
    var handled by remember { mutableStateOf(false) }

    fun connect(u: String, t: String, discardUnsent: Boolean = false) {
        scope.launch {
            busy = true
            error = null
            try {
                AppGraph.write { db -> SyncClient.pair(db, OkHttpTransport(15_000), u, t, discardUnsent, label) }
                navigator.back()
                AppGraph.scope.launch { SyncController.run() } // first sync: brings the plans over
            } catch (e: CancellationException) {
                throw e
            } catch (e: SyncError) {
                if (e.kind == SyncErrorKind.UNSENT_CHANGES) {
                    alerts.show(
                        "Changes not sent yet",
                        "${e.message}\n\nSync with the previous computer first, or continue and discard them.",
                        listOf(
                            AlertButton("Cancel", cancel = true),
                            AlertButton("Discard and pair", destructive = true) { connect(u, t, true) }
                        )
                    )
                } else {
                    error = e.message ?: e.toString()
                }
                handled = false
            } catch (e: Exception) {
                error = e.message ?: e.toString()
                handled = false
            } finally {
                busy = false
            }
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            handled = false
            scanning = true
        } else {
            error = "Camera access was denied. Type the address and token instead."
        }
    }

    fun startScan() {
        error = null
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            permission.launch(Manifest.permission.CAMERA)
            return
        }
        handled = false
        scanning = true
    }

    Column(
        Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(Space.lg),
        verticalArrangement = Arrangement.spacedBy(Space.lg)
    ) {
        Text(
            "On your computer, open the Learning Tracker → Settings → Phone sync. Both devices must be on the same Wi-Fi.",
            color = c.muted
        )

        if (scanning) {
            Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                QrScanner(
                    Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(Tomo.design.radius.card.dp))
                ) { data ->
                    if (handled) return@QrScanner
                    val code = SyncClient.parsePairingCode(data)
                    if (code == null) {
                        error = "That QR code isn’t a Learning Tracker pairing code."
                        return@QrScanner
                    }
                    handled = true
                    scanning = false
                    url = code.first
                    token = code.second
                    connect(code.first, code.second)
                }
                TomoButton("Cancel scanning", { scanning = false }, kind = ButtonKind.SECONDARY)
            }
        } else {
            TomoButton("Scan the code on your computer", { startScan() }, busy = busy)
        }

        Card {
            Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
                Text("Or type it in", color = c.text, fontWeight = FontWeight.SemiBold)
                Field("Network name (optional)") {
                    TextInput(
                        label,
                        { label = it },
                        "Home or Office",
                        label = "Network name",
                        filled = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                    )
                }
                Field("Address") {
                    TextInput(
                        url,
                        { url = it },
                        "192.168.1.20:38427",
                        label = "Computer address",
                        filled = true,
                        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Uri)
                    )
                }
                Field("Token") {
                    TextInput(
                        token,
                        { token = it },
                        "Copied from Settings → Phone sync",
                        label = "Sync token",
                        filled = true,
                        secure = true,
                        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Password)
                    )
                }
                TomoButton(
                    "Connect",
                    { connect(url, token.trim()) },
                    enabled = url.isNotBlank() && token.isNotBlank(),
                    busy = busy
                )
            }
        }

        ErrorText(error)
    }
}

@Composable
private fun Field(title: String, input: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        Text(title, color = Tomo.colors.muted, fontSize = 13.sp)
        input()
    }
}

/** The back camera with a QR reader (expo-camera's CameraView with barcodeTypes ['qr']). Releases the camera when it leaves. */
@OptIn(ExperimentalGetImage::class)
@Composable
private fun QrScanner(modifier: Modifier, onCode: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latest by rememberUpdatedState(onCode)
    val scanner = remember {
        BarcodeScanning.getClient(BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build())
    }
    val previewView = remember { PreviewView(context) }

    DisposableEffect(lifecycleOwner) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val main = ContextCompat.getMainExecutor(context)
        var provider: ProcessCameraProvider? = null
        var disposed = false
        val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
        val analysis = ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
        analysis.setAnalyzer(main) { image ->
            val media = image.image
            if (disposed || media == null) {
                image.close()
                return@setAnalyzer
            }
            scanner.process(InputImage.fromMediaImage(media, image.imageInfo.rotationDegrees))
                .addOnSuccessListener { codes ->
                    val code = codes.firstOrNull()?.rawValue
                    if (!disposed && !code.isNullOrEmpty()) latest(code)
                }
                .addOnCompleteListener { image.close() }
        }
        providerFuture.addListener({
            if (disposed) return@addListener
            val p = providerFuture.get()
            provider = p
            try {
                p.unbindAll()
                p.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
            } catch (_: Exception) {
                // no usable camera: typing the address and token still works
            }
        }, main)
        onDispose {
            disposed = true
            analysis.clearAnalyzer()
            provider?.unbind(preview, analysis)
        }
    }
    DisposableEffect(Unit) { onDispose { scanner.close() } }

    AndroidView(factory = { previewView }, modifier = modifier)
}
