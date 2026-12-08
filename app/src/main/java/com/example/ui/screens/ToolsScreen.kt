package com.example.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.ExposureNeg1
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

enum class ActiveTool {
  FLASHLIGHT,
  COMPASS,
  TIMER,
  CONVERTER,
  CURRENCY,
  COUNTER,
}

@Composable
fun ToolsScreen(
  onNotify: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedTool by remember { mutableStateOf<ActiveTool?>(null) }

  if (selectedTool != null) {
    BackHandler { selectedTool = null }
  }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    when (selectedTool) {
      null -> {
        ToolsDashboard(
          onSelectTool = { selectedTool = it },
          onNotify = onNotify,
        )
      }
      ActiveTool.FLASHLIGHT -> {
        ToolWrapper(title = "الكشاف الذكي والإضاءة", onBack = { selectedTool = null }) {
          FlashlightToolView(onNotify = onNotify)
        }
      }
      ActiveTool.COMPASS -> {
        ToolWrapper(title = "البوصلة الرقمية", onBack = { selectedTool = null }) {
          CompassToolView()
        }
      }
      ActiveTool.TIMER -> {
        ToolWrapper(title = "مؤقت التركيز", onBack = { selectedTool = null }) {
          FocusTimerToolView(onNotify = onNotify)
        }
      }
      ActiveTool.CONVERTER -> {
        ToolWrapper(title = "محول الوحدات", onBack = { selectedTool = null }) {
          UnitConverterToolView()
        }
      }
      ActiveTool.CURRENCY -> {
        ToolWrapper(title = "محول العملات", onBack = { selectedTool = null }) {
          CurrencyConverterToolView()
        }
      }
      ActiveTool.COUNTER -> {
        ToolWrapper(title = "العداد اليومي", onBack = { selectedTool = null }) {
          TallyCounterToolView()
        }
      }
    }
  }
}

@Composable
private fun ToolsDashboard(
  onSelectTool: (ActiveTool) -> Unit,
  onNotify: (String) -> Unit,
) {
  val context = LocalContext.current
  var quickTorchOn by remember { mutableStateOf(false) }

  DisposableEffect(Unit) {
    onDispose {
      if (quickTorchOn) setHardwareTorch(context, false)
    }
  }

  LazyColumn(
    modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      // Quick Flashlight Hero Switch right on top
      val heroColor by
        animateColorAsState(
          targetValue =
            if (quickTorchOn) MaterialTheme.colorScheme.secondary
            else MaterialTheme.colorScheme.primary,
          label = "quick_torch_color",
        )
      Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = heroColor),
        modifier = Modifier
          .fillMaxWidth()
          .clickable {
            val next = !quickTorchOn
            val ok = setHardwareTorch(context, next)
            if (ok) {
              quickTorchOn = next
            } else {
              onNotify("لا يتوفر فلاش كاميرا، افتح الكشاف لاستخدام إضاءة الشاشة")
              onSelectTool(ActiveTool.FLASHLIGHT)
            }
          }
          .testTag("quick_flashlight_card"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(20.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = if (quickTorchOn) "الكشاف قيد التشغيل" else "الكشاف السريع",
              style = MaterialTheme.typography.titleLarge,
              color = Color.White,
            )
            Text(
              text = "اضغط للتبديل الفوري أو افتح وضع الطوارئ SOS",
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.85f),
            )
          }
          Box(
            modifier = Modifier
              .size(52.dp)
              .clip(CircleShape)
              .background(Color.White.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector =
                if (quickTorchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
              contentDescription = "تبديل الكشاف",
              tint = Color.White,
              modifier = Modifier.size(28.dp),
            )
          }
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        ToolTileCard(
          icon = Icons.Rounded.Highlight,
          title = "كشاف متقدم",
          subtitle = "SOS ومصباح شاشة",
          onClick = {
            if (quickTorchOn) {
              setHardwareTorch(context, false)
              quickTorchOn = false
            }
            onSelectTool(ActiveTool.FLASHLIGHT)
          },
          modifier = Modifier.weight(1f).testTag("tool_flashlight"),
        )
        ToolTileCard(
          icon = Icons.Rounded.Explore,
          title = "البوصلة",
          subtitle = "اتجاهات حية بالدرجات",
          onClick = { onSelectTool(ActiveTool.COMPASS) },
          modifier = Modifier.weight(1f).testTag("tool_compass"),
        )
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        ToolTileCard(
          icon = Icons.Rounded.Timer,
          title = "مؤقت التركيز",
          subtitle = "بومودورو ٢٥ دقيقة",
          onClick = { onSelectTool(ActiveTool.TIMER) },
          modifier = Modifier.weight(1f).testTag("tool_timer"),
        )
        ToolTileCard(
          icon = Icons.Rounded.Straighten,
          title = "محول الوحدات",
          subtitle = "طول، وزن، حرارة",
          onClick = { onSelectTool(ActiveTool.CONVERTER) },
          modifier = Modifier.weight(1f).testTag("tool_converter"),
        )
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        ToolTileCard(
          icon = Icons.Rounded.AttachMoney,
          title = "محول العملات",
          subtitle = "تحويل فوري وتعديل السعر",
          onClick = { onSelectTool(ActiveTool.CURRENCY) },
          modifier = Modifier.weight(1f).testTag("tool_currency"),
        )
        ToolTileCard(
          icon = Icons.Rounded.TouchApp,
          title = "العداد اليومي",
          subtitle = "عداد رقمي مع هدف يومي",
          onClick = { onSelectTool(ActiveTool.COUNTER) },
          modifier = Modifier.weight(1f).testTag("tool_counter"),
        )
      }
    }
  }
}

