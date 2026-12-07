package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [AttendanceRecordEntity::class, CustomHolidayEntity::class],
    version = 1,
    exportSchema = false
)
abstract class KarbanDatabase : RoomDatabase() {
    abstract fun attendanceDao(): AttendanceDao

    companion object {
        @Volatile
        private var INSTANCE: KarbanDatabase? = null

        fun getInstance(context: Context): KarbanDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KarbanDatabase::class.java,
                    "karban_attendance.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
