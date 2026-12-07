package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.export.BackupAndExportManager
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.KarbanDatabase
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.JalaliDateFormat
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.CustomHoliday
import com.example.domain.model.RecordType
import com.example.domain.model.WorkSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var db: KarbanDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, KarbanDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `read Persian app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("کاربان", appName)
    }

    @Test
    fun `room database persists and retrieves attendance records`() = runTest {
        val dao = db.attendanceDao()
        val record = AttendanceRecord(
            date = JalaliDate(1405, 9, 16),
            recordType = RecordType.WORK,
            arrivalMinutes = 480,
            departureMinutes = 990,
            breakMinutes = 30,
            netMinutes = 480,
            overtimeMinutes = 0,
            shortageMinutes = 0,
            notes = "ثبت تستی در دیتابیس"
        )
        val id = dao.insertRecord(AttendanceRecordEntity.fromDomain(record))
        val loaded = dao.observeMonthRecords(1405, 9).first()

        assertEquals(1, loaded.size)
        assertEquals(id, loaded.first().id)
        assertEquals("ثبت تستی در دیتابیس", loaded.first().notes)

        dao.deleteRecordById(id)
        val afterDelete = dao.observeMonthRecords(1405, 9).first()
        assertEquals(0, afterDelete.size)
    }

    @Test
    fun `json backup round trip works on Android runtime`() {
        val records = listOf(
            AttendanceRecord(
                id = 10,
                date = JalaliDate(1405, 9, 16),
                recordType = RecordType.WORK,
                arrivalMinutes = 480,
                departureMinutes = 1020,
                breakMinutes = 30,
                netMinutes = 510,
                overtimeMinutes = 30,
                notes = "گزارش تست"
            )
        )
        val holidays = listOf(CustomHoliday("1405-09-20", "تعطیل آزمایشی"))
        val settings = WorkSettings(dailyRequiredMinutes = 450, dateFormat = JalaliDateFormat.NUMERIC_SLASH)

        val json = BackupAndExportManager.exportToJson(records, holidays, settings)
        val parsed = BackupAndExportManager.parseFromJson(json).getOrThrow()

        assertEquals(1, parsed.records.size)
        assertEquals("گزارش تست", parsed.records.first().notes)
        assertEquals(1, parsed.holidays.size)
        assertEquals(450, parsed.settings?.dailyRequiredMinutes)
    }
}
