package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CalendarDayCell
import com.example.data.LunarCalendarUtils
import com.example.data.WorkDateUtils
import com.example.data.WorkDuration
import com.example.data.WorkLogEntity
import com.example.data.WorkLogRepository
import com.example.data.WorkPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class StatsPeriod {
    MONTHLY,
    ANNUAL,
}

enum class AnnualCalendarType {
    GREGORIAN,
    LUNAR,
}

data class MonthSummary(
    val attendanceDays: Int = 0,
    val totalWorkDays: Double = 0.0,
    val halfDayCount: Int = 0,
    val fullDayCount: Int = 0,
    val oneHalfDayCount: Int = 0,
    val doubleDayCount: Int = 0,
    val customDayCount: Int = 0,
) {
    fun countFor(duration: WorkDuration): Int = when (duration) {
        WorkDuration.HALF_DAY -> halfDayCount
        WorkDuration.FULL_DAY -> fullDayCount
        WorkDuration.ONE_HALF_DAY -> oneHalfDayCount
        WorkDuration.DOUBLE_DAY -> doubleDayCount
    }
}

data class MonthlyBreakdown(
    val key: String,
    val title: String,
    val chartLabel: String,
    val subtitle: String = "",
    val monthKeyForJump: String? = null,
    val jumpCalendarType: AnnualCalendarType? = null,
    val isPartialMonth: Boolean = false,
    val logs: List<WorkLogEntity> = emptyList(),
    val summary: MonthSummary,
)

data class YearSummary(
    val year: Int = WorkDateUtils.currentYear(),
    val calendarType: AnnualCalendarType = AnnualCalendarType.GREGORIAN,
    val monthGroupingType: AnnualCalendarType = AnnualCalendarType.GREGORIAN,
    val yearTitle: String = WorkDateUtils.formatYearTitle(WorkDateUtils.currentYear()),
    val subtitle: String = "",
    val activeMonths: Int = 0,
    val overall: MonthSummary = MonthSummary(),
    val monthlyBreakdowns: List<MonthlyBreakdown> = emptyList(),
    val maxMonthlyWorkDays: Double = 0.0,
) {
    val hasPartialMonths: Boolean
        get() = monthlyBreakdowns.any { it.isPartialMonth }

    val averageWorkDaysPerActiveMonth: Double
        get() = if (activeMonths > 0) {
            WorkDateUtils.roundDays(overall.totalWorkDays / activeMonths)
        } else {
            0.0
        }
}

private data class MonthlyFilterState(
    val monthKey: String,
    val lunarMonthKey: String,
    val monthlyCalendarType: AnnualCalendarType,
)

private data class AnnualFilterState(
    val year: Int,
    val annualCalendarType: AnnualCalendarType,
    val annualMonthGroupingType: AnnualCalendarType,
    val period: StatsPeriod,
    val editingDateKey: String?,
)

data class WorkLogUiState(
    val todayKey: String = WorkDateUtils.todayKey(),
    val currentMonthKey: String = WorkDateUtils.currentMonthKey(),
    val currentLunarMonthKey: String = LunarCalendarUtils.currentLunarMonthBucketKey(),
    val currentYear: Int = WorkDateUtils.currentYear(),
    val selectedMonthKey: String = WorkDateUtils.currentMonthKey(),
    val selectedLunarMonthKey: String = LunarCalendarUtils.currentLunarMonthBucketKey(),
    val monthlyCalendarType: AnnualCalendarType = AnnualCalendarType.GREGORIAN,
    val selectedYear: Int = WorkDateUtils.currentYear(),
    val statsPeriod: StatsPeriod = StatsPeriod.MONTHLY,
    val annualCalendarType: AnnualCalendarType = AnnualCalendarType.GREGORIAN,
    val annualMonthGroupingType: AnnualCalendarType = AnnualCalendarType.GREGORIAN,
    val todayLog: WorkLogEntity? = null,
    val recentDateKeys: List<String> = WorkDateUtils.recentDateKeys(7),
    val logsByDate: Map<String, WorkLogEntity> = emptyMap(),
    val currentMonthSummary: MonthSummary = MonthSummary(),
    val selectedMonthLogs: List<WorkLogEntity> = emptyList(),
    val selectedMonthSummary: MonthSummary = MonthSummary(),
    val selectedLunarMonthTitle: String = "",
    val selectedLunarMonthSubtitle: String = "",
    val selectedLunarMonthLogs: List<WorkLogEntity> = emptyList(),
    val selectedLunarMonthSummary: MonthSummary = MonthSummary(),
    val lunarDayLabelsByDate: Map<String, String> = emptyMap(),
    val selectedYearSummary: YearSummary = YearSummary(),
    val calendarCells: List<CalendarDayCell> = WorkDateUtils.buildMonthGrid(WorkDateUtils.currentMonthKey()),
    val preferences: WorkPreferences = WorkPreferences(),
    val editingDateKey: String? = null,
)

