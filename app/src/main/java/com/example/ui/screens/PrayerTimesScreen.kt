package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.outlined.Brightness6
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.AlertMode
import com.example.domain.PrayerTimeEntry
import com.example.domain.PrayerType
import com.example.domain.formatCountdown
import com.example.domain.formatPrayerClock
import com.example.domain.formatTimeParts
import com.example.ui.MiqatUiState
import com.example.ui.theme.BrassLight
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PrayerTimesScreen(
    state: MiqatUiState,
    onOpenCityPicker: () -> Unit,
    onOpenMethodPicker: () -> Unit,
    onRequestGps: () -> Unit,
    onCycleAlertMode: (PrayerType) -> Unit,
    onTogglePrayed: (PrayerType) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val cal = Calendar.getInstance(state.settings.activeTimeZone).apply {
        timeInMillis = state.nowMillis
    }
    val (hhmm, sec, period) = formatTimeParts(
        cal.get(Calendar.HOUR_OF_DAY),
        cal.get(Calendar.MINUTE),
        cal.get(Calendar.SECOND),
        state.settings.use24HourFormat
    )
    val prayedCount = state.prayedToday.count { it.isFard }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "hero") {
                PrayerHeroCard(
                    cityName = state.settings.activeCityName,
                    isUsingGps = state.settings.useCustomGps,
                    isLocating = state.isLocating,
                    methodShortName = state.settings.calculationMethod.shortName,
                    clockText = hhmm,
                    secondsText = sec,
                    periodText = period,
                    hijriText = state.todayHijri.formatted(),
                    gregorianText = state.todayGregorian.formatted(),
                    nextPrayerName = state.nextPrayerInfo.nextPrayer.type.arabicName,
                    nextPrayerTime = formatPrayerClock(
                        state.nextPrayerInfo.nextPrayer.hour24,
                        state.nextPrayerInfo.nextPrayer.minute,
                        state.settings.use24HourFormat
                    ),
                    countdownText = formatCountdown(state.nextPrayerInfo.remainingMillis),
                    progress = state.nextPrayerInfo.progress,
                    isNextDay = state.nextPrayerInfo.isNextDayFajr,
                    onOpenCityPicker = onOpenCityPicker,
                    onOpenMethodPicker = onOpenMethodPicker,
                    onRequestGps = onRequestGps
                )
            }

            item(key = "tracker_bar") {
                DailyTrackerStrip(
                    prayedCount = prayedCount,
                    totalCount = 5,
                    prayedSet = state.prayedToday,
                    methodShort = state.settings.calculationMethod.shortName,
                    onOpenMethodPicker = onOpenMethodPicker
                )
            }

            item(key = "section_title") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "مواقيت الصلاة اليوم",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "اضغط الجرس لتبديل التنبيه",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(state.schedule.entries, key = { it.type.name }) { entry ->
                val isNext = !state.nextPrayerInfo.isNextDayFajr &&
                    entry.type == state.nextPrayerInfo.nextPrayer.type
                val isPassed = entry.timeMillis <= state.nowMillis
                val alertMode = state.settings.alertModeFor(entry.type)
                val isPrayed = entry.type in state.prayedToday

                PrayerRowCard(
                    entry = entry,
                    use24Hour = state.settings.use24HourFormat,
                    isNext = isNext,
                    isPassed = isPassed,
                    isPrayed = isPrayed,
                    alertMode = alertMode,
                    onCycleAlert = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCycleAlertMode(entry.type)
                    },
                    onTogglePrayed = {
                        if (entry.type.isFard) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onTogglePrayed(entry.type)
                        }
                    }
                )
            }

            item(key = "countdown_note") {
                AnimatedVisibility(
                    visible = state.nextPrayerInfo.isNextDayFajr,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "انتهت صلوات اليوم، العد التنازلي الآن متجه إلى صلاة فجر الغد بإذن الله.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrayerHeroCard(
    cityName: String,
    isUsingGps: Boolean,
    isLocating: Boolean,
    methodShortName: String,
    clockText: String,
    secondsText: String,
    periodText: String,
    hijriText: String,
    gregorianText: String,
    nextPrayerName: String,
    nextPrayerTime: String,
    countdownText: String,
    progress: Float,
    isNextDay: Boolean,
    onOpenCityPicker: () -> Unit,
    onOpenMethodPicker: () -> Unit,
    onRequestGps: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_dawn)
    } else null

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        tonalElevation = 6.dp,
        shadowElevation = 6.dp,
        color = Color(0xFF0A3A32)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            AsyncImage(
                model = R.drawable.img_hero_dawn,
                contentDescription = "خلفية المسجد وقت الفجر",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            // Rich scrim ensuring luminous readability over artwork
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xCC062822),
                                Color(0xA60B3B33),
                                Color(0xE0062620)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Location + GPS + Calculation Method pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(50.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50.dp))
                            .clickable(onClick = onOpenCityPicker)
                            .testTag("hero_city_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isUsingGps) Icons.Filled.MyLocation else Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = BrassLight,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = cityName,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                contentDescription = "تغيير المدينة",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            color = BrassLight.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(50.dp),
                            border = BorderStroke(1.dp, BrassLight.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50.dp))
                                .clickable(onClick = onOpenMethodPicker)
                                .testTag("hero_method_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Public,
                                    contentDescription = null,
                                    tint = BrassLight,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = methodShortName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BrassLight
                                )
                            }
                        }

                        IconButton(
                            onClick = onRequestGps,
                            enabled = !isLocating,
                            modifier = Modifier.testTag("hero_gps_button")
                        ) {
                            if (isLocating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = BrassLight
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.MyLocation,
                                    contentDescription = "تحديث الموقع عبر GPS",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Live Clock with Tabular Numerals
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = clockText,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 50.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(modifier = Modifier.padding(bottom = 10.dp)) {
                        Text(
                            text = secondsText,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFeatureSettings = "tnum",
                                fontWeight = FontWeight.Bold
                            ),
                            color = BrassLight
                        )
                        if (periodText.isNotEmpty()) {
                            Text(
                                text = periodText,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                // Hijri & Gregorian Dates
                Text(
                    text = hijriText,
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 23.sp),
                    color = BrassLight
                )
                Text(
                    text = gregorianText,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.86f)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Next Prayer Countdown Arc (Brass Astrolabe Dial)
                CountdownArcPanel(
                    nextPrayerName = if (isNextDay) "فجر الغد" else nextPrayerName,
                    nextPrayerTime = nextPrayerTime,
                    countdownText = countdownText,
                    progress = progress
                )
            }
        }
    }
}

