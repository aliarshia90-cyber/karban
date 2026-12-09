package com.example.billing

import android.app.Activity
import android.content.Context
import androidx.activity.ComponentActivity
import com.example.BuildConfig
import com.example.domain.model.ProEntitlement
import com.example.domain.pro.ProEntitlementVerifier
import ir.cafebazaar.poolakey.Connection
import ir.cafebazaar.poolakey.ConnectionState
import ir.cafebazaar.poolakey.Payment
import ir.cafebazaar.poolakey.config.PaymentConfiguration
import ir.cafebazaar.poolakey.config.SecurityCheck
import ir.cafebazaar.poolakey.entity.PurchaseInfo
import ir.cafebazaar.poolakey.entity.PurchaseState
import ir.cafebazaar.poolakey.entity.SkuDetails
import ir.cafebazaar.poolakey.exception.BazaarNotFoundException
import ir.cafebazaar.poolakey.exception.BazaarNotSupportedException
import ir.cafebazaar.poolakey.exception.DisconnectException
import ir.cafebazaar.poolakey.exception.PurchaseHijackedException
import ir.cafebazaar.poolakey.exception.ResultNotOkayException
import ir.cafebazaar.poolakey.request.PurchaseRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import java.util.UUID

enum class BazaarPurchaseStatus {
    PURCHASED,
    PENDING,
    REFUNDED,
    CANCELED,
    FAILED,
}

data class BazaarProductInfo(
    val sku: String,
    val title: String,
    val price: String,
    val description: String = "",
)

data class BazaarPurchaseRecord(
    val productId: String,
    val orderId: String,
    val purchaseToken: String,
    val purchaseTimeMillis: Long,
    val purchaseState: BazaarPurchaseStatus,
    val payload: String = "",
    val originalJson: String = "",
    val dataSignature: String = "",
)

sealed interface BazaarPurchaseEvaluation {
    data class Verified(
        val entitlement: ProEntitlement,
    ) : BazaarPurchaseEvaluation

    data object Pending : BazaarPurchaseEvaluation
    data object Canceled : BazaarPurchaseEvaluation
    data object FailedVerification : BazaarPurchaseEvaluation
    data object WrongProductOrIgnored : BazaarPurchaseEvaluation
}

object BazaarRsaSignatureVerifier {
    private const val KEY_ALGORITHM = "RSA"
    private const val SIGNATURE_ALGORITHM = "SHA1withRSA"

    fun isPublicKeyValidFormat(base64PublicKey: String): Boolean {
        val cleaned = normalizePublicKey(base64PublicKey)
        if (cleaned.isEmpty()) return false
        return runCatching {
            val encoded = Base64.getDecoder().decode(cleaned)
            val keySpec = X509EncodedKeySpec(encoded)
            KeyFactory.getInstance(KEY_ALGORITHM).generatePublic(keySpec)
            true
        }.getOrDefault(false)
    }

    fun verify(
        base64PublicKey: String,
        signedData: String,
        signatureBase64: String,
    ): Boolean {
        val cleanedKey = normalizePublicKey(base64PublicKey)
        val cleanedSignature = signatureBase64.trim().replace("\n", "").replace("\r", "")
        if (cleanedKey.isEmpty() || signedData.isBlank() || cleanedSignature.isEmpty()) {
            return false
        }
        return runCatching {
            val keyBytes = Base64.getDecoder().decode(cleanedKey)
            val publicKey = KeyFactory.getInstance(KEY_ALGORITHM)
                .generatePublic(X509EncodedKeySpec(keyBytes))
            val sigBytes = Base64.getDecoder().decode(cleanedSignature)
            val sig = Signature.getInstance(SIGNATURE_ALGORITHM)
            sig.initVerify(publicKey)
            sig.update(signedData.toByteArray(Charsets.UTF_8))
            sig.verify(sigBytes)
        }.getOrDefault(false)
    }

    fun normalizePublicKey(raw: String): String = raw
        .replace("-----BEGIN PUBLIC KEY-----", "")
        .replace("-----END PUBLIC KEY-----", "")
        .replace("\\n", "")
        .replace("\n", "")
        .replace("\r", "")
        .replace(" ", "")
        .trim()
}

