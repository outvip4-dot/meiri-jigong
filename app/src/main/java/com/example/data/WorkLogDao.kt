package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkLogDao {
    @Query("SELECT * FROM work_logs ORDER BY dateKey DESC")
    fun observeAllLogs(): Flow<List<WorkLogEntity>>

    @Query("SELECT * FROM work_logs WHERE monthKey = :monthKey ORDER BY dateKey DESC")
    fun observeLogsForMonth(monthKey: String): Flow<List<WorkLogEntity>>

    @Query("SELECT * FROM work_logs WHERE dateKey = :dateKey LIMIT 1")
    fun observeLogByDate(dateKey: String): Flow<WorkLogEntity?>

    @Query("SELECT * FROM work_logs WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getLogByDate(dateKey: String): WorkLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: WorkLogEntity)

    @Query("DELETE FROM work_logs WHERE dateKey = :dateKey")
    suspend fun deleteLogByDate(dateKey: String)

    @Query("DELETE FROM work_logs")
    suspend fun clearAllLogs()
}
