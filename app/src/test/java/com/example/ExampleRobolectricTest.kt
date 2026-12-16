
package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import com.example.data.export.BackupAndExportManager
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.KarbanDatabase
import com.example.data.local.PrayerTimesCacheEntity
import com.example.data.preferences.SettingsRepository
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.JalaliDateFormat
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.CustomHoliday
import com.example.domain.model.DailyPrayerTimes
import com.example.domain.model.PrayerCalculationMethod
import com.example.domain.model.RecordType
import com.example.domain.model.ThemeMode
import com.example.domain.model.WorkSettings
import com.example.notifications.AlarmScheduler
import com.example.notifications.NotificationHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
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
    fun `build config preserves applicationId and sets expected version`() {
        assertEquals("com.aistudio.karban.hrxmpq", BuildConfig.APPLICATION_ID)
        assertEquals(2, BuildConfig.VERSION_CODE)
        assertEquals("1.0.1", BuildConfig.VERSION_NAME)
    }

    @Test
    fun `room database persists attendance records and prayer cache`() = runTest {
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

        val prayer = DailyPrayerTimes(
            dateKey = "1405-09-16",
            cityId = "amol",
            cityName = "آمل، مازندران",
            method = PrayerCalculationMethod.TEHRAN,
            fajrMinutes = 315,
            sunriseMinutes = 410,
            dhuhrMinutes = 712,
            sunsetMinutes = 1014,
            maghribMinutes = 1034
        )
        dao.upsertPrayerTimes(PrayerTimesCacheEntity.fromDomain(prayer))
        val cached = dao.getCachedPrayerTimes(
            PrayerTimesCacheEntity.buildKey("1405-09-16", "amol", PrayerCalculationMethod.TEHRAN)
        )
        assertNotNull(cached)
        assertEquals(315, cached?.fajrMinutes)
    }

    @Test
    fun `migration 1 to 2 preserves existing v1 records and adds prayer cache`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = context.getDatabasePath("migration_test_karban.db")
        if (dbFile.exists()) dbFile.delete()

        // Create authentic v1 schema and insert a v1 record
        val v1Helper = object : SQLiteOpenHelper(context, dbFile.name, null, 1) {
            override fun onCreate(sqLiteDatabase: SQLiteDatabase) {
                sqLiteDatabase.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `attendance_records` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `jalali_year` INTEGER NOT NULL,
                        `jalali_month` INTEGER NOT NULL,
                        `jalali_day` INTEGER NOT NULL,
                        `jalali_date_key` TEXT NOT NULL,
                        `record_type` TEXT NOT NULL,
                        `arrival_minutes` INTEGER,
                        `departure_minutes` INTEGER,
                        `break_minutes` INTEGER NOT NULL,
                        `is_overnight` INTEGER NOT NULL,
                        `leave_minutes` INTEGER NOT NULL,
                        `net_minutes` INTEGER NOT NULL,
                        `overtime_minutes` INTEGER NOT NULL,
                        `shortage_minutes` INTEGER NOT NULL,
                        `is_manual_override` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL,
                        `is_demo_data` INTEGER NOT NULL,
                        `created_at` INTEGER NOT NULL,
                        `updated_at` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                sqLiteDatabase.execSQL("CREATE INDEX IF NOT EXISTS `index_attendance_records_jalali_year_jalali_month` ON `attendance_records` (`jalali_year`, `jalali_month`)")
                sqLiteDatabase.execSQL("CREATE INDEX IF NOT EXISTS `index_attendance_records_jalali_date_key` ON `attendance_records` (`jalali_date_key`)")
                sqLiteDatabase.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_holidays` (
                        `date_key` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        PRIMARY KEY(`date_key`)
                    )
                    """.trimIndent()
                )
                sqLiteDatabase.execSQL(
                    """
                    INSERT INTO `attendance_records` (
                        jalali_year, jalali_month, jalali_day, jalali_date_key, record_type,
                        arrival_minutes, departure_minutes, break_minutes, is_overnight,
                        leave_minutes, net_minutes, overtime_minutes, shortage_minutes,
                        is_manual_override, notes, is_demo_data, created_at, updated_at
                    ) VALUES (1405, 9, 10, '1405-09-10', 'WORK', 480, 990, 30, 0, 0, 480, 0, 0, 0, 'رکورد قدیمی', 0, 1000, 1000)
                    """.trimIndent()
                )
            }

            override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        v1Helper.writableDatabase.close()
        v1Helper.close()

        val migratedDb = Room.databaseBuilder(context, KarbanDatabase::class.java, dbFile.name)
            .addMigrations(KarbanDatabase.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()

        val records = migratedDb.attendanceDao().getAllRecordsSnapshot()
        assertEquals(1, records.size)
        assertEquals("رکورد قدیمی", records.first().notes)

        migratedDb.close()
        dbFile.delete()
    }

    @Test
    fun `settings repository persists theme, audio, reminders, and prayer settings`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SettingsRepository(context)
        repo.updateSettings {
            it.copy(
                dailyRequiredMinutes = 450,
                themeMode = ThemeMode.DARK,
                hasSeenIntro = true,
                audio = it.audio.copy(ambientEnabled = true, ambientVolume = 0.5f),
                reminders = it.reminders.copy(masterEnabled = true, arrivalEnabled = true, arrivalMinutes = 495),
                prayer = it.prayer.copy(adhanMasterEnabled = true, cityId = "tehran", cityName = "تهران")
            )
        }
        val snapshot = repo.getSnapshot()
        assertEquals(450, snapshot.dailyRequiredMinutes)
        assertEquals(ThemeMode.DARK, snapshot.themeMode)
        assertTrue(snapshot.hasSeenIntro)
        assertTrue(snapshot.audio.ambientEnabled)
        assertTrue(snapshot.reminders.masterEnabled)
        assertEquals(495, snapshot.reminders.arrivalMinutes)
        assertEquals("tehran", snapshot.prayer.cityId)
    }

    @Test
    fun `notification channels and alarm scheduler run safely`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        NotificationHelper.ensureChannels(context)
        val settings = WorkSettings()
        AlarmScheduler.syncAttendanceReminders(
            context,
            settings.reminders.copy(masterEnabled = true, arrivalEnabled = true)
        )
        AlarmScheduler.syncPrayerAlarms(
            context,
            settings.prayer.copy(adhanMasterEnabled = true)
        )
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
ocking {
        val repo = AttendanceRepository(app())
        val vm = KarbanViewModel(app())
        awaitViewModelInit(vm)

        // 1. Configure month 1404/05 with bonus = 4,000,000 and save
        vm.selectPayrollYearMonth(1404, 5)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        val initialBonus = vm.payrollUiState.value.activePayroll.earnings.first { it.type == EarningItemType.BONUS }
        vm.updateEarningLineDraft(
            initialBonus.copy(
                mode = PayrollCalculationMode.VARIABLE,
                manualInputAmount = 4_000_000L,
                isManuallyEdited = true,
                note = "پاداش مرداد",
            ),
        )
        vm.saveCurrentMonthPayroll(notesOverride = "فیش تاییدشده مرداد")
        withTimeout(3_000) {
            while (vm.monthlyPayrolls.value.isEmpty()) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                delay(15)
            }
        }
        val savedMonth5 = vm.monthlyPayrolls.value.first { it.jalaliYear == 1404 && it.jalaliMonth == 5 }
        val savedMonth5Net = savedMonth5.netPay

        // Wait until the variable-earning memory has also been persisted.
        // The payroll database flow can emit before employee settings finish updating.
        withTimeout(3_000) {
            while (vm.payrollEmployeeSettings.value.lastVariableEarnings["BONUS"]?.let {
                    it.amount == 4_000_000L &&
                        it.savedYear == 1404 &&
                        it.savedMonth == 5
                } != true
            ) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                delay(15)
            }
        }

        // 2. Move to 1404/06 -> verify previous variable bonus is suggested automatically
        vm.selectPayrollYearMonth(1404, 6)
        withTimeout(3_000) {
            while (vm.payrollUiState.value.month != 6) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                delay(15)
            }
        }
        val suggestedBonus6 = vm.payrollUiState.value.activePayroll.earnings.first { it.type == EarningItemType.BONUS }
        assertTrue(suggestedBonus6.isSuggestedFromPreviousMonth)
        assertEquals(4_000_000L, suggestedBonus6.amount)

        // 3. Edit 1404/06 + customize annual profile for 1404 -> verify saved 1404/05 remains completely immutable
        vm.updateEarningLineDraft(
            suggestedBonus6.copy(
                manualInputAmount = 7_000_000L,
                isManuallyEdited = true,
            ),
        )
        val edited1404 = AnnualLegalWageCatalog.defaultProfileForYear(1404).copy(dailyMinWageRial = 4_000_000L, isCustomized = true)
        vm.saveAnnualLegalProfile(edited1404)
        vm.saveCurrentMonthPayroll(notesOverride = "فیش شهریور")
        withTimeout(3_000) {
            while (vm.monthlyPayrolls.value.size < 2) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                delay(15)
            }
        }
        val persistedMonth5After = vm.monthlyPayrolls.value.first { it.jalaliYear == 1404 && it.jalaliMonth == 5 }
        assertEquals(savedMonth5Net, persistedMonth5After.netPay)
        assertEquals(3_463_656L, persistedMonth5After.annualLegalProfile.dailyMinWageRial)

        // 4. Backup JSON roundtrip preserves payrolls, annual legal rates, and employee settings
        val backupJson = vm.buildJsonBackup()
        val parsed = vm.parseBackupJson(backupJson)
        assertEquals(2, parsed.monthlyPayrolls.size)
        assertTrue(parsed.annualLegalRates.any { it.jalaliYear == 1404 && it.dailyMinWageRial == 4_000_000L })

        repo.deleteAllUserData()
        withTimeout(3_000) {
            while (vm.monthlyPayrolls.value.isNotEmpty()) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                delay(15)
            }
        }
        vm.applyBackup(parsed)
        withTimeout(3_000) {
            while (vm.monthlyPayrolls.value.size < 2) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                delay(15)
            }
        }
        assertNotNull(vm.monthlyPayrolls.value.firstOrNull { it.jalaliMonth == 5 })

        // 5. PDF export with MonthlyPayrollRecord produces valid non-empty PDF
        val pdfOut = ByteArrayOutputStream()
        PdfReportExporter.exportMonthlyPdf(
            context = app(),
            outputStream = pdfOut,
            summary = WorkCalculator.summarizeMonth(1404, 5, emptyList(), WorkSettings()),
            periodTitle = "مرداد ۱۴۰۴",
            dateFormat = JalaliDateFormat.FULL_TEXT,
            settings = WorkSettings(),
            monthlyPayroll = persistedMonth5After,
        )
        val pdfString = String(pdfOut.toByteArray(), Charsets.ISO_8859_1)
        assertTrue(pdfString.startsWith("%PDF-"))
        assertTrue(pdfOut.size() > 1000)
    }

    @Test
    fun freePayrollTabStartsCollapsedAndSupportsEditingSavingAndAnnualRatesUi(): Unit = runBlocking {
        val repo = AttendanceRepository(app())
        repo.consumeFirstLaunchProPreviewIfEligible() // Force FREE version (not Pro!)

        val vm = KarbanViewModel(app())
        awaitViewModelInit(vm)
        assertFalse(vm.isProUnlocked.value)

        composeRule.setContent {
            KarbanAppRoot(viewModel = vm)
        }
        dismissSplashAndOpenPayroll(vm)

        composeRule.onNodeWithTag("payroll_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("payroll_summary_gross").assertIsDisplayed()
        composeRule.onNodeWithTag("payroll_summary_deductions").assertIsDisplayed()
        composeRule.onNodeWithTag("payroll_summary_net").assertIsDisplayed()

        // Earnings & Deductions start collapsed by default
        assertTrue(CardCollapseIds.PAYROLL_EARNINGS in vm.collapsedCards.value)
        assertTrue(CardCollapseIds.PAYROLL_DEDUCTIONS in vm.collapsedCards.value)
        assertEquals(0, composeRule.onAllNodesWithTag("payroll_edit_earning_bonus").fetchSemanticsNodes().size)

        // Expand Earnings section & edit Bonus
        scrollToTag("collapse_toggle_${CardCollapseIds.PAYROLL_EARNINGS}")
        composeRule.onNodeWithTag("collapse_toggle_${CardCollapseIds.PAYROLL_EARNINGS}").performClick()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("payroll_edit_earning_bonus").fetchSemanticsNodes().isNotEmpty()
        }
        scrollToTag("payroll_edit_earning_bonus")
        composeRule.onNodeWithTag("payroll_edit_earning_bonus").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("earning_dialog_amount_input").performTextReplacement("2500000")
        composeRule.onNodeWithTag("earning_dialog_confirm_button").performClick()
        composeRule.waitForIdle()

        assertEquals(2_500_000L, vm.payrollUiState.value.activePayroll.earnings.first { it.type == EarningItemType.BONUS }.amount)

        // Save monthly payroll via confirmation dialog
        scrollToTag("payroll_save_month_button")
        composeRule.onNodeWithTag("payroll_save_month_button").performClick()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("payroll_confirm_save_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("payroll_confirm_save_button").performClick()
        withTimeout(3_000) {
            while (vm.monthlyPayrolls.value.isEmpty()) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                delay(15)
            }
        }
        assertEquals(1, vm.monthlyPayrolls.value.size)

        // Open Annual Legal Wage Rates modal in FREE mode and inspect verified vs unverified year
        scrollToTag("payroll_annual_rates_button")
        composeRule.onNodeWithTag("payroll_annual_rates_button").performClick()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("annual_year_chip_1404").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("annual_year_chip_1405").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("annual_legal_source_card").assertIsDisplayed()
        composeRule.onNodeWithText("بخشنامه رسمی تاییدشده").assertIsDisplayed()

        // Close Annual Legal Rates and verify saved payroll integrates into Reports tab
        composeRule.onNodeWithTag("annual_rates_back_button").performClick()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("nav_tab_reports").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_tab_reports").performClick()
        composeRule.waitForIdle()
        scrollToTag("collapse_toggle_${CardCollapseIds.REPORTS_SALARY_ESTIMATE}")
        composeRule.onNodeWithTag("collapse_toggle_${CardCollapseIds.REPORTS_SALARY_ESTIMATE}").performClick()
        composeRule.waitUntil(3_000) {
            composeRule.onAllNodesWithTag("reports_payroll_integrated_box").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("reports_payroll_integrated_box").assertIsDisplayed()
    }
}
day("1405-09-20", "تعطیل آزمایشی"))
        val settings = WorkSettings(dailyRequiredMinutes = 450, dateFormat = JalaliDateFormat.NUMERIC_SLASH)

        val json = BackupAndExportManager.exportToJson(records, holidays, settings)
        val parsed = BackupAndExportManager.parseFromJson(json).getOrThrow()

        assertEquals(1, parsed.records.size)
        assertEquals("گزارش تست", parsed.records.first().notes)
        assertEquals(1, parsed.holidays.size)
        assertEquals(450, parsed.settings?.dailyRequiredMinutes)
    }
}
