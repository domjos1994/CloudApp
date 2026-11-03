/*
 * Copyright (c) 2026 Dominic Joas
 * This file is part of the CloudApp-Project and licensed under the
 * General Public License V3.
 */

package de.domjos.cloudapp2.core.ui.views

import android.widget.Toast
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import de.domjos.cloudapp2.core.ui.R

@Composable
fun TakePictureView(
    modifier: Modifier = Modifier,
    onSuccess: (ByteArray) -> Unit,
    colorForeground: Color,
    colorBackground: Color
) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val future = remember { ProcessCameraProvider.getInstance(context) }

    // ImageCapture-Instanz speichern
    val imageCapture = remember { ImageCapture.Builder().build() }
    var toggleCapture by remember { mutableStateOf(false) }


    Column(modifier = modifier) {
        if(toggleCapture) {
            Row(modifier = Modifier.fillMaxWidth().height(300.dp)) {
                AndroidView(
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)

                        future.addListener({
                            val cameraProvider = future.get()
                            val preview = Preview.Builder().build()
                            val selector = CameraSelector.Builder()
                                .requireLensFacing(CameraSelector.LENS_FACING_BACK)
                                .build()

                            preview.surfaceProvider = previewView.surfaceProvider

                            try {
                                cameraProvider.unbindAll()
                                cameraProvider.bindToLifecycle(
                                    owner,
                                    selector,
                                    preview,
                                    imageCapture
                                )
                            } catch (_: Exception) {
                            }
                        }, ContextCompat.getMainExecutor(context))

                        previewView
                    }
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            IconButton(
                onClick = {
                    if(toggleCapture) {
                        imageCapture.takePicture(
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageCapturedCallback() {
                                override fun onCaptureSuccess(image: ImageProxy) {
                                    val buffer = image.planes[0].buffer
                                    val bytes = ByteArray(buffer.remaining())
                                    buffer.get(bytes)
                                    image.close()
                                    onSuccess(bytes)
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    Toast.makeText(context, exception.message, Toast.LENGTH_LONG).show()
                                }
                            }
                        )
                    }
                    toggleCapture = !toggleCapture
                },
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = colorForeground,
                    containerColor = colorBackground
                )
            ) {
                Icon(
                    painter = if(!toggleCapture) painterResource(R.drawable.baseline_image_24) else painterResource(R.drawable.baseline_save_24),
                    contentDescription = "Save"
                )
            }
        }
    }
}

@Composable
fun BarcodeScannerView(
    modifier: Modifier = Modifier,
    onSuccess: (String) -> Unit
) {

    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val future = remember { ProcessCameraProvider.getInstance(context) }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val previewView = PreviewView(ctx)

            future.addListener({
                val cameraProvider = future.get()
                val preview = Preview.Builder().build()
                val selector = CameraSelector.Builder()
                    .requireLensFacing(CameraSelector.LENS_FACING_BACK)
                    .build()

                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analysis.setAnalyzer(
                    ContextCompat.getMainExecutor(context),
                    BarcodeAnalyzer(onSuccess)
                )

                preview.surfaceProvider = previewView.surfaceProvider

                // Unbind old camera before binding a new one
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(owner, selector, preview, analysis)
            }, ContextCompat.getMainExecutor(context))

            previewView
        }
    )
}

class BarcodeAnalyzer(private val onSuccess: (String) -> Unit): ImageAnalysis.Analyzer {
    private val options = BarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
        .build()

    private val scanner = BarcodeScanning.getClient(options)

    @ExperimentalGetImage
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)

            scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    barcodes
                        .filter { it.rawValue != null }
                        .joinToString(",") { it.rawValue!! }
                        .takeIf { it.isNotEmpty() }
                        ?.let(onSuccess)
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        } else {
            imageProxy.close()
        }
    }

}