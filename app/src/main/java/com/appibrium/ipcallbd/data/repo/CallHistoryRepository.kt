package com.appibrium.ipcallbd.data.repo

import com.appibrium.ipcallbd.core.CallDirection
import com.appibrium.ipcallbd.data.db.CallLogDao
import com.appibrium.ipcallbd.data.db.CallLogEntity
import kotlinx.coroutines.flow.Flow

class CallHistoryRepository(private val dao: CallLogDao) {
    fun all(): Flow<List<CallLogEntity>> = dao.observeAll()
    fun missed(): Flow<List<CallLogEntity>> = dao.observeMissed()

    suspend fun record(number: String, name: String?, direction: CallDirection, startedAtMs: Long, durationSec: Int) {
        dao.insert(CallLogEntity(number = number, displayName = name, direction = direction, startedAtMs = startedAtMs, durationSec = durationSec))
    }

    suspend fun delete(id: Long) = dao.deleteById(id)

    suspend fun clear() = dao.clear()
}
