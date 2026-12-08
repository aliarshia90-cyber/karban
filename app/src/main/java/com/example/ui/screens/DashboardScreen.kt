package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.export.totalAbsenceDays
import com.example.domain.calculation.WorkCalculator
import com.example.domain.jalali.IranianHolidaysCatalog
import com.example.domain.jalali.JALALI_MONTH_NAMES
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.CardCollapseIds
import com.example.domain.model.PrayerKey
import com.example.domain.model.ProAccessSource
import com.example.domain.model.ProAccessStatus
import com.example.ui.components.AttendanceRecordCard
import com.example.ui.components.ChartBarEntry
import com.example.ui.components.CollapsibleSectionCard
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.InAppUpdateBanner
import com.example.ui.components.OneTimeProPreviewBanner
import com.example.ui.components.ProBadgeChip
import com.example.ui.components.ProFeatureLockedCard
import com.example.ui.components.WorkTrendBarChart
import com.example.ui.state.DashboardUiState
import com.example.ui.theme.LocalKarbanAppearance
import com.example.ui.theme.LocalKarbanColors
import com.example.update.RemoteUpdateInfo
import kotlin.math.roundToInt

private data class DashboardKpiItem(
    val title: String,
    val value: String,
    val subtitle: String,
    val accent: Color,
    val icon: ImageVector,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    proStatus: ProAccessStatus,
    collapsedCards: Set<String>,
    availableUpdate: RemoteUpdateInfo? = null,
    onUpdateBazaarClick: () -> Unit = {},
    onDismissUpdateBanner: () -> Unit = {},
    onToggleCardCollapsed: (String) -> Unit,
    onQuickAddAttendance: (JalaliDate) -> Unit,
    onQuickAddLeave: (JalaliDate) -> Unit,
    onEditRecord: (AttendanceRecord) -> Unit,
    onDeleteRecord: (Long) -> Unit,
    onEnableDemoMode: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenPrayerTimes: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenProUpgrade: () -> Unit,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    val isProUnlocked = proStatus.isProAccessible
    var pendingDelete by remember { mutableStateOf<AttendanceRecord?>(null) }

    val summary = uiState.currentMonthSummary
    val monthTitle = "${JALALI_MONTH_NAMES[uiState.today.month - 1]} ${PersianFormatters.toPersianDigits(uiState.today.year)}"

    val todayHolidayInfo = remember(uiState.today) {
        IranianHolidaysCatalog.evaluateDay(uiState.today, null)
    }

    val weeklyBreakdown = remember(summary.records, uiState.today.year, uiState.today.month, uiState.settings) {
        WorkCalculator.summarizeWeeklyForMonth(
            uiState.today.year,
            uiState.today.month,
            summary.records,
            uiState.settings,
        )
    }

    val recentRecords = remember(summary.records) {
        summary.records
            .sortedWith(compareByDescending<AttendanceRecord> { it.date }.thenByDescending { it.id })
            .take(10)
    }

    val kpis = listOf(
        DashboardKpiItem(
            title = "مجموع کارکرد ماه",
            value = PersianFormatters.formatDurationCompact(summary.totalWorkMinutes),
            subtitle = PersianFormatters.formatDurationWords(summary.totalWorkMinutes),
            accent = colors.chartWork,
            icon = Icons.Filled.Work,
        ),
        DashboardKpiItem(
            title = "اضافه‌کاری",
            value = PersianFormatters.formatDurationCompact(summary.totalOvertimeMinutes),
            subtitle = PersianFormatters.formatDurationWords(summary.totalOvertimeMinutes),
            accent = colors.chartOvertime,
            icon = Icons.Filled.TrendingUp,
        ),
        DashboardKpiItem(
            title = "کسری کار",
            value = PersianFormatters.formatDurationCompact(summary.totalShortageMinutes),
            subtitle = PersianFormatters.formatDurationWords(summary.totalShortageMinutes),
            accent = colors.chartShortage,
            icon = Icons.Filled.HourglassBottom,
        ),
        DashboardKpiItem(
            title = "تاخیر ورود",
            value = PersianFormatters.formatDurationCompact(summary.totalLatenessMinutes),
            subtitle = "شروع استاندارد ${PersianFormatters.formatTimeOfDay(uiState.settings.expectedStartMinutes)}",
            accent = colors.chartLateness,
            icon = Icons.Filled.Schedule,
        ),
        DashboardKpiItem(
            title = "روزهای غیبت",
            value = "${PersianFormatters.toPersianDigits(summary.totalAbsenceDays())} روز",
            subtitle = "${PersianFormatters.toPersianDigits(summary.authorizedAbsenceDays)} موجه • ${PersianFormatters.toPersianDigits(summary.unauthorizedAbsenceDays)} غیرموجه",
            accent = colors.chartAbsence,
            icon = Icons.Filled.EventBusy,
        ),
        DashboardKpiItem(
            title = "مانده مرخصی سالانه",
            value = "${PersianFormatters.formatDecimalDays(uiState.remainingAnnualLeaveDays.toDouble())} روز",
            subtitle = "از سقف ${PersianFormatters.toPersianDigits(uiState.settings.annualLeaveQuotaDays)} روز",
            accent = colors.chartLeave,
            icon = Icons.Filled.BeachAccess,
        ),
        DashboardKpiItem(
            title = "حضور و ماموریت",
            value = "${PersianFormatters.toPersianDigits(summary.attendanceDays)} روز",
            subtitle = "ماموریت: ${PersianFormatters.toPersianDigits(summary.businessTripDays)} روز",
            accent = colors.chartMission,
            icon = Icons.Filled.EventAvailable,
        ),
    )

    val avgDailyMins = if (summary.attendanceDays > 0) summary.totalWorkMinutes / summary.attendanceDays else 0
    val targetRatio = if (uiState.settings.dailyRequiredMinutes > 0) {
        (avgDailyMins.toFloat() / uiState.settings.dailyRequiredMinutes.toFloat()).coerceIn(0f, 1.3f)
    } else 0f

    val deleteCandidate = pendingDelete
    if (deleteCandidate != null) {
        ConfirmActionDialog(
            title = "حذف رکورد",
            message = "آیا از حذف ثبت تاریخ ${deleteCandidate.date.format(uiState.settings.dateFormat)} مطمئن هستید؟ این عملیات قابل بازگشت نیست.",
            onConfirm = {
                onDeleteRecord(deleteCandidate.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }

    val itemSpacing = if (appearance.compactCards) 12.dp else 16.dp

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(itemSpacing),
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
                            )
                        )
                    )
                    .padding(20.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "کاربان",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                                if (isProUnlocked) {
                                    ProBadgeChip(
                                        label = when (proStatus.accessSource) {
                                            ProAccessSource.ONE_TIME_PREVIEW -> "پیش‌نمایش"
                                            ProAccessSource.DEBUG_OVERRIDE -> "Debug Pro"
                                            else -> "حرفه‌ای"
                                        }
                                    )
                                }
                            }
                            Text(
                                text = "مدیریت شخصی حضور و ساعات کاری",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f),
                            )
                        }

                        if (uiState.settings.isDemoModeEnabled) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.2f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = "حالت آزمایشی",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                )
                            }
                        } else if (!isProUnlocked) {
                            Surface(
                                color = colors.proGoldContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .clickable(onClick = onOpenProUpgrade)
                                    .testTag("hero_pro_upgrade_button"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.WorkspacePremium,
                                        contentDescription = null,
                                        tint = colors.proGold,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "نسخه حرفه‌ای",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.proGold,
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CalendarMonth,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(20.dp),
                                )
                                Column {
                                    Text(
                                        text = "امروز",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.75f),
                                    )
                                    Text(
                                        text = uiState.today.format(uiState.settings.dateFormat),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            TextButton(
                                onClick = onOpenCalendar,
                                modifier = Modifier.testTag("hero_open_calendar_button"),
                            ) {
                                Text(
                                    text = "تقویم",
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }

                        if (todayHolidayInfo.occasions.isNotEmpty()) {
                            Text(
                                text = todayHolidayInfo.occasions.joinToString(" • ") { it.title },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = { onQuickAddAttendance(uiState.today) },
                            shape = RoundedCornerShape(appearance.buttonCorner),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.secondary,
                                contentColor = colors.onSecondary,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("quick_add_attendance_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = "ثبت حضور امروز",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        OutlinedButton(
                            onClick = { onQuickAddLeave(uiState.today) },
                            shape = RoundedCornerShape(appearance.buttonCorner),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("quick_add_leave_button"),
                        ) {
                            Text(
                                text = "مرخصی / غیبت",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        if (availableUpdate != null) {
            item {
                InAppUpdateBanner(
                    updateInfo = availableUpdate,
                    onUpdateClick = onUpdateBazaarClick,
                    onDismiss = onDismissUpdateBanner,
                )
            }
        }

        if (proStatus.accessSource == ProAccessSource.ONE_TIME_PREVIEW) {
            item {
                OneTimeProPreviewBanner(onUpgradeClick = onOpenProUpgrade)
            }
        }

        // Pro Analytical Dashboard or Teaser (Independently Collapsible)
        item {
            CollapsibleSectionCard(
                cardId = CardCollapseIds.DASHBOARD_PRO_ANALYTICS,
                title = "داشبورد تحلیلی حرفه‌ای",
                subtitle = if (isProUnlocked) "آمار بهره‌وری و روند هفتگی $monthTitle" else "تحلیل هفتگی و شاخص حضور (Pro)",
                collapsedSummary = if (isProUnlocked) {
                    "میانگین روزانه ${PersianFormatters.formatDurationCompact(avgDailyMins)} • تحقق ${PersianFormatters.toPersianDigits((targetRatio * 100f).roundToInt())}٪"
                } else {
                    "نیازمند فعال‌سازی نسخه حرفه‌ای"
                },
                icon = Icons.Filled.BarChart,
                badgeContent = { ProBadgeChip(if (isProUnlocked) "Pro" else "قفل") },
                trailingAction = if (isProUnlocked) {
                    {
                        TextButton(onClick = onOpenReports) {
                            Text("گزارش کامل", color = colors.primary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else null,
                isExpanded = CardCollapseIds.DASHBOARD_PRO_ANALYTICS !in collapsedCards,
                onToggle = { onToggleCardCollapsed(CardCollapseIds.DASHBOARD_PRO_ANALYTICS) },
            ) {
                if (isProUnlocked) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = "میانگین کارکرد روزانه",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                            Text(
                                text = PersianFormatters.formatDurationWords(avgDailyMins),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.chartWork,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "تحقق ساعت موظف",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                            Text(
                                text = "${PersianFormatters.toPersianDigits((targetRatio * 100f).roundToInt())}٪",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.chartOvertime,
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { targetRatio.coerceIn(0f, 1f) },
                        color = colors.chartWork,
                        trackColor = colors.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                    )

                    WorkTrendBarChart(
                        entries = weeklyBreakdown.mapIndexed { idx, w ->
                            ChartBarEntry(
                                label = "هفته ${idx + 1}",
                                primaryMinutes = w.totalWorkMinutes,
                                secondaryMinutes = w.totalOvertimeMinutes,
                            )
                        },
                        primaryColor = colors.chartWork,
                        secondaryColor = colors.chartOvertime,
                        primaryLegend = "کارکرد هفتگی",
                        secondaryLegend = "اضافه‌کاری",
                        chartStyle = uiState.settings.chartStyle,
                        isProUnlocked = true,
                    )
                } else {
                    ProFeatureLockedCard(
                        title = "داشبورد تحلیلی و آمار هفتگی",
                        description = "مشاهده روند هفتگی، شاخص بهره‌وری و تحلیل جامع حضور با ارتقا به نسخه حرفه‌ای",
                        onUpgradeClick = onOpenProUpgrade,
                    )
                }
            }
        }

        // Today's Prayer Times Card (Independently Collapsible)
        val prayerTimes = uiState.todayPrayerTimes
        if (prayerTimes != null) {
            item {
                CollapsibleSectionCard(
                    cardId = CardCollapseIds.DASHBOARD_PRAYER_TIMES,
                    title = "اوقات شرعی امروز — ${prayerTimes.cityName}",
                    subtitle = "روش: ${prayerTimes.method.titleFa}",
                    collapsedSummary = "صبح ${PersianFormatters.formatTimeOfDay(prayerTimes.fajrMinutes)} • ظهر ${PersianFormatters.formatTimeOfDay(prayerTimes.dhuhrMinutes)} • مغرب ${PersianFormatters.formatTimeOfDay(prayerTimes.maghribMinutes)}",
                    icon = Icons.Filled.AccountBalance,
                    trailingAction = {
                        TextButton(
                            onClick = onOpenPrayerTimes,
                            modifier = Modifier.testTag("dashboard_open_prayer_times_button"),
                        ) {
                            Text(
                                text = "تنظیمات",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.secondary,
                            )
                        }
                    },
                    isExpanded = CardCollapseIds.DASHBOARD_PRAYER_TIMES !in collapsedCards,
                    onToggle = { onToggleCardCollapsed(CardCollapseIds.DASHBOARD_PRAYER_TIMES) },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenPrayerTimes),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PrayerKey.entries.forEach { key ->
                            val shortLabel = key.labelFa
                                .replace("اذان ", "")
                                .replace(" آفتاب", "")
                            val mins = prayerTimes.getMinutes(key)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.surfaceVariant)
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                            ) {
                                Text(
                                    text = shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                )
                                Text(
                                    text = PersianFormatters.formatTimeOfDay(mins),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.primary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Monthly KPI Grid (Independently Collapsible)
        item {
            CollapsibleSectionCard(
                cardId = CardCollapseIds.DASHBOARD_MONTHLY_KPIS,
                title = "خلاصه عملکرد $monthTitle",
                subtitle = "${PersianFormatters.toPersianDigits(summary.attendanceDays)} روز حضور ثبت‌شده",
                collapsedSummary = "کارکرد ${PersianFormatters.formatDurationCompact(summary.totalWorkMinutes)} • اضافه ${PersianFormatters.formatDurationCompact(summary.totalOvertimeMinutes)}",
                icon = Icons.Filled.TrendingUp,
                isExpanded = CardCollapseIds.DASHBOARD_MONTHLY_KPIS !in collapsedCards,
                onToggle = { onToggleCardCollapsed(CardCollapseIds.DASHBOARD_MONTHLY_KPIS) },
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    maxItemsInEachRow = 2,
                ) {
                    kpis.forEach { item ->
                        Surface(
                            color = colors.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(appearance.cardCorner),
                            border = BorderStroke(1.dp, colors.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(min = 140.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(appearance.cardPadding),
                                verticalArrangement = Arrangement.spacedBy(
                                    if (appearance.compactCards) 5.dp else 8.dp
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(item.accent.copy(alpha = 0.14f)),
                                    ) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = null,
                                            tint = item.accent,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = item.value,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurface,
                                )
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "نمودار خلاصه هفتگی $monthTitle",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                    )
                    WorkTrendBarChart(
                        entries = weeklyBreakdown.mapIndexed { idx, w ->
                            ChartBarEntry(
                                label = "هفته ${idx + 1}",
                                primaryMinutes = w.totalWorkMinutes,
                            )
                        },
                        primaryColor = colors.chartWork,
                        secondaryColor = colors.chartOvertime,
                        primaryLegend = "کارکرد هفتگی",
                        secondaryLegend = "اضافه‌کاری",
                        isProUnlocked = false,
                        testTagPrefix = "dashboard_free_chart",
                    )
                }
            }
        }

        // Empty State or Recent Records (Independently Collapsible)
        item {
            CollapsibleSectionCard(
                cardId = CardCollapseIds.DASHBOARD_RECENT_RECORDS,
                title = if (uiState.totalRecordCount == 0) "شروع کار با کاربان" else "ثبت‌های اخیر $monthTitle",
                subtitle = if (uiState.totalRecordCount == 0) {
                    "ثبت اولین تردد یا فعال‌سازی داده‌های نمونه"
                } else {
                    "${PersianFormatters.toPersianDigits(recentRecords.size)} رکورد اخیر"
                },
                collapsedSummary = if (uiState.totalRecordCount == 0) {
                    "هنوز ترددی ثبت نشده است"
                } else {
                    "${PersianFormatters.toPersianDigits(recentRecords.size)} ثبت در لیست"
                },
                icon = Icons.Filled.Schedule,
                isExpanded = CardCollapseIds.DASHBOARD_RECENT_RECORDS !in collapsedCards,
                onToggle = { onToggleCardCollapsed(CardCollapseIds.DASHBOARD_RECENT_RECORDS) },
            ) {
                if (uiState.totalRecordCount == 0) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(colors.secondaryContainer),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = colors.secondary,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Text(
                            text = "هنوز ترددی ثبت نشده است",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                        )
                        Text(
                            text = "برای شروع می‌توانید حضور امروز را ثبت کنید یا برای بررسی امکانات، داده‌های آزمایشی را فعال نمایید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Button(
                                onClick = { onQuickAddAttendance(uiState.today) },
                                shape = RoundedCornerShape(appearance.buttonCorner),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.primary,
                                    contentColor = colors.onPrimary,
                                ),
                                modifier = Modifier.testTag("empty_add_first_record_button"),
                            ) {
                                Text("ثبت اولین تردد", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onEnableDemoMode,
                                shape = RoundedCornerShape(appearance.buttonCorner),
                                border = BorderStroke(1.dp, colors.outline),
                                modifier = Modifier.testTag("empty_enable_demo_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Science,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("داده‌های آزمایشی", color = colors.primary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                } else if (recentRecords.isEmpty()) {
                    Text(
                        text = "در ماه جاری هنوز موردی ثبت نشده است.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        recentRecords.forEach { record ->
                            AttendanceRecordCard(
                                record = record,
                                dateFormat = uiState.settings.dateFormat,
                                onEdit = { onEditRecord(record) },
                                onDeleteRequest = { pendingDelete = record },
                            )
                        }
                    }
                }
            }
        }
    }
}
