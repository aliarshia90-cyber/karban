package com.example.domain.pro

import com.example.BuildConfig
import com.example.domain.model.ProAccessStatus
import com.example.domain.model.ProEntitlement
import com.example.domain.model.ProFeature
import java.util.Locale

private val LOCAL_BINDING_TAG = "Karban::${BuildConfig.APPLICATION_ID}::EntitlementIntegrity::v1"

private fun fnvDigestHex(payload: String): String {
    var h1 = 0x811c9dc5.toInt()
    var h2 = 0x9e3779b9.toInt()
    val full = "$LOCAL_BINDING_TAG::$payload"
    for (i in full.indices) {
        val c = full[i].code
        h1 = h1 xor c
        h1 *= 0x01000193
        h2 = h2 xor (c + i)
        h2 *= 0x85ebca6b.toInt()
    }
    val part1 = String.format(Locale.US, "%08x", h1)
    val part2 = String.format(Locale.US, "%08x", h2)
    return "$part1$part2$part1$part2"
}

object ProEntitlementVerifier {
    const val SOURCE_GOOGLE_PLAY = "google_play"
    const val SOURCE_CAFE_BAZAAR = "bazaar"
    val SUPPORTED_SOURCES: Set<String> = setOf(SOURCE_GOOGLE_PLAY, SOURCE_CAFE_BAZAAR)

    fun computeDigest(
        productId: String,
        orderId: String,
        purchaseToken: String,
        purchasedAtMillis: Long,
        source: String,
    ): String {
        val payload = listOf(
            BuildConfig.APPLICATION_ID,
            productId,
            orderId,
            purchaseToken,
            purchasedAtMillis.toString(),
            source,
        ).joinToString("|")
        return fnvDigestHex(payload)
    }

    fun isEntitlementValid(entitlement: ProEntitlement): Boolean {
        if (!entitlement.isProUnlocked) return false
        if (entitlement.source !in SUPPORTED_SOURCES) return false
        if (entitlement.productId.isBlank() || entitlement.purchaseToken.isBlank()) return false
        if (entitlement.verificationDigest.isBlank()) return false
        val expected = computeDigest(
            productId = entitlement.productId,
            orderId = entitlement.orderId,
            purchaseToken = entitlement.purchaseToken,
            purchasedAtMillis = entitlement.purchasedAtMillis,
            source = entitlement.source,
        )
        return expected == entitlement.verificationDigest
    }

    fun createVerifiedEntitlement(
        productId: String,
        orderId: String,
        purchaseToken: String,
        purchasedAtMillis: Long,
        source: String,
    ): ProEntitlement {
        val verificationDigest = computeDigest(
            productId = productId,
            orderId = orderId,
            purchaseToken = purchaseToken,
            purchasedAtMillis = purchasedAtMillis,
            source = source,
        )
        return ProEntitlement(
            isProUnlocked = true,
            productId = productId,
            orderId = orderId,
            purchaseToken = purchaseToken,
            purchasedAtMillis = purchasedAtMillis,
            source = source,
            verificationDigest = verificationDigest,
        )
    }

    fun resolveProAccessStatus(
        entitlement: ProEntitlement,
        isPersonalBuild: Boolean = BuildConfig.KARBAN_PERSONAL_PRO,
        isDebugBuild: Boolean = BuildConfig.DEBUG,
        isDebugOverrideRequested: Boolean = false,
    ): ProAccessStatus {
        val purchased = isEntitlementValid(entitlement)
        val effectiveDebugOverride = !isPersonalBuild && isDebugBuild && isDebugOverrideRequested
        return ProAccessStatus(
            hasPurchasedPro = purchased,
            isPersonalBuild = isPersonalBuild,
            isDebugOverrideActive = effectiveDebugOverride,
            entitlement = entitlement,
        )
    }

    fun isProAccessActive(
        entitlement: ProEntitlement,
        isPersonalBuild: Boolean = BuildConfig.KARBAN_PERSONAL_PRO,
    ): Boolean = isPersonalBuild || isEntitlementValid(entitlement)

    @Suppress("UNUSED_PARAMETER")
    fun hasAccess(
        feature: ProFeature,
        entitlement: ProEntitlement,
        isPersonalBuild: Boolean = BuildConfig.KARBAN_PERSONAL_PRO,
    ): Boolean = isProAccessActive(entitlement, isPersonalBuild)
}
