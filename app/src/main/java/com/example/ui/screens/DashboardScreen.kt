package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.BeachAccess
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.calculation.WorkCalculator
import com.example.domain.jalali.IranianHolidaysCatalog
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.PrayerKey
import com.example.ui.DashboardUiState
import com.example.ui.components.AttendanceRecordCard
import com.example.ui.components.ChartBarEntry
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.ProBadgeChip
import com.example.ui.components.ProFeatureLockedCard
import com.example.ui.components.WorkTrendBarChart
import com.example.ui.theme.karbanAppearance
import com.example.ui.theme.karbanColors

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    isProUnlocked: Boolean,
    onQuickAddAttendance: (JalaliDate) -> Unit,
    onQuickAddLeave: (JalaliDate) -> Unit,
    onEditRecord: (AttendanceRecord) -> Unit,
    onDeleteRecord: (Long) -> Unit,
    onEnableDemoMode: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenPrayerTimes: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenProUpgrade: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDeleteRecord by remember { mutableStateOf<AttendanceRecord?>(null) }

    pendingDeleteRecord?.let { target ->
        ConfirmActionDialog(
            title = "حذف رکورد",
            message = "آیا از حذف ثبت تاریخ ${target.date.format(uiState.settings.dateFormat)} مطمئن هستید؟ این عملیات قابل بازگشت نیست.",
            onConfirm = {
                onDeleteRecord(target.id)
                pendingDeleteRecord = null
            },
            onDismiss = { pendingDeleteRecord = null }
        )
    }

    val colors = MaterialTheme.karbanColors
    val appearance = MaterialTheme.karbanAppearance
    val summary = uiState.currentMonthSummary
    val monthTitle = "${JalaliDate.MONTH_NAMES[uiState.today.month - 1]} ${PersianFormatters.toPersianDigits(uiState.today.year)}"
    val todayHolidayInfo = remember(uiState.today) {
        IranianHolidaysCatalog.evaluateDay(uiState.today, customHolidayTitle = null)
    }
    val weeklyBreakdown = remember(summary.records, uiState.today, uiState.settings) {
        WorkCalculator.summarizeWeeklyForMonth(
            year = uiState.today.year,
            month = uiState.today.month,
            records = summary.records,
            settings = uiState.settings
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(if (appearance.compactCards) 12.dp else 16.dp)
    ) {
        // Hero Card (Theme-adaptive gradient)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(appearance.cardCornerDp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                colors.heroGradientStart,
                                colors.heroGradientMid,
                                colors.heroGradientEnd
                            )
                        )
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "کاربان",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                if (isProUnlocked) {
                                    ProBadgeChip(label = "حرفه‌ای")
                                }
                            }
                            Text(
                                text = "مدیریت شخصی حضور و ساعات کاری",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                        if (uiState.settings.isDemoModeEnabled) {
                            Surface(
                                color = Color.White.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "حالت آزمایشی",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        } else if (!isProUnlocked) {
                            Surface(
                                color = colors.proGoldContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onOpenProUpgrade)
                                    .testTag("hero_pro_upgrade_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.WorkspacePremium,
                                        contentDescription = null,
                                        tint = colors.proGold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "نسخه حرفه‌ای",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.proGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        color = Color.White.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CalendarToday,
                                        contentDescription = "تاریخ امروز",
                                        tint = Color.White.copy(alpha = 0.9f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "امروز",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.75f)
                                        )
                                        Text(
                                            text = uiState.today.format(uiState.settings.dateFormat),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = onOpenCalendar,
                                    colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                                    modifier = Modifier.testTag("hero_open_calendar_button")
                                ) {
                                    Text("تقویم")
                                }
                            }
                            if (todayHolidayInfo.occasions.isNotEmpty()) {
                                Text(
                                    text = todayHolidayInfo.occasions.joinToString(" • ") { it.title },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onQuickAddAttendance(uiState.today) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            shape = RoundedCornerShape(appearance.buttonCornerDp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("quick_add_attendance_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AddCircleOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "ثبت حضور امروز",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }

                        OutlinedButton(
                            onClick = { onQuickAddLeave(uiState.today) },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                Color.White.copy(alpha = 0.45f)
                            ),
                            shape = RoundedCornerShape(appearance.buttonCornerDp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("quick_add_leave_button")
                        ) {
                            Text(
                                text = "مرخصی / غیبت",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Pro Analytical Dashboard Card or Locked Teaser
        item {
            if (isProUnlocked) {
                ProDashboardAnalyticsCard(
                    summary = summary,
                    weeklyBreakdown = weeklyBreakdown,
                    dailyRequiredMinutes = uiState.settings.dailyRequiredMinutes,
                    onOpenReports = onOpenReports
                )
            } else {
                ProFeatureLockedCard(
                    title = "داشبورد تحلیلی و آمار هفتگی",
                    description = "مشاهده روند هفتگی، شاخص بهره‌وری و تحلیل جامع حضور با ارتقا به نسخه حرفه‌ای",
                    onUpgradeClick = onOpenProUpgrade,
                    modifier = Modifier.testTag("dashboard_pro_locked_card")
                )
            }
        }

        // Today's Prayer Times Compact Card
        uiState.todayPrayerTimes?.let { prayer ->
            item {
                Card(
                    shape = RoundedCornerShape(appearance.cardCornerDp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(appearance.cardCornerDp))
                        .clickable(onClick = onOpenPrayerTimes)
                        .testTag("dashboard_prayer_card")
                ) {
                    Column(
                        modifier = Modifier.padding(appearance.cardPaddingDp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Mosque,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "اوقات شرعی امروز — ${prayer.cityName}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "روش: ${prayer.method.titleFa}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = "تنظیمات",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            PrayerKey.entries.forEach { key ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = key.titleFa.replace("اذان ", "").replace(" آفتاب", ""),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = PersianFormatters.formatTimeOfDay(prayer.minutesFor(key)),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Monthly KPI section header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "خلاصه عملکرد $monthTitle",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${PersianFormatters.toPersianDigits(summary.attendanceDays)} روز حضور",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Responsive KPI Grid (includes Free Lateness metric)
        item {
            val kpis = listOf(
                KpiItem(
                    title = "مجموع کارکرد ماه",
                    value = PersianFormatters.formatDurationCompact(summary.totalWorkMinutes),
                    subtitle = PersianFormatters.formatDurationWords(summary.totalWorkMinutes),
                    icon = Icons.Outlined.Schedule,
                    accent = colors.chartWork
                ),
                KpiItem(
                    title = "اضافه‌کاری",
                    value = PersianFormatters.formatDurationCompact(summary.totalOvertimeMinutes),
                    subtitle = PersianFormatters.formatDurationWords(summary.totalOvertimeMinutes),
                    icon = Icons.Outlined.TrendingUp,
                    accent = colors.chartOvertime
                ),
                KpiItem(
                    title = "کسری کار",
                    value = PersianFormatters.formatDurationCompact(summary.totalShortageMinutes),
                    subtitle = PersianFormatters.formatDurationWords(summary.totalShortageMinutes),
                    icon = Icons.Outlined.HourglassBottom,
                    accent = colors.chartShortage
                ),
                KpiItem(
                    title = "تاخیر ورود",
                    value = PersianFormatters.formatDurationCompact(summary.totalLatenessMinutes),
                    subtitle = "شروع استاندارد ${PersianFormatters.formatTimeOfDay(uiState.settings.expectedStartMinutes)}",
                    icon = Icons.Outlined.AccessTime,
                    accent = colors.chartLateness
                ),
                KpiItem(
                    title = "روزهای غیبت",
                    value = "${PersianFormatters.toPersianDigits(summary.totalAbsenceDays)} روز",
                    subtitle = "${PersianFormatters.toPersianDigits(summary.authorizedAbsenceDays)} موجه • ${PersianFormatters.toPersianDigits(summary.unauthorizedAbsenceDays)} غیرموجه",
                    icon = Icons.Outlined.EventBusy,
                    accent = colors.chartAbsence
                ),
                KpiItem(
                    title = "مانده مرخصی سالانه",
                    value = "${PersianFormatters.formatDecimalDays(uiState.remainingAnnualLeaveDays)} روز",
                    subtitle = "از سقف ${PersianFormatters.toPersianDigits(uiState.settings.annualLeaveQuotaDays)} روز",
                    icon = Icons.Outlined.BeachAccess,
                    accent = colors.chartLeave
                ),
                KpiItem(
                    title = "حضور و ماموریت",
                    value = "${PersianFormatters.toPersianDigits(summary.attendanceDays)} روز",
                    subtitle = "ماموریت: ${PersianFormatters.toPersianDigits(summary.businessTripDays)} روز",
                    icon = Icons.Outlined.EventAvailable,
                    accent = colors.chartMission
                )
            )

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = if (maxWidth >= 560.dp) 3 else 2
                val rows = kpis.chunked(columns)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { item ->
                                DashboardKpiCard(
                                    item = item,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(columns - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Empty State or Recent Records
        if (uiState.totalRecordCount == 0) {
            item {
                Card(
                    shape = RoundedCornerShape(appearance.cardCornerDp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircleOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Text(
                            text = "هنوز ترددی ثبت نشده است",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "برای شروع می‌توانید حضور امروز را ثبت کنید یا برای بررسی امکانات، داده‌های آزمایشی را فعال نمایید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Button(
                                onClick = { onQuickAddAttendance(uiState.today) },
                                shape = RoundedCornerShape(appearance.buttonCornerDp),
                                modifier = Modifier.testTag("empty_add_first_button")
                            ) {
                                Text("ثبت اولین تردد")
                            }
                            OutlinedButton(
                                onClick = onEnableDemoMode,
                                shape = RoundedCornerShape(appearance.buttonCornerDp),
                                modifier = Modifier.testTag("enable_demo_mode_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Science,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("داده‌های آزمایشی")
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Text(
                    text = "ثبت‌های اخیر این ماه",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            val recent = summary.records.sortedWith(
                compareByDescending<AttendanceRecord> { it.date }.thenByDescending { it.id }
            ).take(10)
            if (recent.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(appearance.cardCornerDp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "در ماه جاری هنوز موردی ثبت نشده است.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(recent, key = { it.id }) { record ->
                    AttendanceRecordCard(
                        record = record,
                        dateFormat = uiState.settings.dateFormat,
                        onEdit = { onEditRecord(record) },
                        onDeleteRequest = { pendingDeleteRecord = record }
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun ProDashboardAnalyticsCard(
    summary: com.example.domain.model.MonthlyReportSummary,
    weeklyBreakdown: List<com.example.domain.model.PeriodStatsSummary>,
    dailyRequiredMinutes: Int,
    onOpenReports: () -> Unit
) {
    val colors = MaterialTheme.karbanColors
    val appearance = MaterialTheme.karbanAppearance
    val avgDailyMins = if (summary.attendanceDays > 0) summary.totalWorkMinutes / summary.attendanceDays else 0
    val targetRatio = if (dailyRequiredMinutes > 0) {
        (avgDailyMins.toFloat() / dailyRequiredMinutes).coerceIn(0f, 1.3f)
    } else 0f

    Card(
        shape = RoundedCornerShape(appearance.cardCornerDp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pro_dashboard_analytics_card")
    ) {
        Column(
            modifier = Modifier.padding(appearance.cardPaddingDp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Analytics,
                        contentDescription = null,
                        tint = colors.chartOvertime
                    )
                    Text(
                        text = "داشبورد تحلیلی حرفه‌ای",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    ProBadgeChip(label = "Pro")
                }
                TextButton(onClick = onOpenReports) {
                    Text("گزارش کامل")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "میانگین کارکرد روزانه",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = PersianFormatters.formatDurationWords(avgDailyMins),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.chartWork
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "تحقق ساعت موظف",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${PersianFormatters.toPersianDigits((targetRatio * 100).toInt())}٪",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.chartOvertime
                    )
                }
            }

            LinearProgressIndicator(
                progress = { targetRatio.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = colors.chartWork,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            val entries = weeklyBreakdown.mapIndexed { idx, week ->
                ChartBarEntry(
                    label = "هفته ${idx + 1}",
                    primaryMinutes = week.totalWorkMinutes,
                    secondaryMinutes = week.totalOvertimeMinutes
                )
            }
            WorkTrendBarChart(
                entries = entries,
                primaryColor = colors.chartWork,
                secondaryColor = colors.chartOvertime,
                primaryLegend = "کارکرد هفتگی",
                secondaryLegend = "اضافه‌کاری"
            )
        }
    }
}

private data class KpiItem(
    val title: String,
    val value: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
private fun DashboardKpiCard(
    item: KpiItem,
    modifier: Modifier = Modifier
) {
    val appearance = MaterialTheme.karbanAppearance
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(appearance.cardCornerDp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(appearance.cardPaddingDp),
            verticalArrangement = Arrangement.spacedBy(if (appearance.compactCards) 5.dp else 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(item.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = item.accent,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            Text(
                text = item.value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
