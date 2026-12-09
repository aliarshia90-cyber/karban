
import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.billing.PlayPurchaseEvaluator
import com.example.data.local.KarbanDatabase
import com.example.data.local.KarbanPreferencesStore
import com.example.data.repository.AttendanceRepository
import com.example.domain.jalali.JalaliDate
import com.example.domain.model.AppFontOption
import com.example.domain.model.AppFontScaleOption
import com.example.domain.model.AppThemeOption
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.CardCollapseIds
import com.example.domain.model.ChartBarStyle
import com.example.domain.model.LockMethod
import com.example.domain.model.ProAccessSource
import com.example.domain.model.RecordType
import com.example.domain.model.SalarySettings
import com.example.domain.pro.ProEntitlementVerifier
import com.example.security.AppLockManager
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
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KarbanAppStateRobolectricTest {

    private fun app(): Application = ApplicationProvider.getApplicationContext()

    @Before
    fun resetTestState() = runBlocking(Dispatchers.IO) {
        KarbanPreferencesStore(app()).clearAllForTest()
        KarbanDatabase.getInstance(app()).clearAllTables()
    }

    private suspend fun awaitInit(vm: KarbanViewModel) {
        withTimeout(5_000) {
            while (!vm.isInitialized.value) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                delay(15)
            }
            Shadows.shadowOf(Looper.getMainLooper()).idle()
        }
    }

    @Test
    fun oneTimePreviewGrantedOnlyOnFirstLaunchAndLocksOnSubsequentLaunch() = runBlocking {
        val context = app()
        val store1 = KarbanPreferencesStore(context)

        val firstGrant = store1.consumeFirstLaunchProPreviewIfEligible()
        assertTrue(firstGrant)
        assertTrue(store1.proPreviewConsumedFlow.first())

        val store2 = KarbanPreferencesStore(context)
        val secondGrant = store2.consumeFirstLaunchProPreviewIfEligible()
        assertFalse(secondGrant)
        assertTrue(store2.proPreviewConsumedFlow.first())
    }

    @Test
    fun viewModelGrantsOneTimePreviewThenLocksAfterRestartWhilePreservingSettings() = runBlocking {
        val application = app()

        val vm1 = KarbanViewModel(application)
        awaitInit(vm1)

        val firstStatus = vm1.proAccessStatus.value
        assertTrue(firstStatus.isPreviewConsumed)
        assertTrue(firstStatus.isOneTimePreviewActive)
        assertTrue(firstStatus.isProAccessible)
        assertEquals(ProAccessSource.ONE_TIME_PREVIEW, firstStatus.accessSource)
        assertFalse(firstStatus.hasPurchasedPro)
        assertFalse(firstStatus.isDebugOverrideActive)

        vm1.setAppThemeOption(AppThemeOption.MINIMAL_LIGHT)
        vm1.updateChartStyle { it.copy(barStyle = ChartBarStyle.PILL) }

        val repo = AttendanceRepository(application)
        withTimeout(5_000) {
            while (
                repo.getSettings().appThemeOption != AppThemeOption.MINIMAL_LIGHT ||
                repo.getSettings().chartStyle.barStyle != ChartBarStyle.PILL
            ) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                delay(15)
            }
        }

        val vm2 = KarbanViewModel(application)
        awaitInit(vm2)

        val secondStatus = vm2.proAccessStatus.value
        assertTrue(secondStatus.isPreviewConsumed)
        assertFalse(secondStatus.isOneTimePreviewActive)
        assertFalse(secondStatus.hasPurchasedPro)
        assertFalse(secondStatus.isDebugOverrideActive)
        assertFalse(secondStatus.isProAccessible)
        assertEquals(ProAccessSource.NONE, secondStatus.accessSource)

        val savedSettings = repo.getSettings()
        assertEquals(AppThemeOption.MINIMAL_LIGHT, savedSettings.appThemeOption)
        assertEquals(ChartBarStyle.PILL, savedSettings.chartStyle.barStyle)
    }

    @Test
    fun verifiedPurchasePersistsAcrossAppRestartsAndUnlocksPro() = runBlocking {
        val application = app()
        val repo = AttendanceRepository(application)

        repo.consumeFirstLaunchProPreviewIfEligible()

        val entitlement = ProEntitlementVerifier.createVerifiedEntitlement(
            productId = "karban_pro_lifetime",
            orderId = "GPA.9999-1111-2222",
            purchaseToken = "verified-play-token-abc",
            purchasedAtMillis = 1_750_000_000_000L,
            source = PlayPurchaseEvaluator.SOURCE_GOOGLE_PLAY,
        )

        repo.saveProEntitlement(entitlement)

        val vmAfterRestart = KarbanViewModel(application)
        awaitInit(vmAfterRestart)

        val status = vmAfterRestart.proAccessStatus.value
        assertTrue(status.hasPurchasedPro)
        assertTrue(status.isProAccessible)
        assertFalse(status.isOneTimePreviewActive)
        assertEquals(ProAccessSource.PLAY_BILLING_PURCHASE, status.accessSource)
    }

    @Test
    fun collapsibleCardsDefaultCollapsedAndPersistIndependentlyAcrossRestarts() = runBlocking {
        val context = app()
        val store1 = KarbanPreferencesStore(context)

        // All cards must be collapsed by default.
        assertEquals(
            CardCollapseIds.ALL_DEFAULT_COLLAPSED,
            store1.collapsedCardsFlow.first()
        )

        // Expand one dashboard card independently.
        store1.toggleCardCollapsed(CardCollapseIds.DASHBOARD_PRO_ANALYTICS)

        val afterToggle1 = store1.collapsedCardsFlow.first()

        assertFalse(CardCollapseIds.DASHBOARD_PRO_ANALYTICS in afterToggle1)
        assertTrue(CardCollapseIds.DASHBOARD_MONTHLY_KPIS in afterToggle1)
        assertTrue(CardCollapseIds.CALENDAR_GRID in afterToggle1)
        assertTrue(CardCollapseIds.REPORTS_ACTIONS in afterToggle1)

        // Expand another card independently.
        store1.toggleCardCollapsed(CardCollapseIds.REPORTS_ANALYTICS)

        // Simulate app restart.
        val store2 = KarbanPreferencesStore(context)

        val expectedAfterRestart =
            CardCollapseIds.ALL_DEFAULT_COLLAPSED -
            setOf(
                CardCollapseIds.DASHBOARD_PRO_ANALYTICS,
                CardCollapseIds.REPORTS_ANALYTICS
            )

        assertEquals(
            expectedAfterRestart,
            store2.collapsedCardsFlow.first()
        )

        // Collapse only the first card again.
        store2.toggleCardCollapsed(CardCollapseIds.DASHBOARD_PRO_ANALYTICS)

        assertEquals(
            expectedAfterRestart + CardCollapseIds.DASHBOARD_PRO_ANALYTICS,
            store2.collapsedCardsFlow.first()
        )
    }

    @Test
    fun debugOverrideStartsDisabledAndIsIndependentFromPreviewAndPurchase() = runBlocking {
        val context = app()
        val store = KarbanPreferencesStore(context)

        assertFalse(store.debugProOverrideFlow.first())

        store.setDebugProOverride(true)
        assertTrue(store.debugProOverrideFlow.first())

        store.setDebugProOverride(false)
        assertFalse(store.debugProOverrideFlow.first())
    }

    @Test
    fun freeAttendanceRecordingWorksWhenProIsLocked() = runBlocking {
        val application = app()
        val repo = AttendanceRepository(application)

        assertTrue(repo.consumeFirstLaunchProPreviewIfEligible())
        assertFalse(ProEntitlementVerifier.isEntitlementValid(repo.getProEntitlement()))

        val sample = AttendanceRecord(
            date = JalaliDate(1404, 2, 10),
            recordType = RecordType.WORK,
            arrivalMinutes = 8 * 60,
            departureMinutes = 16 * 60 + 30,
            breakMinutes = 30,
            netMinutes = 480,
            overtimeMinutes = 0,
            shortageMinutes = 0,
        )

        repo.saveRecord(sample)

        val saved = repo.recordsFlow.first()
        assertEquals(1, saved.size)
    }

    @Test
    fun salarySnapshotsFontCustomizationAndPatternLockPersistAcrossRestart() = runBlocking {
        val application = app()
        val repo = AttendanceRepository(application)
        val vm = KarbanViewModel(application)
        awaitInit(vm)

        val d1 = JalaliDate(1404, 1, 1)
        val d2 = JalaliDate(1404, 2, 1)
        vm.updateSalarySettings(SalarySettings(22_000_000L, 220, 1.4), d1, "نرخ فروردین")
        vm.updateSalarySettings(SalarySettings(33_000_000L, 220, 1.5), d2, "افزایش اردیبهشت")
        vm.setFontOption(AppFontOption.FORMAL)
        vm.setFontScale(AppFontScaleOption.LARGE)

        val patternCreds = AppLockManager.createPatternCredentials(listOf(0, 3, 6, 7))
        vm.setNewAppLockPattern(patternCreds)

        withTimeout(5_000) {
            while (
                vm.salarySnapshots.value.size != 2 ||
                repo.getSettings().fontOption != AppFontOption.FORMAL ||
                !repo.getSettings().appLock.hasPatternConfigured
            ) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                delay(15)
            }
        }

        val entitlement = ProEntitlementVerifier.createVerifiedEntitlement(
            productId = "karban_pro_lifetime",
            orderId = "GPA.TEST-PATTERN-LOCK",
            purchaseToken = "verified-token-pattern",
            purchasedAtMillis = 1_750_000_000_000L,
            source = PlayPurchaseEvaluator.SOURCE_GOOGLE_PLAY,
        )
        repo.saveProEntitlement(entitlement)

        val vmReloaded = KarbanViewModel(application)
        awaitInit(vmReloaded)
        assertEquals(2, vmReloaded.salarySnapshots.value.size)
        assertEquals(AppFontOption.FORMAL, vmReloaded.settings.value.fontOption)
        assertEquals(AppFontScaleOption.LARGE, vmReloaded.settings.value.fontScale)
        assertEquals(LockMethod.PATTERN, vmReloaded.settings.value.appLock.lockMethod)
        assertTrue(vmReloaded.settings.value.appLock.isEnabled)
        assertTrue(vmReloaded.isAppLocked.value)
    }
}
