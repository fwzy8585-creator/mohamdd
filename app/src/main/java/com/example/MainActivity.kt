package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.MiqatViewModel
import com.example.ui.components.CalculationMethodSheet
import com.example.ui.components.CityPickerSheet
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.PrayerTimesScreen
import com.example.ui.screens.QiblaScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MiqatTheme

private enum class MiqatTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    PRAYERS("المواقيت", Icons.Filled.Schedule, Icons.Outlined.Schedule, "tab_prayers"),
    CALENDAR("التقويم", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "tab_calendar"),
    QIBLA("القبلة", Icons.Filled.Explore, Icons.Outlined.Explore, "tab_qibla"),
    SETTINGS("التنبيهات", Icons.Filled.NotificationsActive, Icons.Outlined.NotificationsActive, "tab_settings")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MiqatApp()
        }
    }
}

@Composable
private fun MiqatApp(vm: MiqatViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by rememberSaveable { mutableStateOf(MiqatTab.PRAYERS) }
    var showCityPicker by rememberSaveable { mutableStateOf(false) }
    var showMethodPicker by rememberSaveable { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            vm.detectCurrentLocation()
        } else {
            showCityPicker = true
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            vm.sendTestAdhanNotification()
        }
    }

    fun requestGpsOrPermission() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            vm.detectCurrentLocation()
        } else {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Prompt once nicely on first launch only if on Android 13+ and not yet granted?
    // Better UX: let user trigger or tap readiness card cleanly without nagging on frame 1!

    LaunchedEffect(state.feedbackMessage) {
        val msg = state.feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearFeedback()
    }

    BackHandler(enabled = currentTab != MiqatTab.PRAYERS) {
        currentTab = MiqatTab.PRAYERS
    }

    MiqatTheme(themeMode = state.settings.themeMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!isExpanded) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp
                        ) {
                            MiqatTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isExpanded) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            MiqatTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag("rail_${tab.testTag}")
                                )
                            }
                        }
                    }

                    Crossfade(
                        targetState = currentTab,
                        modifier = Modifier.weight(1f),
                        label = "miqat_tab_crossfade"
                    ) { tab ->
                        when (tab) {
                            MiqatTab.PRAYERS -> PrayerTimesScreen(
                                state = state,
                                onOpenCityPicker = { showCityPicker = true },
                                onOpenMethodPicker = { showMethodPicker = true },
                                onRequestGps = ::requestGpsOrPermission,
                                onCycleAlertMode = vm::cyclePrayerAlertMode,
                                onTogglePrayed = vm::togglePrayed
                            )
                            MiqatTab.CALENDAR -> CalendarScreen(
                                state = state,
                                onHijriOffsetChange = vm::setHijriOffset
                            )
                            MiqatTab.QIBLA -> QiblaScreen(
                                state = state,
                                onRequestGps = ::requestGpsOrPermission,
                                onOpenCityPicker = { showCityPicker = true }
                            )
                            MiqatTab.SETTINGS -> SettingsScreen(
                                state = state,
                                onOpenCityPicker = { showCityPicker = true },
                                onOpenMethodPicker = { showMethodPicker = true },
                                onRequestGps = ::requestGpsOrPermission,
                                onRequestNotificationPermission = ::requestNotificationPermission,
                                onAdhanToneSelected = vm::setAdhanTone,
                                onReminderMinutesSelected = vm::setReminderMinutes,
                                onPrayerAlertChanged = vm::setPrayerAlertMode,
                                onAsrMadhabSelected = vm::setAsrMadhab,
                                onHijriOffsetChanged = vm::setHijriOffset,
                                onUse24HourChanged = vm::setUse24HourFormat,
                                onThemeModeSelected = vm::setThemeMode,
                                onTestNotification = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(
                                            context, Manifest.permission.POST_NOTIFICATIONS
                                        ) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        vm.sendTestAdhanNotification()
                                    }
                                }
                            )
                        }
                    }
                }
            }

            if (showCityPicker) {
                CityPickerSheet(
                    selectedCityId = state.settings.cityId,
                    usingCustomGps = state.settings.useCustomGps,
                    isLocating = state.isLocating,
                    onRequestGps = ::requestGpsOrPermission,
                    onCitySelected = { city -> vm.selectCity(city, applyRecommendedMethod = true) },
                    onDismiss = { showCityPicker = false }
                )
            }

            if (showMethodPicker) {
                CalculationMethodSheet(
                    selectedMethod = state.settings.calculationMethod,
                    recommendedMethod = state.recommendedMethod,
                    onMethodSelected = vm::setCalculationMethod,
                    onDismiss = { showMethodPicker = false }
                )
            }
        }
    }
}
