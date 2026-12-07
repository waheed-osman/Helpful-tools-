package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import android.util.Patterns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.BarcodeScan
import com.example.data.model.ScanKind
import com.example.data.model.UiState
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.util.concurrent.Executors

private enum class ScannerTab(val label: String) {
  SCAN("مسح باركود"),
  GENERATE("إنشاء QR"),
}

@Composable
fun ScannerScreen(
  scansState: UiState<List<BarcodeScan>>,
  onSaveScan: (String, String, ScanKind) -> Unit,
  onDeleteScan: (String) -> Unit,
  onCreateTaskFromScan: (String) -> Unit,
  onNotify: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current

  var activeTab by remember { mutableStateOf(ScannerTab.SCAN) }
  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    )
  }
  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasCameraPermission = granted
    }

  var detectedValue by remember { mutableStateOf<String?>(null) }
  var detectedFormat by remember { mutableStateOf("QR_CODE") }
  var detectedKind by remember { mutableStateOf(ScanKind.TEXT) }
  var torchEnabled by remember { mutableStateOf(false) }

  var qrInput by remember { mutableStateOf("") }
  val generatedQrBitmap: ImageBitmap? =
    remember(qrInput) {
      if (qrInput.isBlank()) null else generateQrBitmap(qrInput.trim(), 512)
    }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          ScannerTab.entries.forEachIndexed { idx, tab ->
            SegmentedButton(
              selected = activeTab == tab,
              onClick = { activeTab = tab },
              shape = SegmentedButtonDefaults.itemShape(idx, ScannerTab.entries.size),
              icon = {
                Icon(
                  imageVector =
                    if (tab == ScannerTab.SCAN) Icons.Rounded.QrCodeScanner
                    else Icons.Rounded.QrCode2,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
              },
            ) {
              Text(tab.label)
            }
          }
        }
      }

      if (activeTab == ScannerTab.SCAN) {
        item {
          if (!hasCameraPermission) {
            Card(
              shape = RoundedCornerShape(24.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.CameraAlt,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(48.dp),
                )
                Text(
                  text = "إذن الكاميرا مطلوب لمسح الباركود",
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = "وجّه الكاميرا نحو أي رمز QR أو باركود منتج لقراءته فوراً وحفظه.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                  onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                  modifier = Modifier.testTag("request_camera_permission_button"),
                ) {
                  Text("منح إذن الكاميرا")
                }
              }
            }
          } else {
            CameraBarcodePreviewCard(
              torchEnabled = torchEnabled,
              onToggleTorch = { torchEnabled = !torchEnabled },
              onBarcodeDetected = { raw, format, kind ->
                if (raw != detectedValue) {
                  detectedValue = raw
                  detectedFormat = format
                  detectedKind = kind
                }
              },
            )
          }
        }

        if (detectedValue != null) {
          val value = detectedValue ?: ""
          item {
            Card(
              shape = RoundedCornerShape(22.dp),
              colors =
                CardDefaults.cardColors(
                  containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
              modifier = Modifier.fillMaxWidth().testTag("detected_barcode_card"),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "تمت قراءة الرمز (${detectedKind.labelAr})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
                  ) {
                    Text(
                      text = detectedFormat,
                      style = MaterialTheme.typography.labelSmall,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                  }
                }

                Text(
                  text = value,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  FilledTonalButton(
                    onClick = {
                      clipboard.setText(AnnotatedString(value))
                      onNotify("تم نسخ المحتوى")
                    },
                    modifier = Modifier.weight(1f),
                  ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("نسخ")
                  }
                  FilledTonalButton(
                    onClick = { onSaveScan(value, detectedFormat, detectedKind) },
                    modifier = Modifier.weight(1f),
                  ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("حفظ")
                  }
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  if (isSafeHttpUrl(value)) {
                    Button(
                      onClick = {
                        runCatching {
                          context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(value)))
                        }.onFailure { onNotify("تعذر فتح الرابط") }
                      },
                      modifier = Modifier.weight(1f),
                    ) {
                      Icon(
                        Icons.Rounded.OpenInBrowser,
                        contentDescription = null,
                        Modifier.size(16.dp),
                      )
                      Spacer(Modifier.size(4.dp))
                      Text("فتح الرابط")
                    }
                  }
                  OutlinedButton(
                    onClick = { onCreateTaskFromScan(value) },
                    modifier = Modifier.weight(1f),
                  ) {
                    Icon(Icons.Rounded.TaskAlt, contentDescription = null, Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("تحويل لمهمة")
                  }
                }
              }
            }
          }
        }
      } else {
        item {
          Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(18.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Text(
                text = "إنشاء رمز QR فوري",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxWidth(),
              )
              OutlinedTextField(
                value = qrInput,
                onValueChange = { if (it.length <= 500) qrInput = it },
                label = { Text("أدخل رابطاً أو نصاً أو رقم هاتف") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth().testTag("qr_generator_input"),
              )
              if (generatedQrBitmap != null) {
                Surface(
                  color = Color.White,
                  shape = RoundedCornerShape(20.dp),
                  tonalElevation = 2.dp,
                ) {
                  Image(
                    bitmap = generatedQrBitmap,
                    contentDescription = "رمز QR المنشأ",
                    modifier = Modifier.size(210.dp).padding(16.dp),
                  )
                }
                OutlinedButton(
                  onClick = {
                    val kind = detectKindFromText(qrInput.trim())
                    onSaveScan(qrInput.trim(), "QR_GENERATED", kind)
                  },
                ) {
                  Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, Modifier.size(18.dp))
                  Spacer(Modifier.size(6.dp))
                  Text("حفظ في سجل الباركود")
                }
              }
            }
          }
        }
      }

      item {
        Text(
          text = "سجل المسح المحفوظ",
          style = MaterialTheme.typography.titleMedium,
          modifier = Modifier.padding(top = 4.dp),
        )
      }

      when (scansState) {
        is UiState.Loading -> {
          item {
            Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
              CircularProgressIndicator()
            }
          }
        }
        is UiState.Error -> {
          item {
            Text(
              text = scansState.message,
              color = MaterialTheme.colorScheme.error,
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }
        is UiState.Success -> {
          val scans = scansState.data
          if (scans.isEmpty()) {
            item {
              Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = "لا توجد رموز محفوظة بعد. امسح أي باركود واضغط «حفظ» للاحتفاظ به هنا.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(16.dp),
                )
              }
            }
          } else {
            items(scans, key = { it.id }) { scan ->
              SavedScanCard(
                scan = scan,
                onCopy = {
                  clipboard.setText(AnnotatedString(scan.rawValue))
                  onNotify("تم نسخ المحتوى")
                },
                onDelete = { onDeleteScan(scan.id) },
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraBarcodePreviewCard(
  torchEnabled: Boolean,
  onToggleTorch: () -> Unit,
  onBarcodeDetected: (String, String, ScanKind) -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
  val scanner = remember { BarcodeScanning.getClient() }
  var boundCamera by remember { mutableStateOf<Camera?>(null) }

  DisposableEffect(torchEnabled, boundCamera) {
    boundCamera?.cameraControl?.enableTorch(torchEnabled)
    onDispose {}
  }

  DisposableEffect(Unit) {
    onDispose {
      scanner.close()
      cameraExecutor.shutdown()
    }
  }

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .height(290.dp)
      .clip(RoundedCornerShape(24.dp))
      .background(Color.Black)
  ) {
    AndroidView(
      factory = { ctx ->
        val previewView = PreviewView(ctx)
        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
        cameraProviderFuture.addListener(
          {
            runCatching {
              val cameraProvider = cameraProviderFuture.get()
              val preview =
                Preview.Builder().build().also {
                  it.surfaceProvider = previewView.surfaceProvider
                }

              val analysis =
                ImageAnalysis.Builder()
                  .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                  .build()

              analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                val mediaImage = imageProxy.image
                if (mediaImage != null) {
                  val image =
                    InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                  scanner
                    .process(image)
                    .addOnSuccessListener { barcodes ->
                      val first = barcodes.firstOrNull()
                      val raw = first?.rawValue
                      if (!raw.isNullOrBlank()) {
                        onBarcodeDetected(
                          raw,
                          barcodeFormatLabel(first.format),
                          mapBarcodeKind(first, raw),
                        )
                      }
                    }
                    .addOnCompleteListener { imageProxy.close() }
                } else {
                  imageProxy.close()
                }
              }

              cameraProvider.unbindAll()
              boundCamera =
                cameraProvider.bindToLifecycle(
                  lifecycleOwner,
                  CameraSelector.DEFAULT_BACK_CAMERA,
                  preview,
                  analysis,
                )
            }.onFailure { err ->
              Log.e("BarcodeScanner", "Camera binding failed", err)
            }
          },
          ContextCompat.getMainExecutor(ctx),
        )
        previewView
      },
      modifier = Modifier.fillMaxSize(),
    )

    // Scanning Reticle Overlay
    Canvas(modifier = Modifier.fillMaxSize()) {
      val boxSize = size.minDimension * 0.56f
      val left = (size.width - boxSize) / 2f
      val top = (size.height - boxSize) / 2f
      val right = left + boxSize
      val bottom = top + boxSize
      val corner = 28.dp.toPx()
      val stroke = 4.dp.toPx()
      val accent = Color(0xFFF59E0B)

      // Top-left
      drawLine(accent, Offset(left, top), Offset(left + corner, top), stroke, StrokeCap.Round)
      drawLine(accent, Offset(left, top), Offset(left, top + corner), stroke, StrokeCap.Round)
      // Top-right
      drawLine(accent, Offset(right, top), Offset(right - corner, top), stroke, StrokeCap.Round)
      drawLine(accent, Offset(right, top), Offset(right, top + corner), stroke, StrokeCap.Round)
      // Bottom-left
      drawLine(accent, Offset(left, bottom), Offset(left + corner, bottom), stroke, StrokeCap.Round)
      drawLine(accent, Offset(left, bottom), Offset(left, bottom - corner), stroke, StrokeCap.Round)
      // Bottom-right
      drawLine(accent, Offset(right, bottom), Offset(right - corner, bottom), stroke, StrokeCap.Round)
      drawLine(accent, Offset(right, bottom), Offset(right, bottom - corner), stroke, StrokeCap.Round)
    }

    IconButton(
      onClick = onToggleTorch,
      modifier = Modifier
        .align(Alignment.TopEnd)
        .padding(12.dp)
        .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
        .minimumInteractiveComponentSize()
        .testTag("scanner_torch_button"),
    ) {
      Icon(
        imageVector =
          if (torchEnabled) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
        contentDescription = "تشغيل أو إطفاء فلاش الماسح",
        tint = if (torchEnabled) Color(0xFFFBBF24) else Color.White,
      )
    }
  }
}

@Composable
private fun SavedScanCard(
  scan: BarcodeScan,
  onCopy: () -> Unit,
  onDelete: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(6.dp),
          ) {
            Text(
              text = scan.kindEnum.labelAr,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
          Text(
            text = scan.formatLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Text(
          text = scan.rawValue,
          style = MaterialTheme.typography.bodyMedium,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      IconButton(onClick = onCopy, modifier = Modifier.minimumInteractiveComponentSize()) {
        Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ", modifier = Modifier.size(19.dp))
      }
      IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
        Icon(
          Icons.Rounded.DeleteOutline,
          contentDescription = "حذف",
          tint = MaterialTheme.colorScheme.error,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

private fun generateQrBitmap(content: String, sizePx: Int): ImageBitmap? =
  runCatching {
    val hints = mapOf(EncodeHintType.CHARACTER_SET to "UTF-8", EncodeHintType.MARGIN to 1)
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    for (x in 0 until sizePx) {
      for (y in 0 until sizePx) {
        bmp.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
      }
    }
    bmp.asImageBitmap()
  }.getOrNull()

private fun barcodeFormatLabel(format: Int): String =
  when (format) {
    Barcode.FORMAT_QR_CODE -> "QR_CODE"
    Barcode.FORMAT_EAN_13 -> "EAN_13"
    Barcode.FORMAT_EAN_8 -> "EAN_8"
    Barcode.FORMAT_UPC_A -> "UPC_A"
    Barcode.FORMAT_CODE_128 -> "CODE_128"
    Barcode.FORMAT_CODE_39 -> "CODE_39"
    Barcode.FORMAT_DATA_MATRIX -> "DATA_MATRIX"
    Barcode.FORMAT_PDF417 -> "PDF417"
    else -> "BARCODE"
  }

private fun mapBarcodeKind(barcode: Barcode, raw: String): ScanKind =
  when (barcode.valueType) {
    Barcode.TYPE_URL -> ScanKind.URL
    Barcode.TYPE_WIFI -> ScanKind.WIFI
    Barcode.TYPE_PHONE -> ScanKind.PHONE
    Barcode.TYPE_PRODUCT -> ScanKind.PRODUCT
    else -> detectKindFromText(raw)
  }

private fun detectKindFromText(raw: String): ScanKind =
  when {
    isSafeHttpUrl(raw) -> ScanKind.URL
    raw.startsWith("WIFI:", ignoreCase = true) -> ScanKind.WIFI
    raw.startsWith("tel:", ignoreCase = true) -> ScanKind.PHONE
    raw.all { it.isDigit() } && raw.length in 8..14 -> ScanKind.PRODUCT
    else -> ScanKind.TEXT
  }

private fun isSafeHttpUrl(value: String): Boolean =
  (value.startsWith("http://", ignoreCase = true) ||
    value.startsWith("https://", ignoreCase = true)) &&
    Patterns.WEB_URL.matcher(value).matches()
