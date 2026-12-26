package com.example.domain

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object PrayerTimeCalculator {

    const val KAABA_LAT = 21.422487
    const val KAABA_LON = 39.826206

    fun calculateDaySchedule(
        year: Int,
        monthZeroBased: Int,
        dayOfMonth: Int,
        latitude: Double,
        longitude: Double,
        timeZone: TimeZone,
        method: CalculationMethod,
        madhab: AsrMadhab
    ): DayPrayerSchedule {
        val baseCal = Calendar.getInstance(timeZone).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val tzHours = timeZone.getOffset(baseCal.timeInMillis) / 3600000.0
        val jd = julianDate(year, monthZeroBased + 1, dayOfMonth) - longitude / (15.0 * 24.0)

        val dhuhr = midDay(jd, 0.5)
        val sunriseOffset = sunAngleTime(jd, 0.25, 0.833, latitude, ccw = true)
        val sunsetOffset = sunAngleTime(jd, 0.75, 0.833, latitude, ccw = false)
        val fajrOffset = sunAngleTime(jd, 0.20, method.fajrAngle, latitude, ccw = true)
        val asrOffset = asrTime(jd, 0.54, madhab.shadowFactor.toDouble(), latitude)

        var fajrHours = fixHour(fajrOffset + tzHours - longitude / 15.0)
        var sunriseHours = fixHour(sunriseOffset + tzHours - longitude / 15.0)
        val dhuhrHours = fixHour(dhuhr + tzHours - longitude / 15.0)
        val asrHours = fixHour(asrOffset + tzHours - longitude / 15.0)
        val maghribHours = fixHour(sunsetOffset + tzHours - longitude / 15.0)

        val ishaHours = if (method.ishaMinutesAfterMaghrib != null) {
            fixHour(maghribHours + method.ishaMinutesAfterMaghrib / 60.0)
        } else {
            val ishaAngle = method.ishaAngle ?: 17.0
            val ishaOffset = sunAngleTime(jd, 0.75, ishaAngle, latitude, ccw = false)
            fixHour(ishaOffset + tzHours - longitude / 15.0)
        }

        // High-latitude safety (e.g. northern summer) using angle/night fallback
        val nightDuration = fixHour(sunriseHours - maghribHours)
        if (fajrHours.isNaN()) {
            fajrHours = fixHour(sunriseHours - nightDuration * (method.fajrAngle / 60.0))
        }
        val finalIsha = if (ishaHours.isNaN()) {
            val angle = method.ishaAngle ?: 17.0
            fixHour(maghribHours + nightDuration * (angle / 60.0))
        } else ishaHours

        // Guard against any NaN sunrise at extreme latitudes
        if (sunriseHours.isNaN()) sunriseHours = 6.0

        val rawMap = listOf(
            PrayerType.FAJR to fajrHours,
            PrayerType.SUNRISE to sunriseHours,
            PrayerType.DHUHR to dhuhrHours,
            PrayerType.ASR to asrHours,
            PrayerType.MAGHRIB to maghribHours,
            PrayerType.ISHA to finalIsha
        )

        val entries = rawMap.map { (type, rawHour) ->
            val safeHour = if (rawHour.isNaN()) 12.0 else rawHour
            val totalMinutes = (safeHour * 60.0).roundToInt()
            val normalizedMinutes = ((totalMinutes % 1440) + 1440) % 1440
            val h = normalizedMinutes / 60
            val m = normalizedMinutes % 60
            val cal = Calendar.getInstance(timeZone).apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, monthZeroBased)
                set(Calendar.DAY_OF_MONTH, dayOfMonth)
                set(Calendar.HOUR_OF_DAY, h)
                set(Calendar.MINUTE, m)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            PrayerTimeEntry(
                type = type,
                timeMillis = cal.timeInMillis,
                hour24 = h,
                minute = m
            )
        }

        return DayPrayerSchedule(
            dateKey = dateKeyFor(baseCal),
            entries = entries,
            timeZone = timeZone
        )
    }

    fun calculateScheduleForMillis(nowMillis: Long, settings: UserSettings): DayPrayerSchedule {
        val tz = settings.activeTimeZone
        val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
        return calculateDaySchedule(
            year = cal.get(Calendar.YEAR),
            monthZeroBased = cal.get(Calendar.MONTH),
            dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
            latitude = settings.activeLatitude,
            longitude = settings.activeLongitude,
            timeZone = tz,
            method = settings.calculationMethod,
            madhab = settings.asrMadhab
        )
    }

    fun computeNextPrayer(nowMillis: Long, settings: UserSettings): NextPrayerInfo {
        val tz = settings.activeTimeZone
        val todayCal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
        val todaySchedule = calculateDaySchedule(
            todayCal.get(Calendar.YEAR),
            todayCal.get(Calendar.MONTH),
            todayCal.get(Calendar.DAY_OF_MONTH),
            settings.activeLatitude,
            settings.activeLongitude,
            tz,
            settings.calculationMethod,
            settings.asrMadhab
        )

        val nextEntryIndex = todaySchedule.entries.indexOfFirst { it.timeMillis > nowMillis }
        return if (nextEntryIndex >= 0) {
            val nextEntry = todaySchedule.entries[nextEntryIndex]
            val prevMillis = if (nextEntryIndex > 0) {
                todaySchedule.entries[nextEntryIndex - 1].timeMillis
            } else {
                val yCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -1) }
                calculateDaySchedule(
                    yCal.get(Calendar.YEAR),
                    yCal.get(Calendar.MONTH),
                    yCal.get(Calendar.DAY_OF_MONTH),
                    settings.activeLatitude,
                    settings.activeLongitude,
                    tz,
                    settings.calculationMethod,
                    settings.asrMadhab
                ).entryFor(PrayerType.ISHA).timeMillis
            }
            val span = (nextEntry.timeMillis - prevMillis).coerceAtLeast(1L)
            val elapsed = (nowMillis - prevMillis).coerceIn(0L, span)
            NextPrayerInfo(
                nextPrayer = nextEntry,
                previousPrayerMillis = prevMillis,
                remainingMillis = (nextEntry.timeMillis - nowMillis).coerceAtLeast(0L),
                progress = elapsed.toFloat() / span.toFloat(),
                isNextDayFajr = false
            )
        } else {
            val tCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
            val tomorrowSchedule = calculateDaySchedule(
                tCal.get(Calendar.YEAR),
                tCal.get(Calendar.MONTH),
                tCal.get(Calendar.DAY_OF_MONTH),
                settings.activeLatitude,
                settings.activeLongitude,
                tz,
                settings.calculationMethod,
                settings.asrMadhab
            )
            val nextEntry = tomorrowSchedule.entryFor(PrayerType.FAJR)
            val prevMillis = todaySchedule.entryFor(PrayerType.ISHA).timeMillis
            val span = (nextEntry.timeMillis - prevMillis).coerceAtLeast(1L)
            val elapsed = (nowMillis - prevMillis).coerceIn(0L, span)
            NextPrayerInfo(
                nextPrayer = nextEntry,
                previousPrayerMillis = prevMillis,
                remainingMillis = (nextEntry.timeMillis - nowMillis).coerceAtLeast(0L),
                progress = elapsed.toFloat() / span.toFloat(),
                isNextDayFajr = true
            )
        }
    }

    /** Forward azimuth (degrees clockwise from true North) toward the Kaaba in Makkah. */
    fun qiblaBearingDegrees(latitude: Double, longitude: Double): Double {
        val phi1 = Math.toRadians(latitude)
        val phi2 = Math.toRadians(KAABA_LAT)
        val deltaLambda = Math.toRadians(KAABA_LON - longitude)
        val y = sin(deltaLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLambda)
        val theta = Math.toDegrees(atan2(y, x))
        return (theta + 360.0) % 360.0
    }

    /** Great-circle distance in kilometers using Haversine formula. */
    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        return 2 * r * atan2(sqrt(a), sqrt(1 - a))
    }

    fun distanceToKaabaKm(latitude: Double, longitude: Double): Double =
        distanceKm(latitude, longitude, KAABA_LAT, KAABA_LON)

    // --- Astronomical helpers (Jean Meeus / PrayTimes) ---

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sinD(g) + 0.020 * sinD(2 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = atan2D(cosD(e) * sinD(l), cosD(l)) / 15.0
        val eqt = q / 15.0 - fixHour(ra)
        val decl = asinD(sinD(e) * sinD(l))
        return decl to eqt
    }

    private fun midDay(jd: Double, portion: Double): Double {
        val eqt = sunPosition(jd + portion).second
        return fixHour(12.0 - eqt)
    }

    private fun sunAngleTime(
        jd: Double,
        portion: Double,
        angle: Double,
        lat: Double,
        ccw: Boolean
    ): Double {
        val decl = sunPosition(jd + portion).first
        val noon = midDay(jd, portion)
        val cosH = (-sinD(angle) - sinD(decl) * sinD(lat)) / (cosD(decl) * cosD(lat))
        if (cosH < -1.0 || cosH > 1.0) return Double.NaN
        val t = (1.0 / 15.0) * acosD(cosH)
        return noon + if (ccw) -t else t
    }

    private fun asrTime(jd: Double, portion: Double, factor: Double, lat: Double): Double {
        val decl = sunPosition(jd + portion).first
        val angle = -acotD(factor + tanD(abs(lat - decl)))
        return sunAngleTime(jd, portion, angle, lat, ccw = false)
    }

    private fun fixAngle(a: Double): Double = a - 360.0 * floor(a / 360.0)
    private fun fixHour(h: Double): Double = h - 24.0 * floor(h / 24.0)
    private fun sinD(d: Double): Double = sin(Math.toRadians(d))
    private fun cosD(d: Double): Double = cos(Math.toRadians(d))
    private fun tanD(d: Double): Double = kotlin.math.tan(Math.toRadians(d))
    private fun asinD(x: Double): Double = Math.toDegrees(asin(x.coerceIn(-1.0, 1.0)))
    private fun acosD(x: Double): Double = Math.toDegrees(acos(x.coerceIn(-1.0, 1.0)))
    private fun atan2D(y: Double, x: Double): Double = Math.toDegrees(atan2(y, x))
    private fun acotD(x: Double): Double = Math.toDegrees(atan(1.0 / x))
}