@Composable
private fun ToolTileCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
    modifier = modifier.clickable(onClick = onClick),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(24.dp),
        )
      }
      Text(text = title, style = MaterialTheme.typography.titleMedium)
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun ToolWrapper(
  title: String,
  onBack: () -> Unit,
  content: @Composable () -> Unit,
) {
  Column(
    modifier = Modifier.widthIn(max = 720.dp).fillMaxSize().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = "العودة للأدوات",
        )
      }
      Text(text = title, style = MaterialTheme.typography.headlineSmall)
    }
    content()
  }
}

@Composable
private fun FlashlightToolView(onNotify: (String) -> Unit) {
  val context = LocalContext.current
  var isOn by remember { mutableStateOf(false) }
  var strobeMode by remember { mutableStateOf(false) }
  var strobeSpeedMs by remember { mutableFloatStateOf(300f) }
  var screenLampOn by remember { mutableStateOf(false) }

  LaunchedEffect(isOn, strobeMode, strobeSpeedMs) {
    if (!isOn) {
      setHardwareTorch(context, false)
      return@LaunchedEffect
    }
    if (!strobeMode) {
      val ok = setHardwareTorch(context, true)
      if (!ok) {
        isOn = false
        screenLampOn = true
        onNotify("لا يتوفر فلاش في هذا الجهاز، تم تفعيل إضاءة الشاشة")
      }
    } else {
      var blink = true
      while (true) {
        if (!setHardwareTorch(context, blink)) break
        blink = !blink
        delay(strobeSpeedMs.toLong())
      }
    }
  }

  DisposableEffect(Unit) {
    onDispose { setHardwareTorch(context, false) }
  }

  if (screenLampOn) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .clip(RoundedCornerShape(24.dp))
        .background(Color(0xFFFFFBEB))
        .clickable { screenLampOn = false },
      contentAlignment = Alignment.Center,
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.Highlight, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(64.dp))
        Text("إضاءة الشاشة مفعلة", color = Color(0xFF1F2937), style = MaterialTheme.typography.titleMedium)
        Text("اضغط في أي مكان للإغلاق", color = Color(0xFF4B5563), style = MaterialTheme.typography.bodySmall)
      }
    }
  } else {
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
      Box(
        modifier = Modifier
          .size(164.dp)
          .clip(CircleShape)
          .background(
            if (isOn) Brush.radialGradient(listOf(Color(0xFFFBBF24), Color(0xFFD97706)))
            else Brush.radialGradient(
              listOf(
                MaterialTheme.colorScheme.surfaceVariant,
                MaterialTheme.colorScheme.surface,
              )
            )
          )
          .clickable { isOn = !isOn }
          .testTag("flashlight_power_button"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = if (isOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
          contentDescription = if (isOn) "إطفاء الكشاف" else "تشغيل الكشاف",
          tint = if (isOn) Color.White else MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(64.dp),
        )
      }

      Text(
        text = if (isOn) "الكشاف يعمل الآن" else "اضغط لتشغيل الكشاف",
        style = MaterialTheme.typography.titleMedium,
      )

      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("وضع الوميض السريع (SOS)", style = MaterialTheme.typography.titleSmall)
            Switch(checked = strobeMode, onCheckedChange = { strobeMode = it })
          }
          if (strobeMode) {
            Text(
              text = "سرعة الوميض: ${strobeSpeedMs.roundToInt()} مللي ثانية",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Slider(
              value = strobeSpeedMs,
              onValueChange = { strobeSpeedMs = it },
              valueRange = 120f..800f,
            )
          }
        }
      }

      FilledTonalButton(
        onClick = { screenLampOn = true },
        modifier = Modifier.fillMaxWidth(),
      ) {
        Icon(Icons.Rounded.Highlight, contentDescription = null)
        Spacer(Modifier.size(8.dp))
        Text("تشغيل مصباح الشاشة الكامل")
      }
    }
  }
}

