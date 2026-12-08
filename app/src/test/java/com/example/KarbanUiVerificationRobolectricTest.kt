package com.example

import android.app.Application
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.KarbanDatabase
import com.example.data.local.KarbanPreferencesStore
import com.example.data.repository.AttendanceRepository
import com.example.domain.jalali.JalaliDate
import com.example.domain.model.AppThemeOption
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.CardCollapseIds
import com.example.domain.model.ChartBarStyle
import com.example.domain.model.RecordType
import com.example.ui.KarbanAppRoot
import com.example.ui.screens.SettingsCategory
import com.example.ui.state.KarbanViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp-xxhdpi")
class KarbanUiVerificationRobolectricTest {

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

    private fun dismissSplashIfPresent(vm: KarbanViewModel) {
        composeRule.waitForIdle()
        if (vm.showSplashIntro.value) {
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithTag("splash_continue_button").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("splash_continue_button")
                .performScrollTo()
                .performClick()
            runBlocking {
                withTimeout(5_000) {
                    while (vm.showSplashIntro.value) {
                        Shadows.shadowOf(Looper.getMainLooper()).idle()
                        delay(15)
                    }
                }
            }
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("nav_tab_settings").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
    }

    private fun scrollToTag(tag: String) {
        if (composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isEmpty()) {
            composeRule.waitUntil(timeoutMillis = 5_000) {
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
    fun allSettingsCategoriesOpenDedicatedPagesAndNavigateBack() {
        val vm = KarbanViewModel(app())
        awaitViewModelInit(vm)

        composeRule.setContent {
            KarbanAppRoot(viewModel = vm)
        }
        dismissSplashIfPresent(vm)

        // Navigate to Settings tab
        composeRule.onNodeWithTag("nav_tab_settings").performClick()
        composeRule.waitForIdle()

        // Verify all 7 category cards open their own dedicated sub-pages
        val categoryAssertions = listOf(
            SettingsCategory.ACCOUNT_PRO to "settings_pro_upgrade_button",
            SettingsCategory.APPEARANCE_THEMES to "theme_mode_dark",
            SettingsCategory.CHART_CUSTOMIZATION to "chart_bar_style_pill",
            SettingsCategory.WORK_SCHEDULE to "switch_custom_schedule",
            SettingsCategory.SECURITY_LOCK to "setup_or_change_pin_button",
            SettingsCategory.NOTIFICATIONS_AUDIO to "switch_reminders_master",
            SettingsCategory.DATA_REPORTS_IO to "export_json_backup_button",
        )

        for ((category, expectedChildTag) in categoryAssertions) {
            val cardTag = "settings_category_${category.name.lowercase()}"
            scrollToTag(cardTag)
            composeRule.onNodeWithTag(cardTag).performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("settings_category_back_button").assertIsDisplayed()
            scrollToTag(expectedChildTag)
            composeRule.onNodeWithTag(expectedChildTag).assertIsDisplayed()

            composeRule.onNodeWithTag("settings_category_back_button").performClick()
            composeRule.waitForIdle()
            scrollToTag("settings_category_account_pro")
            composeRule.onNodeWithTag("settings_category_account_pro").assertIsDisplayed()
        }
    }

    @Test
    fun cardsCollapseIndependentlyInUiAndPersistAcrossRestart(): Unit = runBlocking {
        val application = app()
        val vm1 = KarbanViewModel(application)
        awaitViewModelInit(vm1)

        var activeVm by mutableStateOf(vm1)
        composeRule.setContent {
            key(activeVm) {
                KarbanAppRoot(viewModel = activeVm)
            }
        }
        dismissSplashIfPresent(vm1)

        assertEquals(emptySet<String>(), vm1.collapsedCards.value)
        scrollToTag("collapse_toggle_${CardCollapseIds.DASHBOARD_PRO_ANALYTICS}")
        composeRule.onNodeWithTag("collapse_toggle_${CardCollapseIds.DASHBOARD_PRO_ANALYTICS}")
            .assertIsDisplayed()
        scrollToTag("collapse_toggle_${CardCollapseIds.DASHBOARD_MONTHLY_KPIS}")
        composeRule.onNodeWithTag("collapse_toggle_${CardCollapseIds.DASHBOARD_MONTHLY_KPIS}")
            .assertIsDisplayed()

        // Collapse ONLY DASHBOARD_PRO_ANALYTICS in UI
        scrollToTag("collapse_toggle_${CardCollapseIds.DASHBOARD_PRO_ANALYTICS}")
        composeRule.onNodeWithTag("collapse_toggle_${CardCollapseIds.DASHBOARD_PRO_ANALYTICS}")
            .performClick()
        composeRule.waitForIdle()

        withTimeout(3_000) {
            while (CardCollapseIds.DASHBOARD_PRO_ANALYTICS !in vm1.collapsedCards.value) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                delay(15)
            }
        }
        composeRule.waitForIdle()

        // Collapsed card keeps its header/summary while Monthly KPIs stays expanded
        scrollToTag("card_${CardCollapseIds.DASHBOARD_PRO_ANALYTICS}")
        composeRule.onNodeWithTag("card_${CardCollapseIds.DASHBOARD_PRO_ANALYTICS}")
            .assertIsDisplayed()
        scrollToTag("card_${CardCollapseIds.DASHBOARD_MONTHLY_KPIS}")
        composeRule.onNodeWithText("مجموع کارکرد ماه")
            .assertIsDisplayed()

        // Switch to Calendar and collapse ONLY CALENDAR_GRID
        composeRule.onNodeWithTag("nav_tab_calendar").performClick()
        composeRule.waitForIdle()
        scrollToTag("collapse_toggle_${CardCollapseIds.CALENDAR_GRID}")
        composeRule.onNodeWithTag("collapse_toggle_${CardCollapseIds.CALENDAR_GRID}")
            .performClick()
        composeRule.waitForIdle()

        withTimeout(3_000) {
            while (CardCollapseIds.CALENDAR_GRID !in vm1.collapsedCards.value) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                delay(15)
            }
        }
        composeRule.waitForIdle()
        scrollToTag("calendar_add_attendance_button")
        composeRule.onNodeWithTag("calendar_add_attendance_button")
            .assertIsDisplayed()

        // Simulate app restart with fresh ViewModel & freshly mounted UI
        val vm2 = KarbanViewModel(application)
        awaitViewModelInit(vm2)
        activeVm = vm2
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("nav_tab_calendar").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()

        assertEquals(
            setOf(CardCollapseIds.DASHBOARD_PRO_ANALYTICS, CardCollapseIds.CALENDAR_GRID),
            vm2.collapsedCards.value,
        )
        assertFalse(CardCollapseIds.CALENDAR_SELECTED_DAY in vm2.collapsedCards.value)
        assertFalse(CardCollapseIds.DASHBOARD_MONTHLY_KPIS in vm2.collapsedCards.value)

        // Verify persisted layout visually after restart
        scrollToTag("card_${CardCollapseIds.DASHBOARD_MONTHLY_KPIS}")
        composeRule.onNodeWithText("مجموع کارکرد ماه").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_calendar").performClick()
        composeRule.waitForIdle()
        scrollToTag("calendar_add_attendance_button")
        composeRule.onNodeWithTag("calendar_add_attendance_button").assertIsDisplayed()
    }

    @Test
    fun oneTimePreviewLocksAfterRestartWhilePreservingAttendanceRecordsAndSettings(): Unit = runBlocking {
        val application = app()
        val repo = AttendanceRepository(application)

        val vm1 = KarbanViewModel(application)
        awaitViewModelInit(vm1)

        var useSecondVm by mutableStateOf(false)
        val vm2Lazy by lazy {
            KarbanViewModel(application).also { awaitViewModelInit(it) }
        }

        composeRule.setContent {
            key(useSecondVm) {
                KarbanAppRoot(viewModel = if (!useSecondVm) vm1 else vm2Lazy)
            }
        }
        dismissSplashIfPresent(vm1)

        // First launch: one-time preview banner visible & Pro customization interactive
        assertTrue(vm1.proAccessStatus.value.isProAccessible)
        assertTrue(vm1.proAccessStatus.value.isOneTimePreviewActive)
        scrollToTag("one_time_pro_preview_banner")
        composeRule.onNodeWithTag("one_time_pro_preview_banner").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_settings").performClick()
        composeRule.waitForIdle()
        scrollToTag("settings_category_chart_customization")
        composeRule.onNodeWithTag("settings_category_chart_customization").performClick()
        composeRule.waitForIdle()
        scrollToTag("chart_bar_style_pill")
        composeRule.onNodeWithTag("chart_bar_style_pill").performClick()
        composeRule.waitForIdle()

        // Save attendance record + Pro theme + required daily minutes
        vm1.setAppThemeOption(AppThemeOption.PRO_BLUE)
        vm1.updateDailyRequiredMinutes(420)
        vm1.saveRecord(
            AttendanceRecord(
                date = JalaliDate(1404, 3, 5),
                recordType = RecordType.WORK,
                arrivalMinutes = 8 * 60,
                departureMinutes = 16 * 60,
                breakMinutes = 30,
                netMinutes = 450,
                overtimeMinutes = 30,
                shortageMinutes = 0,
                notes = "ثبت واقعی کاربر",
            ),
        )

        withTimeout(5_000) {
            while (
                repo.getAllRecords().size != 1 ||
                repo.getSettings().appThemeOption != AppThemeOption.PRO_BLUE ||
                repo.getSettings().dailyRequiredMinutes != 420 ||
                repo.getSettings().chartStyle.barStyle != ChartBarStyle.PILL
            ) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                delay(15)
            }
        }

        // Simulate app restart (second launch)
        val vm2 = vm2Lazy
        assertFalse(vm2.proAccessStatus.value.isProAccessible)
        assertFalse(vm2.proAccessStatus.value.isOneTimePreviewActive)
        assertTrue(vm2.proAccessStatus.value.isPreviewConsumed)

        useSecondVm = true
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("nav_tab_settings").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()

        // Preview banner gone, Chart Customization & Security Lock show Pro lock card
        assertEquals(0, composeRule.onAllNodesWithTag("one_time_pro_preview_banner").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("nav_tab_settings").performClick()
        composeRule.waitForIdle()
        scrollToTag("settings_category_chart_customization")
        composeRule.onNodeWithTag("settings_category_chart_customization").performClick()
        composeRule.waitForIdle()
        scrollToTag("pro_category_lock_card")
        composeRule.onNodeWithTag("pro_category_lock_card").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_category_back_button").performClick()
        composeRule.waitForIdle()

        scrollToTag("settings_category_security_lock")
        composeRule.onNodeWithTag("settings_category_security_lock").performClick()
        composeRule.waitForIdle()
        scrollToTag("pro_category_lock_card")
        composeRule.onNodeWithTag("pro_category_lock_card").assertIsDisplayed()

        // Existing attendance records and settings remain intact
        val persistedRecords = repo.recordsFlow.first()
        assertEquals(1, persistedRecords.size)
        assertEquals("ثبت واقعی کاربر", persistedRecords.first().notes)
        assertEquals(450, persistedRecords.first().netMinutes)

        val persistedSettings = repo.getSettings()
        assertEquals(AppThemeOption.PRO_BLUE, persistedSettings.appThemeOption)
        assertEquals(420, persistedSettings.dailyRequiredMinutes)
        assertEquals(ChartBarStyle.PILL, persistedSettings.chartStyle.barStyle)
    }
}
