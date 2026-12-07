package com.example.domain.pro

import com.example.domain.model.ProEntitlement
import com.example.domain.model.ProFeature
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

object ProEntitlementVerifier {
    // Device-local integrity binding key (not an external API secret; prevents plain boolean tampering)
    private const val LOCAL_BINDING_TAG = "Karban::com.aistudio.karban.hrxmpq::EntitlementIntegrity::v1"

    fun computeDigest(
        productId: String,
        orderId: String,
        purchaseToken: String,
        purchasedAtMillis: Long,
        source: String
    ): String {
        val payload = listOf(
            "com.aistudio.karban.hrxmpq",
            productId,
            orderId,
            purchaseToken,
            purchasedAtMillis.toString(),
            source
        ).joinToString("|")
        val mac = Mac.getInstance("HmacSHA256")
        val keySpec = SecretKeySpec(LOCAL_BINDING_TAG.toByteArray(StandardCharsets.UTF_8), "HmacSHA256")
        mac.init(keySpec)
        val digest = mac.doFinal(payload.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun isEntitlementValid(entitlement: ProEntitlement): Boolean {
        if (!entitlement.isProUnlocked) return false
        if (entitlement.productId.isBlank() || entitlement.purchaseToken.isBlank()) return false
        if (entitlement.verificationDigest.isBlank()) return false
        val expected = computeDigest(
            productId = entitlement.productId,
            orderId = entitlement.orderId,
            purchaseToken = entitlement.purchaseToken,
            purchasedAtMillis = entitlement.purchasedAtMillis,
            source = entitlement.source
        )
        return MessageDigest.isEqual(
            expected.toByteArray(StandardCharsets.UTF_8),
            entitlement.verificationDigest.toByteArray(StandardCharsets.UTF_8)
        )
    }

    fun createVerifiedEntitlement(
        productId: String,
        orderId: String,
        purchaseToken: String,
        purchasedAtMillis: Long,
        source: String
    ): ProEntitlement {
        val digest = computeDigest(
            productId = productId,
            orderId = orderId,
            purchaseToken = purchaseToken,
            purchasedAtMillis = purchasedAtMillis,
            source = source
        )
        return ProEntitlement(
            isProUnlocked = true,
            productId = productId,
            orderId = orderId,
            purchaseToken = purchaseToken,
            purchasedAtMillis = purchasedAtMillis,
            source = source,
            verificationDigest = digest
        )
    }

    fun hasAccess(feature: ProFeature, entitlement: ProEntitlement): Boolean {
        return isEntitlementValid(entitlement)
    }
}