@Composable
private fun CompassToolView() {
  val context = LocalContext.current
  val sensorManager = remember {
    context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
  }
  var azimuthDegrees by remember { mutableFloatStateOf(0f) }
  var hasSensor by remember { mutableStateOf(true) }

  DisposableEffect(sensorManager) {
    val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    val magSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    if (rotationSensor == null && (accelSensor == null || magSensor == null)) {
      hasSensor = false
      onDispose {}
    } else {
      val gravity = FloatArray(3)
      val geomagnetic = FloatArray(3)
      val rMatrix = FloatArray(9)
      val orientation = FloatArray(3)

      val listener =
        object : SensorEventListener {
          override fun onSensorChanged(event: SensorEvent) {
            when (event.sensor.type) {
              Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rMatrix, event.values)
                SensorManager.getOrientation(rMatrix, orientation)
                val deg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                azimuthDegrees = deg
              }
              Sensor.TYPE_ACCELEROMETER -> {
                System.arraycopy(event.values, 0, gravity, 0, 3)
                if (SensorManager.getRotationMatrix(rMatrix, null, gravity, geomagnetic)) {
                  SensorManager.getOrientation(rMatrix, orientation)
                  azimuthDegrees =
                    ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                }
              }
              Sensor.TYPE_MAGNETIC_FIELD -> {
                System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                if (SensorManager.getRotationMatrix(rMatrix, null, gravity, geomagnetic)) {
                  SensorManager.getOrientation(rMatrix, orientation)
                  azimuthDegrees =
                    ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                }
              }
            }
          }

          override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

      if (rotationSensor != null) {
        sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
      } else {
        sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
        sensorManager.registerListener(listener, magSensor, SensorManager.SENSOR_DELAY_UI)
      }
      onDispose { sensorManager.unregisterListener(listener) }
    }
  }

  Column(
    modifier = Modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    if (!hasSensor) {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = "هذا الجهاز لا يحتوي على مستشعر مغناطيسي للبوصلة.",
          style = MaterialTheme.typography.bodyMedium,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(24.dp),
        )
      }
    } else {
      val primaryColor = MaterialTheme.colorScheme.primary
      val secondaryColor = MaterialTheme.colorScheme.secondary
      val surfaceColor = MaterialTheme.colorScheme.surface

      Box(modifier = Modifier.size(240.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val radius = size.minDimension / 2f - 12.dp.toPx()
          val center = Offset(size.width / 2f, size.height / 2f)

          drawCircle(color = surfaceColor, radius = radius, center = center)
          drawCircle(
            color = primaryColor.copy(alpha = 0.25f),
            radius = radius,
            center = center,
            style = Stroke(width = 6.dp.toPx()),
          )

          // North needle rotated opposite to azimuth
          val angleRad = (-azimuthDegrees - 90f) * (PI / 180.0)
          val tipX = center.x + (radius * 0.72f) * cos(angleRad).toFloat()
          val tipY = center.y + (radius * 0.72f) * sin(angleRad).toFloat()
          val tailX = center.x - (radius * 0.45f) * cos(angleRad).toFloat()
          val tailY = center.y - (radius * 0.45f) * sin(angleRad).toFloat()

          drawLine(
            color = secondaryColor,
            start = center,
            end = Offset(tipX, tipY),
            strokeWidth = 8.dp.toPx(),
            cap = StrokeCap.Round,
          )
          drawLine(
            color = primaryColor.copy(alpha = 0.5f),
            start = center,
            end = Offset(tailX, tailY),
            strokeWidth = 6.dp.toPx(),
            cap = StrokeCap.Round,
          )
          drawCircle(color = primaryColor, radius = 10.dp.toPx(), center = center)
        }
      }

      Text(
        text = "${azimuthDegrees.roundToInt()}° ${arabicDirection(azimuthDegrees)}",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = "ضع الهاتف بشكل مسطح وبعيد عن المعادن للحصول على أدق قراءة",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun FocusTimerToolView(onNotify: (String) -> Unit) {
  val haptic = LocalHapticFeedback.current
  var totalSeconds by remember { mutableIntStateOf(25 * 60) }
  var remainingSeconds by remember { mutableIntStateOf(25 * 60) }
  var running by remember { mutableStateOf(false) }

  LaunchedEffect(running) {
    while (running && remainingSeconds > 0) {
      delay(1000L)
      remainingSeconds--
      if (remainingSeconds == 0) {
        running = false
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onNotify("انتهى وقت المؤقت! أحسنت")
      }
    }
  }

  val progress = if (totalSeconds == 0) 0f else remainingSeconds.toFloat() / totalSeconds.toFloat()
  val mins = remainingSeconds / 60
  val secs = remainingSeconds % 60
  val primary = MaterialTheme.colorScheme.primary
  val track = MaterialTheme.colorScheme.surfaceVariant

  Column(
    modifier = Modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(20.dp),
  ) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      val presets = listOf("تركيز 25 د" to 25 * 60, "استراحة 5 د" to 5 * 60, "مهمة 15 د" to 15 * 60, "دقيقة 1" to 60)
      items(presets) { (label, sec) ->
        FilterChip(
          selected = totalSeconds == sec,
          onClick = {
            running = false
            totalSeconds = sec
            remainingSeconds = sec
          },
          label = { Text(label) },
        )
      }
    }

    Box(modifier = Modifier.size(220.dp), contentAlignment = Alignment.Center) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val stroke = 12.dp.toPx()
        drawCircle(color = track, style = Stroke(width = stroke))
        drawArc(
          color = primary,
          startAngle = -90f,
          sweepAngle = 360f * progress,
          useCenter = false,
          style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
      }
      Text(
        text = String.format(Locale.US, "%02d:%02d", mins, secs),
        style = MaterialTheme.typography.displayLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      Button(
        onClick = { running = !running },
        modifier = Modifier.height(50.dp).testTag("timer_play_pause_button"),
      ) {
        Icon(
          imageVector = if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
          contentDescription = null,
        )
        Spacer(Modifier.size(6.dp))
        Text(if (running) "إيقاف مؤقت" else "بدء")
      }
      OutlinedButton(
        onClick = {
          running = false
          remainingSeconds = totalSeconds
        },
        modifier = Modifier.height(50.dp),
      ) {
        Icon(Icons.Rounded.Refresh, contentDescription = null)
        Spacer(Modifier.size(6.dp))
        Text("إعادة")
      }
    }
  }
}

