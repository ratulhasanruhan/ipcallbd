package com.appibrium.ipcallbd.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.appibrium.ipcallbd.core.CallDirection

@Entity(tableName = "call_log")
data class CallLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val number: String,
    val displayName: String?,
    val direction: CallDirection,
    val startedAtMs: Long,
    val durationSec: Int,
)
