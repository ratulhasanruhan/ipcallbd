package com.appibrium.ipcallbd.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.appibrium.ipcallbd.core.CallDirection

class Converters {
    @TypeConverter fun toDirection(value: String) = CallDirection.valueOf(value)
    @TypeConverter fun fromDirection(value: CallDirection) = value.name
}

@Database(entities = [CallLogEntity::class], version = 1, exportSchema = true)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun callLogDao(): CallLogDao

    companion object {
        @Volatile private var instance: AppDatabase? = null
        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "ipcallbd.db")
                .build().also { instance = it }
        }
    }
}
