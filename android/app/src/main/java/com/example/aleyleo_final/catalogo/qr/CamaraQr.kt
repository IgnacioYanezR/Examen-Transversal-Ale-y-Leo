package com.example.aleyleo_final.catalogo.qr

import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.zxing.*
import com.google.zxing.common.HybridBinarizer
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun CamaraQr(modifier: Modifier, resultado: (String) -> Unit, error: () -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current
    val alResultado by rememberUpdatedState(resultado)
    val alError by rememberUpdatedState(error)
    val vista = remember(context) { PreviewView(context).apply { implementationMode = PreviewView.ImplementationMode.COMPATIBLE } }
    AndroidView(factory = { vista }, modifier = modifier)
    DisposableEffect(lifecycle, vista) {
        val executor = Executors.newSingleThreadExecutor()
        val main = ContextCompat.getMainExecutor(context)
        val activo = AtomicBoolean(true)
        val detectado = AtomicBoolean(false)
        val future = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        val preview = Preview.Builder().build().apply { setSurfaceProvider(vista.surfaceProvider) }
        val analysis = ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
        val reader = MultiFormatReader().apply { setHints(mapOf(DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE), DecodeHintType.TRY_HARDER to true)) }
        analysis.setAnalyzer(executor) { frame ->
            try {
                if (activo.get() && !detectado.get()) {
                    val plane = frame.planes[0]
                    val buffer = plane.buffer.duplicate()
                    val start = buffer.position()
                    val width = frame.width
                    val height = frame.height
                    val bytes = ByteArray(width * height)
                    for (y in 0 until height) for (x in 0 until width) {
                        bytes[y * width + x] = buffer.get(start + y * plane.rowStride + x * plane.pixelStride)
                    }
                    val source = PlanarYUVLuminanceSource(bytes, width, height, 0, 0, width, height, false)
                    val text = reader.decodeWithState(BinaryBitmap(HybridBinarizer(source))).text
                    if (detectado.compareAndSet(false, true)) main.execute { if (activo.get()) alResultado(text) }
                }
            } catch (_: ReaderException) {
                // Un fotograma sin QR es normal; continuar con el siguiente.
            } catch (_: Exception) {
                if (detectado.compareAndSet(false, true)) main.execute { if (activo.get()) alError() }
            } finally { reader.reset(); frame.close() }
        }
        future.addListener({
            if (activo.get()) {
                try {
                    val cameraProvider = future.get()
                    provider = cameraProvider
                    val selector = if (cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA
                    cameraProvider.bindToLifecycle(lifecycle, selector, preview, analysis)
                } catch (_: Exception) { if (activo.get()) alError() }
            }
        }, main)
        onDispose {
            activo.set(false)
            analysis.clearAnalyzer()
            provider?.unbind(preview, analysis)
            executor.shutdown()
        }
    }
}
