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
    val logs: List<WorkLogEntity> = emptyList(),
    val summary: MonthSummary,
)

data class YearSummary(
    val year: Int = WorkDateUtils.currentYear(),
    val calendarType: AnnualCalendarType = AnnualCalendarType.GREGORIAN,
    val yearTitle: String = WorkDateUtils.formatYearTitle(WorkDateUtils.currentYear()),
    val subtitle: String = "",
    val activeMonths: Int = 0,
    val overall: MonthSummary = MonthSummary(),
    val monthlyBreakdowns: List<MonthlyBreakdown> = emptyList(),
    val maxMonthlyWorkDays: Double = 0.0,
) {
    val averageWorkDaysPerActiveMonth: Double
        get() = if (activeMonths > 0) {
            WorkDateUtils.roundDays(overall.totalWorkDays / activeMonths)
        } else {
            0.0
        }
}

private data class StatsFilterState(
    val monthKey: String,
    val year: Int,
    val period: StatsPeriod,
    val annualCalendarType: AnnualCalendarType,
    val editingDateKey: String?,
)

data class WorkLogUiState(
    val todayKey: String = WorkDateUtils.todayKey(),
    val currentMonthKey: String = WorkDateUtils.currentMonthKey(),
    val currentYear: Int = WorkDateUtils.currentYear(),
    val selectedMonthKey: String = WorkDateUtils.currentMonthKey(),
    val selectedYear: Int = WorkDateUtils.currentYear(),
    val statsPeriod: StatsPeriod = StatsPeriod.MONTHLY,
    val annualCalendarType: AnnualCalendarType = AnnualCalendarType.GREGORIAN,
    val todayLog: WorkLogEntity? = null,
    val recentDateKeys: List<String> = WorkDateUtils.recentDateKeys(7),
    val logsByDate: Map<String, WorkLogEntity> = emptyMap(),
    val currentMonthSummary: MonthSummary = MonthSummary(),
    val selectedMonthLogs: List<WorkLogEntity> = emptyList(),
    val selectedMonthSummary: MonthSummary = MonthSummary(),
    val selectedYearSummary: YearSummary = YearSummary(),
    val calendarCells: List<CalendarDayCell> = WorkDateUtils.buildMonthGrid(WorkDateUtils.currentMonthKey()),
    val preferences: WorkPreferences = WorkPreferences(),
    val editingDateKey: String? = null,
)