object BazaarPurchaseEvaluator {
    const val DEFAULT_PRO_PRODUCT_ID = "karban_pro_lifetime"
    const val SOURCE_CAFE_BAZAAR = ProEntitlementVerifier.SOURCE_CAFE_BAZAAR

    fun evaluatePurchase(
        expectedProductId: String,
        rsaPublicKey: String,
        record: BazaarPurchaseRecord,
    ): BazaarPurchaseEvaluation {
        val trimmedExpected = expectedProductId.trim()
        if (trimmedExpected.isEmpty() || record.productId.trim() != trimmedExpected) {
            return BazaarPurchaseEvaluation.WrongProductOrIgnored
        }
        if (rsaPublicKey.isBlank()) {
            return BazaarPurchaseEvaluation.FailedVerification
        }
        return when (record.purchaseState) {
            BazaarPurchaseStatus.PENDING -> BazaarPurchaseEvaluation.Pending
            BazaarPurchaseStatus.CANCELED -> BazaarPurchaseEvaluation.Canceled
            BazaarPurchaseStatus.REFUNDED,
            BazaarPurchaseStatus.FAILED,
            -> BazaarPurchaseEvaluation.FailedVerification
            BazaarPurchaseStatus.PURCHASED -> {
                if (record.purchaseToken.isBlank()) {
                    return BazaarPurchaseEvaluation.FailedVerification
                }
                if (!BazaarRsaSignatureVerifier.verify(
                        base64PublicKey = rsaPublicKey,
                        signedData = record.originalJson,
                        signatureBase64 = record.dataSignature,
                    )
                ) {
                    return BazaarPurchaseEvaluation.FailedVerification
                }
                val safeOrderId = record.orderId.trim()
                val safeTime = if (record.purchaseTimeMillis > 0L) {
                    record.purchaseTimeMillis
                } else {
                    System.currentTimeMillis()
                }
                BazaarPurchaseEvaluation.Verified(
                    entitlement = ProEntitlementVerifier.createVerifiedEntitlement(
                        productId = trimmedExpected,
                        orderId = safeOrderId,
                        purchaseToken = record.purchaseToken.trim(),
                        purchasedAtMillis = safeTime,
                        source = SOURCE_CAFE_BAZAAR,
                    ),
                )
            }
        }
    }

    fun shouldRevokeBazaarEntitlement(
        querySucceeded: Boolean,
        isConfigured: Boolean,
        currentEntitlement: ProEntitlement,
        hasActiveBazaarMatch: Boolean,
    ): Boolean {
        if (!querySucceeded || !isConfigured || hasActiveBazaarMatch) return false
        return currentEntitlement.isProUnlocked && currentEntitlement.source == SOURCE_CAFE_BAZAAR
    }
}

interface BazaarSdkClient {
    val isConnected: Boolean

    fun connect(
        onConnected: () -> Unit,
        onConnectionFailed: (Throwable) -> Unit,
        onDisconnected: () -> Unit,
    )

    fun queryProductDetails(
        productId: String,
        onSuccess: (List<BazaarProductInfo>) -> Unit,
        onFailed: (Throwable) -> Unit,
    )

    fun queryPurchasedProducts(
        onSuccess: (List<BazaarPurchaseRecord>) -> Unit,
        onFailed: (Throwable) -> Unit,
    )

    fun launchPurchase(
        activity: Activity,
        productId: String,
        payload: String,
        onFlowBegan: () -> Unit,
        onFailedToBeginFlow: (Throwable) -> Unit,
        onPurchaseSucceed: (BazaarPurchaseRecord) -> Unit,
        onPurchaseCanceled: () -> Unit,
        onPurchaseFailed: (Throwable) -> Unit,
    )

    fun disconnect()
}

