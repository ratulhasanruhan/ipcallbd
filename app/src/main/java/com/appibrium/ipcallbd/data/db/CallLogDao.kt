package com.appibrium.ipcallbd.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CallLogDao {
    @Query("SELECT * FROM call_log ORDER BY startedAtMs DESC LIMIT 500")
    fun observeAll(): Flow<List<CallLogEntity>>

    @Query("SELECT * FROM call_log WHERE direction = 'MISSED' ORDER BY startedAtMs DESC LIMIT 500")
    fun observeMissed(): Flow<List<CallLogEntity>>

    @Insert
    suspend fun insert(entry: CallLogEntity): Long

    @Query("DELETE FROM call_log WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM call_log")
    suspend fun clear()
}
