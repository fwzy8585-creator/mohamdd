package com.example.domain

import java.util.Calendar
import java.util.TimeZone

enum class PrayerType(
    val arabicName: String,
    val isFard: Boolean,
    val requestCodeBase: Int
) {
    FAJR("الفجر", true, 100),
    SUNRISE("الشروق", false, 200),
    DHUHR("الظهر", true, 300),
    ASR("العصر", true, 400),
    MAGHRIB("المغرب", true, 500),
    ISHA("العشاء", true, 600);

    companion object {
        val fardPrayers: List<PrayerType> = listOf(FAJR, DHUHR, ASR, MAGHRIB, ISHA)
    }
}

enum class AlertMode(val arabicLabel: String) {
    ADHAN("أذان"),
    SILENT("صامت"),
    OFF("مغلق");

    fun next(): AlertMode = when (this) {
        ADHAN -> SILENT
        SILENT -> OFF
        OFF -> ADHAN
    }
}

enum class CalculationMethod(
    val arabicName: String,
    val shortName: String,
    val recommendedFor: String,
    val fajrAngle: Double,
    val ishaAngle: Double? = null,
    val ishaMinutesAfterMaghrib: Int? = null
) {
    UMM_AL_QURA(
        arabicName = "جامعة أم القرى (مكة المكرمة)",
        shortName = "أم القرى",
        recommendedFor = "السعودية • الخليج",
        fajrAngle = 18.5,
        ishaMinutesAfterMaghrib = 90
    ),
    EGYPTIAN(
        arabicName = "الهيئة المصرية العامة للمساحة",
        shortName = "المصرية",
        recommendedFor = "مصر • السودان • الشام",
        fajrAngle = 19.5,
        ishaAngle = 17.5
    ),
    MUSLIM_WORLD_LEAGUE(
        arabicName = "رابطة العالم الإسلامي",
        shortName = "الرابطة",
        recommendedFor = "أوروبا • المغرب العربي • تركيا",
        fajrAngle = 18.0,
        ishaAngle = 17.0
    ),
    DUBAI(
        arabicName = "دائرة الشؤون الإسلامية (دبي)",
        shortName = "دبي",
        recommendedFor = "الإمارات • البحرين • قطر",
        fajrAngle = 18.2,
        ishaAngle = 18.2
    ),
    KARACHI(
        arabicName = "جامعة العلوم الإسلامية (كراتشي)",
        shortName = "كراتشي",
        recommendedFor = "باكستان • الهند • أفغانستان",
        fajrAngle = 18.0,
        ishaAngle = 18.0
    ),
    ISNA(
        arabicName = "أمريكا الشمالية (ISNA)",
        shortName = "ISNA",
        recommendedFor = "الولايات المتحدة • كندا",
        fajrAngle = 15.0,
        ishaAngle = 15.0
    );

    companion object {
        fun recommendedForCountry(countryCode: String?): CalculationMethod {
            return when (countryCode?.uppercase()) {
                "SA", "YE", "OM" -> UMM_AL_QURA
                "AE", "QA", "KW", "BH" -> DUBAI
                "EG", "SD", "LY", "SY", "LB", "JO", "PS", "IQ" -> EGYPTIAN
                "PK", "IN", "BD", "AF" -> KARACHI
                "US", "CA" -> ISNA
                else -> MUSLIM_WORLD_LEAGUE
            }
        }

        fun recommendedForArabicCountry(countryArabic: String): CalculationMethod {
            return when {
                countryArabic.contains("السعودية") || countryArabic.contains("اليمن") || countryArabic.contains("عُمان") -> UMM_AL_QURA
                countryArabic.contains("الإمارات") || countryArabic.contains("قطر") || countryArabic.contains("الكويت") || countryArabic.contains("البحرين") -> DUBAI
                countryArabic.contains("مصر") || countryArabic.contains("السودان") || countryArabic.contains("ليبيا") ||
                    countryArabic.contains("سوريا") || countryArabic.contains("لبنان") || countryArabic.contains("الأردن") ||
                    countryArabic.contains("فلسطين") || countryArabic.contains("العراق") -> EGYPTIAN
                countryArabic.contains("باكستان") || countryArabic.contains("الهند") -> KARACHI
                countryArabic.contains("أمريكا") || countryArabic.contains("كندا") -> ISNA
                else -> MUSLIM_WORLD_LEAGUE
            }
        }
    }
}

enum class AsrMadhab(val arabicName: String, val shadowFactor: Int) {
    SHAFI("الشافعي والجمهور", 1),
    HANAFI("الحنفي", 2)
}

