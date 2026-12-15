package com.example.data

import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

data class CalendarDayCell(
    val dateKey: String,
    val dayOfMonth: Int,
    val isCurrentMonth: Boolean,
    val isToday: Boolean,
    val isFuture: Boolean,
)

object WorkDateUtils {

    fun todayKey(): String = formatCalendar(Calendar.getInstance())

    fun currentMonthKey(): String = todayKey().substring(0, 7)

    fun currentYear(): Int = todayKey().substring(0, 4).toIntOrNull()
        ?: Calendar.getInstance().get(Calendar.YEAR)

    fun monthKeyFromDate(dateKey: String): String =
        if (dateKey.length >= 7) dateKey.substring(0, 7) else currentMonthKey()

    fun yearFromMonthKey(monthKey: String): Int =
        parseMonth(monthKey).first

    fun monthKeyFor(year: Int, month1Based: Int): String =
        String.format(Locale.US, "%04d-%02d", year, month1Based.coerceIn(1, 12))

    fun yearPrefix(year: Int): String = String.format(Locale.US, "%04d-", year)

    fun formatCalendar(cal: Calendar): String {
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    fun parseDate(dateKey: String): Calendar {
        val parts = dateKey.split("-")
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        if (parts.size == 3) {
            val year = parts[0].toIntOrNull() ?: cal.get(Calendar.YEAR)
            val month = (parts[1].toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
            val day = parts[2].toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)
            cal.set(year, month, day)
        }
        return cal
    }

    fun parseMonth(monthKey: String): Pair<Int, Int> {
        val parts = monthKey.split("-")
        val now = Calendar.getInstance()
        val year = parts.getOrNull(0)?.toIntOrNull() ?: now.get(Calendar.YEAR)
        val month1Based = parts.getOrNull(1)?.toIntOrNull() ?: (now.get(Calendar.MONTH) + 1)
        return year to month1Based
    }

    fun formatMonthTitle(monthKey: String): String {
        val (year, month) = parseMonth(monthKey)
        return "${year}年${month}月"
    }

    fun formatYearTitle(year: Int): String = "${year}年"

    fun shiftMonth(monthKey: String, deltaMonths: Int): String {
        val (year, month) = parseMonth(monthKey)
        val cal = Calendar.getInstance()
        cal.set(year, month - 1, 1, 0, 0, 0)
        cal.add(Calendar.MONTH, deltaMonths)
        return String.format(
            Locale.US,
            "%04d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
        )
    }

    fun endDateOfMonth(monthKey: String): String {
        val (year, month1Based) = parseMonth(monthKey)
        val cal = Calendar.getInstance().apply {
            set(year, month1Based - 1, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", year, month1Based, maxDay)
    }

    data class ClippedGregorianMonthSpan(
        val monthKey: String,
        val year: Int,
        val monthNumber: Int,
        val startDateKey: String,
        val endDateKey: String,
        val isPartial: Boolean,
    )

    fun buildGregorianMonthSpansInRange(
        rangeStartKey: String,
        rangeEndKey: String,
    ): List<ClippedGregorianMonthSpan> {
        if (rangeStartKey.length < 7 || rangeEndKey.length < 7 || rangeStartKey > rangeEndKey) {
            return emptyList()
        }
        val endMonthKey = monthKeyFromDate(rangeEndKey)
        val spans = mutableListOf<ClippedGregorianMonthSpan>()
        var cursorMonthKey = monthKeyFromDate(rangeStartKey)
        // Safety bound at 24 months
        for (i in 0 until 24) {
            if (cursorMonthKey > endMonthKey) break
            val (y, m) = parseMonth(cursorMonthKey)
            val fullStart = "$cursorMonthKey-01"
            val fullEnd = endDateOfMonth(cursorMonthKey)
            val clippedStart = if (fullStart > rangeStartKey) fullStart else rangeStartKey
            val clippedEnd = if (fullEnd < rangeEndKey) fullEnd else rangeEndKey
            spans.add(
                ClippedGregorianMonthSpan(
                    monthKey = cursorMonthKey,
                    year = y,
                    monthNumber = m,
                    startDateKey = clippedStart,
                    endDateKey = clippedEnd,
                    isPartial = clippedStart != fullStart || clippedEnd != fullEnd,
                )
            )
            cursorMonthKey = shiftMonth(cursorMonthKey, 1)
        }
        return spans
    }

    fun weekdayLabel(dateKey: String): String {
        val cal = parseDate(dateKey)
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "星期一"
            Calendar.TUESDAY -> "星期二"
            Calendar.WEDNESDAY -> "星期三"
            Calendar.THURSDAY -> "星期四"
            Calendar.FRIDAY -> "星期五"
            Calendar.SATURDAY -> "星期六"
            Calendar.SUNDAY -> "星期日"
            else -> ""
        }
    }

    fun shortWeekdayLabel(dateKey: String): String {
        val cal = parseDate(dateKey)
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "一"
            Calendar.TUESDAY -> "二"
            Calendar.WEDNESDAY -> "三"
            Calendar.THURSDAY -> "四"
            Calendar.FRIDAY -> "五"
            Calendar.SATURDAY -> "六"
            Calendar.SUNDAY -> "日"
            else -> ""
        }
    }

    fun formatFullDateTitle(dateKey: String): String {
        val cal = parseDate(dateKey)
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return "${y}年${m}月${d}日"
    }

    fun formatShortDate(dateKey: String): String {
        val cal = parseDate(dateKey)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return "${m}月${d}日"
    }

    fun recentDateKeys(count: Int = 7): List<String> {
        val result = mutableListOf<String>()
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_MONTH, -(count - 1))
        repeat(count) {
            result.add(formatCalendar(cal))
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }
        return result
    }

