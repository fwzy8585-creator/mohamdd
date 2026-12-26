package com.example.domain

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.floor

data class HijriDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..30
) {
    val monthName: String get() = HijriCalendar.hijriMonths[(month - 1).coerceIn(0, 11)]

    fun formatted(): String = "$day $monthName $year هـ"
}

data class GregorianDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int,   // 1..31
    val dayOfWeek: Int // Calendar.SUNDAY..Calendar.SATURDAY
) {
    val monthName: String get() = HijriCalendar.gregorianMonths[(month - 1).coerceIn(0, 11)]
    val weekdayName: String get() = HijriCalendar.arabicWeekdays[(dayOfWeek - 1).coerceIn(0, 6)]

    fun formatted(): String = "$weekdayName، $day $monthName $year م"
    fun formattedShort(): String = "$day $monthName $year م"
}

data class CalendarDayCell(
    val gregorian: GregorianDate,
    val hijri: HijriDate,
    val isCurrentMonth: Boolean,
    val isToday: Boolean,
    val isFriday: Boolean,
    val occasionName: String? = null
)

data class IslamicOccasion(
    val name: String,
    val description: String,
    val hijriMonth: Int,
    val hijriDay: Int,
    val daysRemaining: Int,
    val nextHijriDate: HijriDate,
    val nextGregorianDate: GregorianDate
)

object HijriCalendar {

    val hijriMonths = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    val gregorianMonths = listOf(
        "يناير", "فبراير", "مارس", "أبريل",
        "مايو", "يونيو", "يوليو", "أغسطس",
        "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    val arabicWeekdays = listOf(
        "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"
    )

    val shortWeekdaysSatFirst = listOf(
        "س", "ح", "ن", "ث", "ر", "خ", "ج"
    )

    private val rawOccasions = listOf(
        Triple("رأس السنة الهجرية", "بداية العام الهجري الجديد", 1 to 1),
        Triple("يوم عاشوراء", "العاشر من محرم", 1 to 10),
        Triple("المولد النبوي الشريف", "الثاني عشر من ربيع الأول", 3 to 12),
        Triple("الإسراء والمعراج", "السابع والعشرون من رجب", 7 to 27),
        Triple("ليلة النصف من شعبان", "الخامس عشر من شعبان", 8 to 15),
        Triple("أول أيام رمضان المبارك", "بداية شهر الصيام", 9 to 1),
        Triple("ليلة القدر (المتحراة)", "السابع والعشرون من رمضان", 9 to 27),
        Triple("عيد الفطر المبارك", "أول أيام شهر شوال", 10 to 1),
        Triple("يوم عرفة", "التاسع من ذي الحجة", 12 to 9),
        Triple("عيد الأضحى المبارك", "العاشر من ذي الحجة", 12 to 10)
    )

    fun occasionFor(hijri: HijriDate): String? =
        rawOccasions.firstOrNull { it.third.first == hijri.month && it.third.second == hijri.day }?.first

    fun gregorianFromCalendar(cal: Calendar): GregorianDate = GregorianDate(
        year = cal.get(Calendar.YEAR),
        month = cal.get(Calendar.MONTH) + 1,
        day = cal.get(Calendar.DAY_OF_MONTH),
        dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
    )

