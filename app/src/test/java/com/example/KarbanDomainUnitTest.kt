package com.example

import com.example.domain.calculation.RecordConflictType
import com.example.domain.calculation.SalaryCalculator
import com.example.domain.calculation.WorkCalculator
import com.example.domain.jalali.IranianHolidaysCatalog
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AppLockSettings
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.OvertimeRule
import com.example.domain.model.PrayerCalculationMethod
import com.example.domain.model.RecordType
import com.example.domain.model.SalarySettings
import com.example.domain.model.SalarySnapshot
import com.example.domain.model.WorkSettings
import com.example.domain.prayer.PrayerTimesCalculator
import com.example.domain.pro.ProEntitlementVerifier
import com.example.security.AppLockManager
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KarbanDomainUnitTest {

    @Test
    fun jalaliLeapYearAndArithmeticAreAccurate() {
        assertTrue(JalaliDate.isLeapYear(1403))
        assertFalse(JalaliDate.isLeapYear(1404))
        assertEquals(30, JalaliDate.daysInMonth(1403, 12))
        assertEquals(29, JalaliDate.daysInMonth(1404, 12))

        val endOf1403 = JalaliDate(1403, 12, 30)
        val nowruz1404 = endOf1403.plusDays(1)
        assertEquals(JalaliDate(1404, 1, 1), nowruz1404)
        assertEquals(endOf1403, nowruz1404.plusDays(-1))

        val (gy, gm, gd) = nowruz1404.toGregorianTriple()
        val roundTrip = JalaliDate.fromGregorian(gy, gm, gd)
        assertEquals(nowruz1404, roundTrip)
    }

    @Test
    fun persianFormattersConvertDigitsAndDurations() {
        assertEquals("۱۴۰۴/۰۱/۰۵", PersianFormatters.toPersianDigits("1404/01/05"))
        assertEquals("1404/01/05", PersianFormatters.toLatinDigits("۱۴۰۴/۰۱/۰۵"))
        assertEquals("۰۸:۳۰", PersianFormatters.formatTimeOfDay(8 * 60 + 30))
        assertEquals("۸ ساعت و ۳۰ دقیقه", PersianFormatters.formatDurationWords(510))
    }

    @Test
    fun holidaysCatalogDetectsNowruzAndCustomHoliday() {
        val nowruz = IranianHolidaysCatalog.evaluateDay(JalaliDate(1404, 1, 1), null)
        assertTrue(nowruz.isOfficialHoliday)
        assertTrue(nowruz.isHolidayOverall)

        val normalWorkday = JalaliDate(1404, 2, 7)
        val custom = IranianHolidaysCatalog.evaluateDay(normalWorkday, "تعطیلی اداری")
        assertTrue(custom.isCustomHoliday)
        assertTrue(custom.isHolidayOverall)
    }

    @Test
    fun workCalculatorComputesNetOvertimeShortageAndOvernight() {
        val settings = WorkSettings(
            dailyRequiredMinutes = 480,
            expectedStartMinutes = 480,
            workingDays = listOf(0, 1, 2, 3, 4),
            weekendDays = listOf(5, 6),
            overtimeRule = OvertimeRule.STANDARD_EXCESS,
            countHolidayWorkAsOvertime = true,
        )

        // Saturday 1404/01/02? Use a regular Saturday: 1404/02/06 is Shanbeh (dow=0)
        val workday = JalaliDate(1404, 2, 6)
        assertEquals(0, workday.persianDayOfWeek())

        // 08:00 to 17:30 with 30m break -> raw 570, net 540 -> required 480 -> overtime 60
        val res = WorkCalculator.calculateWorkMetrics(
            date = workday,
            arrivalMinutes = 8 * 60,
            departureMinutes = 17 * 60 + 30,
            breakMinutes = 30,
            isOvernight = false,
            isCustomHoliday = false,
            settings = settings,
        )
        assertTrue(res.isValid)
        assertEquals(540, res.netMinutes)
        assertEquals(60, res.overtimeMinutes)
        assertEquals(0, res.shortageMinutes)

        // Overnight shift: 22:00 to 06:00 next day, 0m break -> 480m
        val overnight = WorkCalculator.calculateWorkMetrics(
            date = workday,
            arrivalMinutes = 22 * 60,
            departureMinutes = 6 * 60,
            breakMinutes = 0,
            isOvernight = true,
            isCustomHoliday = false,
            settings = settings,
        )
        assertTrue(overnight.isValid)
        assertEquals(480, overnight.netMinutes)
        assertEquals(0, overnight.overtimeMinutes)
        assertEquals(0, overnight.shortageMinutes)
    }

    @Test
    fun workCalculatorSummarizesMonthAndLeaveQuota() {
        val settings = WorkSettings(annualLeaveQuotaDays = 26, expectedStartMinutes = 480)
        val workday = JalaliDate(1404, 2, 6) // Shanbeh
        val records = listOf(
            AttendanceRecord(
                id = 1,
                date = workday,
                recordType = RecordType.WORK,
                arrivalMinutes = 495, // 15m late
                departureMinutes = 1005,
                breakMinutes = 30,
                netMinutes = 480,
                overtimeMinutes = 0,
                shortageMinutes = 0,
            ),
            AttendanceRecord(
                id = 2,
                date = JalaliDate(1404, 2, 7),
                recordType = RecordType.ANNUAL_LEAVE,
                arrivalMinutes = null,
                departureMinutes = null,
            ),
        )
        val summary = WorkCalculator.summarizeMonth(1404, 2, records, settings)
        assertEquals(1, summary.attendanceDays)
        assertEquals(1, summary.annualLeaveDays)
        assertEquals(480, summary.totalWorkMinutes)
        assertEquals(15, summary.totalLatenessMinutes)
        assertEquals(25, WorkCalculator.remainingAnnualLeaveDays(records, settings))
    }

    @Test
    fun prayerTimesStayOrderedAcrossDay() {
        val times = PrayerTimesCalculator.calculateForDate(
            date = JalaliDate(1404, 2, 6),
            cityId = "tehran",
            cityName = "تهران",
            latitude = 35.6892,
            longitude = 51.3890,
            method = PrayerCalculationMethod.TEHRAN,
        )
        assertTrue(times.fajrMinutes < times.sunriseMinutes)
        assertTrue(times.sunriseMinutes < times.dhuhrMinutes)
        assertTrue(times.dhuhrMinutes < times.sunsetMinutes)
        assertTrue(times.sunsetMinutes < times.maghribMinutes)
    }

    @Test
    fun proEntitlementVerifierDetectsTampering() {
        val valid = ProEntitlementVerifier.createVerifiedEntitlement(
            productId = "karban_pro_lifetime",
            orderId = "ORD-123",
            purchaseToken = "tok-xyz",
            purchasedAtMillis = 1_700_000_000_000L,
            source = "bazaar",
        )
        assertTrue(ProEntitlementVerifier.isEntitlementValid(valid))
        assertFalse(ProEntitlementVerifier.isEntitlementValid(valid.copy(orderId = "ORD-999")))
        assertFalse(ProEntitlementVerifier.isEntitlementValid(valid.copy(verificationDigest = "")))
    }

    @Test
    fun appLockManagerHashesAndVerifiesPinAndRecovery() = runBlocking {
        assertTrue(AppLockManager.isValidPinFormat("1234"))
        assertTrue(AppLockManager.isValidPinFormat("۱۲۳۴۵۶"))
        assertFalse(AppLockManager.isValidPinFormat("123"))

        val creds = AppLockManager.createPinCredentials("1357")
        val settings = AppLockSettings(
            isEnabled = true,
            pinHash = creds.pinHash,
            pinSalt = creds.pinSalt,
            recoveryHash = creds.recoveryHash,
            recoverySalt = creds.recoverySalt,
        )
        assertTrue(AppLockManager.verifyPin("1357", settings))
        assertTrue(AppLockManager.verifyPin("۱۳۵۷", settings))
        assertFalse(AppLockManager.verifyPin("0000", settings))
        assertTrue(AppLockManager.verifyRecoveryCode(creds.recoveryCodePlain, settings))
        assertFalse(AppLockManager.verifyRecoveryCode("KBN-WRONG-CODE", settings))
    }

    @Test
    fun patternLockValidatesHashesAndAppliesRateLimiting() = runBlocking {
        assertFalse(AppLockManager.isValidPatternNodes(listOf(0, 1, 2)))
        assertFalse(AppLockManager.isValidPatternNodes(listOf(0, 1, 2, 1)))
        assertTrue(AppLockManager.isValidPatternNodes(listOf(0, 1, 4, 7)))

        val creds = AppLockManager.createPatternCredentials(listOf(0, 1, 4, 7, 8))
        var settings = AppLockSettings(
            isEnabled = true,
            patternHash = creds.patternHash,
            patternSalt = creds.patternSalt,
            recoveryHash = creds.recoveryHash,
            recoverySalt = creds.recoverySalt,
        )
        assertTrue(AppLockManager.verifyPattern(listOf(0, 1, 4, 7, 8), settings))
        assertFalse(AppLockManager.verifyPattern(listOf(0, 1, 2, 5), settings))

        val baseTime = 1_750_000_000_000L
        repeat(AppLockManager.FREE_ATTEMPTS_BEFORE_LOCKOUT) { idx ->
            settings = AppLockManager.recordFailedAttempt(settings, baseTime + idx * 100L)
        }
        val eval = AppLockManager.evaluateLockout(settings, baseTime + 1_000L)
        assertTrue(eval.isLockedOut)
        assertTrue(eval.remainingSeconds > 0L)
        assertTrue(AppLockManager.verifyRecoveryCode(creds.recoveryCodePlain, settings))
    }

    @Test
    fun salaryCalculatorPreservesHistoricalSnapshotsIncludesManualAndHandlesIncompleteSafely() {
        val validationBad = SalaryCalculator.validateInputs(-1L, 220, 1.4)
        assertFalse(validationBad.isValid)
        assertTrue(SalaryCalculator.validateInputs(22_000_000L, 220, 1.4).isValid)

        val d1 = JalaliDate(1404, 1, 10)
        val d2 = JalaliDate(1404, 2, 10)
        val snap1 = SalarySnapshot(
            id = 1L,
            effectiveFromDateKey = JalaliDate(1404, 1, 1).key,
            effectiveEpochDay = JalaliDate(1404, 1, 1).toJulianDayNumber(),
            monthlyBaseSalary = 22_000_000L,
            standardMonthlyHours = 220,
            overtimeMultiplier = 1.4,
        )
        val snap2 = SalarySnapshot(
            id = 2L,
            effectiveFromDateKey = JalaliDate(1404, 2, 1).key,
            effectiveEpochDay = JalaliDate(1404, 2, 1).toJulianDayNumber(),
            monthlyBaseSalary = 44_000_000L,
            standardMonthlyHours = 220,
            overtimeMultiplier = 1.5,
        )
        val snapshots = listOf(snap1, snap2)
        val fallback = SalarySettings(44_000_000L, 220, 1.5)

        val recPeriod1Manual = AttendanceRecord(
            id = 10L,
            date = d1,
            recordType = RecordType.WORK,
            arrivalMinutes = 8 * 60,
            departureMinutes = 19 * 60,
            breakMinutes = 60,
            netMinutes = 600, // 8h normal + 2h OT
            overtimeMinutes = 120,
            shortageMinutes = 0,
            isManualEntry = true,
        )
        val recPeriod2Incomplete = AttendanceRecord(
            id = 11L,
            date = d2,
            recordType = RecordType.WORK,
            arrivalMinutes = 8 * 60,
            departureMinutes = null,
            netMinutes = 0,
            overtimeMinutes = 0,
        )
        val recPeriod2Complete = AttendanceRecord(
            id = 12L,
            date = d2,
            recordType = RecordType.WORK,
            arrivalMinutes = 8 * 60,
            departureMinutes = 16 * 60,
            breakMinutes = 0,
            netMinutes = 480, // 8h normal
            overtimeMinutes = 0,
        )

        val day1Earn = SalaryCalculator.calculateDayEarnings(d1, listOf(recPeriod1Manual), snapshots, fallback)
        // Regular rate = 100,000 -> 8h = 800,000; OT rate = 140,000 -> 2h = 280,000 => 1,080,000
        assertTrue(day1Earn.hasSalaryConfigured)
        assertTrue(day1Earn.hasManualRecord)
        assertEquals(800_000L, day1Earn.normalEarnings)
        assertEquals(280_000L, day1Earn.overtimeEarnings)
        assertEquals(1_080_000L, day1Earn.totalEarnings)

        val day2Earn = SalaryCalculator.calculateDayEarnings(
            d2,
            listOf(recPeriod2Incomplete, recPeriod2Complete),
            snapshots,
            fallback,
        )
        // Snapshot 2: 44M / 220 = 200,000/h * 8h = 1,600,000; incomplete safely skipped with flag
        assertTrue(day2Earn.hasIncompleteRecord)
        assertEquals(1_600_000L, day2Earn.totalEarnings)
    }

    @Test
    fun workCalculatorValidatesBreakIntervalsAndDetectsOverlapsAndDuplicates() {
        val validBreak = WorkCalculator.calculateBreakMinutesFromInterval(
            breakStartMinutes = 12 * 60 + 30,
            breakEndMinutes = 13 * 60 + 15,
            arrivalMinutes = 8 * 60,
            departureMinutes = 17 * 60,
            isOvernight = false,
        )
        assertTrue(validBreak.isValid)
        assertEquals(45, validBreak.breakMinutes)

        val overnightBreak = WorkCalculator.calculateBreakMinutesFromInterval(
            breakStartMinutes = 23 * 60 + 30,
            breakEndMinutes = 0 * 60 + 30,
            arrivalMinutes = 22 * 60,
            departureMinutes = 6 * 60,
            isOvernight = true,
        )
        assertTrue(overnightBreak.isValid)
        assertEquals(60, overnightBreak.breakMinutes)

        val outsideBreak = WorkCalculator.calculateBreakMinutesFromInterval(
            breakStartMinutes = 18 * 60,
            breakEndMinutes = 18 * 60 + 30,
            arrivalMinutes = 8 * 60,
            departureMinutes = 17 * 60,
            isOvernight = false,
        )
        assertFalse(outsideBreak.isValid)

        val date = JalaliDate(1404, 3, 12)
        val existing = AttendanceRecord(
            id = 5L,
            date = date,
            recordType = RecordType.WORK,
            arrivalMinutes = 8 * 60,
            departureMinutes = 16 * 60,
            netMinutes = 480,
        )
        val overlappingCandidate = existing.copy(id = 0L, arrivalMinutes = 14 * 60, departureMinutes = 18 * 60)
        val overlaps = WorkCalculator.detectRecordConflicts(overlappingCandidate, listOf(existing))
        assertTrue(overlaps.any { it.type == RecordConflictType.TIME_OVERLAP })

        val sameRecordEdit = WorkCalculator.detectRecordConflicts(existing, listOf(existing))
        assertTrue(sameRecordEdit.isEmpty())

        val nonOverlappingSameDay = existing.copy(id = 0L, arrivalMinutes = 17 * 60, departureMinutes = 20 * 60)
        val dupes = WorkCalculator.detectRecordConflicts(nonOverlappingSameDay, listOf(existing))
        assertTrue(dupes.any { it.type == RecordConflictType.DUPLICATE_SAME_DAY })
    }
}
