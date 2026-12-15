package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CalendarDayCell
import com.example.data.WorkDateUtils
import com.example.data.WorkDuration
import com.example.data.WorkLogEntity
import com.example.ui.WorkLogUiState
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.colors
import com.example.ui.theme.customDurationColors
import com.example.ui.theme.workDaysColors

@Composable
fun CalendarScreen(
    state: WorkLogUiState,
    onShiftMonth: (Int) -> Unit,
    onJumpToCurrentMonth: () -> Unit,
    onOpenDayEditor: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()
    val summary = state.selectedMonthSummary
    val totalDaysText = WorkDateUtils.formatDecimal(summary.totalWorkDays)
    val totalHoursText = WorkDateUtils.formatHours(summary.totalWorkDays, state.preferences.hoursPerDay)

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
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = { onShiftMonth(-1) },
                                modifier = Modifier.testTag("prev_month_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "上个月",
                                )
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = WorkDateUtils.formatMonthTitle(state.selectedMonthKey),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "出勤 ${summary.attendanceDays} 天 · 累计 ${totalDaysText} 工天（${totalHoursText}h）",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }

                            IconButton(
                                onClick = { onShiftMonth(1) },
                                modifier = Modifier.testTag("next_month_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "下个月",
                                )
                            }
                        }

                        if (state.selectedMonthKey != state.currentMonthKey) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                FilledTonalButton(
                                    onClick = onJumpToCurrentMonth,
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.testTag("jump_current_month_button"),
                                ) {
                                    Text("回到本月")
                                }
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 16.dp),
                    ) {
                        val weekdays = listOf("一", "二", "三", "四", "五", "六", "日")
                        Row(modifier = Modifier.fillMaxWidth()) {
                            weekdays.forEach { dayName ->
                                Text(
                                    text = dayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        val weeks = state.calendarCells.chunked(7)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            weeks.forEach { week ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    week.forEach { cell ->
                                        CalendarDayTile(
                                            cell = cell,
                                            log = state.logsByDate[cell.dateKey],
                                            isDark = isDark,
                                            onClick = { onOpenDayEditor(cell.dateKey) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            WorkDuration.entries.forEach { duration ->
                                val palette = duration.colors(isDark)
                                LegendDot(color = palette.accent, label = duration.badgeLabel)
                            }
                            LegendDot(
                                color = customDurationColors(isDark).accent,
                                label = "更多",
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "提示：点击日历任意一天，可补录、输入更多天数或取消该天打卡。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun LegendDot(
    color: androidx.compose.ui.graphics.Color,
    label: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CalendarDayTile(
    cell: CalendarDayCell,
    log: WorkLogEntity?,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = log?.let { workDaysColors(it.workDays, isDark) }
    val contentAlpha = if (cell.isCurrentMonth) 1f else 0.35f

    Surface(
        onClick = onClick,
        enabled = cell.isCurrentMonth,
        shape = RoundedCornerShape(12.dp),
        color = when {
            !cell.isCurrentMonth -> MaterialTheme.colorScheme.surface
            palette != null -> palette.container
            cell.isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        },
        border = when {
            cell.isToday && cell.isCurrentMonth -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
            else -> null
        },
        modifier = modifier
            .height(58.dp)
            .alpha(contentAlpha)
            .testTag("calendar_day_${cell.dateKey}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 5.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = cell.dayOfMonth.toString(),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = if (cell.isToday || log != null) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = when {
                        palette != null -> palette.content
                        cell.isToday -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                )
                if (!log?.note.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(palette?.accent ?: MaterialTheme.colorScheme.primary)
                    )
                }
            }

            if (log != null && cell.isCurrentMonth) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = palette!!.accent.copy(alpha = 0.2f),
                ) {
                    Text(
                        text = WorkDateUtils.formatDecimal(log.workDays),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = palette.content,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}