    fun buildMonthGrid(monthKey: String): List<CalendarDayCell> {
        val (year, month1Based) = parseMonth(monthKey)
        val today = todayKey()
        val firstOfMonth = Calendar.getInstance().apply {
            set(year, month1Based - 1, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val daysInMonth = firstOfMonth.getActualMaximum(Calendar.DAY_OF_MONTH)

        val dow = firstOfMonth.get(Calendar.DAY_OF_WEEK)
        val leadingEmpty = if (dow == Calendar.SUNDAY) 6 else dow - Calendar.MONDAY

        val totalCells = ((leadingEmpty + daysInMonth + 6) / 7) * 7
        val cursor = (firstOfMonth.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, -leadingEmpty)
        }

        val cells = ArrayList<CalendarDayCell>(totalCells)
        repeat(totalCells) {
            val key = formatCalendar(cursor)
            val isCurrentMonth =
                cursor.get(Calendar.YEAR) == year &&
                    (cursor.get(Calendar.MONTH) + 1) == month1Based
            cells.add(
                CalendarDayCell(
                    dateKey = key,
                    dayOfMonth = cursor.get(Calendar.DAY_OF_MONTH),
                    isCurrentMonth = isCurrentMonth,
                    isToday = key == today,
                    isFuture = key > today,
                )
            )
            cursor.add(Calendar.DAY_OF_MONTH, 1)
        }
        return cells
    }

    fun roundDays(days: Double): Double =
        (days * 100.0).roundToLong() / 100.0

    fun formatDecimal(value: Double): String {
        val rounded = roundDays(value)
        val asLong = rounded.toLong()
        return if (abs(rounded - asLong.toDouble()) < 0.001) {
            asLong.toString()
        } else {
            val formatted = String.format(Locale.US, "%.2f", rounded)
            formatted.trimEnd('0').trimEnd('.')
        }
    }

    fun formatDaysWithUnit(days: Double): String {
        return when (WorkDuration.fromDays(days)) {
            WorkDuration.HALF_DAY -> "半天"
            WorkDuration.FULL_DAY -> "一天"
            WorkDuration.ONE_HALF_DAY -> "1.5天"
            WorkDuration.DOUBLE_DAY -> "两天"
            null -> "${formatDecimal(days)}天"
        }
    }

    fun formatDaysBadge(days: Double): String = "${formatDecimal(days)}天"

    fun formatHours(totalDays: Double, hoursPerDay: Int): String =
        formatDecimal(totalDays * hoursPerDay)

    fun formatWage(totalDays: Double, dailyWage: Int): String {
        if (dailyWage <= 0) return ""
        return "¥${formatDecimal(totalDays * dailyWage)}"
    }
}