    fun hijriFromMillis(millis: Long, timeZone: TimeZone, offsetDays: Int = 0): HijriDate {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = millis
            add(Calendar.DAY_OF_MONTH, offsetDays)
        }
        return gregorianToHijri(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun gregorianToJdn(year: Int, month: Int, day: Int): Long {
        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3
        return day.toLong() + (153L * m + 2L) / 5L + 365L * y + y / 4L - y / 100L + y / 400L - 32045L
    }

    fun jdnToGregorian(jdn: Long): GregorianDate {
        val l = jdn + 68569L
        val n = (4L * l) / 146097L
        val l1 = l - (146097L * n + 3L) / 4L
        val i = (4000L * (l1 + 1L)) / 1461001L
        val l2 = l1 - (1461L * i) / 4L + 31L
        val j = (80L * l2) / 2447L
        val d = (l2 - (2447L * j) / 80L).toInt()
        val l3 = j / 11L
        val m = (j + 2L - 12L * l3).toInt()
        val y = (100L * (n - 49L) + i + l3).toInt()
        // JDN % 7: 0=Mon..6=Sun -> Calendar: Sun=1..Sat=7
        val dow = (((jdn + 1L) % 7L + 7L) % 7L).toInt() + 1
        return GregorianDate(y, m, d, dow)
    }

    /** Kuwaiti / Islamic tabular conversion (accurate within 0-1 day worldwide, offset-adjustable). */
    fun gregorianToHijri(year: Int, month: Int, day: Int): HijriDate {
        val jdn = gregorianToJdn(year, month, day)
        return jdnToHijri(jdn)
    }

    fun jdnToHijri(jdn: Long): HijriDate {
        val l = jdn - 1948440L + 10632L
        val n = (l - 1L) / 10631L
        val l1 = l - 10631L * n + 354L
        val j = ((10985L - l1) / 5316L) * ((50L * l1) / 17719L) +
            (l1 / 5670L) * ((43L * l1) / 15238L)
        val l2 = l1 - ((30L - j) / 15L) * ((17719L * j) / 50L) -
            (j / 16L) * ((15238L * j) / 43L) + 29L
        val month = ((24L * l2) / 709L).toInt()
        val day = (l2 - (709L * month) / 24L).toInt()
        val year = (30L * n + j - 30L).toInt()
        return HijriDate(year = year, month = month.coerceIn(1, 12), day = day.coerceIn(1, 30))
    }

    fun hijriToJdn(year: Int, month: Int, day: Int): Long {
        val m = month.toLong()
        val y = year.toLong()
        val d = day.toLong()
        return ((11L * y + 3L) / 30L) + 354L * y + 30L * m -
            ((m - 1L) / 2L) + d + 1948440L - 385L
    }

    fun hijriMonthLength(year: Int, month: Int): Int {
        val nextYear = if (month == 12) year + 1 else year
        val nextMonth = if (month == 12) 1 else month + 1
        return (hijriToJdn(nextYear, nextMonth, 1) - hijriToJdn(year, month, 1)).toInt()
    }

    fun gregorianMonthLength(year: Int, month: Int): Int {
        return when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if ((year % 4 == 0 && year % 100 != 0) || year % 400 == 0) 29 else 28
            else -> 30
        }
    }

    fun buildGregorianMonthCells(
        year: Int,
        month: Int,
        todayGreg: GregorianDate,
        hijriOffsetDays: Int
    ): List<CalendarDayCell> {
        val firstJdn = gregorianToJdn(year, month, 1)
        val firstDow = (((firstJdn + 1L) % 7L + 7L) % 7L).toInt() + 1 // Sun=1..Sat=7
        // Saturday-first index: Sat=0, Sun=1, Mon=2, Tue=3, Wed=4, Thu=5, Fri=6
        val leadingEmpty = firstDow % 7
        val totalDays = gregorianMonthLength(year, month)
        val cellsCount = if (leadingEmpty + totalDays <= 35) 35 else 42
        val startJdn = firstJdn - leadingEmpty

        return (0 until cellsCount).map { i ->
            val jdn = startJdn + i
            val greg = jdnToGregorian(jdn)
            val hijri = jdnToHijri(jdn + hijriOffsetDays)
            CalendarDayCell(
                gregorian = greg,
                hijri = hijri,
                isCurrentMonth = greg.month == month && greg.year == year,
                isToday = greg.year == todayGreg.year && greg.month == todayGreg.month && greg.day == todayGreg.day,
                isFriday = greg.dayOfWeek == Calendar.FRIDAY,
                occasionName = occasionFor(hijri)
            )
        }
    }

