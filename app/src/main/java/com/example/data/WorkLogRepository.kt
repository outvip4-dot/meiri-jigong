package com.example.data

import kotlinx.coroutines.flow.Flow

class WorkLogRepository(
    private val dao: WorkLogDao,
    private val prefsStore: WorkPreferencesDataStore,
) {
    val allLogs: Flow<List<WorkLogEntity>> = dao.observeAllLogs()
    val preferences: Flow<WorkPreferences> = prefsStore.preferences

    suspend fun punchOrCycle(dateKey: String): Double {
        val existing = dao.getLogByDate(dateKey)
        val nextDays = if (existing == null) {
            WorkDuration.FULL_DAY.daysValue
        } else {
            val preset = existing.presetDuration
            preset?.nextCycle()?.daysValue ?: WorkDuration.FULL_DAY.daysValue
        }
        val entity = WorkLogEntity(
            dateKey = dateKey,
            monthKey = WorkDateUtils.monthKeyFromDate(dateKey),
            workDays = nextDays,
            note = existing?.note.orEmpty(),
            updatedAtMillis = System.currentTimeMillis(),
        )
        dao.upsertLog(entity)
        return nextDays
    }

    suspend fun setWorkDays(dateKey: String, days: Double, note: String? = null) {
        val normalized = WorkDateUtils.roundDays(days)
        if (normalized <= 0.0) {
            dao.deleteLogByDate(dateKey)
            return
        }
        val clamped = normalized.coerceIn(0.1, 31.0)
        val existing = dao.getLogByDate(dateKey)
        val resolvedNote = (note ?: existing?.note.orEmpty()).trim().take(120)
        dao.upsertLog(
            WorkLogEntity(
                dateKey = dateKey,
                monthKey = WorkDateUtils.monthKeyFromDate(dateKey),
                workDays = clamped,
                note = resolvedNote,
                updatedAtMillis = System.currentTimeMillis(),
            )
        )
    }

    suspend fun deleteWorkLog(dateKey: String) {
        dao.deleteLogByDate(dateKey)
    }

    suspend fun updateHoursPerDay(hours: Int) {
        prefsStore.updateHoursPerDay(hours)
    }

    suspend fun updateDailyWage(wage: Int) {
        prefsStore.updateDailyWage(wage)
    }
}
