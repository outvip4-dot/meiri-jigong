package com.example.data

import kotlin.math.abs

enum class WorkDuration(
    val daysValue: Double,
    val shortLabel: String,
    val badgeLabel: String,
    val description: String,
) {
    HALF_DAY(
        daysValue = 0.5,
        shortLabel = "半天",
        badgeLabel = "0.5天",
        description = "半日出勤",
    ),
    FULL_DAY(
        daysValue = 1.0,
        shortLabel = "一天",
        badgeLabel = "1天",
        description = "标准整天",
    ),
    ONE_HALF_DAY(
        daysValue = 1.5,
        shortLabel = "1.5天",
        badgeLabel = "1.5天",
        description = "含半天加班",
    ),
    DOUBLE_DAY(
        daysValue = 2.0,
        shortLabel = "两天",
        badgeLabel = "2天",
        description = "双倍工时",
    );

    fun nextCycle(): WorkDuration = when (this) {
        FULL_DAY -> ONE_HALF_DAY
        ONE_HALF_DAY -> DOUBLE_DAY
        DOUBLE_DAY -> HALF_DAY
        HALF_DAY -> FULL_DAY
    }

    companion object {
        fun fromDays(days: Double): WorkDuration? =
            entries.firstOrNull { abs(it.daysValue - days) < 0.001 }
    }
}
