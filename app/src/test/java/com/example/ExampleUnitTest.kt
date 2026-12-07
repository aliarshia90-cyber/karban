package com.example

import com.example.data.export.BackupAndExportManager
import com.example.data.export.ImportSourceKind
import com.example.domain.calculation.WorkCalculator
import com.example.domain.jalali.IranianHolidaysCatalog
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.JalaliDateFormat
import com.example.domain.model.AlertSoundOption
import com.example.domain.model.AppLockSettings
import com.example.domain.model.AppThemeOption
import com.example.domain.model.AppearanceCornerStyle
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.CustomAlarm
import com.example.domain.model.CustomHoliday
import com.example.domain.model.OvertimeRule
import com.example.domain.model.PrayerCalculationMethod
import com.example.domain.model.ProEntitlement
import com.example.domain.model.ProFeature
import com.example.domain.model.RecordType
import com.example.domain.model.WorkSettings
import com.example.domain.prayer.PrayerTimesCalculator
import com.example.domain.pro.ProEntitlementVerifier
import com.example.security.AppLockManager
import com.example.update.RemoteUpdateInfo
import com.example.update.UpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `jalali conversion matches known dates and leap years`() {
        val dec7 = JalaliDate.fromGregorian(2026, 12, 7)
        assertEquals(JalaliDate(1405, 9, 16), dec7)
        assertEquals(2, dec7.persianDayOfWeek())
        assertEquals("دوشنبه", dec7.weekdayName())
        assertEquals(Triple(2026, 12, 7), dec7.toGregorianTriple())

        assertTrue(JalaliDate.isLeapYear(1403))
        assertEquals(30, JalaliDate.daysInMonth(1403, 12))
        val esfand30 = JalaliDate(1403, 12, 30)
        assertEquals(Triple(2025, 3, 20), esfand30.toGregorianTriple())
        assertEquals(esfand30, JalaliDate.fromGregorian(2025, 3, 20))
    }

    @Test
    fun `iranian holidays catalog detects fixed holidays, occasions, and fridays`() {
        val nowruz = IranianHolidaysCatalog.evaluateDay(JalaliDate(1405, 1, 1), null)
        assertTrue(nowruz.isOfficialHoliday)
        assertTrue(nowruz.occasions.any { it.title.contains("نوروز") })

        val studentDay = IranianHolidaysCatalog.evaluateDay(JalaliDate(1405, 9, 16), null)
        assertFalse(studentDay.isOfficialHoliday)
        assertTrue(studentDay.occasions.any { it.title.contains("دانشجو") })

        val friday = IranianHolidaysCatalog.evaluateDay(JalaliDate(1405, 9, 20), null)
        assertTrue(friday.isFriday)
    }

    @Test
    fun `prayer times for Amol follow accurate chronological order`() {
        val times = PrayerTimesCalculator.calculateForDate(
            date = JalaliDate(1405, 9, 16),
            cityId = "amol",
            cityName = "آمل، مازندران",
            latitude = 36.4696,
            longitude = 52.3507,
            method = PrayerCalculationMethod.TEHRAN
        )
        assertTrue(times.fajrMinutes in 250..360)
        assertTrue(times.fajrMinutes < times.sunriseMinutes)
        assertTrue(times.sunriseMinutes < times.dhuhrMinutes)
        assertTrue(times.dhuhrMinutes < times.sunsetMinutes)
        assertTrue(times.sunsetMinutes < times.maghribMinutes)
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

    @Test
    fun `pro entitlement verifier validates authentic digest and rejects tampering`() {
        val valid = ProEntitlementVerifier.createVerifiedEntitlement(
            productId = "karban_pro_lifetime",
            orderId = "ORD-12345",
            purchaseToken = "tok-abc-987",
            purchasedAtMillis = 1765148800000L,
            source = "bazaar"
        )
        assertTrue(ProEntitlementVerifier.isEntitlementValid(valid))
        assertTrue(ProEntitlementVerifier.hasAccess(ProFeature.THREE_PRO_THEMES, valid))

        assertFalse(ProEntitlementVerifier.isEntitlementValid(ProEntitlement(isProUnlocked = true)))
        assertFalse(ProEntitlementVerifier.isEntitlementValid(valid.copy(productId = "tampered")))
        assertFalse(ProEntitlementVerifier.isEntitlementValid(valid.copy(purchaseToken = "tampered")))
        assertFalse(ProEntitlementVerifier.isEntitlementValid(valid.copy(verificationDigest = "deadbeef")))
    }

    @Test
    fun `app lock manager handles pbkdf2 pin, persian digits, recovery code, and resume timeout`() {
        val creds = AppLockManager.createPinCredentials("۱۲۳۴")
        assertTrue(creds.recoveryCodePlain.startsWith("KBN-"))
        val settings = AppLockSettings(
            isEnabled = true,
            pinHash = creds.pinHash,
            pinSalt = creds.pinSalt,
            recoveryHash = creds.recoveryHash,
            recoverySalt = creds.recoverySalt,
            lockTimeoutSeconds = 30
        )

        assertTrue(AppLockManager.verifyPin("1234", settings))
        assertTrue(AppLockManager.verifyPin("۱۲۳۴", settings))
        assertFalse(AppLockManager.verifyPin("9999", settings))

        assertTrue(AppLockManager.verifyRecoveryCode(creds.recoveryCodePlain, settings))
        assertTrue(
            AppLockManager.verifyRecoveryCode(
                creds.recoveryCodePlain.lowercase().replace("-", ""),
                settings
            )
        )
        assertFalse(AppLockManager.verifyRecoveryCode("KBN-XXXX-YYYY", settings))

        assertFalse(AppLockManager.shouldLockOnResume(10_000L, 25_000L, settings))
        assertTrue(AppLockManager.shouldLockOnResume(10_000L, 45_000L, settings))
        assertTrue(AppLockManager.shouldLockOnResume(0L, 20_000L, settings))
    }

    @Test
    fun `work calculator calculates lateness, weekly breakdown, and daily trend accurately`() {
        val settings = WorkSettings(
            expectedStartMinutes = 8 * 60,
            workingDays = setOf(0, 1, 2, 3, 4),
            weekendDays = setOf(5, 6)
        )
        val mondayOnTime = AttendanceRecord(
            id = 1,
            date = JalaliDate(1405, 9, 16), // دوشنبه (dow=2)
            recordType = RecordType.WORK,
            arrivalMinutes = 8 * 60,
            departureMinutes = 16 * 60,
            netMinutes = 480
        )
        val tuesdayLate = AttendanceRecord(
            id = 2,
            date = JalaliDate(1405, 9, 17), // سه‌شنبه (dow=3)
            recordType = RecordType.WORK,
            arrivalMinutes = 8 * 60 + 25,
            departureMinutes = 16 * 60,
            netMinutes = 455,
            shortageMinutes = 25
        )
        val fridayWork = AttendanceRecord(
            id = 3,
            date = JalaliDate(1405, 9, 20), // جمعه (dow=6, weekend)
            recordType = RecordType.WORK,
            arrivalMinutes = 10 * 60,
            departureMinutes = 13 * 60,
            netMinutes = 180,
            overtimeMinutes = 180
        )
        val overnightEveningShift = AttendanceRecord(
            id = 4,
            date = JalaliDate(1405, 9, 23),
            recordType = RecordType.WORK,
            arrivalMinutes = 21 * 60,
            departureMinutes = 5 * 60,
            isOvernight = true,
            netMinutes = 480
        )

        assertEquals(0, WorkCalculator.calculateLatenessMinutes(mondayOnTime, settings))
        assertEquals(25, WorkCalculator.calculateLatenessMinutes(tuesdayLate, settings))
        assertEquals(0, WorkCalculator.calculateLatenessMinutes(fridayWork, settings))
        assertEquals(0, WorkCalculator.calculateLatenessMinutes(overnightEveningShift, settings))

        val records = listOf(mondayOnTime, tuesdayLate, fridayWork, overnightEveningShift)
        val summary = WorkCalculator.summarizeMonth(1405, 9, records, settings)
        assertEquals(25, summary.totalLatenessMinutes)

        val weeks = WorkCalculator.summarizeWeeklyForMonth(1405, 9, records, settings)
        assertEquals(5, weeks.size)
        assertEquals(25, weeks[2].totalLatenessMinutes) // days 15..21

        val trend = WorkCalculator.dailyTrendForMonth(1405, 9, records, settings)
        assertEquals(30, trend.size)
        assertEquals(455, trend[16].workMinutes)
        assertEquals(25, trend[16].latenessMinutes)
    }

    @Test
    fun `update checker respects dismissed and force update flags`() {
        val info = RemoteUpdateInfo(
            latestVersionCode = 3,
            latestVersionName = "1.1.0",
            changelogFa = "بهبود گزارش‌های پیشرفته",
            forceUpdate = false
        )
        assertTrue(UpdateChecker.isNewerVersion(info, currentVersionCode = 2, dismissedVersionCode = 0))
        assertFalse(UpdateChecker.isNewerVersion(info, currentVersionCode = 3, dismissedVersionCode = 0))
        assertFalse(UpdateChecker.isNewerVersion(info, currentVersionCode = 2, dismissedVersionCode = 3))
        assertTrue(
            UpdateChecker.isNewerVersion(
                info,
                currentVersionCode = 2,
                dismissedVersionCode = 3,
                ignoreDismissed = true
            )
        )
        assertTrue(
            UpdateChecker.isNewerVersion(
                RemoteUpdateInfo(3, "1.1.0", "", forceUpdate = true),
                currentVersionCode = 2,
                dismissedVersionCode = 3
            )
        )
    }

    @Test
    fun `csv export and import round trip works on pure jvm`() {
        val records = listOf(
            AttendanceRecord(
                id = 1,
                date = JalaliDate(1405, 9, 16),
                recordType = RecordType.WORK,
                arrivalMinutes = 480,
                departureMinutes = 1020,
                breakMinutes = 30,
                netMinutes = 510,
                overtimeMinutes = 30,
                shortageMinutes = 0,
                notes = "پشتیبان کامل"
            )
        )
        val settings = WorkSettings(
            dailyRequiredMinutes = 480,
            expectedStartMinutes = 8 * 60 + 15
        )
        val summary = WorkCalculator.summarizeMonth(1405, 9, records, settings)
        val csv = BackupAndExportManager.exportMonthlyReportCsv(summary, JalaliDateFormat.NUMERIC_SLASH, settings)
        val csvPreview = BackupAndExportManager.parseImportedFile(csv).getOrThrow()
        assertEquals(ImportSourceKind.CSV_REPORT, csvPreview.kind)
        assertFalse(csvPreview.replacesAllExistingData)
        assertEquals(1, csvPreview.records.size)
        assertEquals("پشتیبان کامل", csvPreview.records.first().notes)
        assertTrue(BackupAndExportManager.parseImportedFile("invalid empty content").isFailure)
    }
}