enum class AdhanTone(val arabicName: String, val subtitle: String) {
    HIJAZ("مقام الحجاز", "نغمة أذان دافئة ومتزنة"),
    FAJR_SOFT("أذان الفجر الهادئ", "نغمة رخيمة تناسب السكون والصباح"),
    REMINDER("رنين تذكير لطيف", "ثلاث نغمات خفيفة وهادئة"),
    SYSTEM_ALARM("نغمة النظام", "استخدام صوت التنبيه الافتراضي للجهاز")
}

enum class ThemeMode(val arabicName: String) {
    SYSTEM("تلقائي"),
    LIGHT("فاتح"),
    DARK("داكن")
}

data class CityPreset(
    val id: String,
    val arabicName: String,
    val countryArabic: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String
)

object CityPresets {
    val all: List<CityPreset> = listOf(
        CityPreset("makkah", "مكة المكرمة", "السعودية", 21.4225, 39.8262, "Asia/Riyadh"),
        CityPreset("madinah", "المدينة المنورة", "السعودية", 24.4672, 39.6111, "Asia/Riyadh"),
        CityPreset("riyadh", "الرياض", "السعودية", 24.7136, 46.6753, "Asia/Riyadh"),
        CityPreset("jeddah", "جدة", "السعودية", 21.4858, 39.1925, "Asia/Riyadh"),
        CityPreset("dammam", "الدمام", "السعودية", 26.4207, 50.0888, "Asia/Riyadh"),
        CityPreset("cairo", "القاهرة", "مصر", 30.0444, 31.2357, "Africa/Cairo"),
        CityPreset("alexandria", "الإسكندرية", "مصر", 31.2001, 29.9187, "Africa/Cairo"),
        CityPreset("giza", "الجيزة", "مصر", 30.0131, 31.2089, "Africa/Cairo"),
        CityPreset("dubai", "دبي", "الإمارات", 25.2048, 55.2708, "Asia/Dubai"),
        CityPreset("abudhabi", "أبوظبي", "الإمارات", 24.4539, 54.3773, "Asia/Dubai"),
        CityPreset("sharjah", "الشارقة", "الإمارات", 25.3463, 55.4209, "Asia/Dubai"),
        CityPreset("doha", "الدوحة", "قطر", 25.2854, 51.5310, "Asia/Qatar"),
        CityPreset("kuwait", "مدينة الكويت", "الكويت", 29.3759, 47.9774, "Asia/Kuwait"),
        CityPreset("manama", "المنامة", "البحرين", 26.2285, 50.5860, "Asia/Bahrain"),
        CityPreset("muscat", "مسقط", "عُمان", 23.5880, 58.3829, "Asia/Muscat"),
        CityPreset("amman", "عمّان", "الأردن", 31.9454, 35.9284, "Asia/Amman"),
        CityPreset("jerusalem", "القدس", "فلسطين", 31.7683, 35.2137, "Asia/Jerusalem"),
        CityPreset("beirut", "بيروت", "لبنان", 33.8938, 35.5018, "Asia/Beirut"),
        CityPreset("damascus", "دمشق", "سوريا", 33.5138, 36.2765, "Asia/Damascus"),
        CityPreset("baghdad", "بغداد", "العراق", 33.3152, 44.3661, "Asia/Baghdad"),
        CityPreset("sanaa", "صنعاء", "اليمن", 15.3694, 44.1910, "Asia/Aden"),
        CityPreset("khartoum", "الخرطوم", "السودان", 15.5007, 32.5599, "Africa/Khartoum"),
        CityPreset("tripoli", "طرابلس", "ليبيا", 32.8872, 13.1913, "Africa/Tripoli"),
        CityPreset("tunis", "تونس", "تونس", 36.8065, 10.1815, "Africa/Tunis"),
        CityPreset("algiers", "الجزائر", "الجزائر", 36.7538, 3.0588, "Africa/Algiers"),
        CityPreset("rabat", "الرباط", "المغرب", 34.0209, -6.8416, "Africa/Casablanca"),
        CityPreset("casablanca", "الدار البيضاء", "المغرب", 33.5731, -7.5898, "Africa/Casablanca"),
        CityPreset("istanbul", "إسطنبول", "تركيا", 41.0082, 28.9784, "Europe/Istanbul"),
        CityPreset("london", "لندن", "بريطانيا", 51.5072, -0.1276, "Europe/London"),
        CityPreset("paris", "باريس", "فرنسا", 48.8566, 2.3522, "Europe/Paris"),
        CityPreset("newyork", "نيويورك", "أمريكا", 40.7128, -74.0060, "America/New_York")
    )

