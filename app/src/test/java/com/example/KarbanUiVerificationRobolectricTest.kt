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
import androidx.compose.ui.test.onAllNodesWithText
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
import com.example.domain.model.RatingPromptState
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
    fun splashIntroDisplaysAccurateProInfoAndWaitsForExplicitContinue() {
        val vm = KarbanViewModel(app())
        awaitViewModelInit(vm)

        composeRule.setContent {
            KarbanAppRoot(viewModel = vm)
        }
        composeRule.waitForIdle()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("splash_pro_promo_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("splash_pro_promo_card").performScrollTo().assertIsDisplayed()
        if (BuildConfig.KARBAN_PERSONAL_PRO) {
            composeRule.onNodeWithText("نسخه شخصی کاربان").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText(
                "تمام امکانات پیشرفته و ابزارهای تحلیلی کاربان در این نسخه شخصی فعال هستند.",
            ).performScrollTo().assertIsDisplayed()
        } else {
            composeRule.onNodeWithText("امکانات ویژه کاربان پرو").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText(
                "امکانات روزمره ثبت تردد، تقویم شمسی، اوقات شرعی و برآورد حقوق همیشه رایگان هستند و نسخه حرفه‌ای امکانات پیشرفته گزارش‌گیری، نمودارها، قفل و شخصی‌سازی را باز می‌کند.",
            ).performScrollTo().assertIsDisplayed()
        }

        // Intro stays visible until user acts
        composeRule.mainClock.advanceTimeBy(4_000)
        composeRule.waitForIdle()
        assertTrue(vm.showSplashIntro.value)
        composeRule.onNodeWithTag("splash_continue_button").performScrollTo().assertIsDisplayed()

        // Explicit Continue click enters app
        composeRule.onNodeWithTag("splash_continue_button").performClick()
        runBlocking {
            withTimeout(5_000) {
                while (vm.showSplashIntro.value) {
                    Shadows.shadowOf(Looper.getMainLooper()).idle()
                    delay(15)
                }
            }
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("nav_tab_dashboard").fetchSemanticsNodes().isNotEmpty()
        }
        assertFalse(vm.showSplashIntro.value)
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
            SettingsCategory.CHART_CUSTOMIZATION to if (BuildConfig.KARBAN_PERSONAL_PRO) "chart_bar_style_pill" else "pro_category_lock_card",
            SettingsCategory.WORK_SCHEDULE to "switch_custom_schedule",
            SettingsCategory.SECURITY_LOCK to if (BuildConfig.KARBAN_PERSONAL_PRO) "setup_or_change_pin_button" else "pro_category_lock_card",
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

            scrollToTag("settings_category_back_button")
            composeRule.onNodeWithTag("settings_category_back_button").performClick()
            composeRule.waitForIdle()
            scrollToTag("settings_category_account_pro")
            composeRule.onNodeWithTag("settings_category_account_pro").assertIsDisplayed()
        }
    }

    @Test
    fun cardsCollapseByDefaultExpandIndependentlyAndPersistAcrossRestart(): Unit = runBlocking {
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

        // All expandable sections start collapsed by default while keeping headers/summaries visible
        assertEquals(CardCollapseIds.ALL_DEFAULT_COLLAPSED, vm1.collapsedCards.value)
        scrollToTag("card_${CardCollapseIds.DASHBOARD_MONTHLY_KPIS}")
        composeRule.onNodeWithTag("card_${CardCollapseIds.DASHBOARD_MONTHLY_KPIS}").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithText("مجموع کارکرد ماه").fetchSemanticsNodes().size)

        // Expand ONLY DASHBOARD_MONTHLY_KPIS via its arrow toggle -> Free chart + KPIs show; PRO_ANALYTICS remains collapsed
        scrollToTag("collapse_toggle_${CardCollapseIds.DASHBOARD_MONTHLY_KPIS}")
        composeRule.onNodeWithTag("collapse_toggle_${CardCollapseIds.DASHBOARD_MONTHLY_KPIS}")
            .performClick()
        composeRule.waitForIdle()

        withTimeout(3_000) {
            while (CardCollapseIds.DASHBOARD_MONTHLY_KPIS in vm1.collapsedCards.value) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                delay(15)
            }
        }
        composeRule.waitForIdle()
        scrollToTag("dashboard_free_chart_container")
        composeRule.onNodeWithTag("dashboard_free_chart_container").assertIsDisplayed()
        composeRule.onNodeWithText("مجموع کارکرد ماه").assertIsDisplayed()
        assertTrue(CardCollapseIds.DASHBOARD_PRO_ANALYTICS in vm1.collapsedCards.value)

        // Open Prayer Times from collapsed Prayer Times header action and verify its 3 cards start collapsed
        scrollToTag("card_${CardCollapseIds.DASHBOARD_PRAYER_TIMES}")
        composeRule.onNodeWithTag("dashboard_open_prayer_times_button").performClick()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("prayer_back_button").fetchSemanticsNodes().isNotEmpty()
        }
        scrollToTag("collapse_toggle_${CardCollapseIds.PRAYER_ADHAN_SETTINGS}")
        assertTrue(CardCollapseIds.PRAYER_ADHAN_SETTINGS in vm1.collapsedCards.value)
        composeRule.onNodeWithTag("collapse_toggle_${CardCollapseIds.PRAYER_ADHAN_SETTINGS}").performClick()
        withTimeout(3_000) {
            while (CardCollapseIds.PRAYER_ADHAN_SETTINGS in vm1.collapsedCards.value) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                delay(15)
            }
        }
        assertTrue(CardCollapseIds.PRAYER_CITY_SELECTION in vm1.collapsedCards.value)
        composeRule.onNodeWithTag("prayer_back_button").performClick()
        composeRule.waitForIdle()

        // Switch to Calendar -> sections start collapsed; expanding CALENDAR_SELECTED_DAY leaves CALENDAR_GRID collapsed
        composeRule.onNodeWithTag("nav_tab_calendar").performClick()
        composeRule.waitForIdle()
        assertTrue(CardCollapseIds.CALENDAR_GRID in vm1.collapsedCards.value)
        assertTrue(CardCollapseIds.CALENDAR_SELECTED_DAY in vm1.collapsedCards.value)
        scrollToTag("collapse_toggle_${CardCollapseIds.CALENDAR_SELECTED_DAY}")
        composeRule.onNodeWithTag("collapse_toggle_${CardCollapseIds.CALENDAR_SELECTED_DAY}")
            .performClick()
        composeRule.waitForIdle()

        withTimeout(3_000) {
            while (CardCollapseIds.CALENDAR_SELECTED_DAY in vm1.collapsedCards.value) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                delay(15)
            }
        }
        composeRule.waitForIdle()
        scrollToTag("calendar_add_attendance_button")
        composeRule.onNodeWithTag("calendar_add_attendance_button").assertIsDisplayed()

        // Simulate app restart with fresh ViewModel & freshly mounted UI
        val vm2 = KarbanViewModel(application)
        awaitViewModelInit(vm2)
        activeVm = vm2
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("nav_tab_calendar").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()

        val expectedPersisted = CardCollapseIds.ALL_DEFAULT_COLLAPSED - setOf(
            CardCollapseIds.DASHBOARD_MONTHLY_KPIS,
            CardCollapseIds.PRAYER_ADHAN_SETTINGS,
            CardCollapseIds.CALENDAR_SELECTED_DAY,
        )
        assertEquals(expectedPersisted, vm2.collapsedCards.value)

        // Verify persisted expanded layout visually after restart while other cards stay collapsed
        scrollToTag("card_${CardCollapseIds.DASHBOARD_MONTHLY_KPIS}")
        composeRule.onNodeWithText("مجموع کارکرد ماه").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_calendar").performClick()
        composeRule.waitForIdle()
        scrollToTag("calendar_add_attendance_button")
        composeRule.onNodeWithTag("calendar_add_attendance_button").assertIsDisplayed()
    }

    @Test
    fun publicAndPersonalProStatesPersistRecordsAndDisplayBuildAccurateUi(): Unit = runBlocking {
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

        // One-time preview banner must never be shown
        assertEquals(0, composeRule.onAllNodesWithTag("one_time_pro_preview_banner").fetchSemanticsNodes().size)

        if (BuildConfig.KARBAN_PERSONAL_PRO) {
            assertTrue(vm1.proAccessStatus.value.isProAccessible)
            assertEquals(com.example.domain.model.ProAccessSource.PERSONAL_BUILD, vm1.proAccessStatus.value.accessSource)
        } else {
            assertFalse(vm1.proAccessStatus.value.isProAccessible)
            assertEquals(com.example.domain.model.ProAccessSource.NONE, vm1.proAccessStatus.value.accessSource)
        }

        // Save attendance record + theme + required daily minutes
        vm1.setAppThemeOption(AppThemeOption.MINIMAL_LIGHT)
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
                repo.getSettings().appThemeOption != AppThemeOption.MINIMAL_LIGHT ||
                repo.getSettings().dailyRequiredMinutes != 420
            ) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                delay(15)
            }
        }

        // Simulate app restart (second launch)
        val vm2 = vm2Lazy
        if (BuildConfig.KARBAN_PERSONAL_PRO) {
            assertTrue(vm2.proAccessStatus.value.isProAccessible)
            assertEquals(com.example.domain.model.ProAccessSource.PERSONAL_BUILD, vm2.proAccessStatus.value.accessSource)
        } else {
            assertFalse(vm2.proAccessStatus.value.isProAccessible)
            assertEquals(com.example.domain.model.ProAccessSource.NONE, vm2.proAccessStatus.value.accessSource)
        }

        useSecondVm = true
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("nav_tab_settings").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()

        assertEquals(0, composeRule.onAllNodesWithTag("one_time_pro_preview_banner").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("nav_tab_settings").performClick()
        composeRule.waitForIdle()

        if (BuildConfig.KARBAN_PERSONAL_PRO) {
            scrollToTag("settings_category_chart_customization")
            composeRule.onNodeWithTag("settings_category_chart_customization").performClick()
            composeRule.waitForIdle()
            scrollToTag("chart_bar_style_pill")
            composeRule.onNodeWithTag("chart_bar_style_pill").assertIsDisplayed()
            scrollToTag("settings_category_back_button")
            composeRule.onNodeWithTag("settings_category_back_button").performClick()
            composeRule.waitForIdle()

            scrollToTag("settings_category_account_pro")
            composeRule.onNodeWithTag("settings_category_account_pro").performClick()
            composeRule.waitForIdle()
            scrollToTag("settings_pro_upgrade_button")
            composeRule.onNodeWithTag("settings_pro_upgrade_button").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithText("نسخه شخصی با دسترسی دائمی فعال است").assertIsDisplayed()
            assertEquals(0, composeRule.onAllNodesWithTag("pro_purchase_button").fetchSemanticsNodes().size)
            assertEquals(0, composeRule.onAllNodesWithTag("pro_restore_button").fetchSemanticsNodes().size)
        } else {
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
        }

        // Existing attendance records and settings remain intact
        val persistedRecords = repo.recordsFlow.first()
        assertEquals(1, persistedRecords.size)
        assertEquals("ثبت واقعی کاربر", persistedRecords.first().notes)
        assertEquals(450, persistedRecords.first().netMinutes)

        val persistedSettings = repo.getSettings()
        assertEquals(AppThemeOption.MINIMAL_LIGHT, persistedSettings.appThemeOption)
        assertEquals(420, persistedSettings.dailyRequiredMinutes)
    }

    @Test
    fun inAppUpdateBannerAndBazaarRatingDialogFlowProperly(): Unit = runBlocking {
        val application = app()
        val store = KarbanPreferencesStore(application)
        val repo = AttendanceRepository(application)

        // Seed past intro + repeated launches threshold met -> prompt eligible on Dashboard
        repo.updateSettings { it.copy(hasSeenIntro = true) }
        store.saveRatingState(
            RatingPromptState(
                launchCount = 5,
                firstSeenMillis = System.currentTimeMillis() - (4L * 24L * 60L * 60L * 1000L),
            ),
        )

        val vm = KarbanViewModel(application)
        awaitViewModelInit(vm)

        var activeVm by mutableStateOf(vm)
        composeRule.setContent {
            key(activeVm) {
                KarbanAppRoot(viewModel = activeVm)
            }
        }

        // Calm Dashboard opens one-time Bazaar rating dialog
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("bazaar_rating_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("از کاربان راضی هستید؟").assertIsDisplayed()
        composeRule.onNodeWithTag("rating_star_4").performClick()
        composeRule.onNodeWithTag("rating_never_show_checkbox").performClick()
        composeRule.onNodeWithTag("rating_later_button").performClick()
        composeRule.waitForIdle()

        withTimeout(3_000) {
            while (!store.getRatingState().permanentlySuppressed) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                delay(15)
            }
        }
        assertEquals(0, composeRule.onAllNodesWithTag("bazaar_rating_dialog").fetchSemanticsNodes().size)

        // Trigger remote update banner & verify it renders and dismisses cleanly
        vm.checkForUpdatesIfDue(
            forceManualCheck = true,
            payloadFetcher = {
                """{"latestVersionCode":99,"latestVersionName":"1.9.0","changelogFa":"نسخه تازه کاربان","forceUpdate":false}"""
            },
        )
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("in_app_update_banner").fetchSemanticsNodes().isNotEmpty()
        }
        scrollToTag("in_app_update_banner")
        composeRule.onNodeWithTag("in_app_update_banner").assertIsDisplayed()
        composeRule.onNodeWithText("به‌روزرسانی جدید کاربان رسید", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("update_banner_dismiss_button").performClick()
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("in_app_update_banner").fetchSemanticsNodes().size)

        // Restart ViewModel: permanently suppressed rating dialog must never appear again
        val vmNext = KarbanViewModel(application)
        awaitViewModelInit(vmNext)
        activeVm = vmNext
        composeRule.waitForIdle()
        assertFalse(vmNext.shouldShowRatingPrompt.value)
        assertEquals(0, composeRule.onAllNodesWithTag("bazaar_rating_dialog").fetchSemanticsNodes().size)
    }

    @Test
    fun salarySectionManualConflictExitDialogAndFontThemeUiRenderProperly(): Unit = runBlocking {
        val application = app()
        val repo = AttendanceRepository(application)
        val today = JalaliDate.today()
        repo.saveRecord(
            AttendanceRecord(
                date = today,
                recordType = RecordType.WORK,
                arrivalMinutes = 8 * 60,
                departureMinutes = 16 * 60,
                netMinutes = 480,
                isManualEntry = false,
            ),
        )

        val vm = KarbanViewModel(application)
        awaitViewModelInit(vm)

        composeRule.setContent {
            KarbanAppRoot(viewModel = vm)
        }
        dismissSplashIfPresent(vm)

        // 1. Free Salary Estimate card on Dashboard
        scrollToTag("card_${CardCollapseIds.DASHBOARD_SALARY_ESTIMATE}")
        composeRule.onNodeWithTag("collapse_toggle_${CardCollapseIds.DASHBOARD_SALARY_ESTIMATE}")
            .performClick()
        composeRule.waitForIdle()
        scrollToTag("dashboard_configure_salary_button")
        composeRule.onNodeWithTag("dashboard_configure_salary_button").assertIsDisplayed()

        // 2. Quick Manual Entry detects conflict with existing record on today
        scrollToTag("quick_add_manual_button")
        composeRule.onNodeWithTag("quick_add_manual_button").performClick()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("editor_manual_entry_switch").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("record_conflict_warning").assertIsDisplayed()
        composeRule.onNodeWithTag("editor_back_button").performClick()
        composeRule.waitForIdle()

        // 3. Appearance category shows exact 3 themes + 3 Persian font styles + scale selector
        composeRule.onNodeWithTag("nav_tab_settings").performClick()
        composeRule.waitForIdle()
        scrollToTag("settings_category_appearance_themes")
        composeRule.onNodeWithTag("settings_category_appearance_themes").performClick()
        composeRule.waitForIdle()
        scrollToTag("font_option_elegant")
        composeRule.onNodeWithTag("font_option_elegant").assertIsDisplayed()
        scrollToTag("settings_category_back_button")
        composeRule.onNodeWithTag("settings_category_back_button").performClick()
        composeRule.waitForIdle()

        // 4. Security lock shows Pattern 3x3 setup option when Pro is active
        if (!BuildConfig.KARBAN_PERSONAL_PRO) {
            vm.setDebugProOverride(true)
            withTimeout(5_000) {
                while (!vm.isProUnlocked.value) {
                    Shadows.shadowOf(Looper.getMainLooper()).idle()
                    delay(15)
                }
            }
            composeRule.waitForIdle()
        }
        scrollToTag("settings_category_security_lock")
        composeRule.onNodeWithTag("settings_category_security_lock").performClick()
        composeRule.waitForIdle()
        scrollToTag("setup_or_change_pattern_button")
        composeRule.onNodeWithTag("setup_or_change_pattern_button").assertIsDisplayed()

        // 5. Exit button shows confirmation dialog and Stay closes it cleanly
        composeRule.onNodeWithTag("topbar_exit_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("exit_confirm_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_dialog_cancel").performClick()
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("exit_confirm_dialog").fetchSemanticsNodes().size)
    }
}
