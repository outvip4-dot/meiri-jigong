package com.example

import com.example.data.WorkDateUtils
import com.example.data.WorkDuration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkLogUnitTest {

    @Test
    fun durationCycleCoversAllFourOptions() {
        val start = WorkDuration.FULL_DAY
        val second = start.nextCycle()
        val third = second.nextCycle()
        val fourth = third.nextCycle()
        val backToStart = fourth.nextCycle()

        assertEquals(WorkDuration.ONE_HALF_DAY, second)
        assertEquals(WorkDuration.DOUBLE_DAY, third)
        assertEquals(WorkDuration.HALF_DAY, fourth)
        assertEquals(WorkDuration.FULL_DAY, backToStart)
    }

    @Test
    fun formattingDaysHoursAndWageIsAccurateForPresetsAndCustomDays() {
        assertEquals("0.5", WorkDateUtils.formatDecimal(0.5))
        assertEquals("1", WorkDateUtils.formatDecimal(1.0))
        assertEquals("1.5", WorkDateUtils.formatDecimal(1.5))
        assertEquals("2", WorkDateUtils.formatDecimal(2.0))
        assertEquals("3.5", WorkDateUtils.formatDecimal(3.5))
        assertEquals("21.5", WorkDateUtils.formatDecimal(21.5))

        assertEquals("半天", WorkDateUtils.formatDaysWithUnit(0.5))
        assertEquals("一天", WorkDateUtils.formatDaysWithUnit(1.0))
        assertEquals("3.5天", WorkDateUtils.formatDaysWithUnit(3.5))
        assertNull(WorkDuration.fromDays(3.5))

        assertEquals("4", WorkDateUtils.formatHours(0.5, 8))
        assertEquals("28", WorkDateUtils.formatHours(3.5, 8))
        assertEquals("4.5", WorkDateUtils.formatHours(0.5, 9))

        assertEquals("¥1050", WorkDateUtils.formatWage(3.5, 300))
        assertEquals("", WorkDateUtils.formatWage(3.5, 0))
    }

    @Test
    fun monthGridAlwaysAlignsToSevenColumns() {
        val cells = WorkDateUtils.buildMonthGrid("2026-12")
        assertTrue(cells.size % 7 == 0)
        val decemberCells = cells.filter { it.isCurrentMonth }
        assertEquals(31, decemberCells.size)
        assertEquals("2026-12-01", decemberCells.first().dateKey)
        assertEquals("2026-12-31", decemberCells.last().dateKey)
    }

    @Test
    fun gregorianAnnualSummaryAggregatesAcrossMonths() {
        val logs = listOf(
            com.example.data.WorkLogEntity(dateKey = "2026-01-05", monthKey = "2026-01", workDays = 1.0),
            com.example.data.WorkLogEntity(dateKey = "2026-01-06", monthKey = "2026-01", workDays = 1.5),
            com.example.data.WorkLogEntity(dateKey = "2026-08-10", monthKey = "2026-08", workDays = 2.0),
            com.example.data.WorkLogEntity(dateKey = "2025-12-20", monthKey = "2025-12", workDays = 1.0),
        )
        val summary = com.example.ui.WorkLogViewModel.summarizeYear(
            year = 2026,
            calendarType = com.example.ui.AnnualCalendarType.GREGORIAN,
            allLogs = logs,
        )
        assertEquals(2026, summary.year)
        assertEquals(2, summary.activeMonths)
        assertEquals(3, summary.overall.attendanceDays)
        assertEquals(4.5, summary.overall.totalWorkDays, 0.001)
        assertEquals(2.5, summary.maxMonthlyWorkDays, 0.001)
        assertEquals(2.25, summary.averageWorkDaysPerActiveMonth, 0.001)
        assertEquals(12, summary.monthlyBreakdowns.size)
        assertEquals(2.5, summary.monthlyBreakdowns[0].summary.totalWorkDays, 0.001)
        assertEquals(2.0, summary.monthlyBreakdowns[7].summary.totalWorkDays, 0.001)
    }

    @Test
    fun endDateOfMonthHandlesLeapAndStandardYears() {
        assertEquals("2024-02-29", WorkDateUtils.endDateOfMonth("2024-02"))
        assertEquals("2026-02-28", WorkDateUtils.endDateOfMonth("2026-02"))
        assertEquals("2026-04-30", WorkDateUtils.endDateOfMonth("2026-04"))
        assertEquals("2026-12-31", WorkDateUtils.endDateOfMonth("2026-12"))
    }

    @Test
    fun gregorianMonthSpansInLunarYearRangeClipBoundaryMonths() {
        // 农历2026年: 2026-02-17 .. 2027-02-06
        val spans = WorkDateUtils.buildGregorianMonthSpansInRange("2026-02-17", "2027-02-06")
        assertEquals(13, spans.size)

        val first = spans.first()
        assertEquals("2026-02", first.monthKey)
        assertEquals("2026-02-17", first.startDateKey)
        assertEquals("2026-02-28", first.endDateKey)
        assertTrue(first.isPartial)

        // All middle 11 months (2026-03 .. 2027-01) are full calendar months
        val middle = spans.subList(1, spans.size - 1)
        assertEquals(11, middle.size)
        assertTrue(middle.none { it.isPartial })
        assertEquals("2026-03-01", middle.first().startDateKey)
        assertEquals("2027-01-31", middle.last().endDateKey)

        val last = spans.last()
        assertEquals("2027-02", last.monthKey)
        assertEquals("2027-02-01", last.startDateKey)
        assertEquals("2027-02-06", last.endDateKey)
        assertTrue(last.isPartial)
    }
}