    val default: CityPreset = all.first { it.id == "makkah" }

    fun findById(id: String): CityPreset = all.firstOrNull { it.id == id } ?: default

    fun findNearest(lat: Double, lon: Double): CityPreset =
        all.minByOrNull { PrayerTimeCalculator.distanceKm(lat, lon, it.latitude, it.longitude) } ?: default
}

data class PrayerTimeEntry(
    val type: PrayerType,
    val timeMillis: Long,
    val hour24: Int,
    val minute: Int
)

data class DayPrayerSchedule(
    val dateKey: String,
    val entries: List<PrayerTimeEntry>,
    val timeZone: TimeZone
) {
    fun entryFor(type: PrayerType): PrayerTimeEntry = entries.first { it.type == type }
}

data class NextPrayerInfo(
    val nextPrayer: PrayerTimeEntry,
    val previousPrayerMillis: Long,
    val remainingMillis: Long,
    val progress: Float,
    val isNextDayFajr: Boolean
)

data class UserSettings(
    val cityId: String = CityPresets.default.id,
    val useCustomGps: Boolean = false,
    val customCityName: String = "",
    val customLat: Double = CityPresets.default.latitude,
    val customLon: Double = CityPresets.default.longitude,
    val calculationMethod: CalculationMethod = CalculationMethod.UMM_AL_QURA,
    val asrMadhab: AsrMadhab = AsrMadhab.SHAFI,
    val hijriOffsetDays: Int = 0,
    val use24HourFormat: Boolean = false,
    val adhanTone: AdhanTone = AdhanTone.HIJAZ,
    val reminderMinutesBefore: Int = 10,
    val prayerAlertModes: Map<PrayerType, AlertMode> = mapOf(
        PrayerType.FAJR to AlertMode.ADHAN,
        PrayerType.SUNRISE to AlertMode.OFF,
        PrayerType.DHUHR to AlertMode.ADHAN,
        PrayerType.ASR to AlertMode.ADHAN,
        PrayerType.MAGHRIB to AlertMode.ADHAN,
        PrayerType.ISHA to AlertMode.ADHAN
    ),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val prayedDateKey: String = "",
    val prayedSet: Set<PrayerType> = emptySet()
) {
    val activeCityName: String
        get() = if (useCustomGps && customCityName.isNotBlank()) customCityName
        else CityPresets.findById(cityId).arabicName

    val activeCountryName: String
        get() = if (useCustomGps) "موقعك الحالي"
        else CityPresets.findById(cityId).countryArabic

    val activeLatitude: Double
        get() = if (useCustomGps) customLat else CityPresets.findById(cityId).latitude

    val activeLongitude: Double
        get() = if (useCustomGps) customLon else CityPresets.findById(cityId).longitude

    val activeTimeZone: TimeZone
        get() = if (useCustomGps) TimeZone.getDefault()
        else TimeZone.getTimeZone(CityPresets.findById(cityId).timeZoneId)

    fun alertModeFor(type: PrayerType): AlertMode = prayerAlertModes[type] ?: AlertMode.OFF
}

fun formatPrayerClock(hour24: Int, minute: Int, use24Hour: Boolean): String {
    return if (use24Hour) {
        String.format("%02d:%02d", hour24, minute)
    } else {
        val period = if (hour24 < 12) "ص" else "م"
        val h12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        String.format("%d:%02d %s", h12, minute, period)
    }
}

fun formatTimeParts(hour24: Int, minute: Int, second: Int, use24Hour: Boolean): Triple<String, String, String> {
    return if (use24Hour) {
        Triple(String.format("%02d:%02d", hour24, minute), String.format("%02d", second), "")
    } else {
        val period = if (hour24 < 12) "صباحاً" else "مساءً"
        val h12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        Triple(String.format("%d:%02d", h12, minute), String.format("%02d", second), period)
    }
}

fun formatCountdown(millis: Long): String {
    val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
    val h = totalSeconds / 3600L
    val m = (totalSeconds % 3600L) / 60L
    val s = totalSeconds % 60L
    return String.format("%02d:%02d:%02d", h, m, s)
}

fun dateKeyFor(calendar: Calendar): String {
    val y = calendar.get(Calendar.YEAR)
    val m = calendar.get(Calendar.MONTH) + 1
    val d = calendar.get(Calendar.DAY_OF_MONTH)
    return String.format("%04d-%02d-%02d", y, m, d)
}