class WorkLogViewModel(
    private val repository: WorkLogRepository,
) : ViewModel() {

    private val selectedMonthKey = MutableStateFlow(WorkDateUtils.currentMonthKey())
    private val selectedLunarMonthKey = MutableStateFlow(LunarCalendarUtils.currentLunarMonthBucketKey())
    private val monthlyCalendarType = MutableStateFlow(AnnualCalendarType.GREGORIAN)
    private val selectedYear = MutableStateFlow(WorkDateUtils.currentYear())
    private val statsPeriod = MutableStateFlow(StatsPeriod.MONTHLY)
    private val annualCalendarType = MutableStateFlow(AnnualCalendarType.GREGORIAN)
    private val annualMonthGroupingType = MutableStateFlow(AnnualCalendarType.GREGORIAN)
    private val editingDateKey = MutableStateFlow<String?>(null)

    private val monthlyFilterState = combine(
        selectedMonthKey,
        selectedLunarMonthKey,
        monthlyCalendarType,
        ::MonthlyFilterState,
    )

    private val annualFilterState = combine(
        selectedYear,
        annualCalendarType,
        annualMonthGroupingType,
        statsPeriod,
        editingDateKey,
        ::AnnualFilterState,
    )

    val uiState: StateFlow<WorkLogUiState> = combine(
        repository.allLogs,
        repository.preferences,
        monthlyFilterState,
        annualFilterState,
    ) { allLogs, prefs, monthlyFilter, annualFilter ->
        val todayKey = WorkDateUtils.todayKey()
        val currentMonthKey = WorkDateUtils.currentMonthKey()
        val currentLunarMonthKey = LunarCalendarUtils.currentLunarMonthBucketKey()
        val logsByDate = allLogs.associateBy { it.dateKey }
        val currentMonthLogs = allLogs.filter { it.monthKey == currentMonthKey }
        val selectedLogs = allLogs.filter { it.monthKey == monthlyFilter.monthKey }

        val lunarSpan = LunarCalendarUtils.findLunarMonthSpan(monthlyFilter.lunarMonthKey)
        val lunarMonthLogs = if (lunarSpan != null) {
            allLogs.filter {
                it.dateKey >= lunarSpan.startDateKey && it.dateKey <= lunarSpan.endDateKey
            }
        } else {
            emptyList()
        }
        val lunarDayLabels = lunarMonthLogs.associate { log ->
            val info = LunarCalendarUtils.toLunarDate(log.dateKey)
            val monthName = LunarCalendarUtils.formatLunarMonthName(info.lunarMonth, info.isLeapMonth)
            val dayName = LunarCalendarUtils.formatLunarDayName(info.lunarDay)
            log.dateKey to "${monthName}${dayName}"
        }
        val (lunarYearVal, _, _) = LunarCalendarUtils.parseLunarMonthBucketKey(monthlyFilter.lunarMonthKey)
        val lunarSubtitle = if (lunarSpan != null) {
            "${LunarCalendarUtils.formatGanZhiZodiac(lunarYearVal)} · ${lunarSpan.gregorianSpanLabel}"
        } else {
            ""
        }

        val activeCurrentYear = when (annualFilter.annualCalendarType) {
            AnnualCalendarType.GREGORIAN -> WorkDateUtils.currentYear()
            AnnualCalendarType.LUNAR -> LunarCalendarUtils.currentLunarYear()
        }

        WorkLogUiState(
            todayKey = todayKey,
            currentMonthKey = currentMonthKey,
            currentLunarMonthKey = currentLunarMonthKey,
            currentYear = activeCurrentYear,
            selectedMonthKey = monthlyFilter.monthKey,
            selectedLunarMonthKey = monthlyFilter.lunarMonthKey,
            monthlyCalendarType = monthlyFilter.monthlyCalendarType,
            selectedYear = annualFilter.year,
            statsPeriod = annualFilter.period,
            annualCalendarType = annualFilter.annualCalendarType,
            annualMonthGroupingType = annualFilter.annualMonthGroupingType,
            todayLog = logsByDate[todayKey],
            recentDateKeys = WorkDateUtils.recentDateKeys(7),
            logsByDate = logsByDate,
            currentMonthSummary = summarize(currentMonthLogs),
            selectedMonthLogs = selectedLogs,
            selectedMonthSummary = summarize(selectedLogs),
            selectedLunarMonthTitle = LunarCalendarUtils.formatLunarMonthTitle(monthlyFilter.lunarMonthKey),
            selectedLunarMonthSubtitle = lunarSubtitle,
            selectedLunarMonthLogs = lunarMonthLogs,
            selectedLunarMonthSummary = summarize(lunarMonthLogs),
            lunarDayLabelsByDate = lunarDayLabels,
            selectedYearSummary = summarizeYear(
                year = annualFilter.year,
                calendarType = annualFilter.annualCalendarType,
                monthGroupingType = annualFilter.annualMonthGroupingType,
                allLogs = allLogs,
            ),
            calendarCells = WorkDateUtils.buildMonthGrid(monthlyFilter.monthKey),
            preferences = prefs,
            editingDateKey = annualFilter.editingDateKey,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = WorkLogUiState(),
    )

    fun punchOrCycleToday() {
        val today = WorkDateUtils.todayKey()
        viewModelScope.launch {
            repository.punchOrCycle(today)
        }
    }

    fun setWorkDays(dateKey: String, days: Double, note: String? = null) {
        viewModelScope.launch {
            repository.setWorkDays(dateKey, days, note)
        }
    }

    fun deleteLog(dateKey: String) {
        viewModelScope.launch {
            repository.deleteWorkLog(dateKey)
        }
    }

    fun openEditorForDate(dateKey: String) {
        editingDateKey.value = dateKey
    }

    fun closeEditor() {
        editingDateKey.value = null
    }

    fun shiftMonth(delta: Int) {
        val updated = WorkDateUtils.shiftMonth(selectedMonthKey.value, delta)
        selectedMonthKey.value = updated
        selectedYear.value = WorkDateUtils.yearFromMonthKey(updated)
    }

    fun jumpToCurrentMonth() {
        val current = WorkDateUtils.currentMonthKey()
        selectedMonthKey.value = current
        selectedYear.value = WorkDateUtils.yearFromMonthKey(current)
    }

    fun setMonthlyCalendarType(type: AnnualCalendarType) {
        monthlyCalendarType.value = type
    }

    fun shiftStatsMonth(delta: Int) {
        when (monthlyCalendarType.value) {
            AnnualCalendarType.GREGORIAN -> shiftMonth(delta)
            AnnualCalendarType.LUNAR -> {
                val updated = LunarCalendarUtils.shiftLunarMonth(selectedLunarMonthKey.value, delta)
                selectedLunarMonthKey.value = updated
                selectedYear.value = LunarCalendarUtils.parseLunarMonthBucketKey(updated).first
            }
        }
    }

    fun jumpToCurrentStatsMonth() {
        when (monthlyCalendarType.value) {
            AnnualCalendarType.GREGORIAN -> jumpToCurrentMonth()
            AnnualCalendarType.LUNAR -> {
                val current = LunarCalendarUtils.currentLunarMonthBucketKey()
                selectedLunarMonthKey.value = current
                selectedYear.value = LunarCalendarUtils.parseLunarMonthBucketKey(current).first
            }
        }
    }

    fun shiftYear(delta: Int) {
        selectedYear.value = (selectedYear.value + delta).coerceIn(1950, 2099)
    }

    fun jumpToCurrentYear() {
        selectedYear.value = when (annualCalendarType.value) {
            AnnualCalendarType.GREGORIAN -> WorkDateUtils.currentYear()
            AnnualCalendarType.LUNAR -> LunarCalendarUtils.currentLunarYear()
        }
    }

    fun setStatsPeriod(period: StatsPeriod) {
        statsPeriod.value = period
    }

    fun setAnnualCalendarType(type: AnnualCalendarType) {
        annualCalendarType.value = type
        annualMonthGroupingType.value = type
    }

    fun setAnnualMonthGroupingType(type: AnnualCalendarType) {
        annualMonthGroupingType.value = type
    }

    fun openMonthDetailFromAnnual(monthBucketKey: String, calendarType: AnnualCalendarType) {
        when (calendarType) {
            AnnualCalendarType.GREGORIAN -> {
                monthlyCalendarType.value = AnnualCalendarType.GREGORIAN
                selectedMonthKey.value = monthBucketKey
                selectedYear.value = WorkDateUtils.yearFromMonthKey(monthBucketKey)
            }
            AnnualCalendarType.LUNAR -> {
                monthlyCalendarType.value = AnnualCalendarType.LUNAR
                selectedLunarMonthKey.value = monthBucketKey
                selectedYear.value = LunarCalendarUtils.parseLunarMonthBucketKey(monthBucketKey).first
            }
        }
        statsPeriod.value = StatsPeriod.MONTHLY
    }

    fun updateHoursPerDay(hours: Int) {
        viewModelScope.launch {
            repository.updateHoursPerDay(hours)
        }
    }

    fun updateDailyWage(wage: Int) {
        viewModelScope.launch {
            repository.updateDailyWage(wage)
        }
    }

    fun buildMonthlyReportText(): String {
        val state = uiState.value
        val isLunar = state.monthlyCalendarType == AnnualCalendarType.LUNAR
        val monthTitle = if (isLunar) {
            state.selectedLunarMonthTitle
        } else {
            WorkDateUtils.formatMonthTitle(state.selectedMonthKey)
        }
        val summary = if (isLunar) state.selectedLunarMonthSummary else state.selectedMonthSummary
        val logs = if (isLunar) state.selectedLunarMonthLogs else state.selectedMonthLogs
        val totalDays = WorkDateUtils.formatDecimal(summary.totalWorkDays)
        val totalHours = WorkDateUtils.formatHours(summary.totalWorkDays, state.preferences.hoursPerDay)
        val sb = StringBuilder()
        sb.appendLine("【${monthTitle} 工时汇总】")
        if (isLunar && state.selectedLunarMonthSubtitle.isNotBlank()) {
            sb.appendLine("统计周期：${state.selectedLunarMonthSubtitle}")
        }
        sb.appendLine("出勤天数：${summary.attendanceDays} 天")
        sb.appendLine("累计工天：${totalDays} 天（共 ${totalHours} 小时）")
        if (state.preferences.dailyWage > 0) {
            val wageStr = WorkDateUtils.formatWage(summary.totalWorkDays, state.preferences.dailyWage)
            sb.appendLine("预估薪酬：${wageStr}（按 ¥${state.preferences.dailyWage}/天）")
        }
        val distParts = buildList {
            add("半天 ${summary.halfDayCount}次")
            add("1天 ${summary.fullDayCount}次")
            add("1.5天 ${summary.oneHalfDayCount}次")
            add("2天 ${summary.doubleDayCount}次")
            if (summary.customDayCount > 0) add("其他 ${summary.customDayCount}次")
        }
        sb.appendLine("明细分布：${distParts.joinToString(" | ")}")
        if (logs.isNotEmpty()) {
            sb.appendLine("----------------")
            logs.sortedBy { it.dateKey }.forEach { log ->
                val lunarPart = if (isLunar) {
                    state.lunarDayLabelsByDate[log.dateKey]?.let { " ($it)" } ?: ""
                } else {
                    ""
                }
                val notePart = if (log.note.isNotBlank()) " (${log.note})" else ""
                sb.appendLine(
                    "${log.dateKey}$lunarPart ${WorkDateUtils.weekdayLabel(log.dateKey)}：${
                        WorkDateUtils.formatDaysBadge(log.workDays)
                    }$notePart"
                )
            }
        }
        return sb.toString().trim()
    }

    fun buildAnnualReportText(): String {
        val state = uiState.value
        val yearSummary = state.selectedYearSummary
        val overall = yearSummary.overall
        val totalDays = WorkDateUtils.formatDecimal(overall.totalWorkDays)
        val totalHours = WorkDateUtils.formatHours(overall.totalWorkDays, state.preferences.hoursPerDay)
        val sb = StringBuilder()
        val typeTag = if (yearSummary.calendarType == AnnualCalendarType.LUNAR) "农历" else "公历"
        val groupingTag = if (yearSummary.monthGroupingType == AnnualCalendarType.LUNAR) "按农历月" else "按公历月"
        sb.appendLine("【${yearSummary.yearTitle}（$typeTag）年度工时汇总 · $groupingTag】")
        if (yearSummary.subtitle.isNotBlank()) {
            sb.appendLine("统计周期：${yearSummary.subtitle}")
        }
        sb.appendLine("出勤天数：${overall.attendanceDays} 天（活跃 ${yearSummary.activeMonths} 个月）")
        sb.appendLine("全年工天：${totalDays} 天（共 ${totalHours} 小时）")
        if (yearSummary.activeMonths > 0) {
            sb.appendLine("月均工天：${WorkDateUtils.formatDecimal(yearSummary.averageWorkDaysPerActiveMonth)} 天/月")
        }
        if (state.preferences.dailyWage > 0) {
            val wageStr = WorkDateUtils.formatWage(overall.totalWorkDays, state.preferences.dailyWage)
            sb.appendLine("预估年收入：${wageStr}（按 ¥${state.preferences.dailyWage}/天）")
        }
        val distParts = buildList {
            add("半天 ${overall.halfDayCount}次")
            add("1天 ${overall.fullDayCount}次")
            add("1.5天 ${overall.oneHalfDayCount}次")
            add("2天 ${overall.doubleDayCount}次")
            if (overall.customDayCount > 0) add("其他 ${overall.customDayCount}次")
        }
        sb.appendLine("班次分布：${distParts.joinToString(" | ")}")
        val activeBreakdowns = yearSummary.monthlyBreakdowns.filter { it.summary.attendanceDays > 0 }
        if (activeBreakdowns.isNotEmpty()) {
            sb.appendLine("----------------")
            activeBreakdowns.forEach { item ->
                val daysStr = WorkDateUtils.formatDecimal(item.summary.totalWorkDays)
                val hoursStr = WorkDateUtils.formatHours(item.summary.totalWorkDays, state.preferences.hoursPerDay)
                val wagePart = if (state.preferences.dailyWage > 0) {
                    " · ${WorkDateUtils.formatWage(item.summary.totalWorkDays, state.preferences.dailyWage)}"
                } else {
                    ""
                }
                val spanPart = if (item.subtitle.isNotBlank()) "（${item.subtitle}）" else ""
                sb.appendLine(
                    "${item.title}$spanPart：出勤 ${item.summary.attendanceDays} 天，工天 ${daysStr} 天（${hoursStr}h）$wagePart"
                )
            }
        }
        return sb.toString().trim()
    }

    companion object {
        fun summarize(logs: List<WorkLogEntity>): MonthSummary {
            var half = 0
            var full = 0
            var oneHalf = 0
            var dbl = 0
            var custom = 0
            var totalDays = 0.0
            for (log in logs) {
                totalDays += log.workDays
                when (log.presetDuration) {
                    WorkDuration.HALF_DAY -> half++
                    WorkDuration.FULL_DAY -> full++
                    WorkDuration.ONE_HALF_DAY -> oneHalf++
                    WorkDuration.DOUBLE_DAY -> dbl++
                    null -> custom++
                }
            }
            return MonthSummary(
                attendanceDays = logs.size,
                totalWorkDays = WorkDateUtils.roundDays(totalDays),
                halfDayCount = half,
                fullDayCount = full,
                oneHalfDayCount = oneHalf,
                doubleDayCount = dbl,
                customDayCount = custom,
            )
        }

        fun summarizeYear(
            year: Int,
            calendarType: AnnualCalendarType,
            allLogs: List<WorkLogEntity>,
            monthGroupingType: AnnualCalendarType = calendarType,
        ): YearSummary {
            val rangeStart: String
            val rangeEnd: String
            val yearTitle: String
            val subtitle: String

            when (calendarType) {
                AnnualCalendarType.GREGORIAN -> {
                    rangeStart = String.format(java.util.Locale.US, "%04d-01-01", year)
                    rangeEnd = String.format(java.util.Locale.US, "%04d-12-31", year)
                    yearTitle = WorkDateUtils.formatYearTitle(year)
                    subtitle = "公历 ${year}年1月1日 – 12月31日"
                }
                AnnualCalendarType.LUNAR -> {
                    val range = LunarCalendarUtils.buildLunarYearRange(year)
                    rangeStart = range.startDateKey
                    rangeEnd = range.endDateKey
                    yearTitle = LunarCalendarUtils.formatLunarYearTitle(year)
                    val startText = WorkDateUtils.formatFullDateTitle(rangeStart)
                    val endText = WorkDateUtils.formatFullDateTitle(rangeEnd)
                    subtitle = "${range.ganzhiLabel} · $startText – $endText"
                }
            }

            val yearLogs = allLogs.filter {
                it.dateKey >= rangeStart && it.dateKey <= rangeEnd
            }

            val monthlyBreakdowns = when (monthGroupingType) {
                AnnualCalendarType.GREGORIAN -> {
                    if (calendarType == AnnualCalendarType.GREGORIAN) {
                        val byMonth = yearLogs.groupBy { it.monthKey }
                        (1..12).map { monthNumber ->
                            val monthKey = WorkDateUtils.monthKeyFor(year, monthNumber)
                            val monthLogs = byMonth[monthKey].orEmpty()
                            MonthlyBreakdown(
                                key = monthKey,
                                title = "${monthNumber}月",
                                chartLabel = "${monthNumber}月",
                                subtitle = "",
                                monthKeyForJump = monthKey,
                                jumpCalendarType = AnnualCalendarType.GREGORIAN,
                                isPartialMonth = false,
                                logs = monthLogs,
                                summary = summarize(monthLogs),
                            )
                        }
                    } else {
                        // Lunar Year broken down into overlapping Gregorian months (boundary months are partial!)
                        val clippedSpans = WorkDateUtils.buildGregorianMonthSpansInRange(rangeStart, rangeEnd)
                        val byMonth = yearLogs.groupBy { it.monthKey }
                        clippedSpans.map { span ->
                            val monthLogs = byMonth[span.monthKey].orEmpty().filter {
                                it.dateKey >= span.startDateKey && it.dateKey <= span.endDateKey
                            }
                            val startShort = WorkDateUtils.formatShortDate(span.startDateKey)
                            val endShort = WorkDateUtils.formatShortDate(span.endDateKey)
                            val spanSubtitle = if (span.isPartial) {
                                "非整月 · $startShort–$endShort"
                            } else {
                                "$startShort–$endShort"
                            }
                            val chartLabel = if (span.isPartial || span.monthNumber == 1) {
                                "${span.year % 100}/${span.monthNumber}"
                            } else {
                                "${span.monthNumber}"
                            }
                            MonthlyBreakdown(
                                key = "${span.monthKey}_in_lunar_$year",
                                title = "${span.year}年${span.monthNumber}月",
                                chartLabel = chartLabel,
                                subtitle = spanSubtitle,
                                monthKeyForJump = if (span.isPartial) null else span.monthKey,
                                jumpCalendarType = if (span.isPartial) null else AnnualCalendarType.GREGORIAN,
                                isPartialMonth = span.isPartial,
                                logs = monthLogs,
                                summary = summarize(monthLogs),
                            )
                        }
                    }
                }

                AnnualCalendarType.LUNAR -> {
                    if (calendarType == AnnualCalendarType.LUNAR) {
                        val range = LunarCalendarUtils.buildLunarYearRange(year)
                        val byLunarBucket = yearLogs.groupBy {
                            LunarCalendarUtils.toLunarDate(it.dateKey).monthBucketKey
                        }
                        range.months.map { span ->
                            val monthLogs = byLunarBucket[span.bucketKey].orEmpty()
                            MonthlyBreakdown(
                                key = span.bucketKey,
                                title = span.displayName,
                                chartLabel = span.shortChartLabel,
                                subtitle = span.gregorianSpanLabel,
                                monthKeyForJump = span.bucketKey,
                                jumpCalendarType = AnnualCalendarType.LUNAR,
                                isPartialMonth = false,
                                logs = monthLogs,
                                summary = summarize(monthLogs),
                            )
                        }
                    } else {
                        // Gregorian Year broken down into overlapping Lunar months (boundary lunar months are partial!)
                        val clippedLunarSpans = LunarCalendarUtils.buildLunarMonthSpansInRange(rangeStart, rangeEnd)
                        val byLunarBucket = yearLogs.groupBy {
                            LunarCalendarUtils.toLunarDate(it.dateKey).monthBucketKey
                        }
                        clippedLunarSpans.map { item ->
                            val monthLogs = byLunarBucket[item.span.bucketKey].orEmpty().filter {
                                it.dateKey >= item.clippedStartDateKey && it.dateKey <= item.clippedEndDateKey
                            }
                            val startShort = WorkDateUtils.formatShortDate(item.clippedStartDateKey)
                            val endShort = WorkDateUtils.formatShortDate(item.clippedEndDateKey)
                            val spanSubtitle = if (item.isPartial) {
                                "非整月 · $startShort–$endShort"
                            } else {
                                "$startShort–$endShort"
                            }
                            val titlePrefix = if (item.span.lunarYear != year) {
                                "${item.span.lunarYear}年"
                            } else {
                                ""
                            }
                            MonthlyBreakdown(
                                key = "${item.span.bucketKey}_in_greg_$year",
                                title = "$titlePrefix${item.span.displayName}",
                                chartLabel = if (item.isPartial) "${item.span.shortChartLabel}*" else item.span.shortChartLabel,
                                subtitle = spanSubtitle,
                                monthKeyForJump = if (item.isPartial) null else item.span.bucketKey,
                                jumpCalendarType = if (item.isPartial) null else AnnualCalendarType.LUNAR,
                                isPartialMonth = item.isPartial,
                                logs = monthLogs,
                                summary = summarize(monthLogs),
                            )
                        }
                    }
                }
            }

            val activeMonths = monthlyBreakdowns.count { it.summary.attendanceDays > 0 }
            val maxDays = monthlyBreakdowns.maxOfOrNull { it.summary.totalWorkDays } ?: 0.0
            return YearSummary(
                year = year,
                calendarType = calendarType,
                monthGroupingType = monthGroupingType,
                yearTitle = yearTitle,
                subtitle = subtitle,
                activeMonths = activeMonths,
                overall = summarize(yearLogs),
                monthlyBreakdowns = monthlyBreakdowns,
                maxMonthlyWorkDays = maxDays,
            )
        }
    }
}
