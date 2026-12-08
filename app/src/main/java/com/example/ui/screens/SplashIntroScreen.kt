package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.SemanticColors
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SplashIntroScreen(
    autoAdvanceOnFirstLaunch: Boolean,
    onContinue: () -> Unit,
) {
    var appeared by remember { mutableStateOf(false) }

    LaunchedEffect(autoAdvanceOnFirstLaunch) {
        delay(40)
        appeared = true
        if (autoAdvanceOnFirstLaunch) {
            delay(3200)
            onContinue()
        }
    }

    val logoScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.78f,
        animationSpec = tween(700),
        label = "splash_logo_scale",
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(700),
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
            .padding(24.dp),
    ) {
        Column(
            modifier = Modifier.widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(124.dp)
                    .scale(logoScale)
                    .alpha(contentAlpha)
                    .clip(RoundedCornerShape(32.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(14.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.karban_logo),
                    contentDescription = "لوگوی کاربان",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(22.dp)),
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Canvas(
                modifier = Modifier
                    .size(88.dp)
                    .alpha(contentAlpha),
            ) {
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
                    style = Stroke(width = 2.5.dp.toPx()),
                )

                for (i in 0 until 12) {
                    val rad = ((i * 30 - 90) * PI / 180.0).toFloat()
                    val outer = radius * 0.90f
                    val inner = if (i % 3 == 0) radius * 0.74f else radius * 0.82f
                    drawLine(
                        color = if (i % 3 == 0) Color.White.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.45f),
                        start = Offset(center.x + cos(rad) * inner, center.y + sin(rad) * inner),
                        end = Offset(center.x + cos(rad) * outer, center.y + sin(rad) * outer),
                        strokeWidth = if (i % 3 == 0) 2.dp.toPx() else 1.2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }

                val hRad = ((hourAngle - 90f) * PI / 180.0).toFloat()
                drawLine(
                    color = Color.White,
                    start = center,
                    end = Offset(
                        center.x + cos(hRad) * (radius * 0.48f),
                        center.y + sin(hRad) * (radius * 0.48f),
                    ),
                    strokeWidth = 3.5.dp.toPx(),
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
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )

                drawCircle(color = Color.White, radius = 3.5.dp.toPx(), center = center)
            }

            Spacer(modifier = Modifier.height(24.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(contentAlpha),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "کاربان",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )

                Text(
                    text = "دستیار شخصی مدیریت حضور، ساعات کاری، تقویم شمسی و اوقات شرعی",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                )

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.1f))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "کاملاً آفلاین و خصوصی روی دستگاه شما",
                        style = MaterialTheme.typography.labelMedium,
                        color = SemanticColors.SplashAccent,
                    )
                }

                Text(
                    text = "سازنده: جابر وجدانی",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.75f),
                )

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = onContinue,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SemanticColors.SplashButton,
                        contentColor = SemanticColors.SplashStart,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("splash_continue_button"),
                ) {
                    Text(
                        text = "ورود به کاربان",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
