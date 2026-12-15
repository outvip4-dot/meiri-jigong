package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "work_logs")
data class WorkLogEntity(
    @PrimaryKey val dateKey: String,
    val monthKey: String,
    val workDays: Double,
    val note: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis(),
) {
    val presetDuration: WorkDuration?
        get() = WorkDuration.fromDays(workDays)
}
