package com.example.billing

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.ActivityResultRegistry
import com.example.BuildConfig
import com.example.domain.model.ProEntitlement
import com.example.domain.pro.ProEntitlementVerifier
import ir.cafebazaar.poolakey.Connection
import ir.cafebazaar.poolakey.Payment
import ir.cafebazaar.poolakey.config.PaymentConfiguration
import ir.cafebazaar.poolakey.config.SecurityCheck
import ir.cafebazaar.poolakey.entity.PurchaseInfo
import ir.cafebazaar.poolakey.request.PurchaseRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class BazaarBillingUiState(
    val isConfigured: Boolean = false,
    val isBazaarInstalled: Boolean = false,
    val isConnected: Boolean = false,
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

class PoolakeyBillingManager(context: Context) {

    private val appContext = context.applicationContext

    private val rsaPublicKey: String = BuildConfig.BAZAAR_RSA_PUBLIC_KEY.trim()
    private val proProductId: String = BuildConfig.BAZAAR_PRO_PRODUCT_ID.trim()

    val isConfigured: Boolean
        get() = rsaPublicKey.isNotEmpty() && proProductId.isNotEmpty()

    private val _uiState = MutableStateFlow(
        BazaarBillingUiState(
            isConfigured = isConfigured,
            isBazaarInstalled = isCafeBazaarInstalled(appContext)
        )
    )
    val uiState: StateFlow<BazaarBillingUiState> = _uiState.asStateFlow()

    private var payment: Payment? = null
    private var connection: Connection? = null

    private fun ensurePaymentInstance(): Payment? {
        if (!isConfigured) return null
        val existing = payment
        if (existing != null) return existing
        val config = PaymentConfiguration(
            localSecurityCheck = SecurityCheck.Enable(rsaPublicKey = rsaPublicKey)
        )
        return Payment(context = appContext, config = config).also {
            payment = it
        }
    }

    fun connectAndRestoreIfAvailable(onVerifiedPurchase: (ProEntitlement) -> Unit) {
        val bazaarInstalled = isCafeBazaarInstalled(appContext)
        if (!isConfigured) {
            _uiState.value = _uiState.value.copy(
                isConfigured = false,
                isBazaarInstalled = bazaarInstalled,
                isConnected = false,
                statusMessage = null
            )
            return
        }
        if (!bazaarInstalled) {
            _uiState.value = _uiState.value.copy(
                isConfigured = true,
                isBazaarInstalled = false,
                isConnected = false
            )
            return
        }

        connectPayment(
            onConnected = {
                queryPurchasedProducts(silent = true, onVerifiedPurchase = onVerifiedPurchase)
            },
            onFailed = { /* Silent on background startup */ }
        )
    }

    fun purchasePro(
        registry: ActivityResultRegistry,
        onVerifiedPurchase: (ProEntitlement) -> Unit
    ) {
        val bazaarInstalled = isCafeBazaarInstalled(appContext)
        if (!isConfigured) {
            _uiState.value = _uiState.value.copy(
                isConfigured = false,
                isBazaarInstalled = bazaarInstalled,
                errorMessage = "کلید RSA و شناسه محصول کافه‌بازار هنوز در پیکربندی انتشار تنظیم نشده‌اند."
            )
            return
        }
        if (!bazaarInstalled) {
            _uiState.value = _uiState.value.copy(
                isBazaarInstalled = false,
                errorMessage = "برنامه کافه‌بازار روی این دستگاه نصب نیست. برای پرداخت درون‌برنامه‌ای، کافه‌بازار لازم است."
            )
            return
        }

        _uiState.value = _uiState.value.copy(
            isBusy = true,
            errorMessage = null,
            statusMessage = "در حال اتصال به کافه‌بازار..."
        )

        connectPayment(
            onConnected = { activePayment ->
                val request = PurchaseRequest(
                    productId = proProductId,
                    payload = "karban_pro_unlock"
                )
                activePayment.purchaseProduct(registry = registry, request = request) {
                    purchaseFlowBegan {
                        _uiState.value = _uiState.value.copy(
                            isBusy = true,
                            statusMessage = "در حال تکمیل پرداخت در کافه‌بازار..."
                        )
                    }
                    failedToBeginFlow { throwable ->
                        _uiState.value = _uiState.value.copy(
                            isBusy = false,
                            statusMessage = null,
                            errorMessage = "امکان شروع پرداخت کافه‌بازار وجود ندارد: ${throwable.localizedMessage ?: "خطای اتصال"}"
                        )
                    }
                    purchaseSucceed { info ->
                        val entitlement = verifyPurchaseInfo(info)
                        if (entitlement != null) {
                            onVerifiedPurchase(entitlement)
                            _uiState.value = _uiState.value.copy(
                                isBusy = false,
                                errorMessage = null,
                                statusMessage = "نسخه حرفه‌ای کاربان با موفقیت فعال شد!"
                            )
                        } else {
                            _uiState.value = _uiState.value.copy(
                                isBusy = false,
                                statusMessage = null,
                                errorMessage = "اطلاعات خرید دریافتی از کافه‌بازار معتبر نیست."
                            )
                        }
                    }
                    purchaseCanceled {
                        _uiState.value = _uiState.value.copy(
                            isBusy = false,
                            statusMessage = "پرداخت توسط کاربر لغو شد.",
                            errorMessage = null
                        )
                    }
                    purchaseFailed { throwable ->
                        _uiState.value = _uiState.value.copy(
                            isBusy = false,
                            statusMessage = null,
                            errorMessage = "پرداخت ناموفق بود: ${throwable.localizedMessage ?: "خطای نامشخص"}"
                        )
                    }
                }
            },
            onFailed = { message ->
                _uiState.value = _uiState.value.copy(
                    isBusy = false,
                    statusMessage = null,
                    errorMessage = message
                )
            }
        )
    }

    fun restorePurchases(onVerifiedPurchase: (ProEntitlement) -> Unit) {
        val bazaarInstalled = isCafeBazaarInstalled(appContext)
        if (!isConfigured) {
            _uiState.value = _uiState.value.copy(
                isConfigured = false,
                isBazaarInstalled = bazaarInstalled,
                errorMessage = "پیکربندی پرداخت کافه‌بازار (RSA و شناسه محصول) هنوز تکمیل نشده است."
            )
            return
        }
        if (!bazaarInstalled) {
            _uiState.value = _uiState.value.copy(
                isBazaarInstalled = false,
                errorMessage = "برای بازیابی خرید، نصب بودن کافه‌بازار روی دستگاه ضروری است."
            )
            return
        }

        _uiState.value = _uiState.value.copy(
            isBusy = true,
            errorMessage = null,
            statusMessage = "در حال بررسی سوابق خرید در کافه‌بازار..."
        )
        connectPayment(
            onConnected = {
                queryPurchasedProducts(silent = false, onVerifiedPurchase = onVerifiedPurchase)
            },
            onFailed = { message ->
                _uiState.value = _uiState.value.copy(
                    isBusy = false,
                    statusMessage = null,
                    errorMessage = message
                )
            }
        )
    }

    fun clearFeedback() {
        _uiState.value = _uiState.value.copy(statusMessage = null, errorMessage = null)
    }

    private fun connectPayment(
        onConnected: (Payment) -> Unit,
        onFailed: (String) -> Unit
    ) {
        val activePayment = ensurePaymentInstance()
        if (activePayment == null) {
            onFailed("تنظیمات پرداخت کافه‌بازار تکمیل نشده است.")
            return
        }

        if (_uiState.value.isConnected && connection != null) {
            onConnected(activePayment)
            return
        }

        runCatching {
            connection?.disconnect()
            connection = activePayment.connect {
                connectionSucceed {
                    _uiState.value = _uiState.value.copy(isConnected = true)
                    onConnected(activePayment)
                }
                connectionFailed { throwable ->
                    _uiState.value = _uiState.value.copy(isConnected = false)
                    onFailed("اتصال به سرویس پرداخت کافه‌بازار برقرار نشد: ${throwable.localizedMessage ?: "خطای سرویس"}")
                }
                disconnected {
                    _uiState.value = _uiState.value.copy(isConnected = false)
                }
            }
        }.onFailure { err ->
            _uiState.value = _uiState.value.copy(isConnected = false)
            onFailed("خطا در راه‌اندازی سرویس کافه‌بازار: ${err.localizedMessage ?: "نامشخص"}")
        }
    }

    private fun queryPurchasedProducts(
        silent: Boolean,
        onVerifiedPurchase: (ProEntitlement) -> Unit
    ) {
        val activePayment = payment ?: return
        activePayment.getPurchasedProducts {
            querySucceed { purchasedItems ->
                val matching = purchasedItems.firstOrNull {
                    it.productId == proProductId && it.purchaseToken.isNotBlank()
                }
                val entitlement = matching?.let { verifyPurchaseInfo(it) }
                if (entitlement != null) {
                    onVerifiedPurchase(entitlement)
                    _uiState.value = _uiState.value.copy(
                        isBusy = false,
                        errorMessage = null,
                        statusMessage = if (silent) null else "خرید نسخه حرفه‌ای تایید و بازیابی شد."
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isBusy = false,
                        statusMessage = if (silent) null else "خرید فعالی برای نسخه حرفه‌ای در این حساب بازار یافت نشد.",
                        errorMessage = null
                    )
                }
            }
            queryFailed { throwable ->
                _uiState.value = _uiState.value.copy(
                    isBusy = false,
                    statusMessage = null,
                    errorMessage = if (silent) null else "بررسی سوابق خرید ناموفق بود: ${throwable.localizedMessage ?: "خطای ارتباط"}"
                )
            }
        }
    }

    private fun verifyPurchaseInfo(info: PurchaseInfo): ProEntitlement? {
        if (info.productId != proProductId || info.purchaseToken.isBlank()) return null
        return ProEntitlementVerifier.createVerifiedEntitlement(
            productId = info.productId,
            orderId = info.orderId,
            purchaseToken = info.purchaseToken,
            purchasedAtMillis = info.purchaseTime.takeIf { it > 0L } ?: System.currentTimeMillis(),
            source = "cafe_bazaar"
        )
    }

    fun disconnect() {
        runCatching { connection?.disconnect() }
        connection = null
        _uiState.value = _uiState.value.copy(isConnected = false, isBusy = false)
    }

    companion object {
        private const val CAFE_BAZAAR_PACKAGE = "com.farsitel.bazaar"

        fun isCafeBazaarInstalled(context: Context): Boolean {
            return runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.packageManager.getPackageInfo(
                        CAFE_BAZAAR_PACKAGE,
                        PackageManager.PackageInfoFlags.of(0)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    context.packageManager.getPackageInfo(CAFE_BAZAAR_PACKAGE, 0)
                }
                true
            }.getOrDefault(false)
        }
    }
}
