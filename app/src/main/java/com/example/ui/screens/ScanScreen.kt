package com.example.ui.screens

import android.Manifest
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.LanguageOption
import com.example.ui.ScanUiState
import com.example.ui.components.RiskSeverityLabel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun ScanScreen(
  uiState: ScanUiState,
  preferredLanguage: LanguageOption,
  onBitmapCaptured: (Bitmap) -> Unit,
  onTextEdited: (String) -> Unit,
  onLoadSampleScan: () -> Unit,
  onSaveLocalScan: () -> Unit,
  onRunAiDeepScan: (LanguageOption) -> Unit,
  onClearError: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val cameraPermission = rememberPermissionState(Manifest.permission.CAMERA)
  var explainLanguage by remember { mutableStateOf(preferredLanguage) }
  var torchEnabled by remember { mutableStateOf(false) }

  LaunchedEffect(preferredLanguage) {
    explainLanguage = preferredLanguage
  }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream)
        }
      }.getOrNull()?.let { bitmap ->
        onBitmapCaptured(bitmap)
      }
    }
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(bottom = 28.dp),
  ) {
    item {
      Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
        Text(
          text = "Scan Paper Agreement",
          style = MaterialTheme.typography.headlineMedium,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "Extracts text 100% locally on your phone with ML Kit OCR and runs an instant missing & unfair clause check.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }

    // CameraX Viewfinder or Permission Card
    item {
      Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
        if (cameraPermission.status.isGranted) {
          CameraDocumentViewfinder(
            torchEnabled = torchEnabled,
            onToggleTorch = { torchEnabled = !torchEnabled },
            onCaptureBitmap = onBitmapCaptured,
          )
        } else {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Column(modifier = Modifier.padding(18.dp)) {
              Text(
                text = "Camera access for paper scanning",
                style = MaterialTheme.typography.titleMedium,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "Grant camera permission to photograph physical stamp papers or rental agreements directly. OCR runs privately on-device.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(12.dp))
              Button(
                onClick = { cameraPermission.launchPermissionRequest() },
                shape = RoundedCornerShape(12.dp),
              ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Enable Camera Scanner")
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = {
              photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
            modifier = Modifier
              .weight(1f)
              .height(46.dp),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Upload Photo", maxLines = 1)
          }

          OutlinedButton(
            onClick = onLoadSampleScan,
            modifier = Modifier
              .weight(1f)
              .height(46.dp),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Sample Paper", maxLines = 1)
          }
        }
      }
    }

    // Captured Bitmap Preview + On-Device OCR Output
    if (uiState.isExtractingOcr || uiState.extractedText.isNotBlank() || uiState.capturedBitmap != null) {
      item {
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
          if (uiState.capturedBitmap != null) {
            Image(
              bitmap = uiState.capturedBitmap.asImageBitmap(),
              contentDescription = "Scanned agreement preview",
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(14.dp)),
            )
            Spacer(modifier = Modifier.height(12.dp))
          }

          if (uiState.isExtractingOcr) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.padding(vertical = 8.dp),
            ) {
              CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
              Text(
                text = "Extracting text locally on device…",
                style = MaterialTheme.typography.bodyMedium,
              )
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Extracted Agreement Text",
                style = MaterialTheme.typography.titleMedium,
              )
              if (uiState.detectedScript.isNotBlank()) {
                Text(
                  text = uiState.detectedCategory.title,
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
            if (uiState.detectedScript.isNotBlank()) {
              Text(
                text = uiState.detectedScript,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
              value = uiState.extractedText,
              onValueChange = onTextEdited,
              minLines = 6,
              maxLines = 12,
              label = { Text("OCR Text (editable before audit)") },
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(12.dp),
            )
          }
        }
      }
    }

    // Instant On-Device Risk Analysis Results
    if (uiState.instantLocalRisks.isNotEmpty()) {
      item {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
          Text(
            text = "Instant On-Device Risk Audit",
            style = MaterialTheme.typography.titleMedium,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Flagged locally without uploading your document.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(10.dp))
        }
      }

      items(uiState.instantLocalRisks, key = { it.id }) { finding ->
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 5.dp),
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            RiskSeverityLabel(severity = finding.severityEnum())
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = finding.clauseTitle,
              style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = finding.explanation,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Suggested fix: ${finding.suggestedFix}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }
    }

    // Save Offline or Run AI Deep Review + Multilingual Translation
    if (uiState.extractedText.isNotBlank() || uiState.capturedBitmap != null) {
      item {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
          Text(
            text = "Explain AI Review In",
            style = MaterialTheme.typography.labelLarge,
          )
          Spacer(modifier = Modifier.height(8.dp))
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(LanguageOption.entries, key = { "scan_${it.code}" }) { lang ->
              val selected = lang == explainLanguage
              Surface(
                onClick = { explainLanguage = lang },
                shape = RoundedCornerShape(10.dp),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                  1.dp,
                  if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                ),
              ) {
                Text(
                  text = "${lang.englishName} (${lang.nativeName})",
                  style = MaterialTheme.typography.labelMedium,
                  color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                )
              }
            }
          }

          if (uiState.scanError != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
              onClick = onClearError,
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.errorContainer,
            ) {
              Text(
                text = uiState.scanError,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(12.dp),
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = onSaveLocalScan,
              modifier = Modifier
                .weight(1f)
                .height(48.dp),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Save Offline", maxLines = 1)
            }

            Button(
              onClick = { onRunAiDeepScan(explainLanguage) },
              enabled = !uiState.isRunningAiAnalysis,
              modifier = Modifier
                .weight(1.3f)
                .height(48.dp),
              shape = RoundedCornerShape(12.dp),
            ) {
              if (uiState.isRunningAiAnalysis) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Analyzing…")
              } else {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("AI Deep Review", maxLines = 1)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CameraDocumentViewfinder(
  torchEnabled: Boolean,
  onToggleTorch: () -> Unit,
  onCaptureBitmap: (Bitmap) -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val previewView = remember { PreviewView(context) }
  var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
  var cameraControl by remember { mutableStateOf<androidx.camera.core.CameraControl?>(null) }

  LaunchedEffect(torchEnabled, cameraControl) {
    cameraControl?.enableTorch(torchEnabled)
  }

  DisposableEffect(lifecycleOwner) {
    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
    val executor = ContextCompat.getMainExecutor(context)
    val listener = Runnable {
      runCatching {
        val provider = cameraProviderFuture.get()
        val preview = Preview.Builder().build().apply {
          surfaceProvider = previewView.surfaceProvider
        }
        val capture = ImageCapture.Builder()
          .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
          .build()
        provider.unbindAll()
        val camera = provider.bindToLifecycle(
          lifecycleOwner,
          CameraSelector.DEFAULT_BACK_CAMERA,
          preview,
          capture,
        )
        imageCapture = capture
        cameraControl = camera.cameraControl
      }.onFailure { err ->
        Log.w("AgreeAIScan", "Camera bind failed: ${err.message}")
      }
    }
    cameraProviderFuture.addListener(listener, executor)
    onDispose {
      runCatching { cameraProviderFuture.get().unbindAll() }
    }
  }

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .height(270.dp)
      .clip(RoundedCornerShape(18.dp))
      .background(Color.Black),
  ) {
    AndroidView(
      factory = { previewView },
      modifier = Modifier.fillMaxSize(),
    )

    // Document corner alignment guides
    Canvas(modifier = Modifier.fillMaxSize()) {
      val pad = 28.dp.toPx()
      val corner = 24.dp.toPx()
      val w = size.width
      val h = size.height
      val stroke = 3.dp.toPx()
      val guideColor = Color.White.copy(alpha = 0.85f)

      // Top-left
      drawLine(guideColor, Offset(pad, pad), Offset(pad + corner, pad), stroke)
      drawLine(guideColor, Offset(pad, pad), Offset(pad, pad + corner), stroke)
      // Top-right
      drawLine(guideColor, Offset(w - pad, pad), Offset(w - pad - corner, pad), stroke)
      drawLine(guideColor, Offset(w - pad, pad), Offset(w - pad, pad + corner), stroke)
      // Bottom-left
      drawLine(guideColor, Offset(pad, h - pad), Offset(pad + corner, h - pad), stroke)
      drawLine(guideColor, Offset(pad, h - pad), Offset(pad, h - pad - corner), stroke)
      // Bottom-right
      drawLine(guideColor, Offset(w - pad, h - pad), Offset(w - pad - corner, h - pad), stroke)
      drawLine(guideColor, Offset(w - pad, h - pad), Offset(w - pad, h - pad - corner), stroke)
    }

    IconButton(
      onClick = onToggleTorch,
      modifier = Modifier
        .align(Alignment.TopEnd)
        .padding(10.dp)
        .background(Color.Black.copy(alpha = 0.45f), CircleShape),
    ) {
      Icon(
        imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
        contentDescription = "Toggle flash",
        tint = Color.White,
      )
    }

    Button(
      onClick = {
        val capture = imageCapture ?: return@Button
        capture.takePicture(
          ContextCompat.getMainExecutor(context),
          object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
              val bitmap = imageProxyToRotatedBitmap(image)
              image.close()
              if (bitmap != null) {
                onCaptureBitmap(bitmap)
              }
            }

            override fun onError(exception: ImageCaptureException) {
              Log.w("AgreeAIScan", "Capture error: ${exception.message}")
            }
          },
        )
      },
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(bottom = 14.dp)
        .height(44.dp),
      shape = RoundedCornerShape(22.dp),
    ) {
      Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(modifier = Modifier.width(8.dp))
      Text("Capture Paper")
    }
  }
}

private fun imageProxyToRotatedBitmap(image: ImageProxy): Bitmap? {
  val buffer = image.planes.firstOrNull()?.buffer ?: return null
  val bytes = ByteArray(buffer.remaining())
  buffer.get(bytes)
  val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
  val rotation = image.imageInfo.rotationDegrees
  if (rotation == 0) return decoded
  val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
  return Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
}