class WorkLogViewModel(
    private val repository: WorkLogRepository,
) : ViewModel() {

    private val selectedMonthKey = MutableStateFlow(WorkDateUtils.currentMonthKey())
    private val selectedYear = MutableStateFlow(WorkDateUtils.currentYear())
    private val statsPeriod = MutableStateFlow(StatsPeriod.MONTHLY)
    private val annualCalendarType = MutableStateFlow(AnnualCalendarType.GREGORIAN)
    private val editingDateKey = MutableStateFlow<String?>(null)

    private val filterState = combine(
        selectedMonthKey,
        selectedYear,
        statsPeriod,
        annualCalendarType,
        editingDateKey,
        ::StatsFilterState,
    )

    val uiState: StateFlow<WorkLogUiState> = combine(
        repository.allLogs,
        repository.preferences,
        filterState,
    ) { allLogs, prefs, filter ->
        val todayKey = WorkDateUtils.todayKey()
        val currentMonthKey = WorkDateUtils.currentMonthKey()
        val logsByDate = allLogs.associateBy { it.dateKey }
        val currentMonthLogs = allLogs.filter { it.monthKey == currentMonthKey }
        val selectedLogs = allLogs.filter { it.monthKey == filter.monthKey }
        val activeCurrentYear = when (filter.annualCalendarType) {
            AnnualCalendarType.GREGORIAN -> WorkDateUtils.currentYear()
            AnnualCalendarType.LUNAR -> LunarCalendarUtils.currentLunarYear()
        }

        WorkLogUiState(
            todayKey = todayKey,
            currentMonthKey = currentMonthKey,
            currentYear = activeCurrentYear,
            selectedMonthKey = filter.monthKey,
            selectedYear = filter.year,
            statsPeriod = filter.period,
            annualCalendarType = filter.annualCalendarType,
            todayLog = logsByDate[todayKey],
            recentDateKeys = WorkDateUtils.recentDateKeys(7),
            logsByDate = logsByDate,
            currentMonthSummary = summarize(currentMonthLogs),
            selectedMonthLogs = selectedLogs,
            selectedMonthSummary = summarize(selectedLogs),
            selectedYearSummary = summarizeYear(
                year = filter.year,
                calendarType = filter.annualCalendarType,
                allLogs = allLogs,
            ),
            calendarCells = WorkDateUtils.buildMonthGrid(filter.monthKey),
            preferences = prefs,
            editingDateKey = filter.editingDateKey,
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
    }

    fun openMonthDetailFromAnnual(monthKey: String) {
        selectedMonthKey.value = monthKey
        selectedYear.value = WorkDateUtils.yearFromMonthKey(monthKey)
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
        val monthTitle = WorkDateUtils.formatMonthTitle(state.selectedMonthKey)
        val summary = state.selectedMonthSummary
        val totalDays = WorkDateUtils.formatDecimal(summary.totalWorkDays)
        val totalHours = WorkDateUtils.formatHours(summary.totalWorkDays, state.preferences.hoursPerDay)
        val sb = StringBuilder()
        sb.appendLine("【${monthTitle} 工时汇总】")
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
        if (state.selectedMonthLogs.isNotEmpty()) {
            sb.appendLine("----------------")
            state.selectedMonthLogs.sortedBy { it.dateKey }.forEach { log ->
                val notePart = if (log.note.isNotBlank()) " (${log.note})" else ""
                sb.appendLine(
                    "${log.dateKey} ${WorkDateUtils.weekdayLabel(log.dateKey)}：${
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
        sb.appendLine("【${yearSummary.yearTitle}（$typeTag）年度工时汇总】")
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
        ): YearSummary {
            return when (calendarType) {
                AnnualCalendarType.GREGORIAN -> summarizeGregorianYear(year, allLogs)
                AnnualCalendarType.LUNAR -> summarizeLunarYear(year, allLogs)
            }
        }

        private fun summarizeGregorianYear(year: Int, allLogs: List<WorkLogEntity>): YearSummary {
            val prefix = WorkDateUtils.yearPrefix(year)
            val yearLogs = allLogs.filter { it.monthKey.startsWith(prefix) }
            val byMonth = yearLogs.groupBy { it.monthKey }
            val monthlyBreakdowns = (1..12).map { monthNumber ->
                val monthKey = WorkDateUtils.monthKeyFor(year, monthNumber)
                val monthLogs = byMonth[monthKey].orEmpty()
                MonthlyBreakdown(
                    key = monthKey,
                    title = "${monthNumber}月",
                    chartLabel = "${monthNumber}月",
                    subtitle = "",
                    monthKeyForJump = monthKey,
                    logs = monthLogs,
                    summary = summarize(monthLogs),
                )
            }
            val activeMonths = monthlyBreakdowns.count { it.summary.attendanceDays > 0 }
            val maxDays = monthlyBreakdowns.maxOfOrNull { it.summary.totalWorkDays } ?: 0.0
            return YearSummary(
                year = year,
                calendarType = AnnualCalendarType.GREGORIAN,
                yearTitle = WorkDateUtils.formatYearTitle(year),
                subtitle = "公历 ${year}年1月1日 – 12月31日",
                activeMonths = activeMonths,
                overall = summarize(yearLogs),
                monthlyBreakdowns = monthlyBreakdowns,
                maxMonthlyWorkDays = maxDays,
            )
        }

        private fun summarizeLunarYear(lunarYear: Int, allLogs: List<WorkLogEntity>): YearSummary {
            val range = LunarCalendarUtils.buildLunarYearRange(lunarYear)
            val yearLogs = allLogs.filter {
                it.dateKey >= range.startDateKey && it.dateKey <= range.endDateKey
            }
            val byLunarBucket = yearLogs.groupBy {
                LunarCalendarUtils.toLunarDate(it.dateKey).monthBucketKey
            }
            val monthlyBreakdowns = range.months.map { span ->
                val monthLogs = byLunarBucket[span.bucketKey].orEmpty()
                MonthlyBreakdown(
                    key = span.bucketKey,
                    title = span.displayName,
                    chartLabel = span.shortChartLabel,
                    subtitle = span.gregorianSpanLabel,
                    monthKeyForJump = null,
                    logs = monthLogs,
                    summary = summarize(monthLogs),
                )
            }
            val activeMonths = monthlyBreakdowns.count { it.summary.attendanceDays > 0 }
            val maxDays = monthlyBreakdowns.maxOfOrNull { it.summary.totalWorkDays } ?: 0.0
            val startText = WorkDateUtils.formatFullDateTitle(range.startDateKey)
            val endText = WorkDateUtils.formatFullDateTitle(range.endDateKey)
            return YearSummary(
                year = lunarYear,
                calendarType = AnnualCalendarType.LUNAR,
                yearTitle = LunarCalendarUtils.formatLunarYearTitle(lunarYear),
                subtitle = "${range.ganzhiLabel} · $startText – $endText",
                activeMonths = activeMonths,
                overall = summarize(yearLogs),
                monthlyBreakdowns = monthlyBreakdowns,
                maxMonthlyWorkDays = maxDays,
            )
        }
    }
}
