package com.example.qround.ui.screens

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview as CameraPreview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.concurrent.futures.await
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.qround.data.ExtractedQr
import com.example.qround.data.QrExtractor
import com.example.qround.ui.theme.QRoundColors
import kotlinx.coroutines.runBlocking
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun QrScannerModal(
    onDismiss: () -> Unit,
    onQrDetected: (ExtractedQr) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val latestOnDetected by rememberUpdatedState(onQrDetected)

    var torchEnabled by remember { mutableStateOf(false) }
    var hasFlashUnit by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    val hasDetected = remember { AtomicBoolean(false) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }

    val previewView = remember(context) {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { boundCamera?.cameraControl?.enableTorch(false) }
            analysisExecutor.shutdownNow()
        }
    }

    LaunchedEffect(lifecycleOwner, previewView) {
        try {
            val cameraProvider = ProcessCameraProvider.getInstance(context).await()
            val preview = CameraPreview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
            }

            val imageAnalysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .apply {
                    setAnalyzer(analysisExecutor) { imageProxy ->
                        if (hasDetected.get()) {
                            imageProxy.close()
                            return@setAnalyzer
                        }

                        val rotationDegrees = imageProxy.imageInfo.rotationDegrees
                        val uprightBitmap = try {
                            val rawBitmap = imageProxy.toBitmap()
                            rotateBitmapIfNeeded(rawBitmap, rotationDegrees)
                        } finally {
                            imageProxy.close()
                        }

                        try {
                            val extracted = runBlocking {
                                QrExtractor.extractFirstForCamera(uprightBitmap)
                            }
                            if (extracted != null && hasDetected.compareAndSet(false, true)) {
                                mainExecutor.execute {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    latestOnDetected(extracted)
                                }
                            }
                        } finally {
                            if (!uprightBitmap.isRecycled) {
                                uprightBitmap.recycle()
                            }
                        }
                    }
                }

            cameraProvider.unbindAll()
            val camera = cameraProvider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                imageAnalysis
            )
            boundCamera = camera
            hasFlashUnit = camera.cameraInfo.hasFlashUnit()
            cameraError = null
        } catch (t: Throwable) {
            cameraError = t.localizedMessage ?: "Unable to start camera preview."
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            if (cameraError == null) {
                AndroidView(
                    factory = { previewView },
                    modifier = Modifier.fillMaxSize()
                )

                ScannerReticleOverlay(
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = QRoundColors.CardBackground,
                        border = BorderStroke(1.dp, QRoundColors.Border)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCodeScanner,
                                contentDescription = null,
                                tint = QRoundColors.PrimaryPurple,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Camera unavailable",
                                style = MaterialTheme.typography.titleLarge,
                                color = QRoundColors.PrimaryText
                            )
                            Text(
                                text = cameraError ?: "Could not open the rear camera.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = QRoundColors.SecondaryText,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onDismiss,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = QRoundColors.PrimaryPurple
                                ),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Close")
                            }
                        }
                    }
                }
            }


            Row(
                modifier = Modifier.fillMaxWidth().background(QRoundColors.PrimaryText)
                    .statusBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ScannerControlCircle(onDismiss, "Close scanner") {
                    Icon(Icons.Rounded.Close, null, tint = Color.White)
                }
                Text("Scan a code", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center, color = Color.White)
                if (hasFlashUnit) {
                    ScannerControlCircle(
                        onClick = {
                            val next = !torchEnabled
                            torchEnabled = next
                            boundCamera?.cameraControl?.enableTorch(next)
                        },
                        highlighted = torchEnabled,
                        contentDescription = if (torchEnabled) "Turn off flashlight" else "Turn on flashlight"
                    ) {
                        Icon(
                            imageVector = if (torchEnabled) {
                                Icons.Rounded.FlashlightOn
                            } else {
                                Icons.Rounded.FlashlightOff
                            },
                            contentDescription = if (torchEnabled) "Turn off flashlight" else "Turn on flashlight",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }
            }

            // Bottom helper caption
            if (cameraError == null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                ) {
                    Text(
                        text = "Center the QR in the frame to scan",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = QRoundColors.PrimaryText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ScannerControlCircle(
    onClick: () -> Unit,
    contentDescription: String,
    highlighted: Boolean = false,
    icon: @Composable () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (highlighted) {
            QRoundColors.PrimaryPurple.copy(alpha = 0.9f)
        } else {
            Color.White.copy(alpha = .12f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (highlighted) QRoundColors.LightPurple else Color.White.copy(alpha = 0.22f)
        )
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(48.dp)
                .semantics { this.contentDescription = contentDescription }
        ) {
            Box(contentAlignment = Alignment.Center) {
                icon()
            }
        }
    }
}

@Composable
private fun ScannerReticleOverlay(
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier.graphicsLayer {
            compositingStrategy = CompositingStrategy.Offscreen
        }
    ) {
        val frameSize = minOf(size.width, size.height) * 0.64f
        val left = (size.width - frameSize) / 2f
        val top = (size.height - frameSize) / 2f
        val right = left + frameSize
        val bottom = top + frameSize
        val cornerRadius = 28.dp.toPx()

        // Dimmed backdrop
        drawRect(color = QRoundColors.PrimaryText.copy(alpha = .75f))

        // Rounded square transparent cutout
        drawRoundRect(
            color = Color.Transparent,
            topLeft = Offset(left, top),
            size = Size(frameSize, frameSize),
            cornerRadius = CornerRadius(cornerRadius, cornerRadius),
            blendMode = BlendMode.Clear
        )

        // Subtle inner white border
        drawRoundRect(
            color = Color.White.copy(alpha = 0.25f),
            topLeft = Offset(left, top),
            size = Size(frameSize, frameSize),
            cornerRadius = CornerRadius(cornerRadius, cornerRadius),
            style = Stroke(width = 1.5.dp.toPx())
        )

        val bracketStroke = 4.dp.toPx()
        val leg = 26.dp.toPx()
        val bracketBrush = Brush.linearGradient(
            colors = listOf(Color.White, Color(0xFFC4B5FD)),
            start = Offset(left, top),
            end = Offset(right, bottom)
        )

        val cornersPath = Path().apply {
            // Top-left
            moveTo(left, top + leg + cornerRadius * 0.4f)
            lineTo(left, top + cornerRadius)
            addArc(
                Rect(left, top, left + cornerRadius * 2, top + cornerRadius * 2),
                180f,
                90f
            )
            lineTo(left + leg + cornerRadius * 0.4f, top)

            // Top-right
            moveTo(right - leg - cornerRadius * 0.4f, top)
            lineTo(right - cornerRadius, top)
            addArc(
                Rect(right - cornerRadius * 2, top, right, top + cornerRadius * 2),
                270f,
                90f
            )
            lineTo(right, top + leg + cornerRadius * 0.4f)

            // Bottom-right
            moveTo(right, bottom - leg - cornerRadius * 0.4f)
            lineTo(right, bottom - cornerRadius)
            addArc(
                Rect(right - cornerRadius * 2, bottom - cornerRadius * 2, right, bottom),
                0f,
                90f
            )
            lineTo(right - leg - cornerRadius * 0.4f, bottom)

            // Bottom-left
            moveTo(left + leg + cornerRadius * 0.4f, bottom)
            lineTo(left + cornerRadius, bottom)
            addArc(
                Rect(left, bottom - cornerRadius * 2, left + cornerRadius * 2, bottom),
                90f,
                90f
            )
            lineTo(left, bottom - leg - cornerRadius * 0.4f)
        }
        drawPath(
            path = cornersPath,
            brush = bracketBrush,
            style = Stroke(width = bracketStroke, cap = StrokeCap.Round)
        )
    }
}

private fun rotateBitmapIfNeeded(bitmap: Bitmap, rotationDegrees: Int): Bitmap {
    if (rotationDegrees % 360 == 0) return bitmap
    val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
    val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    if (rotated !== bitmap && !bitmap.isRecycled) {
        bitmap.recycle()
    }
    return rotated
}
