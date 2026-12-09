package com.example.billing

import android.app.Activity
import com.example.BuildConfig
import kotlinx.coroutines.flow.StateFlow

enum class BillingStore {
    GOOGLE_PLAY,
    CAFE_BAZAAR;

    companion object {
        fun fromConfig(raw: String = BuildConfig.KARBAN_BILLING_STORE): BillingStore {
            return when (raw.trim().lowercase()) {
                "play", "google_play", "googleplay" -> GOOGLE_PLAY
                else -> CAFE_BAZAAR
            }
        }
    }
}

data class BillingUiState(
    val store: BillingStore = BillingStore.fromConfig(),
    val isConfigured: Boolean = false,
    val productId: String = "",
    val formattedPrice: String? = null,
    val productTitle: String? = null,
    val isConnected: Boolean = false,
    val isProductAvailable: Boolean = false,
    val isBusy: Boolean = false,
    val isPending: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

typealias PlayBillingUiState = BillingUiState

interface BillingProvider {
    val store: BillingStore
    val isConfigured: Boolean
    val uiState: StateFlow<BillingUiState>

    fun startAndRefresh()
    fun launchPurchase(activity: Activity)
    fun restorePurchases()
    fun clearFeedback()
    fun release()
}