private enum class UnitCategory(val label: String) {
  LENGTH("الطول"),
  WEIGHT("الوزن"),
  TEMP("الحرارة"),
}

@Composable
private fun UnitConverterToolView() {
  var category by remember { mutableStateOf(UnitCategory.LENGTH) }
  var inputText by remember { mutableStateOf("10") }
  val numeric = inputText.toDoubleOrNull() ?: 0.0

  Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      UnitCategory.entries.forEach { cat ->
        FilterChip(
          selected = category == cat,
          onClick = { category = cat },
          label = { Text(cat.label) },
        )
      }
    }

    OutlinedTextField(
      value = inputText,
      onValueChange = { if (it.length <= 12) inputText = it },
      label = {
        Text(
          when (category) {
            UnitCategory.LENGTH -> "القيمة بالمتر (m)"
            UnitCategory.WEIGHT -> "القيمة بالكيلوجرام (kg)"
            UnitCategory.TEMP -> "القيمة بالدرجة المئوية (°C)"
          }
        )
      },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )

    val conversions: List<Pair<String, String>> =
      when (category) {
        UnitCategory.LENGTH ->
          listOf(
            "كيلومتر (km)" to formatNum(numeric / 1000.0),
            "سنتيمتر (cm)" to formatNum(numeric * 100.0),
            "قدم (ft)" to formatNum(numeric * 3.28084),
            "ميل (mi)" to formatNum(numeric / 1609.344),
          )
        UnitCategory.WEIGHT ->
          listOf(
            "جرام (g)" to formatNum(numeric * 1000.0),
            "رطل (lb)" to formatNum(numeric * 2.20462),
            "أونصة (oz)" to formatNum(numeric * 35.274),
          )
        UnitCategory.TEMP ->
          listOf(
            "فهرنهايت (°F)" to formatNum(numeric * 9.0 / 5.0 + 32.0),
            "كلفن (K)" to formatNum(numeric + 273.15),
          )
      }

    conversions.forEach { (unit, value) ->
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(unit, style = MaterialTheme.typography.titleSmall)
          Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

@Composable
private fun TallyCounterToolView() {
  val haptic = LocalHapticFeedback.current
  var count by remember { mutableIntStateOf(0) }
  var goal by remember { mutableIntStateOf(33) }

  Column(
    modifier = Modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(20.dp),
  ) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      listOf(33, 100, 1000).forEach { target ->
        FilterChip(
          selected = goal == target,
          onClick = { goal = target },
          label = { Text("الهدف $target") },
        )
      }
    }

    Surface(
      shape = CircleShape,
      color = MaterialTheme.colorScheme.primaryContainer,
      modifier = Modifier
        .size(190.dp)
        .clickable {
          count++
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        .testTag("tally_increment_button"),
    ) {
      Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = "$count",
          style = MaterialTheme.typography.displayLarge,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = "من $goal",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
      }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      OutlinedButton(
        onClick = { if (count > 0) count-- },
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Icon(Icons.Rounded.ExposureNeg1, contentDescription = "إنقاص")
      }
      Button(
        onClick = {
          count++
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        },
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = null)
        Spacer(Modifier.size(4.dp))
        Text("إضافة")
      }
      OutlinedButton(
        onClick = { count = 0 },
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Icon(Icons.Rounded.Refresh, contentDescription = "تصفير")
      }
    }
  }
}

private fun setHardwareTorch(context: Context, enabled: Boolean): Boolean {
  return runCatching {
    val camManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    val torchCameraId =
      camManager.cameraIdList.firstOrNull { id ->
        camManager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) ==
          true
      }
    if (torchCameraId != null) {
      camManager.setTorchMode(torchCameraId, enabled)
      true
    } else {
      false
    }
  }.getOrDefault(false)
}

private fun arabicDirection(deg: Float): String =
  when {
    deg < 22.5f || deg >= 337.5f -> "شمال"
    deg < 67.5f -> "شمال شرق"
    deg < 112.5f -> "شرق"
    deg < 157.5f -> "جنوب شرق"
    deg < 202.5f -> "جنوب"
    deg < 247.5f -> "جنوب غرب"
    deg < 292.5f -> "غرب"
    else -> "شمال غرب"
  }

private fun formatNum(value: Double): String = String.format(Locale.US, "%.3f", value)
