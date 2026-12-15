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
}
