package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.AdhanAudioPlayer
import com.example.domain.AdhanTone
import com.example.domain.AlertMode
import com.example.domain.AsrMadhab
import com.example.domain.PrayerType
import com.example.domain.ThemeMode
import com.example.notifications.PrayerAlarmScheduler
import com.example.ui.MiqatUiState

@Composable
fun SettingsScreen(
    state: MiqatUiState,
    onOpenCityPicker: () -> Unit,
    onOpenMethodPicker: () -> Unit,
    onRequestGps: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onAdhanToneSelected: (AdhanTone) -> Unit,
    onReminderMinutesSelected: (Int) -> Unit,
    onPrayerAlertChanged: (PrayerType, AlertMode) -> Unit,
    onAsrMadhabSelected: (AsrMadhab) -> Unit,
    onHijriOffsetChanged: (Int) -> Unit,
    onUse24HourChanged: (Boolean) -> Unit,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onTestNotification: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val playingTone by AdhanAudioPlayer.playingTone.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        onDispose { AdhanAudioPlayer.stop() }
    }

    val hasNotificationPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    } else true

    val hasExactAlarmPermission = PrayerAlarmScheduler.canScheduleExact(context)

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                Column {
                    Text(
                        text = "التنبيهات والأذان والإعدادات",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "خصّص أصوات الأذان، التذكير، وطريقة حساب المواقيت لبلدك.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Permissions Readiness Cards
            if (!hasNotificationPermission || !hasExactAlarmPermission) {
                item(key = "permissions_card") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "تفعيل دقة التنبيهات والأذان",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            if (!hasNotificationPermission) {
                                Button(
                                    onClick = onRequestNotificationPermission,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("grant_notifications_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("السماح بإشعارات الأذان")
                                }
                            }
                            if (!hasExactAlarmPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("grant_exact_alarm_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Filled.Alarm, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("السماح بالمنبه الدقيق في وقت الأذان")
                                }
                            }
                        }
                    }
                }
            }

            // Location & Calculation Section
            item(key = "location_method_section") {
                SectionCard(
                    title = "الموقع وطريقة الحساب",
                    icon = Icons.Outlined.Public
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenCityPicker)
                            .padding(vertical = 8.dp)
                            .testTag("settings_city_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "المدينة الحالية",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${state.settings.activeCityName} (${state.settings.activeCountryName})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = onRequestGps,
                            modifier = Modifier.testTag("settings_gps_icon")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MyLocation,
                                contentDescription = "تحديث عبر GPS",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenMethodPicker)
                            .padding(vertical = 10.dp)
                            .testTag("settings_method_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "طريقة الحساب",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = state.settings.calculationMethod.arabicName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "المذهب لحساب وقت العصر",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        AsrMadhab.entries.forEachIndexed { idx, madhab ->
                            SegmentedButton(
                                selected = state.settings.asrMadhab == madhab,
                                onClick = { onAsrMadhabSelected(madhab) },
                                shape = SegmentedButtonDefaults.itemShape(idx, 2),
                                modifier = Modifier.testTag("madhab_${madhab.name}")
                            ) {
                                Text(madhab.arabicName, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // Adhan Tone Picker with Real Audio Preview
            item(key = "adhan_tone_section") {
                SectionCard(
                    title = "صوت الأذان والتجربة",
                    icon = Icons.Outlined.MusicNote
                ) {
                    AdhanTone.entries.forEachIndexed { index, tone ->
                        val isSelected = state.settings.adhanTone == tone
                        val isPlaying = playingTone == tone
                        if (index > 0) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onAdhanToneSelected(tone) }
                                .padding(vertical = 6.dp)
                                .testTag("tone_row_${tone.name}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { onAdhanToneSelected(tone) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tone.arabicName,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = tone.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { AdhanAudioPlayer.togglePreview(context, tone) },
                                modifier = Modifier.testTag("preview_tone_${tone.name}")
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                    contentDescription = if (isPlaying) "إيقاف المعاينة" else "معاينة صوت ${tone.arabicName}",
                                    tint = if (isPlaying) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onTestNotification,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_adhan_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("تجربة إشعار الأذان الآن", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Pre-Adhan Reminder
            item(key = "pre_reminder_section") {
                SectionCard(
                    title = "التذكير قبل الصلاة",
                    icon = Icons.Outlined.Schedule
                ) {
                    Text(
                        text = "إرسال تذكير لطيف قبل دخول وقت الصلوات المفروضة.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0, 5, 10, 15, 30).forEach { mins ->
                            FilterChip(
                                selected = state.settings.reminderMinutesBefore == mins,
                                onClick = { onReminderMinutesSelected(mins) },
                                label = {
                                    Text(
                                        text = if (mins == 0) "مغلق" else "$mins د",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reminder_chip_$mins")
                            )
                        }
                    }
                }
            }

            // Per-Prayer Alerts
            item(key = "prayer_alerts_section") {
                SectionCard(
                    title = "تنبيهات كل صلاة",
                    icon = Icons.Filled.NotificationsActive
                ) {
                    PrayerType.entries.forEachIndexed { idx, type ->
                        if (idx > 0) {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        val currentMode = state.settings.alertModeFor(type)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = type.arabicName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.width(68.dp)
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                                AlertMode.entries.forEachIndexed { mIdx, mode ->
                                    SegmentedButton(
                                        selected = currentMode == mode,
                                        onClick = { onPrayerAlertChanged(type, mode) },
                                        shape = SegmentedButtonDefaults.itemShape(mIdx, 3),
                                        modifier = Modifier.testTag("setting_alert_${type.name}_${mode.name}")
                                    ) {
                                        Text(mode.arabicLabel, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Display & Hijri Calibration
            item(key = "display_section") {
                SectionCard(
                    title = "التنسيق والمظهر",
                    icon = Icons.Outlined.Settings
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "نظام 24 ساعة",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "عرض الوقت بصيغة 17:30 بدلاً من 5:30 م",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.settings.use24HourFormat,
                            onCheckedChange = onUse24HourChanged,
                            modifier = Modifier.testTag("switch_24h")
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    Text(
                        text = "ضبط التاريخ الهجري (أيام)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (-2..2).forEach { off ->
                            FilterChip(
                                selected = state.settings.hijriOffsetDays == off,
                                onClick = { onHijriOffsetChanged(off) },
                                label = {
                                    Text(
                                        text = if (off > 0) "+$off" else "$off",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_hijri_offset_$off")
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    Text(
                        text = "مظهر التطبيق",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { idx, themeMode ->
                            SegmentedButton(
                                selected = state.settings.themeMode == themeMode,
                                onClick = { onThemeModeSelected(themeMode) },
                                shape = SegmentedButtonDefaults.itemShape(idx, 3),
                                modifier = Modifier.testTag("theme_mode_${themeMode.name}")
                            ) {
                                Text(themeMode.arabicName, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}
