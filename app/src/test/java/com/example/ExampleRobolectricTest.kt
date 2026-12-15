package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("每日记工", appName)
  }

  @Test
  fun `lunar calendar converts spring festival boundaries and leap months accurately`() {
    val eve2024 = com.example.data.LunarCalendarUtils.toLunarDate("2025-01-28")
    assertEquals(2024, eve2024.lunarYear)
    assertEquals(12, eve2024.lunarMonth)

    val cny2025 = com.example.data.LunarCalendarUtils.toLunarDate("2025-01-29")
    assertEquals(2025, cny2025.lunarYear)
    assertEquals(1, cny2025.lunarMonth)
    assertEquals(1, cny2025.lunarDay)

    val leapJune2025 = com.example.data.LunarCalendarUtils.toLunarDate("2025-07-25")
    assertEquals(2025, leapJune2025.lunarYear)
    assertEquals(6, leapJune2025.lunarMonth)
    assertEquals(true, leapJune2025.isLeapMonth)

    val range2025 = com.example.data.LunarCalendarUtils.buildLunarYearRange(2025)
    assertEquals("2025-01-29", range2025.startDateKey)
    assertEquals("2026-02-16", range2025.endDateKey)
    assertEquals(13, range2025.months.size)

    val range2026 = com.example.data.LunarCalendarUtils.buildLunarYearRange(2026)
    assertEquals("2026-02-17", range2026.startDateKey)
    assertEquals("2027-02-06", range2026.endDateKey)
    assertEquals(12, range2026.months.size)
    assertEquals("丙午马年", range2026.ganzhiLabel)
  }

  @Test
  fun `lunar annual summary groups cross-year gregorian dates into correct lunar year`() {
    val logs = listOf(
      // 2026-01-15 belongs to Lunar 2025 (腊月), NOT Lunar 2026
      com.example.data.WorkLogEntity(dateKey = "2026-01-15", monthKey = "2026-01", workDays = 1.0),
      // 2026-02-17 is Lunar 2026 正月初一
      com.example.data.WorkLogEntity(dateKey = "2026-02-17", monthKey = "2026-02", workDays = 1.5),
      // 2027-01-15 belongs to Lunar 2026 腊月
      com.example.data.WorkLogEntity(dateKey = "2027-01-15", monthKey = "2027-01", workDays = 2.0),
    )

    val lunar2026 = com.example.ui.WorkLogViewModel.summarizeYear(
      year = 2026,
      calendarType = com.example.ui.AnnualCalendarType.LUNAR,
      allLogs = logs,
    )
    assertEquals(2026, lunar2026.year)
    assertEquals(2, lunar2026.activeMonths)
    assertEquals(2, lunar2026.overall.attendanceDays)
    assertEquals(3.5, lunar2026.overall.totalWorkDays, 0.001)
    assertEquals("正月", lunar2026.monthlyBreakdowns.first().title)
    assertEquals(1.5, lunar2026.monthlyBreakdowns.first().summary.totalWorkDays, 0.001)
    assertEquals("腊月", lunar2026.monthlyBreakdowns.last().title)
    assertEquals(2.0, lunar2026.monthlyBreakdowns.last().summary.totalWorkDays, 0.001)
  }

  @Test
  fun `lunar month shift traverses leap months and year boundaries accurately`() {
    assertEquals("2025-06-L", com.example.data.LunarCalendarUtils.shiftLunarMonth("2025-06-N", 1))
    assertEquals("2025-07-N", com.example.data.LunarCalendarUtils.shiftLunarMonth("2025-06-L", 1))
    assertEquals("2026-01-N", com.example.data.LunarCalendarUtils.shiftLunarMonth("2025-12-N", 1))
    assertEquals("2025-12-N", com.example.data.LunarCalendarUtils.shiftLunarMonth("2026-01-N", -1))
    assertEquals("初一", com.example.data.LunarCalendarUtils.formatLunarDayName(1))
    assertEquals("初十", com.example.data.LunarCalendarUtils.formatLunarDayName(10))
    assertEquals("十五", com.example.data.LunarCalendarUtils.formatLunarDayName(15))
    assertEquals("二十", com.example.data.LunarCalendarUtils.formatLunarDayName(20))
    assertEquals("廿七", com.example.data.LunarCalendarUtils.formatLunarDayName(27))
    assertEquals("三十", com.example.data.LunarCalendarUtils.formatLunarDayName(30))
  }

  @Test
  fun `lunar year grouped by gregorian months clips boundary months and excludes out-of-year logs`() {
    val logs = listOf(
      // 2026-02-16 is Lunar 2025 除夕 — excluded from Lunar 2026
      com.example.data.WorkLogEntity(dateKey = "2026-02-16", monthKey = "2026-02", workDays = 1.0),
      // 2026-02-17 is Lunar 2026 正月初一 — included in partial 2026-02
      com.example.data.WorkLogEntity(dateKey = "2026-02-17", monthKey = "2026-02", workDays = 1.5),
      // 2026-08-10 is full month 2026-08
      com.example.data.WorkLogEntity(dateKey = "2026-08-10", monthKey = "2026-08", workDays = 2.0),
      // 2027-02-06 is Lunar 2026 腊月三十 — included in partial 2027-02
      com.example.data.WorkLogEntity(dateKey = "2027-02-06", monthKey = "2027-02", workDays = 0.5),
      // 2027-02-07 is Lunar 2027 正月初一 — excluded from Lunar 2026
      com.example.data.WorkLogEntity(dateKey = "2027-02-07", monthKey = "2027-02", workDays = 1.0),
    )

    val summary = com.example.ui.WorkLogViewModel.summarizeYear(
      year = 2026,
      calendarType = com.example.ui.AnnualCalendarType.LUNAR,
      allLogs = logs,
      monthGroupingType = com.example.ui.AnnualCalendarType.GREGORIAN,
    )

    assertEquals(com.example.ui.AnnualCalendarType.LUNAR, summary.calendarType)
    assertEquals(com.example.ui.AnnualCalendarType.GREGORIAN, summary.monthGroupingType)
    assertEquals(true, summary.hasPartialMonths)
    assertEquals(13, summary.monthlyBreakdowns.size)
    assertEquals(3, summary.activeMonths)
    assertEquals(4.0, summary.overall.totalWorkDays, 0.001)

    val first = summary.monthlyBreakdowns.first()
    assertEquals(true, first.isPartialMonth)
    assertEquals(null, first.monthKeyForJump)
    assertEquals(1.5, first.summary.totalWorkDays, 0.001)

    val august = summary.monthlyBreakdowns.first { it.title == "2026年8月" }
    assertEquals(false, august.isPartialMonth)
    assertEquals("2026-08", august.monthKeyForJump)
    assertEquals(2.0, august.summary.totalWorkDays, 0.001)

    val last = summary.monthlyBreakdowns.last()
    assertEquals(true, last.isPartialMonth)
    assertEquals(null, last.monthKeyForJump)
    assertEquals(0.5, last.summary.totalWorkDays, 0.001)
  }
}
