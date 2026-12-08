package com.example.ui.screens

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.billing.BazaarBillingUiState
import com.example.domain.model.ProEntitlement
import com.example.domain.model.ProFeature
import com.example.ui.theme.LocalKarbanAppearance
import com.example.ui.theme.LocalKarbanColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProUpgradeScreen(
    entitlement: ProEntitlement,
    isProUnlocked: Boolean,
    billingState: BazaarBillingUiState,
    onPurchaseClick: () -> Unit,
    onRestoreClick: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.surface,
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
                        text = "کاربان حرفه‌ای (Pro)",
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
                                        imageVector = if (isProUnlocked) {
                                            Icons.Filled.Verified
                                        } else {
                                            Icons.Filled.WorkspacePremium
                                        },
                                        contentDescription = null,
                                        tint = colors.proGold,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                                Column {
                                    Text(
                                        text = if (isProUnlocked) "نسخه حرفه‌ای فعال است" else "ارتقا به کاربان حرفه‌ای",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                    )
                                    Text(
                                        text = if (isProUnlocked) {
                                            "تمامی ۱۳ قابلیت حرفه‌ای به‌صورت دائمی برای شما باز هستند."
                                        } else {
                                            "پرداخت یک‌باره و دائمی از طریق کافه‌بازار • بدون اشتراک ماهانه"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                    )
                                }
                            }

                            if (isProUnlocked && entitlement.orderId.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White.copy(alpha = 0.14f))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        text = "شناسه سفارش: ${entitlement.orderId}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                    }
                }

                // Billing Actions & Config Status
                item {
                    Surface(
                        color = colors.surface,
                        shape = RoundedCornerShape(appearance.cardCorner),
                        border = BorderStroke(1.dp, colors.outlineVariant),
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
                                            text = "درگاه پرداخت درون‌برنامه‌ای کافه‌بازار (Poolakey) در این نسخه نیازمند پیکربندی کلید RSA فروشنده و شناسه محصول است.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSecondaryContainer,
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

                            if (!isProUnlocked) {
                                Button(
                                    onClick = onPurchaseClick,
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
                                    Text("خرید دائمی از کافه‌بازار", fontWeight = FontWeight.Bold)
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
                                    text = "بررسی و بازیابی خرید قبلی",
                                    color = colors.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "امکانات نسخه حرفه‌ای (۱۳ قابلیت کامل)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }

                items(ProFeature.entries, key = { it.name }) { item ->
                    Surface(
                        color = colors.surface,
                        shape = RoundedCornerShape(appearance.cardCorner),
                        border = BorderStroke(1.dp, colors.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = if (isProUnlocked) {
                                    Icons.Filled.CheckCircle
                                } else {
                                    Icons.Filled.WorkspacePremium
                                },
                                contentDescription = null,
                                tint = if (isProUnlocked) colors.chartWork else colors.proGold,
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
