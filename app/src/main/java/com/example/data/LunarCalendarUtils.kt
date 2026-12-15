package com.example.data

import android.icu.util.Calendar as IcuCalendar
import android.icu.util.ChineseCalendar
import android.icu.util.GregorianCalendar as IcuGregorianCalendar
import java.util.Locale

data class LunarDateInfo(
    val lunarYear: Int,
    val lunarMonth: Int, // 1..12
    val isLeapMonth: Boolean,
    val lunarDay: Int,
    val gregorianDateKey: String,
) {
    val monthBucketKey: String
        get() = String.format(
            Locale.US,
            "%04d-%02d-%s",
            lunarYear,
            lunarMonth,
            if (isLeapMonth) "L" else "N",
        )
}

data class LunarMonthSpan(
    val lunarYear: Int,
    val lunarMonth: Int,
    val isLeapMonth: Boolean,
    val startDateKey: String,
    val endDateKey: String,
) {
    val bucketKey: String
        get() = String.format(
            Locale.US,
            "%04d-%02d-%s",
            lunarYear,
            lunarMonth,
            if (isLeapMonth) "L" else "N",
        )

    val displayName: String
        get() = LunarCalendarUtils.formatLunarMonthName(lunarMonth, isLeapMonth)

    val shortChartLabel: String
        get() = LunarCalendarUtils.formatLunarChartLabel(lunarMonth, isLeapMonth)

    val gregorianSpanLabel: String
        get() {
            val startShort = WorkDateUtils.formatShortDate(startDateKey)
            val endShort = WorkDateUtils.formatShortDate(endDateKey)
            return "$startShort–$endShort"
        }
}

data class LunarYearRange(
    val lunarYear: Int,
    val startDateKey: String,
    val endDateKey: String,
    val months: List<LunarMonthSpan>,
) {
    val ganzhiLabel: String
        get() = LunarCalendarUtils.formatGanZhiZodiac(lunarYear)
}

object LunarCalendarUtils {

    private const val EXTENDED_YEAR_OFFSET = 2637

    private val heavenlyStems = listOf("甲", "乙", "丙", "丁", "戊", "己", "庚", "辛", "壬", "癸")
    private val earthlyBranches = listOf("子", "丑", "寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥")
    private val zodiacAnimals = listOf("鼠", "牛", "虎", "兔", "龙", "蛇", "马", "羊", "猴", "鸡", "狗", "猪")

    private val lunarMonthNames = listOf(
        "正月", "二月", "三月", "四月", "五月", "六月",
        "七月", "八月", "九月", "十月", "冬月", "腊月",
    )

    private val lunarChartShortNames = listOf(
        "正", "二", "三", "四", "五", "六",
        "七", "八", "九", "十", "冬", "腊",
    )

    fun currentLunarYear(): Int = toLunarDate(WorkDateUtils.todayKey()).lunarYear

    fun currentLunarMonthBucketKey(): String = toLunarDate(WorkDateUtils.todayKey()).monthBucketKey

    fun formatLunarYearTitle(lunarYear: Int): String = "农历${lunarYear}年"