    fun buildHijriMonthCells(
        hijriYear: Int,
        hijriMonth: Int,
        todayGreg: GregorianDate,
        hijriOffsetDays: Int
    ): List<CalendarDayCell> {
        val firstHijriJdn = hijriToJdn(hijriYear, hijriMonth, 1)
        val firstGregJdn = firstHijriJdn - hijriOffsetDays
        val firstDow = (((firstGregJdn + 1L) % 7L + 7L) % 7L).toInt() + 1
        val leadingEmpty = firstDow % 7
        val totalDays = hijriMonthLength(hijriYear, hijriMonth)
        val cellsCount = if (leadingEmpty + totalDays <= 35) 35 else 42
        val startGregJdn = firstGregJdn - leadingEmpty

        return (0 until cellsCount).map { i ->
            val gregJdn = startGregJdn + i
            val greg = jdnToGregorian(gregJdn)
            val hijri = jdnToHijri(gregJdn + hijriOffsetDays)
            CalendarDayCell(
                gregorian = greg,
                hijri = hijri,
                isCurrentMonth = hijri.month == hijriMonth && hijri.year == hijriYear,
                isToday = greg.year == todayGreg.year && greg.month == todayGreg.month && greg.day == todayGreg.day,
                isFriday = greg.dayOfWeek == Calendar.FRIDAY,
                occasionName = occasionFor(hijri)
            )
        }
    }

    fun upcomingOccasions(todayGreg: GregorianDate, hijriOffsetDays: Int): List<IslamicOccasion> {
        val todayJdn = gregorianToJdn(todayGreg.year, todayGreg.month, todayGreg.day)
        val todayHijri = jdnToHijri(todayJdn + hijriOffsetDays)

        return rawOccasions.map { (name, desc, monthDay) ->
            val (hMonth, hDay) = monthDay
            var targetHijri = HijriDate(todayHijri.year, hMonth, hDay)
            var targetJdn = hijriToJdn(targetHijri.year, targetHijri.month, targetHijri.day) - hijriOffsetDays
            if (targetJdn < todayJdn) {
                targetHijri = HijriDate(todayHijri.year + 1, hMonth, hDay)
                targetJdn = hijriToJdn(targetHijri.year, targetHijri.month, targetHijri.day) - hijriOffsetDays
            }
            val diff = (targetJdn - todayJdn).toInt()
            IslamicOccasion(
                name = name,
                description = desc,
                hijriMonth = hMonth,
                hijriDay = hDay,
                daysRemaining = diff,
                nextHijriDate = targetHijri,
                nextGregorianDate = jdnToGregorian(targetJdn)
            )
        }.sortedBy { it.daysRemaining }
    }

    /** Formats a Hijri month span's corresponding Gregorian months label (e.g., ديسمبر 2026 / يناير 2027). */
    fun gregorianSpanForHijriMonth(hijriYear: Int, hijriMonth: Int, offsetDays: Int): String {
        val startJdn = hijriToJdn(hijriYear, hijriMonth, 1) - offsetDays
        val endJdn = startJdn + hijriMonthLength(hijriYear, hijriMonth) - 1
        val startG = jdnToGregorian(startJdn)
        val endG = jdnToGregorian(endJdn)
        return when {
            startG.year == endG.year && startG.month == endG.month ->
                "${startG.monthName} ${startG.year} م"
            startG.year == endG.year ->
                "${startG.monthName} - ${endG.monthName} ${startG.year} م"
            else ->
                "${startG.monthName} ${startG.year} - ${endG.monthName} ${endG.year} م"
        }
    }

    /** Formats a Gregorian month span's corresponding Hijri months label. */
    fun hijriSpanForGregorianMonth(year: Int, month: Int, offsetDays: Int): String {
        val startJdn = gregorianToJdn(year, month, 1) + offsetDays
        val endJdn = startJdn + gregorianMonthLength(year, month) - 1
        val startH = jdnToHijri(startJdn)
        val endH = jdnToHijri(endJdn)
        return when {
            startH.year == endH.year && startH.month == endH.month ->
                "${startH.monthName} ${startH.year} هـ"
            startH.year == endH.year ->
                "${startH.monthName} - ${endH.monthName} ${startH.year} هـ"
            else ->
                "${startH.monthName} ${startH.year} - ${endH.monthName} ${endH.year} هـ"
        }
    }

    fun formatDaysRemaining(days: Int): String = when (days) {
        0 -> "اليوم"
        1 -> "غداً"
        2 -> "بعد يومين"
        in 3..10 -> "بعد $days أيام"
        else -> "بعد $days يوماً"
    }
}
