package com.example.billing

import android.content.Context
import android.content.pm.PackageManager

// TODO: Cafe Bazaar Poolakey SDK integration requires configuring the Poolakey dependency,
// Bazaar merchant RSA public key, and product SKU before enabling live in-app purchases.
// This state holder preserves the billing UI contract cleanly without bypassing entitlement verification.

data class BazaarBillingUiState(
    val isConfigured: Boolean = false,
    val isBazaarInstalled: Boolean = false,
    val isConnected: Boolean = false,
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

object BillingManager {
    private const val BAZAAR_PACKAGE_NAME = "com.farsitel.bazaar"

    fun checkBazaarInstalled(context: Context): Boolean {
        return runCatching {
            context.packageManager.getPackageInfo(BAZAAR_PACKAGE_NAME, PackageManager.PackageInfoFlags.of(0))
            true
        }.getOrElse {
            @Suppress("DEPRECATION")
            runCatching {
                context.packageManager.getPackageInfo(BAZAAR_PACKAGE_NAME, 0)
                true
            }.getOrDefault(false)
        }
    }

    fun getInitialState(context: Context): BazaarBillingUiState = BazaarBillingUiState(
        isConfigured = false,
        isBazaarInstalled = checkBazaarInstalled(context),
        isConnected = false,
        isBusy = false,
    )

    fun getUnconfiguredPurchaseState(context: Context): BazaarBillingUiState = BazaarBillingUiState(
        isConfigured = false,
        isBazaarInstalled = checkBazaarInstalled(context),
        isConnected = false,
        isBusy = false,
        errorMessage = "درگاه پرداخت درون‌برنامه‌ای کافه‌بازار (Poolakey) در این بیلد با کلید RSA فروشنده پیکربندی نشده است.",
    )

    fun getUnconfiguredRestoreState(context: Context): BazaarBillingUiState = BazaarBillingUiState(
        isConfigured = false,
        isBazaarInstalled = checkBazaarInstalled(context),
        isConnected = false,
        isBusy = false,
        errorMessage = "بازیابی خرید کافه‌بازار نیازمند پیکربندی کلید RSA فروشنده و اتصال Poolakey است.",
    )
}
