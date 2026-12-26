package com.example

import com.example.domain.AsrMadhab
import com.example.domain.CalculationMethod
import com.example.domain.HijriCalendar
import com.example.domain.PrayerTimeCalculator
import com.example.domain.PrayerType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class PrayerCalculatorTest {

    @Test
    fun makkahScheduleIsOrderedAndReasonable() {
        val schedule = PrayerTimeCalculator.calculateDaySchedule(
            year = 2026,
            monthZeroBased = 11, // December
            dayOfMonth = 26,
            latitude = 21.4225,
            longitude = 39.8262,
            timeZone = TimeZone.getTimeZone("Asia/Riyadh"),
            method = CalculationMethod.UMM_AL_QURA,
            madhab = AsrMadhab.SHAFI
        )
        val times = schedule.entries.map { it.timeMillis }
        for (i in 0 until times.size - 1) {
            assertTrue("Prayer $i must precede ${i + 1}", times[i] < times[i + 1])
        }
        val fajr = schedule.entryFor(PrayerType.FAJR)
        val dhuhr = schedule.entryFor(PrayerType.DHUHR)
        val maghrib = schedule.entryFor(PrayerType.MAGHRIB)
        val isha = schedule.entryFor(PrayerType.ISHA)

        assertTrue("Fajr hour expected 5..6, got ${fajr.hour24}", fajr.hour24 in 5..6)
        assertTrue("Dhuhr hour expected 12..13, got ${dhuhr.hour24}", dhuhr.hour24 in 12..13)
        assertTrue("Maghrib hour expected 17..18, got ${maghrib.hour24}", maghrib.hour24 in 17..18)
        // Umm al-Qura Isha = Maghrib + 90 minutes
        val diffMin = (isha.timeMillis - maghrib.timeMillis) / 60_000L
        assertEquals(90L, diffMin)
    }

    @Test
    fun cairoQiblaBearingIsSoutheast() {
        val bearing = PrayerTimeCalculator.qiblaBearingDegrees(30.0444, 31.2357)
        assertTrue("Cairo Qibla should be ~136°, got $bearing", bearing in 134.0..138.0)
    }

    @Test
    fun hijriRoundTripConsistent() {
        val h = HijriCalendar.gregorianToHijri(2026, 12, 26)
        val jdn = HijriCalendar.hijriToJdn(h.year, h.month, h.day)
        val g = HijriCalendar.jdnToGregorian(jdn)
        assertEquals(2026, g.year)
        assertEquals(12, g.month)
        assertEquals(26, g.day)
    }

    @Test
    fun recommendedMethodsMatchCountries() {
        assertEquals(CalculationMethod.UMM_AL_QURA, CalculationMethod.recommendedForCountry("SA"))
        assertEquals(CalculationMethod.EGYPTIAN, CalculationMethod.recommendedForCountry("EG"))
        assertEquals(CalculationMethod.DUBAI, CalculationMethod.recommendedForCountry("AE"))
        assertEquals(CalculationMethod.KARACHI, CalculationMethod.recommendedForCountry("PK"))
        assertEquals(CalculationMethod.ISNA, CalculationMethod.recommendedForCountry("US"))
    }
}