private class PoolakeySdkClient(
    context: Context,
    rsaPublicKey: String,
) : BazaarSdkClient {
    private val payment = Payment(
        context = context.applicationContext,
        config = PaymentConfiguration(
            localSecurityCheck = SecurityCheck.Enable(rsaPublicKey = rsaPublicKey),
        ),
    )

    @Volatile
    private var connection: Connection? = null

    override val isConnected: Boolean
        get() = connection?.getState() == ConnectionState.Connected

    override fun connect(
        onConnected: () -> Unit,
        onConnectionFailed: (Throwable) -> Unit,
        onDisconnected: () -> Unit,
    ) {
        if (isConnected) {
            onConnected()
            return
        }
        runCatching { connection?.disconnect() }
        connection = payment.connect {
            connectionSucceed { onConnected() }
            connectionFailed { throwable -> onConnectionFailed(throwable) }
            disconnected { onDisconnected() }
        }
    }

    override fun queryProductDetails(
        productId: String,
        onSuccess: (List<BazaarProductInfo>) -> Unit,
        onFailed: (Throwable) -> Unit,
    ) {
        payment.getInAppSkuDetails(skuIds = listOf(productId)) {
            getSkuDetailsSucceed { details: List<SkuDetails> ->
                onSuccess(
                    details.map { item ->
                        BazaarProductInfo(
                            sku = item.sku,
                            title = item.title,
                            price = item.price,
                            description = item.description,
                        )
                    },
                )
            }
            getSkuDetailsFailed { throwable -> onFailed(throwable) }
        }
    }

    override fun queryPurchasedProducts(
        onSuccess: (List<BazaarPurchaseRecord>) -> Unit,
        onFailed: (Throwable) -> Unit,
    ) {
        payment.getPurchasedProducts {
            querySucceed { purchases: List<PurchaseInfo> ->
                onSuccess(purchases.map { it.toRecord() })
            }
            queryFailed { throwable -> onFailed(throwable) }
        }
    }

    override fun launchPurchase(
        activity: Activity,
        productId: String,
        payload: String,
        onFlowBegan: () -> Unit,
        onFailedToBeginFlow: (Throwable) -> Unit,
        onPurchaseSucceed: (BazaarPurchaseRecord) -> Unit,
        onPurchaseCanceled: () -> Unit,
        onPurchaseFailed: (Throwable) -> Unit,
    ) {
        val componentActivity = activity as? ComponentActivity
        if (componentActivity == null) {
            onFailedToBeginFlow(IllegalStateException("Activity does not support ActivityResultRegistry"))
            return
        }
        payment.purchaseProduct(
            registry = componentActivity.activityResultRegistry,
            request = PurchaseRequest(
                productId = productId,
                payload = payload,
            ),
        ) {
            purchaseFlowBegan { onFlowBegan() }
            failedToBeginFlow { throwable -> onFailedToBeginFlow(throwable) }
            purchaseSucceed { purchaseInfo -> onPurchaseSucceed(purchaseInfo.toRecord()) }
            purchaseCanceled { onPurchaseCanceled() }
            purchaseFailed { throwable -> onPurchaseFailed(throwable) }
        }
    }

    override fun disconnect() {
        runCatching { connection?.disconnect() }
        connection = null
    }

    private fun PurchaseInfo.toRecord(): BazaarPurchaseRecord {
        val mappedState = when (purchaseState) {
            PurchaseState.PURCHASED -> BazaarPurchaseStatus.PURCHASED
            PurchaseState.REFUNDED -> BazaarPurchaseStatus.REFUNDED
        }
        return BazaarPurchaseRecord(
            productId = productId,
            orderId = orderId,
            purchaseToken = purchaseToken,
            purchaseTimeMillis = purchaseTime,
            purchaseState = mappedState,
            payload = payload,
            originalJson = originalJson,
            dataSignature = dataSignature,
        )
    }
}

