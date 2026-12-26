package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AdhanTone
import com.example.domain.AlertMode
import com.example.domain.AsrMadhab
import com.example.domain.CalculationMethod
import com.example.domain.CityPreset
import com.example.domain.CityPresets
import com.example.domain.PrayerType
import com.example.domain.ThemeMode
import com.example.domain.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.miqatDataStore: DataStore<Preferences> by preferencesDataStore(name = "miqat_prefs")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val CITY_ID = stringPreferencesKey("city_id")
        val USE_CUSTOM_GPS = booleanPreferencesKey("use_custom_gps")
        val CUSTOM_CITY_NAME = stringPreferencesKey("custom_city_name")
        val CUSTOM_LAT = doublePreferencesKey("custom_lat")
        val CUSTOM_LON = doublePreferencesKey("custom_lon")
        val CALC_METHOD = stringPreferencesKey("calc_method")
        val ASR_MADHAB = stringPreferencesKey("asr_madhab")
        val HIJRI_OFFSET = intPreferencesKey("hijri_offset")
        val USE_24H = booleanPreferencesKey("use_24h")
        val ADHAN_TONE = stringPreferencesKey("adhan_tone")
        val REMINDER_MINUTES = intPreferencesKey("reminder_minutes")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PRAYED_DATE_KEY = stringPreferencesKey("prayed_date_key")
        val PRAYED_SET = stringPreferencesKey("prayed_set")

        fun alertKey(type: PrayerType) = stringPreferencesKey("alert_${type.name}")
    }

    val settingsFlow: Flow<UserSettings> = context.miqatDataStore.data.map { prefs ->
        val defaultModes = UserSettings().prayerAlertModes
        val modes = PrayerType.entries.associateWith { type ->
            val raw = prefs[Keys.alertKey(type)]
            raw?.let { runCatching { AlertMode.valueOf(it) }.getOrNull() }
                ?: (defaultModes[type] ?: AlertMode.OFF)
        }
        val prayedRaw = prefs[Keys.PRAYED_SET].orEmpty()
        val prayed = prayedRaw.split(",")
            .filter { it.isNotBlank() }
            .mapNotNull { runCatching { PrayerType.valueOf(it) }.getOrNull() }
            .toSet()

        UserSettings(
            cityId = prefs[Keys.CITY_ID] ?: CityPresets.default.id,
            useCustomGps = prefs[Keys.USE_CUSTOM_GPS] ?: false,
            customCityName = prefs[Keys.CUSTOM_CITY_NAME].orEmpty(),
            customLat = prefs[Keys.CUSTOM_LAT] ?: CityPresets.default.latitude,
            customLon = prefs[Keys.CUSTOM_LON] ?: CityPresets.default.longitude,
            calculationMethod = prefs[Keys.CALC_METHOD]
                ?.let { runCatching { CalculationMethod.valueOf(it) }.getOrNull() }
                ?: CalculationMethod.UMM_AL_QURA,
            asrMadhab = prefs[Keys.ASR_MADHAB]
                ?.let { runCatching { AsrMadhab.valueOf(it) }.getOrNull() }
                ?: AsrMadhab.SHAFI,
            hijriOffsetDays = (prefs[Keys.HIJRI_OFFSET] ?: 0).coerceIn(-2, 2),
            use24HourFormat = prefs[Keys.USE_24H] ?: false,
            adhanTone = prefs[Keys.ADHAN_TONE]
                ?.let { runCatching { AdhanTone.valueOf(it) }.getOrNull() }
                ?: AdhanTone.HIJAZ,
            reminderMinutesBefore = prefs[Keys.REMINDER_MINUTES] ?: 10,
            prayerAlertModes = modes,
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            prayedDateKey = prefs[Keys.PRAYED_DATE_KEY].orEmpty(),
            prayedSet = prayed
        )
    }

    suspend fun getCurrentSettings(): UserSettings = settingsFlow.first()

    suspend fun selectCity(city: CityPreset) {
        context.miqatDataStore.edit { prefs ->
            prefs[Keys.CITY_ID] = city.id
            prefs[Keys.USE_CUSTOM_GPS] = false
        }
    }

    suspend fun setCustomGpsLocation(name: String, lat: Double, lon: Double) {
        context.miqatDataStore.edit { prefs ->
            prefs[Keys.USE_CUSTOM_GPS] = true
            prefs[Keys.CUSTOM_CITY_NAME] = name
            prefs[Keys.CUSTOM_LAT] = lat
            prefs[Keys.CUSTOM_LON] = lon
        }
    }

    suspend fun setCalculationMethod(method: CalculationMethod) {
        context.miqatDataStore.edit { it[Keys.CALC_METHOD] = method.name }
    }

    suspend fun setAsrMadhab(madhab: AsrMadhab) {
        context.miqatDataStore.edit { it[Keys.ASR_MADHAB] = madhab.name }
    }

    suspend fun setHijriOffset(offset: Int) {
        context.miqatDataStore.edit { it[Keys.HIJRI_OFFSET] = offset.coerceIn(-2, 2) }
    }

    suspend fun setUse24HourFormat(use24h: Boolean) {
        context.miqatDataStore.edit { it[Keys.USE_24H] = use24h }
    }

    suspend fun setAdhanTone(tone: AdhanTone) {
        context.miqatDataStore.edit { it[Keys.ADHAN_TONE] = tone.name }
    }

    suspend fun setReminderMinutesBefore(minutes: Int) {
        context.miqatDataStore.edit { it[Keys.REMINDER_MINUTES] = minutes }
    }

    suspend fun setPrayerAlertMode(type: PrayerType, mode: AlertMode) {
        context.miqatDataStore.edit { it[Keys.alertKey(type)] = mode.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.miqatDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun togglePrayed(type: PrayerType, todayKey: String) {
        context.miqatDataStore.edit { prefs ->
            val storedKey = prefs[Keys.PRAYED_DATE_KEY].orEmpty()
            val currentSet = if (storedKey == todayKey) {
                prefs[Keys.PRAYED_SET].orEmpty()
                    .split(",")
                    .filter { it.isNotBlank() }
                    .mapNotNull { runCatching { PrayerType.valueOf(it) }.getOrNull() }
                    .toMutableSet()
            } else {
                mutableSetOf()
            }
            if (!currentSet.add(type)) {
                currentSet.remove(type)
            }
            prefs[Keys.PRAYED_DATE_KEY] = todayKey
            prefs[Keys.PRAYED_SET] = currentSet.joinToString(",") { it.name }
        }
    }
}
