package com.example

import com.example.data.export.BackupAndExportManager
import com.example.domain.calculation.WorkCalculator
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.JalaliDateFormat
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.OvertimeRule
import com.example.domain.model.RecordType
import com.example.domain.model.WorkSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `jalali conversion matches known dates and leap years`() {
        // 2026-12-07 is 1405-09-16 (Monday / دوشنبه)
        val dec7 = JalaliDate.fromGregorian(2026, 12, 7)
        assertEquals(JalaliDate(1405, 9, 16), dec7)
        assertEquals(2, dec7.persianDayOfWeek()) // 0=Sat, 1=Sun, 2=Mon
        assertEquals("دوشنبه", dec7.weekdayName())
        assertEquals(Triple(2026, 12, 7), dec7.toGregorianTriple())

        // 1403 was an Iranian leap year (30 Esfand 1403 = 2025-03-20)
        assertTrue(JalaliDate.isLeapYear(1403))
        assertEquals(30, JalaliDate.daysInMonth(1403, 12))
        val esfand30 = JalaliDate(1403, 12, 30)
        assertEquals(Triple(2025, 3, 20), esfand30.toGregorianTriple())
        assertEquals(esfand30, JalaliDate.fromGregorian(2025, 3, 20))
    }

    @Test
    fun `work calculator handles standard, overnight, shortage, and invalid entries`() {
        val settings = WorkSettings(dailyRequiredMinutes = 480)
        val monday = JalaliDate(1405, 9, 16)

        val standard = WorkCalculator.calculateWorkMetrics(
            date = monday,
            arrivalMinutes = 8 * 60,
            departureMinutes = 17 * 60,
            breakMinutes = 30,
            isOvernight = false,
            isCustomHoliday = false,
            settings = settings
        )
        assertTrue(standard.isValid)
        assertEquals(510, standard.netMinutes)
        assertEquals(30, standard.overtimeMinutes)
        assertEquals(0, standard.shortageMinutes)

        val overnight = WorkCalculator.calculateWorkMetrics(
            date = monday,
            arrivalMinutes = 22 * 60,
            departureMinutes = 6 * 60 + 30,
            breakMinutes = 30,
            isOvernight = true,
            isCustomHoliday = false,
            settings = settings
        )
        assertTrue(overnight.isValid)
        assertEquals(480, overnight.netMinutes)
        assertEquals(0, overnight.overtimeMinutes)
        assertEquals(0, overnight.shortageMinutes)

        val invalidOrder = WorkCalculator.calculateWorkMetrics(
            date = monday,
            arrivalMinutes = 17 * 60,
            departureMinutes = 8 * 60,
            breakMinutes = 0,
            isOvernight = false,
            isCustomHoliday = false,
            settings = settings
        )
        assertFalse(invalidOrder.isValid)

        val invalidBreak = WorkCalculator.calculateWorkMetrics(
            date = monday,
            arrivalMinutes = 8 * 60,
            departureMinutes = 10 * 60,
            breakMinutes = 120,
            isOvernight = false,
            isCustomHoliday = false,
            settings = settings
        )
        assertFalse(invalidBreak.isValid)
    }

    @Test
    fun `overtime threshold and holiday rules work properly`() {
        val settings = WorkSettings(
            dailyRequiredMinutes = 480,
            overtimeRule = OvertimeRule.THRESHOLD_EXCESS,
            overtimeThresholdMinutes = 30,
            countHolidayWorkAsOvertime = true
        )
        val monday = JalaliDate(1405, 9, 16)
        val friday = JalaliDate(1405, 9, 20)

        val belowThreshold = WorkCalculator.calculateWorkMetrics(
            date = monday,
            arrivalMinutes = 8 * 60,
            departureMinutes = 16 * 60 + 15,
            breakMinutes = 0,
            isOvernight = false,
            isCustomHoliday = false,
            settings = settings
        )
        assertEquals(495, belowThreshold.netMinutes)
        assertEquals(0, belowThreshold.overtimeMinutes)

        val holidayWork = WorkCalculator.calculateWorkMetrics(
            date = friday,
            arrivalMinutes = 9 * 60,
            departureMinutes = 13 * 60,
            breakMinutes = 0,
            isOvernight = false,
            isCustomHoliday = false,
            settings = settings
        )
        assertEquals(240, holidayWork.netMinutes)
        assertEquals(240, holidayWork.overtimeMinutes)
        assertEquals(0, holidayWork.shortageMinutes)
    }

    @Test
    fun `monthly summary excludes leave and absence from working hours`() {
        val records = listOf(
            AttendanceRecord(
                id = 1,
                date = JalaliDate(1405, 9, 16),
                recordType = RecordType.WORK,
                arrivalMinutes = 480,
                departureMinutes = 990,
                netMinutes = 480
            ),
            AttendanceRecord(
                id = 2,
                date = JalaliDate(1405, 9, 17),
                recordType = RecordType.ANNUAL_LEAVE,
                netMinutes = 999
            ),
            AttendanceRecord(
                id = 3,
                date = JalaliDate(1405, 9, 18),
                recordType = RecordType.UNAUTHORIZED_ABSENCE
            ),
            AttendanceRecord(
                id = 4,
                date = JalaliDate(1405, 9, 19),
                recordType = RecordType.HOURLY_LEAVE,
                leaveMinutes = 90
            )
        )

        val summary = WorkCalculator.summarizeMonth(1405, 9, records)
        assertEquals(480, summary.totalWorkMinutes)
        assertEquals(1, summary.attendanceDays)
        assertEquals(1, summary.annualLeaveDays)
        assertEquals(1, summary.unauthorizedAbsenceDays)
        assertEquals(90, summary.hourlyLeaveMinutes)
    }

    @Test
    fun `csv export includes utf8 bom and record notes`() {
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
        val summary = WorkCalculator.summarizeMonth(1405, 9, records)
        val csv = BackupAndExportManager.exportMonthlyReportCsv(summary, JalaliDateFormat.NUMERIC_SLASH)
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("گزارش تست"))
    }
}