@Composable
private fun CountdownArcPanel(
    nextPrayerName: String,
    nextPrayerTime: String,
    countdownText: String,
    progress: Float
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "prayer_arc_progress"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color.White.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Canvas(
                    modifier = Modifier
                        .width(210.dp)
                        .height(90.dp)
                ) {
                    val strokeWidth = 7.dp.toPx()
                    val pad = strokeWidth + 4.dp.toPx()
                    val arcWidth = size.width - pad * 2
                    val arcHeight = arcWidth
                    val topLeft = Offset(pad, size.height - arcHeight / 2f - 4.dp.toPx())

                    // Track arc
                    drawArc(
                        color = Color.White.copy(alpha = 0.22f),
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(arcWidth, arcHeight),
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )

                    // Active brass progress arc
                    drawArc(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color(0xFF63C9AE), BrassLight, Color(0xFFFFDE8A))
                        ),
                        startAngle = 180f,
                        sweepAngle = 180f * animatedProgress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(arcWidth, arcHeight),
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )

                    // Luminous sun/marker bead at tip
                    val angleRad = PI * (1.0 - animatedProgress)
                    val cx = topLeft.x + arcWidth / 2f + (arcWidth / 2f) * cos(angleRad).toFloat()
                    val cy = topLeft.y + arcHeight / 2f - (arcHeight / 2f) * sin(angleRad).toFloat()
                    drawCircle(
                        color = BrassLight.copy(alpha = 0.35f),
                        radius = 10.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = Color(0xFFFFF3C8),
                        radius = 4.5.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "المتبقي لصلاة $nextPrayerName",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    Text(
                        text = countdownText,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 26.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = BrassLight
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "موعد الأذان: $nextPrayerTime",
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    color = Color.White.copy(alpha = 0.92f)
                )
            }
        }
    }
}

