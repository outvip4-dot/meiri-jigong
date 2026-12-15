package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LunarCalendarUtils
import com.example.data.WorkDateUtils
import com.example.ui.AnnualCalendarType
import com.example.ui.StatsPeriod
import com.example.ui.WorkLogUiState
import com.example.ui.components.AnnualEmptyStateCard
import com.example.ui.components.AnnualMonthBreakdownRow
import com.example.ui.components.AnnualMonthlyTrendCard
import com.example.ui.components.AnnualSummaryHeroCard
import com.example.ui.components.BreakdownChipRow
import com.example.ui.components.DailyWageDialog
import com.example.ui.components.SegmentedDistributionBar
import com.example.ui.components.StatsSettingsCard
import com.example.ui.components.WorkLogRecordRow
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun StatsScreen(
    state: WorkLogUiState,
    onSelectStatsPeriod: (StatsPeriod) -> Unit,
    onSelectAnnualCalendarType: (AnnualCalendarType) -> Unit,
    onShiftMonth: (Int) -> Unit,
    onShiftYear: (Int) -> Unit,
    onJumpToCurrentYear: () -> Unit,
    onOpenMonthFromAnnual: (String) -> Unit,
    onCopyMonthlySummary: () -> Unit,
    onCopyAnnualSummary: () -> Unit,
    onUpdateHoursPerDay: (Int) -> Unit,
    onUpdateDailyWage: (Int) -> Unit,
    onOpenDayEditor: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()
    var showWageDialog by remember { mutableStateOf(false) }
    var expandedLunarMonthKey by remember { mutableStateOf<String?>(null) }
    val yearSummary = state.selectedYearSummary
    val currentChartBucketKey = remember(state.todayKey, yearSummary.calendarType) {
        if (yearSummary.calendarType == AnnualCalendarType.LUNAR) {
            LunarCalendarUtils.toLunarDate(state.todayKey).monthBucketKey
        } else {
            state.currentMonthKey
        }
    }

    if (showWageDialog) {
        DailyWageDialog(
            currentWage = state.preferences.dailyWage,
            onConfirm = { newWage ->
                onUpdateDailyWage(newWage)
                showWageDialog = false
            },
            onDismiss = { showWageDialog = false },
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stats_period_switcher"),
                ) {
                    SegmentedButton(
                        selected = state.statsPeriod == StatsPeriod.MONTHLY,
                        onClick = { onSelectStatsPeriod(StatsPeriod.MONTHLY) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("stats_tab_monthly"),
                    ) {
                        Text(stringResource(R.string.stats_period_monthly))
                    }
                    SegmentedButton(
                        selected = state.statsPeriod == StatsPeriod.ANNUAL,
                        onClick = { onSelectStatsPeriod(StatsPeriod.ANNUAL) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("stats_tab_annual"),
                    ) {
                        Text(stringResource(R.string.stats_period_annual))
                    }
                }
            }

            if (state.statsPeriod == StatsPeriod.MONTHLY) {
                val summary = state.selectedMonthSummary
                val totalDaysText = WorkDateUtils.formatDecimal(summary.totalWorkDays)
                val totalHoursText = WorkDateUtils.formatHours(summary.totalWorkDays, state.preferences.hoursPerDay)
                val wageText = WorkDateUtils.formatWage(summary.totalWorkDays, state.preferences.dailyWage)

                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onShiftMonth(-1) },
                                        modifier = Modifier.testTag("stats_prev_month"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                            contentDescription = "上个月",
                                        )
                                    }
                                    Text(
                                        text = WorkDateUtils.formatMonthTitle(state.selectedMonthKey),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    IconButton(
                                        onClick = { onShiftMonth(1) },
                                        modifier = Modifier.testTag("stats_next_month"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                            contentDescription = "下个月",
                                        )
                                    }
                                }

                                FilledTonalButton(
                                    onClick = onCopyMonthlySummary,
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("copy_summary_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("复制汇总")
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                Column {
                                    Text(
                                        text = "累计工天",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Row(verticalAlignment = Alignment.Bottom) {
                                        Text(
                                            text = totalDaysText,
                                            style = MaterialTheme.typography.displayLarge.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "天",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(bottom = 6.dp),
                                        )
                                    }
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "出勤 ${summary.attendanceDays} 天 · 折合 ${totalHoursText} 小时",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (wageText.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.tertiaryContainer,
                                        ) {
                                            Text(
                                                text = "预估 $wageText",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontFamily = JetBrainsMonoFamily,
                                                ),
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))
                            SegmentedDistributionBar(summary = summary, isDark = isDark)
                            Spacer(modifier = Modifier.height(14.dp))
                            BreakdownChipRow(summary = summary, isDark = isDark)
                        }
                    }
                }

                item {
                    StatsSettingsCard(
                        preferences = state.preferences,
                        wageHintText = "设置后自动估算本月收入",
                        onUpdateHoursPerDay = onUpdateHoursPerDay,
                        onOpenWageDialog = { showWageDialog = true },
                    )
                }

                item {
                    Text(
                        text = "本月打卡明细（${state.selectedMonthLogs.size} 条）",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }

                if (state.selectedMonthLogs.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_worklog_hero_1797350346880),
                                    contentDescription = "暂无打卡记录",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .clip(RoundedCornerShape(16.dp)),
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "本月暂无打卡记录",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "回到「打卡」页按一下即可记 1 天，或在「日历」中补录过往日期",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = state.selectedMonthLogs,
                        key = { it.dateKey },
                    ) { log ->
                        WorkLogRecordRow(
                            log = log,
                            hoursPerDay = state.preferences.hoursPerDay,
                            isDark = isDark,
                            onClick = { onOpenDayEditor(log.dateKey) },
                        )
                    }
                }
            } else {
                val activeMonths = yearSummary.monthlyBreakdowns.filter { it.summary.attendanceDays > 0 }

                item {
                    AnnualSummaryHeroCard(
                        yearSummary = yearSummary,
                        currentYear = state.currentYear,
                        preferences = state.preferences,
                        isDark = isDark,
                        onSelectCalendarType = { type ->
                            expandedLunarMonthKey = null
                            onSelectAnnualCalendarType(type)
                        },
                        onShiftYear = { delta ->
                            expandedLunarMonthKey = null
                            onShiftYear(delta)
                        },
                        onJumpToCurrentYear = {
                            expandedLunarMonthKey = null
                            onJumpToCurrentYear()
                        },
                        onCopyAnnualSummary = onCopyAnnualSummary,
                    )
                }

                item {
                    AnnualMonthlyTrendCard(
                        yearSummary = yearSummary,
                        currentMonthKey = currentChartBucketKey,
                    )
                }

                item {
                    StatsSettingsCard(
                        preferences = state.preferences,
                        wageHintText = "设置后自动估算全年收入",
                        onUpdateHoursPerDay = onUpdateHoursPerDay,
                        onOpenWageDialog = { showWageDialog = true },
                    )
                }

                item {
                    val sectionLabel = if (yearSummary.calendarType == AnnualCalendarType.LUNAR) {
                        "农历各月汇总（${activeMonths.size} 个月有记录 · 点击展开明细）"
                    } else {
                        "各月工时汇总（${activeMonths.size} 个月有记录）"
                    }
                    Text(
                        text = sectionLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }

                if (activeMonths.isEmpty()) {
                    item {
                        AnnualEmptyStateCard(yearTitle = yearSummary.yearTitle)
                    }
                } else {
                    items(
                        items = activeMonths,
                        key = { it.key },
                    ) { breakdown ->
                        AnnualMonthBreakdownRow(
                            breakdown = breakdown,
                            maxMonthlyWorkDays = yearSummary.maxMonthlyWorkDays,
                            hoursPerDay = state.preferences.hoursPerDay,
                            dailyWage = state.preferences.dailyWage,
                            isCurrentMonth = breakdown.key == currentChartBucketKey,
                            isExpanded = expandedLunarMonthKey == breakdown.key,
                            isDark = isDark,
                            onClick = {
                                val jumpKey = breakdown.monthKeyForJump
                                if (jumpKey != null) {
                                    onOpenMonthFromAnnual(jumpKey)
                                } else {
                                    expandedLunarMonthKey =
                                        if (expandedLunarMonthKey == breakdown.key) null else breakdown.key
                                }
                            },
                            onOpenDayEditor = onOpenDayEditor,
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}
