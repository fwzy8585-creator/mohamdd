package com.example.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface as AndroidSurface
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.MiqatUiState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaScreen(
    state: MiqatUiState,
    onRequestGps: () -> Unit,
    onOpenCityPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    var azimuth by remember { mutableFloatStateOf(0f) }
    var hasSensor by remember { mutableStateOf(true) }
    var hasAlignedBuzz by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotationVector = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accel = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnet = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val displayManager = context.getSystemService(DisplayManager::class.java)

        if (rotationVector == null && (accel == null || magnet == null)) {
            hasSensor = false
            return@DisposableEffect onDispose {}
        }

        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        var hasGravity = false
        var hasGeomagnetic = false
        val rotationMatrix = FloatArray(9)
        val remappedMatrix = FloatArray(9)
        val orientation = FloatArray(3)

        fun updateAzimuth(rawDeg: Float) {
            val normalized = ((rawDeg % 360f) + 360f) % 360f
            val delta = ((normalized - azimuth + 540f) % 360f) - 180f
            azimuth = ((azimuth + delta * 0.22f) + 360f) % 360f
        }

        fun remapForDisplay(r: FloatArray): FloatArray {
            val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: AndroidSurface.ROTATION_0
            return when (rotation) {
                AndroidSurface.ROTATION_90 -> {
                    SensorManager.remapCoordinateSystem(r, SensorManager.AXIS_Y, SensorManager.AXIS_MINUS_X, remappedMatrix)
                    remappedMatrix
                }
                AndroidSurface.ROTATION_180 -> {
                    SensorManager.remapCoordinateSystem(r, SensorManager.AXIS_MINUS_X, SensorManager.AXIS_MINUS_Y, remappedMatrix)
                    remappedMatrix
                }
                AndroidSurface.ROTATION_270 -> {
                    SensorManager.remapCoordinateSystem(r, SensorManager.AXIS_MINUS_Y, SensorManager.AXIS_X, remappedMatrix)
                    remappedMatrix
                }
                else -> r
            }
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        val mapped = remapForDisplay(rotationMatrix)
                        SensorManager.getOrientation(mapped, orientation)
                        updateAzimuth(Math.toDegrees(orientation[0].toDouble()).toFloat())
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, gravity, 0, 3)
                        hasGravity = true
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                        hasGeomagnetic = true
                    }
                }
                if (rotationVector == null && hasGravity && hasGeomagnetic) {
                    if (SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                        val mapped = remapForDisplay(rotationMatrix)
                        SensorManager.getOrientation(mapped, orientation)
                        updateAzimuth(Math.toDegrees(orientation[0].toDouble()).toFloat())
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        if (rotationVector != null) {
            sensorManager.registerListener(listener, rotationVector, SensorManager.SENSOR_DELAY_UI)
        } else {
            accel?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
            magnet?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        }

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    val qiblaBearing = state.qiblaBearing.toFloat()
    val angleDiff = abs(((qiblaBearing - azimuth + 540f) % 360f) - 180f)
    val isAligned = hasSensor && angleDiff <= 6f

    LaunchedEffect(isAligned) {
        if (isAligned && !hasAlignedBuzz) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            hasAlignedBuzz = true
        } else if (!isAligned) {
            hasAlignedBuzz = false
        }
    }

    val smoothHeading by animateFloatAsState(
        targetValue = if (hasSensor) -azimuth else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "compass_rose_heading"
    )
    val statusBg by animateColorAsState(
        if (isAligned) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceVariant,
        label = "qibla_status_bg"
    )

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item(key = "header") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "بوصلة القبلة",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "اتجاه الكعبة المشرفة من ${state.settings.activeCityName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item(key = "status_pill") {
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = statusBg,
                    border = if (isAligned) BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary) else null
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Explore,
                            contentDescription = null,
                            tint = if (isAligned) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = when {
                                !hasSensor -> "زاوية القبلة الدقيقة: ${qiblaBearing.roundToInt()}° من الشمال"
                                isAligned -> "أنت متجه نحو القبلة الآن"
                                else -> "أدر الجهاز حتى يشير السهم الذهبي للأعلى"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isAligned) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item(key = "compass_dial") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .aspectRatio(1f),
                    shape = RoundedCornerShape(36.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isAligned) 2.5.dp else 1.dp,
                        color = if (isAligned) MaterialTheme.colorScheme.secondary
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    tonalElevation = 4.dp,
                    shadowElevation = 4.dp
                ) {
                    val primaryColor = MaterialTheme.colorScheme.primary
                    val secondaryColor = MaterialTheme.colorScheme.secondary
                    val onSurface = MaterialTheme.colorScheme.onSurface
                    val muted = MaterialTheme.colorScheme.onSurfaceVariant

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val radius = size.minDimension / 2f

                            // Outer engraved astrolabe rings
                            drawCircle(
                                color = if (isAligned) primaryColor.copy(alpha = 0.12f)
                                else secondaryColor.copy(alpha = 0.06f),
                                radius = radius,
                                center = Offset(cx, cy)
                            )
                            drawCircle(
                                color = if (isAligned) secondaryColor else muted.copy(alpha = 0.35f),
                                radius = radius - 4.dp.toPx(),
                                center = Offset(cx, cy),
                                style = Stroke(width = 2.dp.toPx())
                            )
                            drawCircle(
                                color = primaryColor.copy(alpha = 0.25f),
                                radius = radius * 0.78f,
                                center = Offset(cx, cy),
                                style = Stroke(width = 1.dp.toPx())
                            )

                            // Top fixed alignment notch
                            val notchPath = Path().apply {
                                moveTo(cx, 0f)
                                lineTo(cx - 8.dp.toPx(), 14.dp.toPx())
                                lineTo(cx + 8.dp.toPx(), 14.dp.toPx())
                                close()
                            }
                            drawPath(
                                path = notchPath,
                                color = if (isAligned) secondaryColor else primaryColor
                            )

                            // Rotating rose + Qibla pointer
                            rotate(degrees = smoothHeading, pivot = Offset(cx, cy)) {
                                // 72 degree tick marks
                                for (i in 0 until 72) {
                                    val deg = i * 5f
                                    val isMajor = i % 18 == 0
                                    val isMid = i % 6 == 0
                                    val len = when {
                                        isMajor -> 16.dp.toPx()
                                        isMid -> 10.dp.toPx()
                                        else -> 5.dp.toPx()
                                    }
                                    val rad = Math.toRadians((deg - 90f).toDouble())
                                    val outer = radius - 8.dp.toPx()
                                    val inner = outer - len
                                    drawLine(
                                        color = if (i == 0) Color(0xFFB33F3A)
                                        else if (isMajor) primaryColor
                                        else muted.copy(alpha = 0.45f),
                                        start = Offset(cx + outer * cos(rad).toFloat(), cy + outer * sin(rad).toFloat()),
                                        end = Offset(cx + inner * cos(rad).toFloat(), cy + inner * sin(rad).toFloat()),
                                        strokeWidth = if (isMajor) 2.5.dp.toPx() else 1.2.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                }

                                // Inner subtle geometric 8-point star
                                val starR = radius * 0.45f
                                for (k in 0..1) {
                                    val offsetDeg = k * 45.0
                                    val path = Path()
                                    for (v in 0 until 4) {
                                        val a = Math.toRadians(offsetDeg + v * 90.0)
                                        val px = cx + starR * cos(a).toFloat()
                                        val py = cy + starR * sin(a).toFloat()
                                        if (v == 0) path.moveTo(px, py) else path.lineTo(px, py)
                                    }
                                    path.close()
                                    drawPath(
                                        path = path,
                                        color = secondaryColor.copy(alpha = 0.22f),
                                        style = Stroke(width = 1.2.dp.toPx())
                                    )
                                }

                                // Qibla Needle pointing at exact bearing clockwise from North
                                rotate(degrees = qiblaBearing, pivot = Offset(cx, cy)) {
                                    val needleTipY = cy - radius * 0.80f
                                    val needleTailY = cy + radius * 0.28f
                                    val arrowPath = Path().apply {
                                        moveTo(cx, needleTipY)
                                        lineTo(cx - 11.dp.toPx(), cy)
                                        lineTo(cx, needleTailY)
                                        lineTo(cx + 11.dp.toPx(), cy)
                                        close()
                                    }
                                    drawPath(
                                        path = arrowPath,
                                        brush = Brush.verticalGradient(
                                            colors = listOf(secondaryColor, primaryColor)
                                        )
                                    )
                                    // Kaaba emblem diamond at tip
                                    val kaabaSize = 14.dp.toPx()
                                    drawRect(
                                        color = Color(0xFF1A1A1A),
                                        topLeft = Offset(cx - kaabaSize / 2f, needleTipY - kaabaSize / 2f),
                                        size = androidx.compose.ui.geometry.Size(kaabaSize, kaabaSize)
                                    )
                                    drawLine(
                                        color = secondaryColor,
                                        start = Offset(cx - kaabaSize / 2f, needleTipY - kaabaSize * 0.15f),
                                        end = Offset(cx + kaabaSize / 2f, needleTipY - kaabaSize * 0.15f),
                                        strokeWidth = 2.dp.toPx()
                                    )
                                }
                            }

                            // Center brass pivot
                            drawCircle(
                                color = onSurface,
                                radius = 7.dp.toPx(),
                                center = Offset(cx, cy)
                            )
                            drawCircle(
                                color = secondaryColor,
                                radius = 4.dp.toPx(),
                                center = Offset(cx, cy)
                            )
                        }

                        // Fixed degree label inside bottom margin
                        Text(
                            text = "${qiblaBearing.roundToInt()}°",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 24.dp)
                        )
                    }
                }
            }

            item(key = "metrics_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricInfoCard(
                        title = "زاوية القبلة",
                        value = "${qiblaBearing.roundToInt()}°",
                        subtitle = "باتجاه عقارب الساعة من الشمال",
                        modifier = Modifier.weight(1f)
                    )
                    MetricInfoCard(
                        title = "المسافة لمكة",
                        value = "${state.distanceToKaabaKm.roundToInt()} كم",
                        subtitle = "المسافة المباشرة للكعبة",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item(key = "actions_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onRequestGps,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qibla_gps_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MyLocation,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تحديث GPS", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = onOpenCityPicker,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qibla_city_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تغيير المدينة", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            if (!hasSensor) {
                item(key = "no_sensor_note") {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "لا يتوفر مستشعر بوصلة مغناطيسية في هذا الجهاز. تم عرض زاوية القبلة الدقيقة (${qiblaBearing.roundToInt()}° من الشمال الحقيقي) اعتماداً على موقعك.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricInfoCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 24.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
