package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.CalendarDayCell
import com.example.domain.HijriCalendar
import com.example.domain.IslamicOccasion
import com.example.domain.PrayerTimeCalculator
import com.example.domain.PrayerType
import com.example.domain.formatPrayerClock
import com.example.ui.MiqatUiState
import com.example.ui.theme.BrassLight

private enum class CalendarMode(val label: String) {
    HIJRI("هجري"),
    GREGORIAN("ميلادي")
}

@Composable
fun CalendarScreen(
    state: MiqatUiState,
    onHijriOffsetChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var mode by remember { mutableStateOf(CalendarMode.HIJRI) }

    var shownHijriYear by remember(state.todayHijri.year) { mutableIntStateOf(state.todayHijri.year) }
    var shownHijriMonth by remember(state.todayHijri.month) { mutableIntStateOf(state.todayHijri.month) }

    var shownGregYear by remember(state.todayGregorian.year) { mutableIntStateOf(state.todayGregorian.year) }
    var shownGregMonth by remember(state.todayGregorian.month) { mutableIntStateOf(state.todayGregorian.month) }

    var selectedDayCell by remember { mutableStateOf<CalendarDayCell?>(null) }

    val cells = remember(
        mode, shownHijriYear, shownHijriMonth, shownGregYear, shownGregMonth,
        state.todayGregorian, state.settings.hijriOffsetDays
    ) {
        if (mode == CalendarMode.HIJRI) {
            HijriCalendar.buildHijriMonthCells(
                shownHijriYear, shownHijriMonth, state.todayGregorian, state.settings.hijriOffsetDays
            )
        } else {
            HijriCalendar.buildGregorianMonthCells(
                shownGregYear, shownGregMonth, state.todayGregorian, state.settings.hijriOffsetDays
            )
        }
    }

    val activeCell = selectedDayCell ?: cells.firstOrNull { it.isToday } ?: cells.firstOrNull { it.isCurrentMonth }

    val primaryHeaderTitle = if (mode == CalendarMode.HIJRI) {
        "${HijriCalendar.hijriMonths[(shownHijriMonth - 1).coerceIn(0, 11)]} $shownHijriYear هـ"
    } else {
        "${HijriCalendar.gregorianMonths[(shownGregMonth - 1).coerceIn(0, 11)]} $shownGregYear م"
    }

    val secondaryHeaderSpan = remember(
        mode, shownHijriYear, shownHijriMonth, shownGregYear, shownGregMonth, state.settings.hijriOffsetDays
    ) {
        if (mode == CalendarMode.HIJRI) {
            HijriCalendar.gregorianSpanForHijriMonth(shownHijriYear, shownHijriMonth, state.settings.hijriOffsetDays)
        } else {
            HijriCalendar.hijriSpanForGregorianMonth(shownGregYear, shownGregMonth, state.settings.hijriOffsetDays)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "calendar_banner") {
                CalendarHeaderBanner(
                    hijriDate = state.todayHijri.formatted(),
                    gregorianDate = state.todayGregorian.formatted(),
                    offset = state.settings.hijriOffsetDays,
                    onOffsetChange = onHijriOffsetChange
                )
            }

            item(key = "mode_switch") {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    CalendarMode.entries.forEachIndexed { index, item ->
                        SegmentedButton(
                            selected = mode == item,
                            onClick = { mode = item },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = 2),
                            modifier = Modifier.testTag("calendar_mode_${item.name}")
                        ) {
                            Text(
                                text = "التقويم ال${item.label}",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            item(key = "month_card") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 14.dp)
                    ) {
                        // Month Header Navigation
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = {
                                    if (mode == CalendarMode.HIJRI) {
                                        if (shownHijriMonth == 1) {
                                            shownHijriMonth = 12; shownHijriYear -= 1
                                        } else shownHijriMonth -= 1
                                    } else {
                                        if (shownGregMonth == 1) {
                                            shownGregMonth = 12; shownGregYear -= 1
                                        } else shownGregMonth -= 1
                                    }
                                    selectedDayCell = null
                                },
                                modifier = Modifier.testTag("cal_prev_month")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "الشهر السابق"
                                )
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = primaryHeaderTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = secondaryHeaderSpan,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            IconButton(
                                onClick = {
                                    if (mode == CalendarMode.HIJRI) {
                                        if (shownHijriMonth == 12) {
                                            shownHijriMonth = 1; shownHijriYear += 1
                                        } else shownHijriMonth += 1
                                    } else {
                                        if (shownGregMonth == 12) {
                                            shownGregMonth = 1; shownGregYear += 1
                                        } else shownGregMonth += 1
                                    }
                                    selectedDayCell = null
                                },
                                modifier = Modifier.testTag("cal_next_month")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "الشهر التالي"
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    shownHijriYear = state.todayHijri.year
                                    shownHijriMonth = state.todayHijri.month
                                    shownGregYear = state.todayGregorian.year
                                    shownGregMonth = state.todayGregorian.month
                                    selectedDayCell = null
                                },
                                modifier = Modifier.testTag("cal_today_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Today,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("العودة لليوم", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        // Weekday headers (Sat -> Fri)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                        ) {
                            HijriCalendar.shortWeekdaysSatFirst.forEachIndexed { idx, letter ->
                                val isFri = idx == 6
                                Text(
                                    text = letter,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (isFri) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Dual-date Grid
                        val rows = remember(cells) { cells.chunked(7) }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            rows.forEach { week ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    week.forEach { cell ->
                                        val isSelected = activeCell?.gregorian == cell.gregorian
                                        DayGridCell(
                                            cell = cell,
                                            mode = mode,
                                            isSelected = isSelected,
                                            onClick = { selectedDayCell = cell },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (activeCell != null) {
                item(key = "selected_detail") {
                    SelectedDayDetailCard(
                        cell = activeCell,
                        state = state
                    )
                }
            }

            item(key = "occasions_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "المناسبات الإسلامية القادمة",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            items(state.upcomingOccasions, key = { it.name }) { occasion ->
                OccasionRowCard(occasion = occasion)
            }
        }
    }
}

@Composable
private fun CalendarHeaderBanner(
    hijriDate: String,
    gregorianDate: String,
    offset: Int,
    onOffsetChange: (Int) -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_calendar_arch)
    } else null

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        tonalElevation = 4.dp,
        shadowElevation = 4.dp,
        color = Color(0xFF0C3E35)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            AsyncImage(
                model = R.drawable.img_calendar_arch,
                contentDescription = "زخرفة هلال التقويم الهجري",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xD9072A24),
                                Color(0xB30D4339),
                                Color(0x88072A24)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = BrassLight,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "اليوم",
                        style = MaterialTheme.typography.labelLarge,
                        color = BrassLight
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = hijriDate,
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White
                )
                Text(
                    text = gregorianDate,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.88f)
                )

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "تعديل الهجري:",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                    listOf(-1, 0, 1).forEach { value ->
                        val active = offset == value
                        val label = when {
                            value > 0 -> "+$value يوم"
                            value < 0 -> "$value يوم"
                            else -> "افتراضي"
                        }
                        Surface(
                            color = if (active) BrassLight else Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(50.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50.dp))
                                .clickable { onOffsetChange(value) }
                                .testTag("hijri_offset_chip_$value")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) Color(0xFF1F1600) else Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayGridCell(
    cell: CalendarDayCell,
    mode: CalendarMode,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryNum = if (mode == CalendarMode.HIJRI) cell.hijri.day else cell.gregorian.day
    val secondaryNum = if (mode == CalendarMode.HIJRI) cell.gregorian.day else cell.hijri.day

    val bgColor = when {
        cell.isToday -> MaterialTheme.colorScheme.primary
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        cell.isFriday && cell.isCurrentMonth -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        else -> Color.Transparent
    }
    val border = when {
        cell.isToday -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
        isSelected -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        else -> null
    }
    val contentAlpha = if (cell.isCurrentMonth) 1f else 0.36f
    val primaryColor = when {
        cell.isToday -> MaterialTheme.colorScheme.onPrimary
        isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
        cell.isFriday -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }.copy(alpha = contentAlpha)

    val secondaryColor = when {
        cell.isToday -> BrassLight
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }.copy(alpha = contentAlpha)

    Surface(
        modifier = modifier
            .aspectRatio(0.92f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = border
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = primaryNum.toString(),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (cell.isToday || isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = primaryColor
                )
                Text(
                    text = secondaryNum.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = secondaryColor
                )
            }
            if (cell.occasionName != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(6.dp)
                        .background(
                            color = if (cell.isToday) BrassLight else MaterialTheme.colorScheme.secondary,
                            shape = CircleShape
                        )
                )
            }
        }
    }
}

@Composable
private fun SelectedDayDetailCard(
    cell: CalendarDayCell,
    state: MiqatUiState
) {
    val daySchedule = remember(
        cell.gregorian, state.settings.activeLatitude, state.settings.activeLongitude,
        state.settings.calculationMethod, state.settings.asrMadhab
    ) {
        PrayerTimeCalculator.calculateDaySchedule(
            year = cell.gregorian.year,
            monthZeroBased = cell.gregorian.month - 1,
            dayOfMonth = cell.gregorian.day,
            latitude = state.settings.activeLatitude,
            longitude = state.settings.activeLongitude,
            timeZone = state.settings.activeTimeZone,
            method = state.settings.calculationMethod,
            madhab = state.settings.asrMadhab
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = cell.hijri.formatted(),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = cell.gregorian.formatted(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (cell.isToday) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "اليوم",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (cell.occasionName != null) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "مناسبة: ${cell.occasionName}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // Compact prayer times preview for the selected date
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PrayerType.fardPrayers.forEach { p ->
                    val entry = daySchedule.entryFor(p)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = p.arabicName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatPrayerClock(entry.hour24, entry.minute, state.settings.use24HourFormat)
                                .replace(" ص", "")
                                .replace(" م", ""),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OccasionRowCard(occasion: IslamicOccasion) {
    val isSoon = occasion.daysRemaining <= 30
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isSoon) 1.2.dp else 0.8.dp,
            color = if (isSoon) MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        color = if (isSoon) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = occasion.hijriDay.toString(),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (isSoon) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = occasion.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${occasion.nextHijriDate.formatted()} • ${occasion.nextGregorianDate.formattedShort()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                color = if (occasion.daysRemaining == 0) MaterialTheme.colorScheme.secondary
                else MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = HijriCalendar.formatDaysRemaining(occasion.daysRemaining),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (occasion.daysRemaining == 0) MaterialTheme.colorScheme.onSecondary
                    else MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                )
            }
        }
    }
}