class BazaarBillingProvider(
    context: Context,
    private val scope: CoroutineScope,
    private val onVerifiedEntitlement: suspend (ProEntitlement) -> Unit,
    private val getCurrentEntitlement: () -> ProEntitlement,
    private val onBazaarEntitlementRevoked: suspend () -> Unit,
    private val configuredProductId: String = BuildConfig.KARBAN_BAZAAR_PRO_PRODUCT_ID
        .trim()
        .ifEmpty { BazaarPurchaseEvaluator.DEFAULT_PRO_PRODUCT_ID },
    private val rsaPublicKey: String = BuildConfig.KARBAN_BAZAAR_RSA_PUBLIC_KEY.trim(),
    sdkClientFactory: ((String) -> BazaarSdkClient)? = null,
) : BillingProvider {

    private val appContext = context.applicationContext
    private val normalizedRsaPublicKey: String = BazaarRsaSignatureVerifier.normalizePublicKey(rsaPublicKey)
    override val store: BillingStore = BillingStore.CAFE_BAZAAR
    override val isConfigured: Boolean =
        configuredProductId.isNotEmpty() && BazaarRsaSignatureVerifier.isPublicKeyValidFormat(normalizedRsaPublicKey)

    private val _uiState = MutableStateFlow(
        BillingUiState(
            store = BillingStore.CAFE_BAZAAR,
            isConfigured = isConfigured,
            productId = configuredProductId,
        ),
    )
    override val uiState: StateFlow<BillingUiState> = _uiState.asStateFlow()

    @Volatile
    private var launchActivityAfterReady: Activity? = null

    @Volatile
    private var isConnecting: Boolean = false

    @Volatile
    private var pendingRestoreAfterConnect: Boolean = false

    @Volatile
    private var isPurchaseFlowActive: Boolean = false

    private val sdkClient: BazaarSdkClient? = if (isConfigured) {
        sdkClientFactory?.invoke(normalizedRsaPublicKey) ?: PoolakeySdkClient(appContext, normalizedRsaPublicKey)
    } else {
        null
    }

    override fun startAndRefresh() {
        val client = sdkClient ?: run {
            _uiState.update {
                it.copy(
                    isConfigured = false,
                    isConnected = false,
                    isBusy = false,
                )
            }
            return
        }
        if (client.isConnected) {
            _uiState.update { it.copy(isConnected = true) }
            queryProductDetailsInternal(client)
            queryPurchasesInternal(client, userInitiatedRestore = false)
            return
        }
        connectInternal(client, userInitiatedRestore = false)
    }

    override fun launchPurchase(activity: Activity) {
        if (!isConfigured || sdkClient == null) {
            _uiState.update {
                it.copy(
                    isBusy = false,
                    errorMessage = "کلید عمومی RSA کافه‌بازار (KARBAN_BAZAAR_RSA_PUBLIC_KEY) هنوز در پیکربندی بیلد تنظیم نشده یا معتبر نیست.",
                    statusMessage = null,
                )
            }
            return
        }
        if (sdkClient.isConnected) {
            launchPurchaseFlowInternal(sdkClient, activity)
            return
        }
        launchActivityAfterReady = activity
        _uiState.update {
            it.copy(
                isBusy = true,
                errorMessage = null,
                statusMessage = "در حال اتصال به کافه‌بازار...",
            )
        }
        connectInternal(sdkClient, userInitiatedRestore = false)
    }

    override fun restorePurchases() {
        if (!isConfigured || sdkClient == null) {
            _uiState.update {
                it.copy(
                    isBusy = false,
                    errorMessage = "بازیابی خرید نیازمند پیکربندی کلید عمومی RSA کافه‌بازار (KARBAN_BAZAAR_RSA_PUBLIC_KEY) است.",
                    statusMessage = null,
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                isBusy = true,
                errorMessage = null,
                statusMessage = "در حال بررسی سوابق خرید در کافه‌بازار...",
            )
        }
        if (sdkClient.isConnected) {
            queryPurchasesInternal(sdkClient, userInitiatedRestore = true)
        } else {
            connectInternal(sdkClient, userInitiatedRestore = true)
        }
    }

    override fun clearFeedback() {
        _uiState.update {
            it.copy(
                isBusy = false,
                errorMessage = null,
                statusMessage = if (it.isPending) it.statusMessage else null,
            )
        }
    }

    override fun release() {
        isConnecting = false
        isPurchaseFlowActive = false
        pendingRestoreAfterConnect = false
        launchActivityAfterReady = null
        sdkClient?.disconnect()
    }

    private fun connectInternal(
        client: BazaarSdkClient,
        userInitiatedRestore: Boolean,
    ) {
        if (userInitiatedRestore) {
            pendingRestoreAfterConnect = true
        }
        if (isConnecting) {
            return
        }
        isConnecting = true
        _uiState.update { it.copy(isBusy = true, errorMessage = null) }
        client.connect(
            onConnected = {
                isConnecting = false
                val shouldNotifyRestore = pendingRestoreAfterConnect || userInitiatedRestore
                pendingRestoreAfterConnect = false
                _uiState.update { it.copy(isConnected = true) }

                val pendingAct = launchActivityAfterReady
                launchActivityAfterReady = null
                val readyActivity = pendingAct?.takeIf { !it.isFinishing && !it.isDestroyed }
                if (readyActivity != null) {
                    isPurchaseFlowActive = true
                }

                queryProductDetailsInternal(client)
                queryPurchasesInternal(client, userInitiatedRestore = shouldNotifyRestore)
                if (readyActivity != null) {
                    launchPurchaseFlowInternal(client, readyActivity)
                }
            },
            onConnectionFailed = { throwable ->
                isConnecting = false
                isPurchaseFlowActive = false
                pendingRestoreAfterConnect = false
                launchActivityAfterReady = null
                _uiState.update {
                    it.copy(
                        isConnected = false,
                        isBusy = false,
                        errorMessage = mapBazaarErrorFa(throwable),
                        statusMessage = null,
                    )
                }
            },
            onDisconnected = {
                isConnecting = false
                isPurchaseFlowActive = false
                pendingRestoreAfterConnect = false
                launchActivityAfterReady = null
                _uiState.update { it.copy(isConnected = false, isBusy = false) }
            },
        )
    }

    private fun queryProductDetailsInternal(client: BazaarSdkClient) {
        client.queryProductDetails(
            productId = configuredProductId,
            onSuccess = { details ->
                val match = details.firstOrNull { it.sku == configuredProductId }
                val keepBusy = isPurchaseFlowActive || launchActivityAfterReady != null
                if (match != null) {
                    _uiState.update {
                        it.copy(
                            isProductAvailable = true,
                            formattedPrice = match.price.takeIf { p -> p.isNotBlank() },
                            productTitle = match.title.takeIf { t -> t.isNotBlank() },
                            isBusy = if (keepBusy) it.isBusy else false,
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isProductAvailable = false,
                            isBusy = if (keepBusy) it.isBusy else false,
                        )
                    }
                }
            },
            onFailed = { _ ->
                val keepBusy = isPurchaseFlowActive || launchActivityAfterReady != null
                _uiState.update {
                    it.copy(
                        isProductAvailable = false,
                        isBusy = if (keepBusy) it.isBusy else false,
                    )
                }
            },
        )
    }

    private fun launchPurchaseFlowInternal(
        client: BazaarSdkClient,
        activity: Activity,
    ) {
        val developerPayload = "karban_${UUID.randomUUID()}"
        isPurchaseFlowActive = true
        _uiState.update { it.copy(isBusy = true, errorMessage = null) }
        client.launchPurchase(
            activity = activity,
            productId = configuredProductId,
            payload = developerPayload,
            onFlowBegan = {
                _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            },
            onFailedToBeginFlow = { throwable ->
                isPurchaseFlowActive = false
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = mapBazaarErrorFa(throwable),
                        statusMessage = null,
                    )
                }
            },
            onPurchaseSucceed = { record ->
                isPurchaseFlowActive = false
                processPurchases(listOf(record), userInitiatedRestore = false)
            },
            onPurchaseCanceled = {
                isPurchaseFlowActive = false
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        isPending = false,
                        statusMessage = "فرآیند خرید توسط شما لغو شد.",
                        errorMessage = null,
                    )
                }
            },
            onPurchaseFailed = { throwable ->
                isPurchaseFlowActive = false
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = mapBazaarErrorFa(throwable),
                        statusMessage = null,
                    )
                }
            },
        )
    }

    private fun queryPurchasesInternal(
        client: BazaarSdkClient,
        userInitiatedRestore: Boolean,
    ) {
        client.queryPurchasedProducts(
            onSuccess = { purchases ->
                val evaluations = purchases.map { record ->
                    record to BazaarPurchaseEvaluator.evaluatePurchase(
                        expectedProductId = configuredProductId,
                        rsaPublicKey = normalizedRsaPublicKey,
                        record = record,
                    )
                }
                val hasActiveVerifiedMatch = evaluations.any { (_, eval) ->
                    eval is BazaarPurchaseEvaluation.Verified
                }
                val keepBusy = isPurchaseFlowActive || launchActivityAfterReady != null

                if (purchases.isNotEmpty()) {
                    processPurchases(purchases, userInitiatedRestore = userInitiatedRestore)
                } else {
                    _uiState.update {
                        it.copy(
                            isBusy = if (keepBusy) it.isBusy else false,
                            isPending = false,
                            statusMessage = if (userInitiatedRestore) {
                                "خرید فعالی برای این حساب کافه‌بازار یافت نشد."
                            } else {
                                it.statusMessage
                            },
                            errorMessage = null,
                        )
                    }
                }

                if (BazaarPurchaseEvaluator.shouldRevokeBazaarEntitlement(
                        querySucceeded = true,
                        isConfigured = isConfigured,
                        currentEntitlement = getCurrentEntitlement(),
                        hasActiveBazaarMatch = hasActiveVerifiedMatch,
                    )
                ) {
                    scope.launch { onBazaarEntitlementRevoked() }
                }
            },
            onFailed = { throwable ->
                val keepBusy = isPurchaseFlowActive || launchActivityAfterReady != null
                _uiState.update {
                    it.copy(
                        isBusy = if (keepBusy) it.isBusy else false,
                        errorMessage = if (userInitiatedRestore) {
                            mapBazaarErrorFa(throwable)
                        } else {
                            it.errorMessage
                        },
                    )
                }
            },
        )
    }

    private fun processPurchases(
        purchases: List<BazaarPurchaseRecord>,
        userInitiatedRestore: Boolean,
    ) {
        var foundVerifiedOrPending = false
        var sawFailedVerification = false

        for (record in purchases) {
            when (
                val eval = BazaarPurchaseEvaluator.evaluatePurchase(
                    expectedProductId = configuredProductId,
                    rsaPublicKey = normalizedRsaPublicKey,
                    record = record,
                )
            ) {
                is BazaarPurchaseEvaluation.Verified -> {
                    foundVerifiedOrPending = true
                    scope.launch {
                        onVerifiedEntitlement(eval.entitlement)
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                isPending = false,
                                statusMessage = if (userInitiatedRestore) {
                                    "خرید قبلی شما در کافه‌بازار بازیابی و نسخه حرفه‌ای فعال شد."
                                } else {
                                    "خرید تایید و نسخه حرفه‌ای به‌صورت دائمی فعال شد."
                                },
                                errorMessage = null,
                            )
                        }
                    }
                    return
                }
                is BazaarPurchaseEvaluation.Pending -> {
                    foundVerifiedOrPending = true
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            isPending = true,
                            statusMessage = "خرید شما در وضعیت در حال بررسی (Pending) کافه‌بازار است و پس از تایید نهایی فعال خواهد شد.",
                            errorMessage = null,
                        )
                    }
                }
                is BazaarPurchaseEvaluation.Canceled -> {
                    foundVerifiedOrPending = true
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            isPending = false,
                            statusMessage = "فرآیند خرید توسط شما لغو شد.",
                            errorMessage = null,
                        )
                    }
                }
                is BazaarPurchaseEvaluation.FailedVerification -> {
                    sawFailedVerification = true
                }
                is BazaarPurchaseEvaluation.WrongProductOrIgnored -> Unit
            }
        }

        if (!foundVerifiedOrPending) {
            if (sawFailedVerification) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        isPending = false,
                        errorMessage = "اعتبارسنجی امضای خرید کافه‌بازار ناموفق بود. نسخه حرفه‌ای فعال نشد.",
                        statusMessage = null,
                    )
                }
            } else if (userInitiatedRestore) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = "خرید فعالی برای این محصول در حساب کافه‌بازار ثبت نشده است.",
                        errorMessage = null,
                    )
                }
            } else {
                _uiState.update { it.copy(isBusy = false) }
            }
        }
    }

    private fun mapBazaarErrorFa(throwable: Throwable): String = when (throwable) {
        is BazaarNotFoundException ->
            "برنامه کافه‌بازار روی این دستگاه نصب نیست."
        is BazaarNotSupportedException ->
            "نسخه کافه‌بازار نصب‌شده روی این دستگاه از پرداخت درون‌برنامه‌ای پشتیبانی نمی‌کند."
        is DisconnectException ->
            "ارتباط با سرویس پرداخت کافه‌بازار قطع شد. لطفاً دوباره تلاش کنید."
        is PurchaseHijackedException ->
            "اعتبارسنجی امنیتی تراکنش کافه‌بازار ناموفق بود."
        is ResultNotOkayException ->
            "پاسخ نامعتبر از سرویس پرداخت کافه‌بازار دریافت شد."
        else ->
            "خطا در برقراری ارتباط با پرداخت کافه‌بازار: ${throwable.message ?: "خطای نامشخص"}"
    }
}
