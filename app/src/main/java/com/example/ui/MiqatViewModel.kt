package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SettingsRepository
import com.example.domain.AdhanTone
import com.example.domain.AlertMode
import com.example.domain.AsrMadhab
import com.example.domain.CalculationMethod
import com.example.domain.CityPreset
import com.example.domain.CityPresets
import com.example.domain.DayPrayerSchedule
import com.example.domain.GregorianDate
import com.example.domain.HijriCalendar
import com.example.domain.HijriDate
import com.example.domain.IslamicOccasion
import com.example.domain.NextPrayerInfo
import com.example.domain.PrayerTimeCalculator
import com.example.domain.PrayerType
import com.example.domain.ThemeMode
import com.example.domain.UserSettings
import com.example.domain.dateKeyFor
import com.example.location.LocationHelper
import com.example.location.LocationResult
import com.example.notifications.NotificationHelper
import com.example.notifications.PrayerAlarmScheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar

data class MiqatUiState(
    val nowMillis: Long = System.currentTimeMillis(),
    val settings: UserSettings = UserSettings(),
    val schedule: DayPrayerSchedule = PrayerTimeCalculator.calculateScheduleForMillis(
        System.currentTimeMillis(), UserSettings()
    ),
    val nextPrayerInfo: NextPrayerInfo = PrayerTimeCalculator.computeNextPrayer(
        System.currentTimeMillis(), UserSettings()
    ),
    val todayHijri: HijriDate = HijriCalendar.hijriFromMillis(
        System.currentTimeMillis(), UserSettings().activeTimeZone, 0
    ),
    val todayGregorian: GregorianDate = HijriCalendar.gregorianFromCalendar(
        Calendar.getInstance(UserSettings().activeTimeZone)
    ),
    val upcomingOccasions: List<IslamicOccasion> = emptyList(),
    val qiblaBearing: Double = 0.0,
    val distanceToKaabaKm: Double = 0.0,
    val isLocating: Boolean = false,
    val feedbackMessage: String? = null,
    val isFeedbackError: Boolean = false
) {
    val prayedToday: Set<PrayerType>
        get() = if (settings.prayedDateKey == schedule.dateKey) settings.prayedSet else emptySet()

    val recommendedMethod: CalculationMethod
        get() = if (settings.useCustomGps) {
            CalculationMethod.recommendedForArabicCountry(settings.activeCountryName)
        } else {
            CalculationMethod.recommendedForArabicCountry(CityPresets.findById(settings.cityId).countryArabic)
        }
}

class MiqatViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SettingsRepository(application.applicationContext)

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    private val _isLocating = MutableStateFlow(false)
    private val _feedback = MutableStateFlow<Pair<String, Boolean>?>(null)

    val uiState: StateFlow<MiqatUiState> = combine(
        _nowMillis,
        repository.settingsFlow,
        _isLocating,
        _feedback
    ) { now, settings, locating, feedback ->
        val tz = settings.activeTimeZone
        val cal = Calendar.getInstance(tz).apply { timeInMillis = now }
        val todayGreg = HijriCalendar.gregorianFromCalendar(cal)
        val todayHijri = HijriCalendar.hijriFromMillis(now, tz, settings.hijriOffsetDays)
        val schedule = PrayerTimeCalculator.calculateScheduleForMillis(now, settings)
        val nextInfo = PrayerTimeCalculator.computeNextPrayer(now, settings)
        val occasions = HijriCalendar.upcomingOccasions(todayGreg, settings.hijriOffsetDays)
        val bearing = PrayerTimeCalculator.qiblaBearingDegrees(
            settings.activeLatitude, settings.activeLongitude
        )
        val dist = PrayerTimeCalculator.distanceToKaabaKm(
            settings.activeLatitude, settings.activeLongitude
        )
        MiqatUiState(
            nowMillis = now,
            settings = settings,
            schedule = schedule,
            nextPrayerInfo = nextInfo,
            todayHijri = todayHijri,
            todayGregorian = todayGreg,
            upcomingOccasions = occasions,
            qiblaBearing = bearing,
            distanceToKaabaKm = dist,
            isLocating = locating,
            feedbackMessage = feedback?.first,
            isFeedbackError = feedback?.second ?: false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MiqatUiState()
    )

    init {
        NotificationHelper.ensureChannels(application.applicationContext)

        viewModelScope.launch {
            while (isActive) {
                _nowMillis.value = System.currentTimeMillis()
                val drift = 1000L - (System.currentTimeMillis() % 1000L)
                delay(drift.coerceIn(100L, 1000L))
            }
        }

        // Keep AlarmManager schedules synchronized whenever settings change
        viewModelScope.launch {
            repository.settingsFlow.collect { settings ->
                PrayerAlarmScheduler.rescheduleAll(application.applicationContext, settings)
            }
        }
    }

    fun selectCity(city: CityPreset, applyRecommendedMethod: Boolean = true) {
        viewModelScope.launch {
            repository.selectCity(city)
            if (applyRecommendedMethod) {
                val recommended = CalculationMethod.recommendedForArabicCountry(city.countryArabic)
                repository.setCalculationMethod(recommended)
                showFeedback("تم تحديث الموقع إلى ${city.arabicName} (${recommended.shortName})")
            } else {
                showFeedback("تم تحديث الموقع إلى ${city.arabicName}")
            }
        }
    }

    fun detectCurrentLocation() {
        if (_isLocating.value) return
        viewModelScope.launch {
            _isLocating.value = true
            when (val result = LocationHelper.fetchCurrentLocation(getApplication())) {
                is LocationResult.Success -> {
                    val loc = result.location
                    repository.setCustomGpsLocation(loc.displayName, loc.latitude, loc.longitude)
                    repository.setCalculationMethod(loc.recommendedMethod)
                    showFeedback(
                        "تم تحديد موقعك: ${loc.displayName} • تم اختيار طريقة ${loc.recommendedMethod.shortName}"
                    )
                }
                is LocationResult.Error -> {
                    showFeedback(result.arabicMessage, isError = true)
                }
            }
            _isLocating.value = false
        }
    }

    fun setCalculationMethod(method: CalculationMethod) {
        viewModelScope.launch {
            repository.setCalculationMethod(method)
            showFeedback("طريقة الحساب: ${method.shortName}")
        }
    }

    fun setAsrMadhab(madhab: AsrMadhab) {
        viewModelScope.launch { repository.setAsrMadhab(madhab) }
    }

    fun setHijriOffset(offset: Int) {
        viewModelScope.launch { repository.setHijriOffset(offset) }
    }

    fun setUse24HourFormat(use24h: Boolean) {
        viewModelScope.launch { repository.setUse24HourFormat(use24h) }
    }

    fun setAdhanTone(tone: AdhanTone) {
        viewModelScope.launch { repository.setAdhanTone(tone) }
    }

    fun setReminderMinutes(minutes: Int) {
        viewModelScope.launch { repository.setReminderMinutesBefore(minutes) }
    }

    fun cyclePrayerAlertMode(type: PrayerType) {
        viewModelScope.launch {
            val current = uiState.value.settings.alertModeFor(type)
            val next = current.next()
            repository.setPrayerAlertMode(type, next)
            showFeedback("تنبيه صلاة ${type.arabicName}: ${next.arabicLabel}")
        }
    }

    fun setPrayerAlertMode(type: PrayerType, mode: AlertMode) {
        viewModelScope.launch { repository.setPrayerAlertMode(type, mode) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun togglePrayed(type: PrayerType) {
        if (!type.isFard) return
        viewModelScope.launch {
            val tz = uiState.value.settings.activeTimeZone
            val todayKey = dateKeyFor(Calendar.getInstance(tz).apply { timeInMillis = _nowMillis.value })
            repository.togglePrayed(type, todayKey)
        }
    }

    fun sendTestAdhanNotification() {
        val state = uiState.value
        val nextPrayer = state.nextPrayerInfo.nextPrayer.type.let {
            if (it.isFard) it else PrayerType.DHUHR
        }
        NotificationHelper.showPrayerNotification(
            context = getApplication(),
            prayerType = nextPrayer,
            alertMode = AlertMode.ADHAN,
            tone = state.settings.adhanTone,
            isPreReminder = false,
            reminderMinutes = state.settings.reminderMinutesBefore,
            cityName = state.settings.activeCityName
        )
        showFeedback("تم إرسال إشعار تجريبي بصوت ${state.settings.adhanTone.arabicName}")
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    private fun showFeedback(message: String, isError: Boolean = false) {
        _feedback.value = message to isError
    }
}
