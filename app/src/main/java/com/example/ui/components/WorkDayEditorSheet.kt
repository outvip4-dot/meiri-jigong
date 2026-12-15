package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.WorkDateUtils
import com.example.data.WorkDuration
import com.example.data.WorkLogEntity
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.colors
import com.example.ui.theme.workDaysColors
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkDayEditorSheet(
    dateKey: String,
    existingLog: WorkLogEntity?,
    hoursPerDay: Int,
    onSave: (Double, String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current

    val initialDays = existingLog?.workDays ?: WorkDuration.FULL_DAY.daysValue
    var customDaysText by remember(dateKey, existingLog) {
        mutableStateOf(WorkDateUtils.formatDecimal(initialDays))
    }
    var noteText by remember(dateKey, existingLog) {
        mutableStateOf(existingLog?.note.orEmpty())
    }

    val parsedDays = customDaysText.toDoubleOrNull()?.let { WorkDateUtils.roundDays(it) }
    val isValidDays = parsedDays != null && parsedDays in 0.1..31.0
    val activeColors = workDaysColors(parsedDays ?: initialDays, isDark)

    fun selectDays(days: Double) {
        val clamped = WorkDateUtils.roundDays(days.coerceIn(0.5, 31.0))
        customDaysText = WorkDateUtils.formatDecimal(clamped)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = WorkDateUtils.formatFullDateTitle(dateKey),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = buildString {
                            append(WorkDateUtils.weekdayLabel(dateKey))
                            if (dateKey == WorkDateUtils.todayKey()) append(" · 今天")
                            append(if (existingLog == null) " · 记录工时" else " · 修改或取消打卡")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (parsedDays != null && parsedDays > 0.0) {
                    Surface(
                        color = activeColors.container,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            text = WorkDateUtils.formatDaysBadge(parsedDays),
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                            color = activeColors.content,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "常用工时",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val rows = listOf(
                    WorkDuration.HALF_DAY to WorkDuration.FULL_DAY,
                    WorkDuration.ONE_HALF_DAY to WorkDuration.DOUBLE_DAY,
                )
                rows.forEach { (left, right) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        DurationOptionCard(
                            duration = left,
                            selected = parsedDays != null && abs(parsedDays - left.daysValue) < 0.001,
                            hoursPerDay = hoursPerDay,
                            isDark = isDark,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectDays(left.daysValue)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sheet_duration_${WorkDateUtils.formatDecimal(left.daysValue)}"),
                        )
                        DurationOptionCard(
                            duration = right,
                            selected = parsedDays != null && abs(parsedDays - right.daysValue) < 0.001,
                            hoursPerDay = hoursPerDay,
                            isDark = isDark,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectDays(right.daysValue)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sheet_duration_${WorkDateUtils.formatDecimal(right.daysValue)}"),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Custom / More days section
            Text(
                text = "更多天数 / 自定义输入",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Quick extra presets (2.5, 3, 4, 5 days)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(2.5, 3.0, 4.0, 5.0).forEach { extraDays ->
                    val selected = parsedDays != null && abs(parsedDays - extraDays) < 0.001
                    val palette = workDaysColors(extraDays, isDark)
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectDays(extraDays)
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) {
                            palette.container
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        },
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) palette.accent else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("sheet_extra_${WorkDateUtils.formatDecimal(extraDays)}"),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = WorkDateUtils.formatDaysBadge(extraDays),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (selected) palette.content else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalIconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val current = parsedDays ?: 1.0
                        val stepped = (current - 0.5).coerceAtLeast(0.5)
                        selectDays(stepped)
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("sheet_days_minus"),
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "减少0.5天")
                }

                OutlinedTextField(
                    value = customDaysText,
                    onValueChange = { raw ->
                        val filtered = sanitizeDecimalDays(raw)
                        if (filtered != null) {
                            customDaysText = filtered
                        }
                    },
                    label = { Text("自定义天数") },
                    placeholder = { Text("例如 2.5 或 3") },
                    suffix = { Text("天") },
                    supportingText = {
                        val hint = if (isValidDays && parsedDays != null) {
                            "折合 ${WorkDateUtils.formatHours(parsedDays, hoursPerDay)} 小时（支持 0.1 ~ 31 天）"
                        } else {
                            "请输入 0.1 ~ 31 之间的天数"
                        }
                        Text(hint)
                    },
                    isError = customDaysText.isNotEmpty() && !isValidDays,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sheet_custom_days_input"),
                )

                FilledTonalIconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val current = parsedDays ?: 1.0
                        val stepped = (current + 0.5).coerceAtMost(31.0)
                        selectDays(stepped)
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("sheet_days_plus"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "增加0.5天")
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = noteText,
                onValueChange = { if (it.length <= 120) noteText = it },
                label = { Text("备注 / 项目（选填）") },
                placeholder = { Text("例如：正常出勤、加班赶工、东区工地") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = null,
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sheet_note_input"),
            )

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (existingLog != null) {
                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDelete()
                        },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("delete_day_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "取消该天打卡",
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("取消打卡")
                    }
                }

                Button(
                    onClick = {
                        if (isValidDays && parsedDays != null) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSave(parsedDays, noteText)
                        }
                    },
                    enabled = isValidDays,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_day_button"),
                ) {
                    Text(
                        text = if (existingLog == null) "保存打卡" else "保存修改",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
    }
}

private fun sanitizeDecimalDays(raw: String): String? {
    if (raw.length > 5) return null
    var dotSeen = false
    var decimals = 0
    for (ch in raw) {
        when {
            ch.isDigit() -> if (dotSeen) {
                decimals++
                if (decimals > 2) return null
            }
            ch == '.' -> {
                if (dotSeen) return null
                dotSeen = true
            }
            else -> return null
        }
    }
    return raw
}

@Composable
private fun DurationOptionCard(
    duration: WorkDuration,
    selected: Boolean,
    hoursPerDay: Int,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = duration.colors(isDark)
    val hoursText = WorkDateUtils.formatHours(duration.daysValue, hoursPerDay)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) palette.container else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) palette.accent else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = modifier.height(64.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = duration.shortLabel,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) palette.content else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${duration.badgeLabel} · ${hoursText}h",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = if (selected) palette.content.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "已选",
                    tint = palette.accent,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
