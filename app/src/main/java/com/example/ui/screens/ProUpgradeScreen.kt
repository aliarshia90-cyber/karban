package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.billing.BillingStore
import com.example.billing.BillingUiState
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.ProAccessSource
import com.example.domain.model.ProAccessStatus
import com.example.domain.model.ProFeature
import com.example.ui.components.KarbanThemedCardSurface
import com.example.ui.components.karbanCardColor
import com.example.ui.theme.LocalKarbanAppearance
import com.example.ui.theme.LocalKarbanColors

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProUpgradeScreen(
    proStatus: ProAccessStatus,
    billingState: BillingUiState,
    onPurchaseClick: (Activity?) -> Unit,
    onRestoreClick: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val activity = context.findActivity()
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    val isPersonalBuild = proStatus.isPersonalBuild
    val isPurchased = proStatus.hasPurchasedPro
    val isDebugOverride = proStatus.accessSource == ProAccessSource.DEBUG_OVERRIDE
    val isAnyProActive = proStatus.isProAccessible
    val isBazaarStore = billingState.store == BillingStore.CAFE_BAZAAR
    val isPurchasedFromBazaar = proStatus.accessSource == ProAccessSource.BAZAAR_BILLING_PURCHASE
    val activeStoreName = if (isBazaarStore) "کافه‌بازار" else "Google Play"
    val purchasedStoreName = if (isPurchasedFromBazaar) "کافه‌بازار" else "Google Play"
    val containerBg = if (appearance.useGlassBackdrop) Color.Transparent else colors.background

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (appearance.useGlassBackdrop) {
                    Modifier.background(
                        Brush.verticalGradient(
                            colors = listOf(
                                colors.backdropGradientStart,
                                colors.backdropGradientMid,
                                colors.backdropGradientEnd,
                            ),
                        ),
                    )
                } else {
                    Modifier.background(colors.background)
                },
            ),
    ) {
        Scaffold(
            containerColor = containerBg,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = karbanCardColor(colors, appearance),
                        titleContentColor = colors.onSurface,
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("pro_upgrade_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "بازگشت",
                            )
                        }
                    },
                    title = {
                        Text(
                            text = if (isPersonalBuild) "امکانات نسخه شخصی" else "کاربان حرفه‌ای (Pro)",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    },
                )
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter,
            ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Hero Banner
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(appearance.cardCorner))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        colors.heroGradientStart,
                                        colors.heroGradientMid,
                                        colors.heroGradientEnd,
                                    ),
                                ),
                            )
                            .padding(20.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.16f)),
                                ) {
                                    Icon(
                                        imageVector = when {
                                            isPersonalBuild || isPurchased -> Icons.Filled.Verified
                                            else -> Icons.Filled.WorkspacePremium
                                        },
                                        contentDescription = null,
                                        tint = colors.proGold,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                                Column {
                                    Text(
                                        text = when {
                                            isPersonalBuild -> "نسخه شخصی با دسترسی دائمی فعال است"
                                            isPurchased -> "نسخه حرفه‌ای دائمی فعال است"
                                            isDebugOverride -> "حالت آزمایشی توسعه‌دهنده (Debug)"
                                            else -> "ارتقا به کاربان حرفه‌ای"
                                        },
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                    )
                                    Text(
                                        text = when {
                                            isPersonalBuild ->
                                                "تمامی ${PersianFormatters.toPersianDigits(ProFeature.entries.size)} قابلیت حرفه‌ای در این بیلد شخصی به‌صورت دائمی فعال هستند."
                                            isPurchased ->
                                                "تمامی ${PersianFormatters.toPersianDigits(ProFeature.entries.size)} قابلیت حرفه‌ای با مجوز $purchasedStoreName به‌صورت دائمی فعال هستند."
                                            isDebugOverride ->
                                                "دسترسی موقت صرفاً از طریق ابزار آزمایشی بیلد Debug فعال است."
                                            else ->
                                                if (isBazaarStore) {
                                                    "پرداخت یک‌باره و دائمی از طریق کافه‌بازار • بدون اشتراک ماهانه"
                                                } else {
                                                    "پرداخت یک‌باره و دائمی از طریق Google Play Billing • بدون اشتراک ماهانه"
                                                }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.88f),
                                    )
                                }
                            }

                            if (!isPersonalBuild && isPurchased && proStatus.entitlement.orderId.isNotBlank()) {
                                val orderLabel = if (isPurchasedFromBazaar) {
                                    "شناسه سفارش کافه‌بازار"
                                } else {
                                    "شناسه سفارش گوگل‌پلی"
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White.copy(alpha = 0.14f))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        text = "$orderLabel: ${proStatus.entitlement.orderId}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                    }
                }

                // Billing Actions & Config Status (hidden in PERSONAL build)
                if (!isPersonalBuild) {
                item {
                    KarbanThemedCardSurface(
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (!billingState.isConfigured) {
                                Surface(
                                    color = colors.secondaryContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Info,
                                            contentDescription = null,
                                            tint = colors.onSecondaryContainer,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = if (isBazaarStore) {
                                                "برای فعال‌سازی خرید واقعی کافه‌بازار، کلید عمومی RSA برنامه (KARBAN_BAZAAR_RSA_PUBLIC_KEY) باید در پیکربندی بیلد تنظیم شود."
                                            } else {
                                                "برای فعال‌سازی خرید واقعی Google Play، شناسه محصول دائمی (KARBAN_PLAY_PRO_PRODUCT_ID) باید در Google Play Console تعریف و در پیکربندی بیلد تنظیم شود."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSecondaryContainer,
                                        )
                                    }
                                }
                            }

                            if (billingState.isPending) {
                                Surface(
                                    color = colors.proGoldContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.HourglassTop,
                                            contentDescription = null,
                                            tint = colors.proGold,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = "تراکنش در وضعیت انتظار تایید (Pending) است؛ نسخه حرفه‌ای تنها پس از تایید نهایی $activeStoreName فعال می‌شود.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurface,
                                        )
                                    }
                                }
                            }

                            billingState.statusMessage?.let { statusMsg ->
                                Surface(
                                    color = colors.secondaryContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = statusMsg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSecondaryContainer,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }
                            }

                            billingState.errorMessage?.let { errMsg ->
                                Surface(
                                    color = colors.errorContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = errMsg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onErrorContainer,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }
                            }

                            if (!isPurchased) {
                                val priceSuffix = billingState.formattedPrice
                                    ?.takeIf { it.isNotBlank() }
                                    ?.let { " ($it)" }
                                    ?: ""
                                Button(
                                    onClick = { onPurchaseClick(activity) },
                                    enabled = !billingState.isBusy,
                                    shape = RoundedCornerShape(appearance.buttonCorner),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.proGold,
                                        contentColor = Color.White,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("pro_purchase_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ShoppingBag,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (billingState.isBusy) {
                                            "در حال ارتباط با $activeStoreName..."
                                        } else {
                                            "خرید دائمی از $activeStoreName$priceSuffix"
                                        },
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = onRestoreClick,
                                enabled = !billingState.isBusy,
                                shape = RoundedCornerShape(appearance.buttonCorner),
                                border = BorderStroke(1.dp, colors.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 46.dp)
                                    .testTag("pro_restore_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isBazaarStore) {
                                        "بررسی و بازیابی خرید کافه‌بازار"
                                    } else {
                                        "بررسی و بازیابی خرید گوگل‌پلی"
                                    },
                                    color = colors.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
                }

                item {
                    Text(
                        text = if (isPersonalBuild) {
                            "امکانات فعال نسخه شخصی (${ProFeature.entries.size} قابلیت کامل)"
                        } else {
                            "امکانات نسخه حرفه‌ای (${ProFeature.entries.size} قابلیت کامل)"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }

                items(ProFeature.entries, key = { it.name }) { item ->
                    KarbanThemedCardSurface(
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = if (isAnyProActive) {
                                    Icons.Filled.CheckCircle
                                } else {
                                    Icons.Filled.WorkspacePremium
                                },
                                contentDescription = null,
                                tint = if (isAnyProActive) colors.chartWork else colors.proGold,
                                modifier = Modifier.size(22.dp),
                            )
                            Column {
                                Text(
                                    text = item.titleFa,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurface,
                                )
                                Text(
                                    text = item.descriptionFa,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }
}
