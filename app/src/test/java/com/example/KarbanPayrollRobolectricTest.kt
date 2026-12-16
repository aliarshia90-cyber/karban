package com.example

import android.app.Application
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.export.PdfReportExporter
import com.example.data.local.KarbanDatabase
import com.example.data.local.KarbanPreferencesStore
import com.example.data.repository.AttendanceRepository
import com.example.domain.calculation.WorkCalculator
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.JalaliDateFormat
import com.example.domain.model.CardCollapseIds
import com.example.domain.model.EarningItemType
import com.example.domain.model.PayrollCalculationMode
import com.example.domain.model.PayrollEarningLine
import com.example.domain.model.WorkSettings
import com.example.domain.payroll.AnnualLegalWageCatalog
import com.example.ui.KarbanAppRoot
import com.example.ui.state.KarbanViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp-xxhdpi")
class KarbanPayrollRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun app(): Application = ApplicationProvider.getApplicationContext()

    @Before
    fun resetAppData() = runBlocking(Dispatchers.IO) {
        KarbanPreferencesStore(app()).clearAllForTest()
        KarbanDatabase.getInstance(app()).clearAllTables()
    }

    private fun awaitViewModelInit(vm: KarbanViewModel) = runBlocking {
        withTimeout(5_000) {
            while (!vm.isInitialized.value) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                delay(15)
            }
            Shadows.shadowOf(Looper.getMainLooper()).idle()
        }
    }

    private fun dismissSplashAndOpenPayroll(vm: KarbanViewModel) {
        composeRule.waitForIdle()
        if (vm.showSplashIntro.value) {
            composeRule.waitUntil(5_000) {
                composeRule.onAllNodesWithTag("splash_continue_button").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("splash_continue_button").performScrollTo().performClick()
            runBlocking {
                withTimeout(5_000) {
                    while (vm.showSplashIntro.value) {
                        Shadows.shadowOf(Looper.getMainLooper()).idle()
                        delay(15)
                    }
                }
            }
        }
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("nav_tab_payroll").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_tab_payroll").performClick()
        composeRule.waitForIdle()
    }

    private fun scrollToTag(tag: String) {
        if (composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isEmpty()) {
            composeRule.waitUntil(5_000) {
                composeRule.onAllNodes(hasScrollToNodeAction()).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onAllNodes(hasScrollToNodeAction())
                .onFirst()
                .performScrollToNode(hasTestTag(tag))
            composeRule.waitForIdle()
        } else {
            composeRule.onNodeWithTag(tag).performScrollTo()
        }
    }

    @Test
    fun roomMigration2To3PreservesExistingRecordsAndPreventsDuplicateMonthPayrolls(): Unit = runBlocking(Dispatchers.IO) {
        val dbFile = File(app().filesDir, "karban_migration_test_v2_v3.db")
        if (dbFile.exists()) dbFile.delete()

        // Create a real v2 SQLite database directly and populate existing user data
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(app())
                .name(dbFile.absolutePath)
                .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `attendance_records` (" +
                                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "`dateKey` TEXT NOT NULL, " +
                                "`jalaliYear` INTEGER NOT NULL, " +
                                "`jalaliMonth` INTEGER NOT NULL, " +
                                "`jalaliDay` INTEGER NOT NULL, " +
                                "`recordType` TEXT NOT NULL, " +
                                "`arrivalMinutes` INTEGER, " +
                                "`departureMinutes` INTEGER, " +
                                "`breakMinutes` INTEGER NOT NULL, " +
                                "`isOvernight` INTEGER NOT NULL, " +
                                "`leaveMinutes` INTEGER NOT NULL, " +
                                "`netMinutes` INTEGER NOT NULL, " +
                                "`overtimeMinutes` INTEGER NOT NULL, " +
                                "`shortageMinutes` INTEGER NOT NULL, " +
                                "`isManualOverride` INTEGER NOT NULL, " +
                                "`isManualEntry` INTEGER NOT NULL, " +
                                "`breakStartMinutes` INTEGER, " +
                                "`breakEndMinutes` INTEGER, " +
                                "`notes` TEXT NOT NULL, " +
                                "`isDemoData` INTEGER NOT NULL, " +
                                "`createdAt` INTEGER NOT NULL, " +
                                "`updatedAt` INTEGER NOT NULL)",
                        )
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `custom_holidays` (`dateKey` TEXT NOT NULL PRIMARY KEY, `title` TEXT NOT NULL)",
                        )
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `custom_alarms` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `label` TEXT NOT NULL, `minutesOfDay` INTEGER NOT NULL, `activeWeekdaysCsv` TEXT NOT NULL, `isEnabled` INTEGER NOT NULL, `sound` TEXT NOT NULL, `volume` REAL NOT NULL, `createdAt` INTEGER NOT NULL)",
                        )
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `salary_snapshots` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `effectiveFromDateKey` TEXT NOT NULL, `effectiveEpochDay` INTEGER NOT NULL, `monthlyBaseSalary` INTEGER NOT NULL, `standardMonthlyHours` INTEGER NOT NULL, `overtimeMultiplier` REAL NOT NULL, `note` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)",
                        )
                        db.execSQL(
                            "INSERT INTO `attendance_records` VALUES (1, '1404/01/15', 1404, 1, 15, 'WORK', 480, 1020, 30, 0, 0, 510, 30, 0, 0, 0, NULL, NULL, 'legacy', 0, 1000, 1000)",
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build(),
        )
        helper.writableDatabase.close()

        val migratedDb = Room.databaseBuilder(app(), KarbanDatabase::class.java, dbFile.absolutePath)
            .addMigrations(KarbanDatabase.MIGRATION_1_2, KarbanDatabase.MIGRATION_2_3)
            .build()

        val preservedRecords = migratedDb.attendanceDao().observeAll().first()
        assertEquals(1, preservedRecords.size)
        assertEquals("legacy", preservedRecords.first().notes)

        val entity = com.example.data.local.MonthlyPayrollEntity(
            employeeId = "default",
            jalaliYear = 1404,
            jalaliMonth = 5,
            currencyLabel = "تومان",
            linkedSalarySnapshotId = null,
            grossEarnings = 20_000_000L,
            totalDeductions = 1_400_000L,
            netPay = 18_600_000L,
            insurableBase = 20_000_000L,
            isManuallyConfirmed = true,
            payloadJson = "{}",
            calculatedAtMillis = 1000L,
            updatedAtMillis = 1000L,
        )
        migratedDb.monthlyPayrollDao().insertStrict(entity)
        val duplicateConflictInsert = runCatching {
            migratedDb.monthlyPayrollDao().insertStrict(entity.copy(netPay = 19_000_000L))
        }
        assertTrue(duplicateConflictInsert.isFailure)
        migratedDb.monthlyPayrollDao().upsert(entity.copy(id = 1L, netPay = 19_000_000L))
        val allPayrolls = migratedDb.monthlyPayrollDao().observeAll().first()
        assertEquals(1, allPayrolls.size)
        assertEquals(19_000_000L, allPayrolls.first().netPay)

        migratedDb.close()
        dbFile.delete()
    }

    @Test
    fun historicalPayrollIsolationVariableMemoryBackupRestoreAndPdfExportWorkTogether(): Unit = runBlocking {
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
withTimeout(3_000) {
    while (
        vm.payrollEmployeeSettings.value.lastVariableEarnings["BONUS"]?.let {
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
}000_000L))
        val allPayrolls = migratedDb.monthlyPayrollDao().observeAll().first()
        assertEquals(1, allPayrolls.size)
        assertEquals(19_000_000L, allPayrolls.first().netPay)

        migratedDb.close()
        dbFile.delete()
    }

    @Test
    fun historicalPayrollIsolationVariableMemoryBackupRestoreAndPdfExportWorkTogether(): Unit = runBlocking {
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
            while (
                vm.payrollEmployeeSettings.value.lastVariableEarnings["BONUS"]?.let {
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
arnings.first { it.type == EarningItemType.BONUS }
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
            while (
                vm.payrollEmployeeSettings.value.lastVariableEarnings["BONUS"]?.let {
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
}Of(Looper.getMainLooper()).idle()
                delay(15)
            }
        }
        val savedMonth5 = vm.monthlyPayrolls.value.first { it.jalaliYear == 1404 && it.jalaliMonth == 5 }
        val savedMonth5Net = savedMonth5.netPay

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
        scrollToTag(
}
