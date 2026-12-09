package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.APP_VERSION_NAME
import com.example.ui.components.KarbanThemedCardSurface
import com.example.ui.components.karbanCardColor
import com.example.ui.theme.LocalKarbanAppearance
import com.example.ui.theme.LocalKarbanColors
import com.example.ui.theme.SemanticColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    onReplayIntro: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    val context = LocalContext.current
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
                            modifier = Modifier.testTag("about_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "بازگشت",
                            )
                        }
                    },
                    title = {
                        Text(
                            text = "درباره کاربان",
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
                    // Hero Card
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
                                .padding(24.dp),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(92.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(Color.White.copy(alpha = 0.16f))
                                        .padding(10.dp),
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.karban_logo),
                                        contentDescription = "لوگوی کاربان",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(16.dp)),
                                    )
                                }

                                Text(
                                    text = "کاربان (Karban)",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White.copy(alpha = 0.16f))
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                ) {
                                    Text(
                                        text = "نسخه ${PersianFormatters.toPersianDigits(APP_VERSION_NAME)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                    )
                                }

                                Text(
                                    text = "ردیاب شخصی حضور و غیاب، محاسبه ساعات کاری، تقویم رسمی جلالی و اوقات شرعی با ذخیره‌سازی کاملاً آفلاین و امن روی دستگاه.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.9f),
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }

                    // Developer Info Card
                    item {
                        KarbanThemedCardSurface(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Text(
                                    text = "اطلاعات توسعه‌دهنده و ارتباط",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.primary,
                                )

                                AboutInfoRow(
                                    icon = Icons.Filled.Person,
                                    label = "توسعه‌دهنده",
                                    value = "جابر وجدانی (Jaber Vojdani)",
                                )
                                AboutInfoRow(
                                    icon = Icons.Filled.AlternateEmail,
                                    label = "ایمیل پشتیبانی",
                                    value = "aliarshia90@gmail.com",
                                )
                                AboutInfoRow(
                                    icon = Icons.Filled.PhotoCamera,
                                    label = "اینستاگرام",
                                    value = "@jaber.vojdanie",
                                )
                                AboutInfoRow(
                                    icon = Icons.Filled.VerifiedUser,
                                    label = "حریم خصوصی",
                                    value = "۱۰۰٪ آفلاین — بدون نیاز به اینترنت و ثبت‌نام",
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = {
                                            val intent = Intent(Intent.ACTION_SENDTO).apply {
                                                data = Uri.parse(
                                                    "mailto:aliarshia90@gmail.com?subject=${
                                                        Uri.encode("پیشنهاد / پشتیبانی اپلیکیشن کاربان")
                                                    }",
                                                )
                                            }
                                            runCatching { context.startActivity(intent) }
                                        },
                                        shape = RoundedCornerShape(appearance.buttonCorner),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.primary,
                                            contentColor = colors.onPrimary,
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("about_email_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Email,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("ارسال ایمیل به توسعه‌دهنده", fontWeight = FontWeight.Bold)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val intent = Intent(
                                                Intent.ACTION_VIEW,
                                                Uri.parse("https://www.instagram.com/jaber.vojdanie/"),
                                            )
                                            runCatching { context.startActivity(intent) }
                                        },
                                        shape = RoundedCornerShape(appearance.buttonCorner),
                                        border = BorderStroke(1.dp, colors.outline),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("about_instagram_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PhotoCamera,
                                            contentDescription = null,
                                            tint = colors.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "مشاهده صفحه اینستاگرام (@jaber.vojdanie)",
                                            color = colors.primary,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        OutlinedButton(
                            onClick = onReplayIntro,
                            shape = RoundedCornerShape(appearance.buttonCorner),
                            border = BorderStroke(1.dp, colors.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("about_replay_intro_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayCircle,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "نمایش مجدد انیمیشن معرفی برنامه",
                                color = colors.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutInfoRow(
    icon: ImageVector,
    label: String,
    value: String,
) {
    val colors = LocalKarbanColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.secondary,
            modifier = Modifier.size(20.dp),
        )
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
        }
    }
}
