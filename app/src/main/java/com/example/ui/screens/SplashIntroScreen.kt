package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.ui.theme.SemanticColors
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SplashIntroScreen(
    autoAdvanceOnFirstLaunch: Boolean = false,
    onContinue: () -> Unit,
) {
    // Keep autoAdvanceOnFirstLaunch parameter signature backward-compatible while never auto-dismissing
    // so users can always read the welcome and Pro preview explanation at their own pace.
    @Suppress("UNUSED_VARIABLE")
    val ignored = autoAdvanceOnFirstLaunch

    var appeared by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(30)
        appeared = true
    }

    val logoScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.85f,
        animationSpec = tween(550),
        label = "splash_logo_scale",
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(550),
        label = "splash_alpha",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "clock_hands")
    val minuteAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "minute_angle",
    )
    val hourAngle by infiniteTransition.animateFloat(
        initialValue = 300f,
        targetValue = 660f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 36000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "hour_angle",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        SemanticColors.SplashStart,
                        SemanticColors.SplashMid,
                        SemanticColors.SplashEnd,
                    )
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .alpha(contentAlpha),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header with Logo + Animated Time Badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(84.dp)
                        .scale(logoScale)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.White.copy(alpha = 0.12f))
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

                Canvas(modifier = Modifier.size(64.dp)) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension * 0.44f
                    drawCircle(
                        color = SemanticColors.SplashButton.copy(alpha = 0.16f),
                        radius = radius,
                        center = center,
                    )
                    drawCircle(
                        color = SemanticColors.SplashAccent,
                        radius = radius,
                        center = center,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                    val hRad = ((hourAngle - 90f) * PI / 180.0).toFloat()
                    drawLine(
                        color = Color.White,
                        start = center,
                        end = Offset(
                            center.x + cos(hRad) * (radius * 0.50f),
                            center.y + sin(hRad) * (radius * 0.50f),
                        ),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    val mRad = ((minuteAngle - 90f) * PI / 180.0).toFloat()
                    drawLine(
                        color = SemanticColors.SplashAccent,
                        start = center,
                        end = Offset(
                            center.x + cos(mRad) * (radius * 0.72f),
                            center.y + sin(mRad) * (radius * 0.72f),
                        ),
                        strokeWidth = 2.2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawCircle(color = Color.White, radius = 3.dp.toPx(), center = center)
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "کاربان",
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                Text(
                    text = "مدیریت هوشمند حضور و غیاب، ساعات کاری، گزارش‌های دقیق و تقویم رسمی",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.90f),
                    textAlign = TextAlign.Center,
                )
            }

            // Feature Overview Pills
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IntroFeaturePill(Icons.Filled.Schedule, "تردد و اضافه‌کاری")
                IntroFeaturePill(Icons.Filled.BarChart, "گزارش و نمودارها")
                IntroFeaturePill(Icons.Filled.CalendarMonth, "تقویم شمسی و تعطیلات")
                IntroFeaturePill(Icons.Filled.NotificationsActive, "اوقات شرعی و یادآور")
            }

            // Pro Promo Highlight Banner (compact, tasteful, non-deceptive)
            Surface(
                color = Color.White.copy(alpha = 0.11f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, SemanticColors.ProGold.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("splash_pro_promo_card"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(SemanticColors.ProGold.copy(alpha = 0.22f)),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WorkspacePremium,
                                contentDescription = null,
                                tint = Color(0xFFFCD34D),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (BuildConfig.KARBAN_PERSONAL_PRO) {
                                    "نسخه شخصی کاربان"
                                } else {
                                    "امکانات ویژه کاربان پرو"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFDE68A),
                            )
                            Text(
                                text = if (BuildConfig.KARBAN_PERSONAL_PRO) {
                                    "تمام امکانات پیشرفته و ابزارهای تحلیلی کاربان در این نسخه شخصی فعال هستند."
                                } else {
                                    "با فعال‌سازی نسخه حرفه‌ای به امکانات و بخش‌های پیشرفته برنامه دسترسی دارید."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.94f),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.22f))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = SemanticColors.SplashAccent,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(18.dp),
                        )
                        Text(
                            text = if (BuildConfig.KARBAN_PERSONAL_PRO) {
                                "گزارش‌های PDF فارسی، خروجی اکسل، نمودارهای تحلیلی پیشرفته، قفل امنیتی و شخصی‌سازی ظاهر به‌صورت دائمی در اختیار شماست."
                            } else {
                                "امکانات روزمره ثبت تردد، تقویم شمسی، اوقات شرعی و برآورد حقوق همیشه رایگان هستند و نسخه حرفه‌ای امکانات پیشرفته گزارش‌گیری، نمودارها، قفل و شخصی‌سازی را باز می‌کند."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.92f),
                            lineHeight = 20.sp,
                        )
                    }
                }
            }

            Text(
                text = "کاملاً خصوصی و آفلاین روی دستگاه شما • سازنده: جابر وجدانی",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.78f),
                textAlign = TextAlign.Center,
            )

            Button(
                onClick = onContinue,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SemanticColors.SplashButton,
                    contentColor = SemanticColors.SplashStart,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("splash_continue_button"),
            ) {
                Text(
                    text = "ادامه و ورود به کاربان",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun IntroFeaturePill(icon: ImageVector, label: String) {
    Surface(
        color = Color.White.copy(alpha = 0.12f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = SemanticColors.SplashAccent,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}
