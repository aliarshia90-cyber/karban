package com.example

import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.Purchase
import com.example.billing.PlayPurchaseEvaluation
import com.example.billing.PlayPurchaseEvaluator
import com.example.domain.model.BazaarRatingPolicy
import com.example.domain.model.CardCollapseIds
import com.example.domain.model.ChartBarStyle
import com.example.domain.model.ChartColorPalette
import com.example.domain.model.ChartHeightMode
import com.example.domain.model.ChartStyleSettings
import com.example.domain.model.ProAccessSource
import com.example.domain.model.ProAccessStatus
import com.example.domain.model.ProEntitlement
import com.example.domain.model.RatingPromptState
import com.example.domain.model.WorkSettings
import com.example.domain.pro.ProEntitlementVerifier
import com.example.update.RemoteUpdateInfo
import com.example.update.UpdateChecker
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BillingAndProUnitTest {

    @Test
    fun playPurchaseEvaluatorHandlesPurchasedUnacknowledgedAndPendingStates() {
        val unacked = PlayPurchaseEvaluator.evaluatePurchase(
            expectedProductId = "karban_pro",
            products = listOf("karban_pro"),
            purchaseState = Purchase.PurchaseState.PURCHASED,
            isAcknowledged = false,
            orderId = "GPA.1234-5678",
            purchaseToken = "tok-abc-123",
            purchaseTimeMillis = 1_750_000_000_000L,
        )
        assertTrue(unacked is PlayPurchaseEvaluation.VerifiedNeedsAck)
        unacked as PlayPurchaseEvaluation.VerifiedNeedsAck
        assertEquals("karban_pro", unacked.productId)
        assertEquals("tok-abc-123", unacked.purchaseToken)

        val acked = PlayPurchaseEvaluator.evaluatePurchase(
            expectedProductId = "karban_pro",
            products = listOf("karban_pro"),
            purchaseState = Purchase.PurchaseState.PURCHASED,
            isAcknowledged = true,
            orderId = "GPA.1234-5678",
            purchaseToken = "tok-abc-123",
            purchaseTimeMillis = 1_750_000_000_000L,
        )
        assertTrue(acked is PlayPurchaseEvaluation.VerifiedAcknowledged)
        acked as PlayPurchaseEvaluation.VerifiedAcknowledged
        assertTrue(ProEntitlementVerifier.isEntitlementValid(acked.entitlement))
        assertEquals(PlayPurchaseEvaluator.SOURCE_GOOGLE_PLAY, acked.entitlement.source)

        val pending = PlayPurchaseEvaluator.evaluatePurchase(
            expectedProductId = "karban_pro",
            products = listOf("karban_pro"),
            purchaseState = Purchase.PurchaseState.PENDING,
            isAcknowledged = false,
            orderId = null,
            purchaseToken = "tok-pending",
            purchaseTimeMillis = 1_750_000_000_000L,
        )
        assertEquals(PlayPurchaseEvaluation.Pending, pending)

        val wrongProduct = PlayPurchaseEvaluator.evaluatePurchase(
            expectedProductId = "karban_pro",
            products = listOf("other_sku"),
            purchaseState = Purchase.PurchaseState.PURCHASED,
            isAcknowledged = true,
            orderId = "GPA.9999",
            purchaseToken = "tok-xyz",
            purchaseTimeMillis = 1_750_000_000_000L,
        )
        assertEquals(PlayPurchaseEvaluation.Ignored, wrongProduct)

        val blankConfig = PlayPurchaseEvaluator.evaluatePurchase(
            expectedProductId = "",
            products = listOf("karban_pro"),
            purchaseState = Purchase.PurchaseState.PURCHASED,
            isAcknowledged = true,
            orderId = "GPA.9999",
            purchaseToken = "tok-xyz",
            purchaseTimeMillis = 1_750_000_000_000L,
        )
        assertEquals(PlayPurchaseEvaluation.Ignored, blankConfig)
    }

    @Test
    fun shouldRevokePlayEntitlementOnlyOnOkResponseWithMissingActivePurchase() {
        val activePlayEntitlement = ProEntitlementVerifier.createVerifiedEntitlement(
            productId = "karban_pro",
            orderId = "GPA.111",
            purchaseToken = "tok-111",
            purchasedAtMillis = 1_750_000_000_000L,
            source = PlayPurchaseEvaluator.SOURCE_GOOGLE_PLAY,
        )

        assertTrue(
            PlayPurchaseEvaluator.shouldRevokePlayEntitlement(
                responseCode = BillingClient.BillingResponseCode.OK,
                isConfigured = true,
                currentEntitlement = activePlayEntitlement,
                hasActivePlayMatch = false,
            ),
        )
        assertFalse(
            PlayPurchaseEvaluator.shouldRevokePlayEntitlement(
                responseCode = BillingClient.BillingResponseCode.OK,
                isConfigured = true,
                currentEntitlement = activePlayEntitlement,
                hasActivePlayMatch = true,
            ),
        )
        assertFalse(
            PlayPurchaseEvaluator.shouldRevokePlayEntitlement(
                responseCode = BillingClient.BillingResponseCode.NETWORK_ERROR,
                isConfigured = true,
                currentEntitlement = activePlayEntitlement,
                hasActivePlayMatch = false,
            ),
        )
        assertFalse(
            PlayPurchaseEvaluator.shouldRevokePlayEntitlement(
                responseCode = BillingClient.BillingResponseCode.OK,
                isConfigured = false,
                currentEntitlement = activePlayEntitlement,
                hasActivePlayMatch = false,
            ),
        )
    }

    @Test
    fun proAccessStatusSeparatesPreviewPurchaseDebugAndLockedStates() {
        val locked = ProAccessStatus(
            hasPurchasedPro = false,
            isOneTimePreviewActive = false,
            isDebugOverrideActive = false,
            isPreviewConsumed = true,
        )
        assertFalse(locked.isProAccessible)
        assertEquals(ProAccessSource.NONE, locked.accessSource)

        val preview = locked.copy(isOneTimePreviewActive = true)
        assertTrue(preview.isProAccessible)
        assertEquals(ProAccessSource.ONE_TIME_PREVIEW, preview.accessSource)

        val debug = locked.copy(isDebugOverrideActive = true)
        assertTrue(debug.isProAccessible)
        assertEquals(ProAccessSource.DEBUG_OVERRIDE, debug.accessSource)

        val playPurchased = ProAccessStatus(
            hasPurchasedPro = true,
            isOneTimePreviewActive = false,
            isDebugOverrideActive = false,
            isPreviewConsumed = true,
            entitlement = ProEntitlement(
                isProUnlocked = true,
                source = PlayPurchaseEvaluator.SOURCE_GOOGLE_PLAY,
            ),
        )
        assertTrue(playPurchased.isProAccessible)
        assertEquals(ProAccessSource.PLAY_BILLING_PURCHASE, playPurchased.accessSource)

        val bazaarPurchased = ProAccessStatus(
            hasPurchasedPro = true,
            isOneTimePreviewActive = false,
            isDebugOverrideActive = false,
            isPreviewConsumed = true,
            entitlement = ProEntitlement(
                isProUnlocked = true,
                source = com.example.billing.BazaarPurchaseEvaluator.SOURCE_CAFE_BAZAAR,
            ),
        )
        assertTrue(bazaarPurchased.isProAccessible)
        assertEquals(ProAccessSource.BAZAAR_BILLING_PURCHASE, bazaarPurchased.accessSource)
    }

    @Test
    fun bazaarPurchaseEvaluatorVerifiesRsaSignatureAndRejectsInvalidOrNonPurchasedStates() {
        val keyPairGen = java.security.KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }
        val keyPair = keyPairGen.generateKeyPair()
        val publicKeyBase64 = java.util.Base64.getEncoder().encodeToString(keyPair.public.encoded)

        fun signPayload(json: String): String {
            val sig = java.security.Signature.getInstance("SHA1withRSA")
            sig.initSign(keyPair.private)
            sig.update(json.toByteArray(Charsets.UTF_8))
            return java.util.Base64.getEncoder().encodeToString(sig.sign())
        }

        val validJson = """{"orderId":"BZ-1001","productId":"karban_pro_lifetime","purchaseToken":"bz-tok-1001","purchaseState":0}"""
        val validSig = signPayload(validJson)

        val verified = com.example.billing.BazaarPurchaseEvaluator.evaluatePurchase(
            expectedProductId = "karban_pro_lifetime",
            rsaPublicKey = publicKeyBase64,
            record = com.example.billing.BazaarPurchaseRecord(
                productId = "karban_pro_lifetime",
                orderId = "BZ-1001",
                purchaseToken = "bz-tok-1001",
                purchaseTimeMillis = 1_750_000_000_000L,
                purchaseState = com.example.billing.BazaarPurchaseStatus.PURCHASED,
                originalJson = validJson,
                dataSignature = validSig,
            ),
        )
        assertTrue(verified is com.example.billing.BazaarPurchaseEvaluation.Verified)
        verified as com.example.billing.BazaarPurchaseEvaluation.Verified
        assertTrue(ProEntitlementVerifier.isEntitlementValid(verified.entitlement))
        assertEquals("karban_pro_lifetime", verified.entitlement.productId)
        assertEquals(com.example.billing.BazaarPurchaseEvaluator.SOURCE_CAFE_BAZAAR, verified.entitlement.source)

        val pending = com.example.billing.BazaarPurchaseEvaluator.evaluatePurchase(
            expectedProductId = "karban_pro_lifetime",
            rsaPublicKey = publicKeyBase64,
            record = com.example.billing.BazaarPurchaseRecord(
                productId = "karban_pro_lifetime",
                orderId = "BZ-1002",
                purchaseToken = "bz-tok-pending",
                purchaseTimeMillis = 1_750_000_000_000L,
                purchaseState = com.example.billing.BazaarPurchaseStatus.PENDING,
                originalJson = validJson,
                dataSignature = validSig,
            ),
        )
        assertEquals(com.example.billing.BazaarPurchaseEvaluation.Pending, pending)

        val canceled = com.example.billing.BazaarPurchaseEvaluator.evaluatePurchase(
            expectedProductId = "karban_pro_lifetime",
            rsaPublicKey = publicKeyBase64,
            record = com.example.billing.BazaarPurchaseRecord(
                productId = "karban_pro_lifetime",
                orderId = "",
                purchaseToken = "",
                purchaseTimeMillis = 1_750_000_000_000L,
                purchaseState = com.example.billing.BazaarPurchaseStatus.CANCELED,
            ),
        )
        assertEquals(com.example.billing.BazaarPurchaseEvaluation.Canceled, canceled)

        val wrongProduct = com.example.billing.BazaarPurchaseEvaluator.evaluatePurchase(
            expectedProductId = "karban_pro_lifetime",
            rsaPublicKey = publicKeyBase64,
            record = com.example.billing.BazaarPurchaseRecord(
                productId = "wrong_product_id",
                orderId = "BZ-1003",
                purchaseToken = "bz-tok-wrong",
                purchaseTimeMillis = 1_750_000_000_000L,
                purchaseState = com.example.billing.BazaarPurchaseStatus.PURCHASED,
                originalJson = validJson,
                dataSignature = validSig,
            ),
        )
        assertEquals(com.example.billing.BazaarPurchaseEvaluation.WrongProductOrIgnored, wrongProduct)

        val tamperedSig = com.example.billing.BazaarPurchaseEvaluator.evaluatePurchase(
            expectedProductId = "karban_pro_lifetime",
            rsaPublicKey = publicKeyBase64,
            record = com.example.billing.BazaarPurchaseRecord(
                productId = "karban_pro_lifetime",
                orderId = "BZ-1001",
                purchaseToken = "bz-tok-1001",
                purchaseTimeMillis = 1_750_000_000_000L,
                purchaseState = com.example.billing.BazaarPurchaseStatus.PURCHASED,
                originalJson = validJson.replace("BZ-1001", "BZ-9999"),
                dataSignature = validSig,
            ),
        )
        assertEquals(com.example.billing.BazaarPurchaseEvaluation.FailedVerification, tamperedSig)

        val missingSig = com.example.billing.BazaarPurchaseEvaluator.evaluatePurchase(
            expectedProductId = "karban_pro_lifetime",
            rsaPublicKey = publicKeyBase64,
            record = com.example.billing.BazaarPurchaseRecord(
                productId = "karban_pro_lifetime",
                orderId = "BZ-1001",
                purchaseToken = "bz-tok-1001",
                purchaseTimeMillis = 1_750_000_000_000L,
                purchaseState = com.example.billing.BazaarPurchaseStatus.PURCHASED,
                originalJson = validJson,
                dataSignature = "",
            ),
        )
        assertEquals(com.example.billing.BazaarPurchaseEvaluation.FailedVerification, missingSig)
    }

    @Test
    fun workSettingsDeserializesLegacyJsonWithDefaultChartStyle() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val legacyJson = """{"dailyRequiredMinutes":480,"expectedStartMinutes":510}"""
        val decoded = json.decodeFromString(WorkSettings.serializer(), legacyJson)
        assertEquals(480, decoded.dailyRequiredMinutes)
        assertEquals(510, decoded.expectedStartMinutes)
        assertEquals(ChartStyleSettings(), decoded.chartStyle)

        val custom = decoded.copy(
            chartStyle = ChartStyleSettings(
                barStyle = ChartBarStyle.PILL,
                colorPalette = ChartColorPalette.VIOLET_ROSE,
                showGridLines = false,
                showLegend = true,
                showOvertimeOverlay = false,
                heightMode = ChartHeightMode.TALL,
            ),
        )
        val roundTrip = json.decodeFromString(
            WorkSettings.serializer(),
            json.encodeToString(WorkSettings.serializer(), custom),
        )
        assertEquals(custom.chartStyle, roundTrip.chartStyle)
    }

    @Test
    fun bazaarRatingPolicyEnforcesLaunchCooldownAndSuppressionRules() {
        val t0 = 1_750_000_000_000L
        val threeDays = 3L * 24L * 60L * 60L * 1000L

        assertFalse(
            BazaarRatingPolicy.shouldShowPrompt(
                RatingPromptState(launchCount = 1, firstSeenMillis = t0),
                nowMillis = t0 + threeDays,
            ),
        )
        assertFalse(
            BazaarRatingPolicy.shouldShowPrompt(
                RatingPromptState(launchCount = 3, firstSeenMillis = t0),
                nowMillis = t0 + threeDays,
            ),
        )
        assertTrue(
            BazaarRatingPolicy.shouldShowPrompt(
                RatingPromptState(launchCount = 4, firstSeenMillis = t0),
                nowMillis = t0 + threeDays,
            ),
        )
        assertTrue(
            BazaarRatingPolicy.shouldShowPrompt(
                RatingPromptState(launchCount = 6, firstSeenMillis = t0),
                nowMillis = t0 + 10_000L,
            ),
        )
        assertFalse(
            BazaarRatingPolicy.shouldShowPrompt(
                RatingPromptState(
                    launchCount = 8,
                    firstSeenMillis = t0,
                    snoozedUntilMillis = t0 + threeDays,
                ),
                nowMillis = t0 + 1000L,
            ),
        )
        assertFalse(
            BazaarRatingPolicy.shouldShowPrompt(
                RatingPromptState(launchCount = 10, firstSeenMillis = t0, permanentlySuppressed = true),
                nowMillis = t0 + threeDays,
            ),
        )
        assertFalse(
            BazaarRatingPolicy.shouldShowPrompt(
                RatingPromptState(launchCount = 10, firstSeenMillis = t0, hasSubmittedOrOpenedStore = true),
                nowMillis = t0 + threeDays,
            ),
        )
    }

    @Test
    fun updateCheckerParsesPayloadAndNotifiesOncePerVersion() {
        val raw = """{"latestVersionCode":6,"latestVersionName":"1.4.0","changelogFa":"نسخه تازه","forceUpdate":false}"""
        val parsed = UpdateChecker.parseUpdatePayload(raw)
        assertNotNull(parsed)
        parsed as RemoteUpdateInfo
        assertEquals(6, parsed.latestVersionCode)
        assertEquals("1.4.0", parsed.latestVersionName)

        assertTrue(
            UpdateChecker.shouldSendUpdateNotification(
                remoteInfo = parsed,
                currentVersionCode = 5,
                lastNotifiedVersionCode = 5,
            ),
        )
        assertFalse(
            UpdateChecker.shouldSendUpdateNotification(
                remoteInfo = parsed,
                currentVersionCode = 5,
                lastNotifiedVersionCode = 6,
            ),
        )
    }

    @Test
    fun allDefaultCollapsedCoversDashboardCalendarReportsAndPrayerCards() {
        assertTrue(CardCollapseIds.DASHBOARD_MONTHLY_KPIS in CardCollapseIds.ALL_DEFAULT_COLLAPSED)
        assertTrue(CardCollapseIds.CALENDAR_GRID in CardCollapseIds.ALL_DEFAULT_COLLAPSED)
        assertTrue(CardCollapseIds.REPORTS_AGGREGATE in CardCollapseIds.ALL_DEFAULT_COLLAPSED)
        assertTrue(CardCollapseIds.PRAYER_ADHAN_SETTINGS in CardCollapseIds.ALL_DEFAULT_COLLAPSED)
        assertTrue(CardCollapseIds.PRAYER_CITY_SELECTION in CardCollapseIds.ALL_DEFAULT_COLLAPSED)
        assertTrue(CardCollapseIds.PRAYER_CALCULATION_METHOD in CardCollapseIds.ALL_DEFAULT_COLLAPSED)
    }
}