    fun parseLunarMonthBucketKey(bucketKey: String): Triple<Int, Int, Boolean> {
        val parts = bucketKey.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: currentLunarYear()
        val month = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 12) ?: 1
        val isLeap = parts.getOrNull(2) == "L"
        return Triple(year, month, isLeap)
    }

    fun formatLunarMonthTitle(bucketKey: String): String {
        val (year, month, isLeap) = parseLunarMonthBucketKey(bucketKey)
        return "农历${year}年${formatLunarMonthName(month, isLeap)}"
    }

    fun formatGanZhiZodiac(lunarYear: Int): String {
        val offset = lunarYear - 4
        val stem = heavenlyStems[Math.floorMod(offset, 10)]
        val branch = earthlyBranches[Math.floorMod(offset, 12)]
        val zodiac = zodiacAnimals[Math.floorMod(offset, 12)]
        return "${stem}${branch}${zodiac}年"
    }

    fun formatLunarMonthName(lunarMonth: Int, isLeapMonth: Boolean): String {
        val base = lunarMonthNames.getOrElse(lunarMonth - 1) { "${lunarMonth}月" }
        return if (isLeapMonth) "闰$base" else base
    }

    fun formatLunarChartLabel(lunarMonth: Int, isLeapMonth: Boolean): String {
        val base = lunarChartShortNames.getOrElse(lunarMonth - 1) { "$lunarMonth" }
        return if (isLeapMonth) "闰$base" else base
    }

    fun formatLunarDayName(lunarDay: Int): String {
        val digits = listOf("一", "二", "三", "四", "五", "六", "七", "八", "九", "十")
        return when {
            lunarDay <= 0 -> ""
            lunarDay <= 10 -> "初${digits[lunarDay - 1]}"
            lunarDay < 20 -> "十${digits[lunarDay - 11]}"
            lunarDay == 20 -> "二十"
            lunarDay < 30 -> "廿${digits[lunarDay - 21]}"
            lunarDay == 30 -> "三十"
            else -> "${lunarDay}"
        }
    }

    fun findLunarMonthSpan(bucketKey: String): LunarMonthSpan? {
        val (year, _, _) = parseLunarMonthBucketKey(bucketKey)
        return buildLunarYearRange(year).months.firstOrNull { it.bucketKey == bucketKey }
    }

    fun shiftLunarMonth(bucketKey: String, deltaMonths: Int): String {
        if (deltaMonths == 0) return bucketKey
        val (year, _, _) = parseLunarMonthBucketKey(bucketKey)
        val combinedMonths = buildList {
            addAll(buildLunarYearRange((year - 1).coerceAtLeast(1950)).months)
            addAll(buildLunarYearRange(year).months)
            addAll(buildLunarYearRange((year + 1).coerceAtMost(2099)).months)
        }
        val currentIdx = combinedMonths.indexOfFirst { it.bucketKey == bucketKey }
        if (currentIdx == -1) return bucketKey
        val targetIdx = (currentIdx + deltaMonths).coerceIn(0, combinedMonths.lastIndex)
        return combinedMonths[targetIdx].bucketKey
    }

    fun toLunarDate(dateKey: String): LunarDateInfo {
        val parts = dateKey.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val month = parts.getOrNull(1)?.toIntOrNull() ?: 1
        val day = parts.getOrNull(2)?.toIntOrNull() ?: 1

        val gCal = IcuGregorianCalendar(year, month - 1, day, 12, 0, 0)
        val lunar = ChineseCalendar()
        lunar.timeInMillis = gCal.timeInMillis

        val extYear = lunar.get(IcuCalendar.EXTENDED_YEAR)
        val lYear = extYear - EXTENDED_YEAR_OFFSET
        val lMonth = lunar.get(IcuCalendar.MONTH) + 1
        val isLeap = lunar.get(ChineseCalendar.IS_LEAP_MONTH) == 1
        val lDay = lunar.get(IcuCalendar.DAY_OF_MONTH)

        return LunarDateInfo(
            lunarYear = lYear,
            lunarMonth = lMonth,
            isLeapMonth = isLeap,
            lunarDay = lDay,
            gregorianDateKey = dateKey,
        )
    }

    fun buildLunarYearRange(lunarYear: Int): LunarYearRange {
        val lunar = ChineseCalendar()
        lunar.clear()
        lunar.set(IcuCalendar.EXTENDED_YEAR, lunarYear + EXTENDED_YEAR_OFFSET)
        lunar.set(IcuCalendar.MONTH, 0)
        lunar.set(ChineseCalendar.IS_LEAP_MONTH, 0)
        lunar.set(IcuCalendar.DAY_OF_MONTH, 1)
        lunar.set(IcuCalendar.HOUR_OF_DAY, 12)
        lunar.set(IcuCalendar.MINUTE, 0)
        lunar.set(IcuCalendar.SECOND, 0)
        lunar.set(IcuCalendar.MILLISECOND, 0)

        val gCal = IcuGregorianCalendar()
        gCal.timeInMillis = lunar.timeInMillis

        val monthSpans = mutableListOf<LunarMonthSpan>()
        var currentMonth = -1
        var currentIsLeap = false
        var monthStartKey = ""
        var lastDateKey = ""
        var firstDateKey = ""

        // A lunar year is at most 385 days; iterate safely up to 400 days
        for (i in 0 until 400) {
            lunar.timeInMillis = gCal.timeInMillis
            val extYear = lunar.get(IcuCalendar.EXTENDED_YEAR)
            if (extYear - EXTENDED_YEAR_OFFSET != lunarYear) {
                break
            }
            val dateKey = formatIcuGregorianDate(gCal)
            if (firstDateKey.isEmpty()) firstDateKey = dateKey

            val m = lunar.get(IcuCalendar.MONTH) + 1
            val leap = lunar.get(ChineseCalendar.IS_LEAP_MONTH) == 1

            if (m != currentMonth || leap != currentIsLeap) {
                if (currentMonth != -1) {
                    monthSpans.add(
                        LunarMonthSpan(
                            lunarYear = lunarYear,
                            lunarMonth = currentMonth,
                            isLeapMonth = currentIsLeap,
                            startDateKey = monthStartKey,
                            endDateKey = lastDateKey,
                        )
                    )
                }
                currentMonth = m
                currentIsLeap = leap
                monthStartKey = dateKey
            }
            lastDateKey = dateKey
            gCal.add(IcuCalendar.DAY_OF_MONTH, 1)
        }

        if (currentMonth != -1) {
            monthSpans.add(
                LunarMonthSpan(
                    lunarYear = lunarYear,
                    lunarMonth = currentMonth,
                    isLeapMonth = currentIsLeap,
                    startDateKey = monthStartKey,
                    endDateKey = lastDateKey,
                )
            )
        }

        return LunarYearRange(
            lunarYear = lunarYear,
            startDateKey = firstDateKey,
            endDateKey = lastDateKey,
            months = monthSpans,
        )
    }

    data class ClippedLunarMonthSpan(
        val span: LunarMonthSpan,
        val clippedStartDateKey: String,
        val clippedEndDateKey: String,
        val isPartial: Boolean,
    )

    fun buildLunarMonthSpansInRange(
        rangeStartKey: String,
        rangeEndKey: String,
    ): List<ClippedLunarMonthSpan> {
        if (rangeStartKey.length < 10 || rangeEndKey.length < 10 || rangeStartKey > rangeEndKey) {
            return emptyList()
        }
        val startLunarYear = toLunarDate(rangeStartKey).lunarYear
        val endLunarYear = toLunarDate(rangeEndKey).lunarYear
        val allSpans = (startLunarYear..endLunarYear).flatMap { buildLunarYearRange(it).months }
        return allSpans.mapNotNull { span ->
            if (span.endDateKey < rangeStartKey || span.startDateKey > rangeEndKey) {
                null
            } else {
                val clippedStart = if (span.startDateKey > rangeStartKey) span.startDateKey else rangeStartKey
                val clippedEnd = if (span.endDateKey < rangeEndKey) span.endDateKey else rangeEndKey
                ClippedLunarMonthSpan(
                    span = span,
                    clippedStartDateKey = clippedStart,
                    clippedEndDateKey = clippedEnd,
                    isPartial = clippedStart != span.startDateKey || clippedEnd != span.endDateKey,
                )
            }
        }
    }

    private fun formatIcuGregorianDate(gCal: IcuGregorianCalendar): String {
        val y = gCal.get(IcuCalendar.YEAR)
        val m = gCal.get(IcuCalendar.MONTH) + 1
        val d = gCal.get(IcuCalendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }
}
