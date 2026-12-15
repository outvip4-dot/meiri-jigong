package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.WorkDateUtils
import com.example.data.WorkPreferences
import com.example.ui.AnnualCalendarType
import com.example.ui.MonthlyBreakdown
import com.example.ui.YearSummary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.workDaysColors

@Composable
fun AnnualSummaryHeroCard(
    yearSummary: YearSummary,
    currentYear: Int,
    preferences: WorkPreferences,
    isDark: Boolean,
    onSelectCalendarType: (AnnualCalendarType) -> Unit,
    onShiftYear: (Int) -> Unit,
    onJumpToCurrentYear: () -> Unit,
    onCopyAnnualSummary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val overall = yearSummary.overall
    val totalDaysText = WorkDateUtils.formatDecimal(overall.totalWorkDays)
    val totalHoursText = WorkDateUtils.formatHours(overall.totalWorkDays, preferences.hoursPerDay)
    val wageText = WorkDateUtils.formatWage(overall.totalWorkDays, preferences.dailyWage)
    val avgDaysText = WorkDateUtils.formatDecimal(yearSummary.averageWorkDaysPerActiveMonth)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CalendarTypePillToggle(
                    selectedType = yearSummary.calendarType,
                    gregorianLabel = stringResource(R.string.annual_type_gregorian),
                    lunarLabel = stringResource(R.string.annual_type_lunar),
                    onSelect = onSelectCalendarType,
                    gregorianTag = "annual_type_gregorian",
                    lunarTag = "annual_type_lunar",
                )

                FilledTonalButton(
                    onClick = onCopyAnnualSummary,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("copy_annual_summary_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("复制年报")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onShiftYear(-1) },
                        modifier = Modifier.testTag("stats_prev_year"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "上一年",
                        )
                    }
                    Text(
                        text = yearSummary.yearTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("annual_year_title"),
                    )
                    IconButton(
                        onClick = { onShiftYear(1) },
                        modifier = Modifier.testTag("stats_next_year"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "下一年",
                        )
                    }
                }

                if (yearSummary.year != currentYear) {
                    Surface(
                        onClick = onJumpToCurrentYear,
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("jump_current_year_chip"),
                    ) {
                        Text(
                            text = if (yearSummary.calendarType == AnnualCalendarType.LUNAR) {
                                "回今年(农历)"
                            } else {
                                "回今年"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            if (yearSummary.subtitle.isNotBlank()) {
                Text(
                    text = yearSummary.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(start = 12.dp)
                        .testTag("annual_year_subtitle"),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column {
                    Text(
                        text = "全年累计工天",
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
                            modifier = Modifier.testTag("annual_total_days_value"),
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
                        text = "出勤 ${overall.attendanceDays} 天 · 折合 ${totalHoursText} 小时",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFamily,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (yearSummary.activeMonths > 0) {
                            "有记录 ${yearSummary.activeMonths} 个月 · 月均 ${avgDaysText} 天"
                        } else {
                            "全年暂无出勤记录"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (wageText.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                        ) {
                            Text(
                                text = "预估年收入 $wageText",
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
            SegmentedDistributionBar(summary = overall, isDark = isDark)
            Spacer(modifier = Modifier.height(14.dp))
            BreakdownChipRow(summary = overall, isDark = isDark)
        }
    }
}

@Composable
fun AnnualMonthlyTrendCard(
    yearSummary: YearSummary,
    currentMonthKey: String,
    onSelectMonthGroupingType: (AnnualCalendarType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val peakMonth = yearSummary.monthlyBreakdowns
        .filter { it.summary.totalWorkDays > 0.0 }
        .maxByOrNull { it.summary.totalWorkDays }
    val maxVal = yearSummary.maxMonthlyWorkDays.coerceAtLeast(1.0)
    val monthCount = yearSummary.monthlyBreakdowns.size.coerceAtLeast(12)

    val barColor = MaterialTheme.colorScheme.primary
    val peakBarColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (yearSummary.monthGroupingType == AnnualCalendarType.LUNAR) {
                        "农历各月工天分布"
                    } else {
                        "公历各月工天分布"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                )

                CalendarTypePillToggle(
                    selectedType = yearSummary.monthGroupingType,
                    gregorianLabel = stringResource(R.string.annual_section_gregorian_month),
                    lunarLabel = stringResource(R.string.annual_section_lunar_month),
                    onSelect = onSelectMonthGroupingType,
                    gregorianTag = "annual_section_gregorian_month",
                    lunarTag = "annual_section_lunar_month",
                )
            }

            if (yearSummary.hasPartialMonths || peakMonth != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (yearSummary.hasPartialMonths) {
                            "共 ${monthCount} 段 · 首尾跨年月份非整月"
                        } else {
                            "共 ${monthCount} 个月"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (yearSummary.hasPartialMonths) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                    if (peakMonth != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                        ) {
                            Text(
                                text = "峰值 ${peakMonth.title} ${
                                    WorkDateUtils.formatDecimal(peakMonth.summary.totalWorkDays)
                                }天",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                ),
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                yearSummary.monthlyBreakdowns.forEach { item ->
                    val hasWork = item.summary.totalWorkDays > 0.0
                    Text(
                        text = if (hasWork) WorkDateUtils.formatDecimal(item.summary.totalWorkDays) else "",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = if (monthCount > 12) {
                                MaterialTheme.typography.labelSmall.fontSize * 0.88f
                            } else {
                                MaterialTheme.typography.labelSmall.fontSize
                            },
                        ),
                        color = if (peakMonth?.key == item.key && hasWork) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp),
            ) {
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                val midY = size.height * 0.5f
                drawLine(
                    color = gridColor,
                    start = Offset(0f, midY),
                    end = Offset(size.width, midY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dashEffect,
                )
                drawLine(
                    color = gridColor,
                    start = Offset(0f, size.height - 1.dp.toPx()),
                    end = Offset(size.width, size.height - 1.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                )

                val count = yearSummary.monthlyBreakdowns.size.coerceAtLeast(1)
                val slotGap = 2.dp.toPx()
                val slotWidth = (size.width - slotGap * (count - 1)) / count
                val barWidth = (slotWidth * 0.68f).coerceAtLeast(6.dp.toPx())
                val corner = CornerRadius(barWidth / 2f, barWidth / 2f)

                yearSummary.monthlyBreakdowns.forEachIndexed { index, item ->
                    val slotLeft = index * (slotWidth + slotGap)
                    val barLeft = slotLeft + (slotWidth - barWidth) / 2f

                    drawRoundRect(
                        color = trackColor.copy(alpha = 0.45f),
                        topLeft = Offset(barLeft, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = corner,
                    )

                    val workDays = item.summary.totalWorkDays
                    if (workDays > 0.0) {
                        val ratio = (workDays / maxVal).toFloat().coerceIn(0.08f, 1f)
                        val barHeight = size.height * ratio
                        val barTop = size.height - barHeight
                        val isPeak = peakMonth?.key == item.key
                        drawRoundRect(
                            color = if (isPeak) peakBarColor else barColor,
                            topLeft = Offset(barLeft, barTop),
                            size = Size(barWidth, barHeight),
                            cornerRadius = corner,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                yearSummary.monthlyBreakdowns.forEach { item ->
                    val isCurrent = item.key == currentMonthKey || item.monthKeyForJump == currentMonthKey
                    Text(
                        text = item.chartLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                            fontSize = if (monthCount > 12) {
                                MaterialTheme.typography.labelSmall.fontSize * 0.85f
                            } else {
                                MaterialTheme.typography.labelSmall.fontSize
                            },
                        ),
                        color = when {
                            isCurrent -> MaterialTheme.colorScheme.primary
                            item.isPartialMonth -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
fun AnnualMonthBreakdownRow(
    breakdown: MonthlyBreakdown,
    maxMonthlyWorkDays: Double,
    hoursPerDay: Int,
    dailyWage: Int,
    isCurrentMonth: Boolean,
    isExpanded: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    onOpenDayEditor: (String) -> Unit,
) {
    val summary = breakdown.summary
    val totalDaysText = WorkDateUtils.formatDecimal(summary.totalWorkDays)
    val totalHoursText = WorkDateUtils.formatHours(summary.totalWorkDays, hoursPerDay)
    val wageText = WorkDateUtils.formatWage(summary.totalWorkDays, dailyWage)
    val hasAttendance = summary.attendanceDays > 0
    val canJump = breakdown.monthKeyForJump != null && breakdown.jumpCalendarType != null
    val progress = if (maxMonthlyWorkDays > 0.0 && hasAttendance) {
        (summary.totalWorkDays / maxMonthlyWorkDays).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("annual_month_row_${breakdown.key}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = breakdown.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (isCurrentMonth) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = "本月",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        if (breakdown.isPartialMonth) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                            ) {
                                Text(
                                    text = "非整月",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = if (hasAttendance) "出勤 ${summary.attendanceDays} 天" else "无记录",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (breakdown.subtitle.isNotBlank()) {
                        Text(
                            text = breakdown.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (breakdown.isPartialMonth) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (wageText.isNotEmpty() && hasAttendance) {
                        Text(
                            text = wageText,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFamily,
                            ),
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (hasAttendance) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                    ) {
                        Text(
                            text = "${totalDaysText}天 · ${totalHoursText}h",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFamily,
                            ),
                            color = if (hasAttendance) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                    Icon(
                        imageVector = when {
                            canJump -> Icons.AutoMirrored.Rounded.KeyboardArrowRight
                            isExpanded -> Icons.Rounded.KeyboardArrowUp
                            else -> Icons.Rounded.KeyboardArrowDown
                        },
                        contentDescription = if (canJump) {
                            "查看${breakdown.title}明细"
                        } else if (isExpanded) {
                            "收起${breakdown.title}记录"
                        } else {
                            "展开${breakdown.title}记录"
                        },
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.primary),
                )
            }

            AnimatedVisibility(visible = !canJump && isExpanded && breakdown.logs.isNotEmpty()) {
                Column(
                    modifier = Modifier.padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    breakdown.logs.forEach { log ->
                        val palette = workDaysColors(log.workDays, isDark)
                        val logHours = WorkDateUtils.formatHours(log.workDays, hoursPerDay)
                        Surface(
                            onClick = { onOpenDayEditor(log.dateKey) },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${WorkDateUtils.formatShortDate(log.dateKey)} ${
                                        WorkDateUtils.weekdayLabel(log.dateKey)
                                    }${if (log.note.isNotBlank()) " · ${log.note}" else ""}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = palette.container,
                                ) {
                                    Text(
                                        text = "${WorkDateUtils.formatDaysBadge(log.workDays)} · ${logHours}h",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                        ),
                                        color = palette.content,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AnnualEmptyStateCard(
    yearTitle: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_worklog_hero_1797350346880),
                contentDescription = "暂无年度打卡记录",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(16.dp)),
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "${yearTitle}暂无打卡记录",
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "回到「打卡」页按一下记 1 天，或在「日历」中补录工时后，这里会自动汇总全年趋势",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
