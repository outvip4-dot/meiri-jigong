package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.WorkDateUtils
import com.example.data.WorkDuration
import com.example.data.WorkLogEntity
import com.example.data.WorkPreferences
import com.example.ui.AnnualCalendarType
import com.example.ui.MonthSummary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.colors
import com.example.ui.theme.customDurationColors
import com.example.ui.theme.workDaysColors

@Composable
fun CalendarTypePillToggle(
    selectedType: AnnualCalendarType,
    gregorianLabel: String,
    lunarLabel: String,
    onSelect: (AnnualCalendarType) -> Unit,
    gregorianTag: String,
    lunarTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            CalendarTypePillOption(
                label = gregorianLabel,
                selected = selectedType == AnnualCalendarType.GREGORIAN,
                onClick = { onSelect(AnnualCalendarType.GREGORIAN) },
                tag = gregorianTag,
            )
            CalendarTypePillOption(
                label = lunarLabel,
                selected = selectedType == AnnualCalendarType.LUNAR,
                onClick = { onSelect(AnnualCalendarType.LUNAR) },
                tag = lunarTag,
            )
        }
    }
}

@Composable
private fun CalendarTypePillOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(tag),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
        )
    }
}

@Composable
fun SegmentedDistributionBar(
    summary: MonthSummary,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val customColors = customDurationColors(isDark)
    val totalCount = summary.attendanceDays
    val segmentColors = WorkDuration.entries.map { it.colors(isDark).accent } + customColors.accent
    val segmentCounts = WorkDuration.entries.map { summary.countFor(it) } + summary.customDayCount
    val emptyBarColor = MaterialTheme.colorScheme.surfaceVariant

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
            .clip(RoundedCornerShape(999.dp)),
    ) {
        if (totalCount == 0) {
            drawRoundRect(
                color = emptyBarColor,
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
            )
        } else {
            var xOffset = 0f
            val gap = 4.dp.toPx()
            val nonZeroSegments = segmentCounts.count { it > 0 }
            val usableWidth = (size.width - gap * (nonZeroSegments - 1).coerceAtLeast(0))
                .coerceAtLeast(0f)
            segmentCounts.forEachIndexed { idx, count ->
                if (count > 0) {
                    val segW = usableWidth * (count.toFloat() / totalCount.toFloat())
                    drawRoundRect(
                        color = segmentColors[idx],
                        topLeft = Offset(xOffset, 0f),
                        size = Size(segW, size.height),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                    )
                    xOffset += segW + gap
                }
            }
        }
    }
}

@Composable
fun BreakdownChipRow(
    summary: MonthSummary,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val customColors = customDurationColors(isDark)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        WorkDuration.entries.forEach { duration ->
            val count = summary.countFor(duration)
            val palette = duration.colors(isDark)
            BreakdownChip(
                label = duration.badgeLabel,
                count = count,
                accent = palette.accent,
                container = palette.container,
                content = palette.content,
                modifier = Modifier.weight(1f),
            )
        }
        if (summary.customDayCount > 0) {
            BreakdownChip(
                label = "其他",
                count = summary.customDayCount,
                accent = customColors.accent,
                container = customColors.container,
                content = customColors.content,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
fun BreakdownChip(
    label: String,
    count: Int,
    accent: Color,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = container.copy(alpha = 0.65f),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = content,
                    maxLines = 1,
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${count}天",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                ),
                color = content,
            )
        }
    }
}

@Composable
fun StatsSettingsCard(
    preferences: WorkPreferences,
    wageHintText: String,
    onUpdateHoursPerDay: (Int) -> Unit,
    onOpenWageDialog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "工时换算与薪资设置",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column {
                        Text(
                            text = "每日标准工时",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = "用于将工天折算为小时",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            if (preferences.hoursPerDay > 1) {
                                onUpdateHoursPerDay(preferences.hoursPerDay - 1)
                            }
                        },
                        modifier = Modifier.testTag("hours_minus_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "减少工时",
                        )
                    }
                    Text(
                        text = "${preferences.hoursPerDay}h",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                        ),
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    IconButton(
                        onClick = {
                            if (preferences.hoursPerDay < 24) {
                                onUpdateHoursPerDay(preferences.hoursPerDay + 1)
                            }
                        },
                        modifier = Modifier.testTag("hours_plus_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "增加工时",
                        )
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 10.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            Surface(
                onClick = onOpenWageDialog,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("daily_wage_setting_row"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Payments,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                        )
                        Column {
                            Text(
                                text = "每日工价（选填）",
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                text = wageHintText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Text(
                            text = if (preferences.dailyWage > 0) {
                                "¥${preferences.dailyWage}/天"
                            } else {
                                "点击设置"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFamily,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WorkLogRecordRow(
    log: WorkLogEntity,
    hoursPerDay: Int,
    isDark: Boolean,
    lunarDayLabel: String? = null,
    onClick: () -> Unit,
) {
    val palette = workDaysColors(log.workDays, isDark)
    val hoursText = WorkDateUtils.formatHours(log.workDays, hoursPerDay)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("record_row_${log.dateKey}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = WorkDateUtils.formatShortDate(log.dateKey),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (!lunarDayLabel.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = lunarDayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = WorkDateUtils.weekdayLabel(log.dateKey),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (log.note.isNotBlank()) {
                    Text(
                        text = log.note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.container,
            ) {
                Text(
                    text = "${WorkDateUtils.formatDaysBadge(log.workDays)} · ${hoursText}h",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = JetBrainsMonoFamily,
                    ),
                    color = palette.content,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
fun DailyWageDialog(
    currentWage: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var input by remember {
        mutableStateOf(if (currentWage > 0) currentWage.toString() else "")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("设置每日工价") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "输入每天的标准工钱（元），设 0 或留空则不显示薪资统计。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = { raw ->
                        if (raw.length <= 6 && raw.all { it.isDigit() }) {
                            input = raw
                        }
                    },
                    label = { Text("每日工价（元/天）") },
                    placeholder = { Text("例如：300") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("daily_wage_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = input.toIntOrNull() ?: 0
                    onConfirm(value.coerceIn(0, 100000))
                },
                modifier = Modifier.testTag("daily_wage_confirm"),
            ) {
                Text("确定")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        },
    )
}
