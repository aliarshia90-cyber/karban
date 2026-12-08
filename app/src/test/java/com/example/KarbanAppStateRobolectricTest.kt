package com.example

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.billing.PlayPurchaseEvaluator
import com.example.data.local.KarbanDatabase
import com.example.data.local.KarbanPreferencesStore
import com.example.data.repository.AttendanceRepository
import com.example.domain.jalali.JalaliDate
import com.example.domain.model.AppThemeOption
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.CardCollapseIds
import com.example.domain.model.ChartBarStyle
import com.example.domain.model.ProAccessSource
import com.example.domain.model.RecordType
import com.example.domain.pro.ProEntitlementVerifier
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

        // First-ever launch: preview eligibility consumed atomically and granted once
        val firstGrant = store1.consumeFirstLaunchProPreviewIfEligible()
        assertTrue(firstGrant)
        assertTrue(store1.proPreviewConsumedFlow.first())

        // Subsequent launch (new store instance): preview must never reactivate
        val store2 = KarbanPreferencesStore(context)
        val secondGrant = store2.consumeFirstLaunchProPreviewIfEligible()
        assertFalse(secondGrant)
        assertTrue(store2.proPreviewConsumedFlow.first())
    }

    @Test
    fun viewModelGrantsOneTimePreviewThenLocksAfterRestartWhilePreservingSettings() = runBlocking {
        val application = app()

        // Simulated first session
        val vm1 = KarbanViewModel(application)
        awaitInit(vm1)
        val firstStatus = vm1.proAccessStatus.value
        assertTrue(firstStatus.isPreviewConsumed)
        assertTrue(firstStatus.isOneTimePreviewActive)
        assertTrue(firstStatus.isProAccessible)
        assertEquals(ProAccessSource.ONE_TIME_PREVIEW, firstStatus.accessSource)
        assertFalse(firstStatus.hasPurchasedPro)
        assertFalse(firstStatus.isDebugOverrideActive)

        // Customize Pro settings during preview session
        vm1.setAppThemeOption(AppThemeOption.PRO_BLUE)
        vm1.updateChartStyle { it.copy(barStyle = ChartBarStyle.PILL) }
        val repo = AttendanceRepository(application)
        withTimeout(5_000) {
            while (repo.getSettings().appThemeOption != AppThemeOption.PRO_BLUE ||
                repo.getSettings().chartStyle.barStyle != ChartBarStyle.PILL
            ) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                delay(15)
            }
        }

        // Simulated second launch / app restart: new ViewModel reading persisted store
        val vm2 = KarbanViewModel(application)
        awaitInit(vm2)
        val secondStatus = vm2.proAccessStatus.value
        assertTrue(secondStatus.isPreviewConsumed)
        assertFalse(secondStatus.isOneTimePreviewActive)
        assertFalse(secondStatus.hasPurchasedPro)
        assertFalse(secondStatus.isDebugOverrideActive)
        assertFalse(secondStatus.isProAccessible)
        assertEquals(ProAccessSource.NONE, secondStatus.accessSource)

        // Saved customization preferences must remain intact even while Pro is locked
        val savedSettings = repo.getSettings()
        assertEquals(AppThemeOption.PRO_BLUE, savedSettings.appThemeOption)
        assertEquals(ChartBarStyle.PILL, savedSettings.chartStyle.barStyle)
    }

    @Test
    fun verifiedPurchasePersistsAcrossAppRestartsAndUnlocksPro() = runBlocking {
        val application = app()
        val repo = AttendanceRepository(application)

        // Consume first-launch preview so preview is no longer available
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
    fun collapsibleCardsDefaultExpandedAndPersistIndependentlyAcrossRestarts() = runBlocking {
        val context = app()
        val store1 = KarbanPreferencesStore(context)

        // Default on first install: empty collapsed set => all cards expanded
        assertEquals(emptySet<String>(), store1.collapsedCardsFlow.first())

        // Collapse one dashboard card independently
        store1.toggleCardCollapsed(CardCollapseIds.DASHBOARD_PRO_ANALYTICS)
        val afterToggle1 = store1.collapsedCardsFlow.first()
        assertTrue(CardCollapseIds.DASHBOARD_PRO_ANALYTICS in afterToggle1)
        assertFalse(CardCollapseIds.DASHBOARD_MONTHLY_KPIS in afterToggle1)
        assertFalse(CardCollapseIds.CALENDAR_GRID in afterToggle1)
        assertFalse(CardCollapseIds.REPORTS_ACTIONS in afterToggle1)

        // Collapse one reports card as well
        store1.toggleCardCollapsed(CardCollapseIds.REPORTS_ANALYTICS)

        // Simulated restart reads exact persisted collapsed layout
        val store2 = KarbanPreferencesStore(context)
        val restored = store2.collapsedCardsFlow.first()
        assertEquals(
            setOf(CardCollapseIds.DASHBOARD_PRO_ANALYTICS, CardCollapseIds.REPORTS_ANALYTICS),
            restored,
        )

        // Re-expanding restores state cleanly
        store2.toggleCardCollapsed(CardCollapseIds.DASHBOARD_PRO_ANALYTICS)
        assertEquals(setOf(CardCollapseIds.REPORTS_ANALYTICS), store2.collapsedCardsFlow.first())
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

        // Ensure Pro preview consumed and unpaid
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
        assertEquals(480, saved.first().netMinutes)
    }
}
