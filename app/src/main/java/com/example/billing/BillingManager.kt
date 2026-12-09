package com.example.billing

import android.app.Activity
import android.content.Context
import com.example.domain.model.ProEntitlement
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

class BillingManager(
    context: Context,
    scope: CoroutineScope,
    onVerifiedEntitlement: suspend (ProEntitlement) -> Unit,
    getCurrentEntitlement: () -> ProEntitlement,
    onEntitlementRevoked: suspend () -> Unit,
    activeStore: BillingStore = BillingStore.fromConfig(),
    overrideProvider: BillingProvider? = null,
) {
    private val provider: BillingProvider = overrideProvider ?: when (activeStore) {
        BillingStore.GOOGLE_PLAY -> PlayBillingProvider(
            context = context,
            scope = scope,
            onVerifiedEntitlement = onVerifiedEntitlement,
            getCurrentEntitlement = getCurrentEntitlement,
            onPlayEntitlementRevoked = onEntitlementRevoked,
        )
        BillingStore.CAFE_BAZAAR -> BazaarBillingProvider(
            context = context,
            scope = scope,
            onVerifiedEntitlement = onVerifiedEntitlement,
            getCurrentEntitlement = getCurrentEntitlement,
            onBazaarEntitlementRevoked = onEntitlementRevoked,
        )
    }

    val store: BillingStore get() = provider.store
    val isConfigured: Boolean get() = provider.isConfigured
    val uiState: StateFlow<BillingUiState> get() = provider.uiState

    fun startAndRefresh() = provider.startAndRefresh()
    fun launchPurchase(activity: Activity) = provider.launchPurchase(activity)
    fun restorePurchases() = provider.restorePurchases()
    fun clearFeedback() = provider.clearFeedback()
    fun release() = provider.release()
}
