package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        AttendanceRecordEntity::class,
        CustomHolidayEntity::class,
        PrayerTimesCacheEntity::class,
        CustomAlarmEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class KarbanDatabase : RoomDatabase() {
    abstract fun attendanceDao(): AttendanceDao

    companion object {
        @Volatile
        private var INSTANCE: KarbanDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `prayer_times_cache` (
                        `cache_key` TEXT NOT NULL,
                        `date_key` TEXT NOT NULL,
                        `city_id` TEXT NOT NULL,
                        `city_name` TEXT NOT NULL,
                        `method_name` TEXT NOT NULL,
                        `fajr_minutes` INTEGER NOT NULL,
                        `sunrise_minutes` INTEGER NOT NULL,
                        `dhuhr_minutes` INTEGER NOT NULL,
                        `sunset_minutes` INTEGER NOT NULL,
                        `maghrib_minutes` INTEGER NOT NULL,
                        `updated_at` INTEGER NOT NULL,
                        PRIMARY KEY(`cache_key`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_alarms` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `label` TEXT NOT NULL,
                        `minutes_of_day` INTEGER NOT NULL,
                        `weekdays_csv` TEXT NOT NULL,
                        `is_enabled` INTEGER NOT NULL,
                        `sound_option` TEXT NOT NULL,
                        `volume` REAL NOT NULL,
                        `created_at` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): KarbanDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KarbanDatabase::class.java,
                    "karban_attendance.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