@Composable
private fun DailyTrackerStrip(
    prayedCount: Int,
    totalCount: Int,
    prayedSet: Set<PrayerType>,
    methodShort: String,
    onOpenMethodPicker: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "صلوات اليوم ($prayedCount/$totalCount)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(5.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PrayerType.fardPrayers.forEach { p ->
                        val done = p in prayedSet
                        val dotColor by animateColorAsState(
                            if (done) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant,
                            label = "tracker_dot_${p.name}"
                        )
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(6.dp)
                                .clip(RoundedCornerShape(50.dp))
                                .background(dotColor)
                        )
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenMethodPicker)
                    .testTag("tracker_method_chip")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "الحساب: $methodShort",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun PrayerRowCard(
    entry: PrayerTimeEntry,
    use24Hour: Boolean,
    isNext: Boolean,
    isPassed: Boolean,
    isPrayed: Boolean,
    alertMode: AlertMode,
    onCycleAlert: () -> Unit,
    onTogglePrayed: () -> Unit
) {
    val containerColor by animateColorAsState(
        when {
            isNext -> MaterialTheme.colorScheme.primaryContainer
            isPrayed -> MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
            else -> MaterialTheme.colorScheme.surface
        },
        label = "row_bg_${entry.type.name}"
    )

    val borderStroke = when {
        isNext -> BorderStroke(1.8.dp, MaterialTheme.colorScheme.secondary)
        isPrayed -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
        else -> BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    val iconColor = when {
        isNext -> MaterialTheme.colorScheme.primary
        isPassed -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        else -> MaterialTheme.colorScheme.primary
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 66.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = entry.type.isFard, onClick = onTogglePrayed)
            .testTag("prayer_row_${entry.type.name}"),
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = borderStroke,
        tonalElevation = if (isNext) 4.dp else 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(
                        color = if (isNext) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                        shape = RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = prayerIcon(entry.type),
                    contentDescription = null,
                    tint = if (isNext) MaterialTheme.colorScheme.onPrimary else iconColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = entry.type.arabicName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = if (isNext) FontWeight.Bold else FontWeight.SemiBold
                        ),
                        color = if (isNext) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurface
                    )
                    if (isNext) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondary,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "القادمة",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    } else if (isPrayed && entry.type.isFard) {
                        Text(
                            text = "تمت",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (entry.type == PrayerType.SUNRISE) {
                    Text(
                        text = "وقت شروق الشمس",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "التنبيه: ${alertMode.arabicLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (alertMode == AlertMode.OFF) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        else MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text(
                text = formatPrayerClock(entry.hour24, entry.minute, use24Hour),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = if (isNext) MaterialTheme.colorScheme.onPrimaryContainer
                else if (isPassed && !isPrayed) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface
            )

            if (entry.type.isFard) {
                IconButton(
                    onClick = onTogglePrayed,
                    modifier = Modifier.testTag("prayer_check_${entry.type.name}")
                ) {
                    Icon(
                        imageVector = if (isPrayed) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                        contentDescription = if (isPrayed) "تمت صلاة ${entry.type.arabicName}" else "تحديد صلاة ${entry.type.arabicName} كمُؤداة",
                        tint = if (isPrayed) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            IconButton(
                onClick = onCycleAlert,
                modifier = Modifier.testTag("prayer_alert_${entry.type.name}")
            ) {
                val (alertIcon, alertTint) = when (alertMode) {
                    AlertMode.ADHAN -> Icons.Filled.NotificationsActive to MaterialTheme.colorScheme.secondary
                    AlertMode.SILENT -> Icons.Filled.Vibration to MaterialTheme.colorScheme.primary
                    AlertMode.OFF -> Icons.Filled.NotificationsOff to MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                }
                Icon(
                    imageVector = alertIcon,
                    contentDescription = "تبديل تنبيه صلاة ${entry.type.arabicName}، الوضع الحالي ${alertMode.arabicLabel}",
                    tint = alertTint,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

private fun prayerIcon(type: PrayerType): ImageVector = when (type) {
    PrayerType.FAJR -> Icons.Outlined.WbTwilight
    PrayerType.SUNRISE -> Icons.Outlined.WbSunny
    PrayerType.DHUHR -> Icons.Outlined.LightMode
    PrayerType.ASR -> Icons.Outlined.WbSunny
    PrayerType.MAGHRIB -> Icons.Outlined.Brightness6
    PrayerType.ISHA -> Icons.Outlined.NightsStay
}
