package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.jalali.JALALI_WEEKDAY_NAMES
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.JalaliDateFormat
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.APP_VERSION_NAME
import com.example.domain.model.AlertSoundOption
import com.example.domain.model.AppFontOption
import com.example.domain.model.AppFontScaleOption
import com.example.domain.model.AppThemeOption
import com.example.domain.model.AppearanceCornerStyle
import com.example.domain.model.AudioSettings
import com.example.domain.model.ChartStyleSettings
import com.example.domain.model.CustomAlarm
import com.example.domain.model.LockMethod
import com.example.domain.model.OvertimeRule
import com.example.domain.model.ProAccessSource
import com.example.domain.model.ProAccessStatus
import com.example.domain.model.ReminderSettings
import com.example.domain.model.SalarySettings
import com.example.domain.model.SalarySnapshot
import com.example.domain.model.ThemeMode
import com.example.domain.model.WorkSettings
import com.example.security.GeneratedPatternCredentials
import com.example.security.GeneratedPinCredentials
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.KarbanThemedCardSurface
import com.example.ui.components.OneTimeProPreviewBanner
import com.example.ui.components.PersianTimePickerDialog
import com.example.ui.components.ProBadgeChip
import com.example.ui.components.ProCategoryLockScreenCard
import com.example.ui.theme.LocalKarbanAppearance
import com.example.ui.theme.LocalKarbanColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: WorkSettings,
    today: JalaliDate,
    proStatus: ProAccessStatus,
    selectedCategory: SettingsCategory?,
    onSelectCategory: (SettingsCategory?) -> Unit,
    customAlarms: List<CustomAlarm>,
    salarySnapshots: List<SalarySnapshot> = emptyList(),
    canUseBiometric: Boolean,
    isAmbientPlaying: Boolean,
    isCheckingUpdate: Boolean,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectAppTheme: (AppThemeOption) -> Unit,
    onSelectFontOption: (AppFontOption) -> Unit = {},
    onSelectFontScale: (AppFontScaleOption) -> Unit = {},
    onSelectCornerStyle: (AppearanceCornerStyle) -> Unit,
    onToggleCompactCards: (Boolean) -> Unit,
    onUpdateChartStyle: ((ChartStyleSettings) -> ChartStyleSettings) -> Unit,
    onResetChartStyle: () -> Unit,
    onUpdateAudio: ((AudioSettings) -> AudioSettings) -> Unit,
    onPickCustomAudio: () -> Unit,
    onClearCustomAudio: () -> Unit,
    onPlayPauseAmbient: () -> Unit,
    onStopAmbient: () -> Unit,
    onUpdateReminders: ((ReminderSettings) -> ReminderSettings) -> Unit,
    onSaveCustomAlarm: (CustomAlarm) -> Unit,
    onDeleteCustomAlarm: (Long) -> Unit,
    onPreviewSound: (AlertSoundOption, Float) -> Unit,
    onSetNewPin: (GeneratedPinCredentials) -> Unit,
    onSetNewPattern: (GeneratedPatternCredentials) -> Unit = {},
    onSelectLockMethod: (LockMethod) -> Unit = {},
    onToggleLockEnabled: (Boolean) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onUpdateLockTimeout: (Int) -> Unit,
    onUnlockAttemptFailed: () -> Unit = {},
    onResetLockAttempts: () -> Unit = {},
    onUpdateSalarySettings: (SalarySettings, JalaliDate, String) -> Unit = { _, _, _ -> },
    onDeleteSalarySnapshot: (Long) -> Unit = {},
    onSetDebugProOverride: (Boolean) -> Unit,
    onOpenProUpgrade: () -> Unit,
    onCheckForUpdate: () -> Unit,
    onOpenPrayerTimes: () -> Unit,
    onOpenAbout: () -> Unit,
    onReplayIntro: () -> Unit,
    onUpdateDailyRequiredMinutes: (Int) -> Unit,
    onUpdateExpectedStartMinutes: (Int) -> Unit,
    onToggleWorkingDay: (Int) -> Unit,
    onToggleWeekendDay: (Int) -> Unit,
    onSetUseCustomSchedule: (Boolean) -> Unit,
    onUpdateCustomScheduleDay: (Int, Int) -> Unit,
    onUpdateOvertimeRule: (OvertimeRule) -> Unit,
    onUpdateOvertimeThreshold: (Int) -> Unit,
    onSetCountHolidayAsOvertime: (Boolean) -> Unit,
    onUpdateAnnualLeaveQuota: (Int) -> Unit,
    onUpdateDateFormat: (JalaliDateFormat) -> Unit,
    onExportJsonBackup: () -> Unit,
    onRequestJsonRestore: () -> Unit,
    onRequestImportFile: () -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onDeleteAllData: () -> Unit,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    val isProUnlocked = proStatus.isProAccessible

    var showDisableDemoConfirm by remember { mutableStateOf(false) }
    var showDeleteAllConfirm by remember { mutableStateOf(false) }
    var showExpectedStartPicker by remember { mutableStateOf(false) }

    BackHandler(enabled = selectedCategory != null) {
        onSelectCategory(null)
    }

    if (showExpectedStartPicker) {
        PersianTimePickerDialog(
            title = "ساعت شروع استاندارد شیفت",
            initialMinutes = settings.expectedStartMinutes,
            onConfirm = { mins ->
                onUpdateExpectedStartMinutes(mins)
                showExpectedStartPicker = false
            },
            onDismiss = { showExpectedStartPicker = false },
        )
    }

    if (showDisableDemoConfirm) {
        ConfirmActionDialog(
            title = "خروج از حالت آزمایشی",
            message = "با غیرفعال کردن حالت آزمایشی، فقط رکوردهای نمونه حذف می‌شوند و اطلاعات شخصی شما دست‌نخورده باقی می‌ماند. ادامه می‌دهید؟",
            confirmText = "حذف داده‌های نمونه",
            onConfirm = {
                showDisableDemoConfirm = false
                onToggleDemoMode(false)
            },
            onDismiss = { showDisableDemoConfirm = false },
        )
    }

    if (showDeleteAllConfirm) {
        ConfirmActionDialog(
            title = "حذف کامل تمام اطلاعات",
            message = "تمام رکوردهای حضور، مرخصی‌ها و تعطیلات ثبت‌شده برای همیشه پاک می‌شوند. آیا مطمئن هستید؟",
            confirmText = "حذف کامل",
            onConfirm = {
                showDeleteAllConfirm = false
                onDeleteAllData()
            },
            onDismiss = { showDeleteAllConfirm = false },
        )
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        AnimatedContent(
            targetState = selectedCategory,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "settings_category_transition",
        ) { category ->
            if (category == null) {
                SettingsCategoryHub(
                    proStatus = proStatus,
                    onSelectCategory = onSelectCategory,
                    onOpenProUpgrade = onOpenProUpgrade,
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = 96.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(if (appearance.compactCards) 10.dp else 14.dp),
                ) {
                    item {
                        SettingsCategorySubpageHeader(
                            category = category,
                            isProUnlocked = isProUnlocked,
                            onBack = { onSelectCategory(null) },
                        )
                    }

                    when (category) {
                        SettingsCategory.ACCOUNT_PRO -> {
                            if (proStatus.accessSource == ProAccessSource.ONE_TIME_PREVIEW) {
                                item {
                                    OneTimeProPreviewBanner(onUpgradeClick = onOpenProUpgrade)
                                }
                            }
                            item {
                                UpdateAndProStatusSection(
                                    proStatus = proStatus,
                                    isCheckingUpdate = isCheckingUpdate,
                                    onOpenProUpgrade = onOpenProUpgrade,
                                    onCheckForUpdate = onCheckForUpdate,
                                )
                            }
                            item {
                                SettingsSectionCard(
                                    title = "درباره کاربان و راهنما",
                                    icon = Icons.Filled.Info,
                                ) {
                                    Text(
                                        text = "کاربان یک ردیاب شخصی آفلاین برای ثبت حضور و غیاب، تقویم جلالی، محاسبه خودکار اضافه‌کاری و گزارش‌های ماهانه است.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        OutlinedButton(
                                            onClick = onOpenAbout,
                                            shape = RoundedCornerShape(appearance.buttonCorner),
                                            border = BorderStroke(1.dp, colors.outline),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 46.dp)
                                                .testTag("open_about_from_settings"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Info,
                                                contentDescription = null,
                                                tint = colors.primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("درباره کاربان", color = colors.primary, fontWeight = FontWeight.SemiBold)
                                        }
                                        OutlinedButton(
                                            onClick = onReplayIntro,
                                            shape = RoundedCornerShape(appearance.buttonCorner),
                                            border = BorderStroke(1.dp, colors.outline),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 46.dp)
                                                .testTag("replay_intro_from_settings"),
                                        ) {
                                            Text("معرفی برنامه", color = colors.primary, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                            item {
                                DebugDeveloperProSection(
                                    proStatus = proStatus,
                                    onSetDebugProOverride = onSetDebugProOverride,
                                )
                            }
                        }

                        SettingsCategory.APPEARANCE_THEMES -> {
                            item {
                                ThemeSettingsSection(
                                    themeMode = settings.themeMode,
                                    onSelectTheme = onSelectTheme,
                                )
                            }
                            item {
                                ProThemeAndAppearanceSection(
                                    selectedThemeOption = settings.appThemeOption,
                                    cornerStyle = settings.cornerStyle,
                                    compactCards = settings.compactCards,
                                    isProUnlocked = isProUnlocked,
                                    onSelectAppTheme = onSelectAppTheme,
                                    onSelectCornerStyle = onSelectCornerStyle,
                                    onToggleCompactCards = onToggleCompactCards,
                                    onOpenProUpgrade = onOpenProUpgrade,
                                )
                            }
                            item {
                                FontCustomizationProSection(
                                    selectedThemeOption = settings.appThemeOption,
                                    selectedFontOption = settings.fontOption,
                                    selectedFontScale = settings.fontScale,
                                    isProUnlocked = isProUnlocked,
                                    onSelectFontOption = onSelectFontOption,
                                    onSelectFontScale = onSelectFontScale,
                                    onOpenProUpgrade = onOpenProUpgrade,
                                )
                            }
                        }

                        SettingsCategory.CHART_CUSTOMIZATION -> {
                            item {
                                ChartCustomizationCategoryContent(
                                    chartStyle = settings.chartStyle,
                                    isProUnlocked = isProUnlocked,
                                    onUpdateChartStyle = onUpdateChartStyle,
                                    onResetChartStyle = onResetChartStyle,
                                    onOpenProUpgrade = onOpenProUpgrade,
                                    onBack = { onSelectCategory(null) },
                                )
                            }
                        }

                        SettingsCategory.WORK_SCHEDULE -> {
                            item {
                                SalarySettingsSectionCard(
                                    salarySettings = settings.salary,
                                    salarySnapshots = salarySnapshots,
                                    today = today,
                                    dateFormat = settings.dateFormat,
                                    onSaveSalarySettings = onUpdateSalarySettings,
                                    onDeleteSnapshot = onDeleteSalarySnapshot,
                                )
                            }
                            item {
                                SettingsBasicCard(title = "ساعات موظف و برنامه کاری") {
                                    SettingsStepperRow(
                                        label = "ساعت موظف روزانه",
                                        valueText = PersianFormatters.formatDurationWords(settings.dailyRequiredMinutes),
                                        onDecrement = { onUpdateDailyRequiredMinutes(settings.dailyRequiredMinutes - 15) },
                                        onIncrement = { onUpdateDailyRequiredMinutes(settings.dailyRequiredMinutes + 15) },
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                            Text(
                                                text = "ساعت شروع استاندارد شیفت (مبنای تاخیر)",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = colors.onSurface,
                                            )
                                            Text(
                                                text = "ورود بعد از این ساعت به عنوان تاخیر محاسبه می‌شود",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.onSurfaceVariant,
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { showExpectedStartPicker = true },
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, colors.outline),
                                            modifier = Modifier.testTag("expected_start_time_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.AccessTime,
                                                contentDescription = null,
                                                tint = colors.primary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = PersianFormatters.formatTimeOfDay(settings.expectedStartMinutes),
                                                color = colors.primary,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = colors.outlineVariant)

                                    Text(
                                        text = "روزهای کاری هفته",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurface,
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        JALALI_WEEKDAY_NAMES.forEachIndexed { idx, name ->
                                            val selected = idx in settings.workingDays
                                            Surface(
                                                color = if (selected) colors.primaryContainer else colors.surfaceVariant,
                                                shape = RoundedCornerShape(10.dp),
                                                border = if (selected) BorderStroke(1.dp, colors.primary) else null,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { onToggleWorkingDay(idx) },
                                            ) {
                                                Text(
                                                    text = name,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = "روزهای تعطیل پایان هفته",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurface,
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        JALALI_WEEKDAY_NAMES.forEachIndexed { idx, name ->
                                            val selected = idx in settings.weekendDays
                                            Surface(
                                                color = if (selected) colors.primaryContainer else colors.surfaceVariant,
                                                shape = RoundedCornerShape(10.dp),
                                                border = if (selected) BorderStroke(1.dp, colors.primary) else null,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { onToggleWeekendDay(idx) },
                                            ) {
                                                Text(
                                                    text = name,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                )
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = colors.outlineVariant)

                                    SettingsSwitchRow(
                                        title = "برنامه ساعتی سفارشی روزهای هفته",
                                        subtitle = "تعیین ساعت موظف متفاوت برای هر روز (مثلاً پنج‌شنبه ۴ ساعت)",
                                        checked = settings.useCustomSchedule,
                                        testTag = "switch_custom_schedule",
                                        onCheckedChange = onSetUseCustomSchedule,
                                    )

                                    if (settings.useCustomSchedule) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            settings.workingDays.sorted().forEach { dayIdx ->
                                                val mins = settings.customScheduleMinutes[dayIdx] ?: settings.dailyRequiredMinutes
                                                SettingsStepperRow(
                                                    label = JALALI_WEEKDAY_NAMES[dayIdx],
                                                    valueText = PersianFormatters.formatDurationCompact(mins),
                                                    onDecrement = { onUpdateCustomScheduleDay(dayIdx, mins - 30) },
                                                    onIncrement = { onUpdateCustomScheduleDay(dayIdx, mins + 30) },
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                SettingsBasicCard(title = "قوانین محاسبه اضافه‌کاری") {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        OvertimeRule.entries.forEach { rule ->
                                            Row(
                                                verticalAlignment = Alignment.Top,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { onUpdateOvertimeRule(rule) }
                                                    .padding(vertical = 4.dp),
                                            ) {
                                                RadioButton(
                                                    selected = settings.overtimeRule == rule,
                                                    onClick = { onUpdateOvertimeRule(rule) },
                                                )
                                                Column {
                                                    Text(
                                                        text = rule.titleFa,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = colors.onSurface,
                                                    )
                                                    Text(
                                                        text = rule.descriptionFa,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = colors.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (settings.overtimeRule == OvertimeRule.THRESHOLD_EXCESS) {
                                        SettingsStepperRow(
                                            label = "آستانه حداقل اضافه‌کاری",
                                            valueText = "${PersianFormatters.toPersianDigits(settings.overtimeThresholdMinutes)} دقیقه",
                                            onDecrement = { onUpdateOvertimeThreshold(settings.overtimeThresholdMinutes - 5) },
                                            onIncrement = { onUpdateOvertimeThreshold(settings.overtimeThresholdMinutes + 5) },
                                        )
                                    }

                                    HorizontalDivider(color = colors.outlineVariant)

                                    SettingsSwitchRow(
                                        title = "کارکرد در تعطیلات = اضافه‌کاری",
                                        subtitle = "تمام ساعات کارکرد در روزهای تعطیل و آخر هفته به عنوان اضافه‌کاری ثبت شود",
                                        checked = settings.countHolidayWorkAsOvertime,
                                        testTag = "switch_holiday_overtime",
                                        onCheckedChange = onSetCountHolidayAsOvertime,
                                    )
                                }
                            }

                            item {
                                SettingsBasicCard(title = "سهمیه مرخصی و قالب تاریخ") {
                                    SettingsStepperRow(
                                        label = "سقف مرخصی استحقاقی سالانه",
                                        valueText = "${PersianFormatters.toPersianDigits(settings.annualLeaveQuotaDays)} روز",
                                        onDecrement = { onUpdateAnnualLeaveQuota(settings.annualLeaveQuotaDays - 1) },
                                        onIncrement = { onUpdateAnnualLeaveQuota(settings.annualLeaveQuotaDays + 1) },
                                    )

                                    HorizontalDivider(color = colors.outlineVariant)

                                    Text(
                                        text = "قالب نمایش تاریخ جلالی",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurface,
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        JalaliDateFormat.entries.forEach { fmt ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { onUpdateDateFormat(fmt) }
                                                    .padding(horizontal = 4.dp),
                                            ) {
                                                RadioButton(
                                                    selected = settings.dateFormat == fmt,
                                                    onClick = { onUpdateDateFormat(fmt) },
                                                )
                                                Column {
                                                    Text(
                                                        text = fmt.label,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Medium,
                                                        color = colors.onSurface,
                                                    )
                                                    Text(
                                                        text = today.format(fmt),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = colors.secondary,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        SettingsCategory.SECURITY_LOCK -> {
                            item {
                                if (!isProUnlocked) {
                                    ProCategoryLockScreenCard(
                                        title = "قفل برنامه با پین، الگوی ۳×۳ و بیومتریک قفل است",
                                        description = "برای محافظت از سوابق کاری و مالی خود با رمز پین امن، الگوی لمسی ۳×۳، کد بازیابی یک‌بارمصرف و ورود با اثر انگشت، نسخه حرفه‌ای را فعال کنید. تنظیمات قبلی شما محفوظ می‌مانند.",
                                        highlights = listOf(
                                            "رمز پین ۴ تا ۸ رقمی با هش امن (PBKDF2)",
                                            "الگوی لمسی ۳×۳ استاندارد اندروید با تایید و هش امن",
                                            "کد بازیابی یک‌بارمصرف و محدودیت تلاش ناموفق",
                                            "بازگشایی سریع با اثر انگشت یا بیومتریک دستگاه",
                                        ),
                                        onUpgradeClick = onOpenProUpgrade,
                                        onBackClick = { onSelectCategory(null) },
                                    )
                                } else {
                                    AppLockProSection(
                                        appLock = settings.appLock,
                                        isProUnlocked = true,
                                        canUseBiometric = canUseBiometric,
                                        onSetNewPin = onSetNewPin,
                                        onSetNewPattern = onSetNewPattern,
                                        onSelectLockMethod = onSelectLockMethod,
                                        onToggleLockEnabled = onToggleLockEnabled,
                                        onToggleBiometric = onToggleBiometric,
                                        onUpdateLockTimeout = onUpdateLockTimeout,
                                        onUnlockAttemptFailed = onUnlockAttemptFailed,
                                        onResetAttempts = onResetLockAttempts,
                                        onOpenProUpgrade = onOpenProUpgrade,
                                    )
                                }
                            }
                        }

                        SettingsCategory.NOTIFICATIONS_AUDIO -> {
                            item {
                                RemindersSettingsSection(
                                    reminders = settings.reminders,
                                    hasNotificationPermission = hasNotificationPermission,
                                    onRequestNotificationPermission = onRequestNotificationPermission,
                                    onUpdateReminders = onUpdateReminders,
                                    onPreviewSound = onPreviewSound,
                                )
                            }
                            item {
                                CustomAlarmsProSection(
                                    alarms = customAlarms,
                                    isProUnlocked = isProUnlocked,
                                    hasNotificationPermission = hasNotificationPermission,
                                    onRequestNotificationPermission = onRequestNotificationPermission,
                                    onSaveAlarm = onSaveCustomAlarm,
                                    onDeleteAlarm = onDeleteCustomAlarm,
                                    onPreviewSound = onPreviewSound,
                                    onOpenProUpgrade = onOpenProUpgrade,
                                )
                            }
                            item {
                                SettingsSectionCard(
                                    title = "اوقات شرعی و اعلان اذان",
                                    icon = Icons.Filled.AccountBalance,
                                ) {
                                    Text(
                                        text = "شهر فعلی: ${settings.prayer.cityName} • روش: ${settings.prayer.method.titleFa}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                    )
                                    Button(
                                        onClick = onOpenPrayerTimes,
                                        shape = RoundedCornerShape(appearance.buttonCorner),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.primary,
                                            contentColor = colors.onPrimary,
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("open_prayer_times_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AccountBalance,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("تنظیمات اوقات شرعی و اعلان اذان", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            item {
                                AudioSettingsSection(
                                    audio = settings.audio,
                                    isProUnlocked = isProUnlocked,
                                    isAmbientPlaying = isAmbientPlaying,
                                    onUpdateAudio = onUpdateAudio,
                                    onPickCustomAudio = onPickCustomAudio,
                                    onClearCustomAudio = onClearCustomAudio,
                                    onPlayPauseAmbient = onPlayPauseAmbient,
                                    onStopAmbient = onStopAmbient,
                                    onOpenProUpgrade = onOpenProUpgrade,
                                )
                            }
                        }

                        SettingsCategory.DATA_REPORTS_IO -> {
                            item {
                                SettingsBasicCard(title = "پشتیبان‌گیری، وارد کردن فایل و داده‌ها") {
                                    Text(
                                        text = "تمام اطلاعات به‌صورت کاملاً آفلاین در حافظه دستگاه نگهداری می‌شوند. می‌توانید نسخه پشتیبان کامل JSON تهیه یا بازیابی کنید.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Button(
                                            onClick = onExportJsonBackup,
                                            shape = RoundedCornerShape(appearance.buttonCorner),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colors.primary,
                                                contentColor = colors.onPrimary,
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 46.dp)
                                                .testTag("export_json_backup_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Download,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("پشتیبان کامل", fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = onRequestJsonRestore,
                                            shape = RoundedCornerShape(appearance.buttonCorner),
                                            border = BorderStroke(1.dp, colors.outline),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 46.dp)
                                                .testTag("restore_json_backup_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Restore,
                                                contentDescription = null,
                                                tint = colors.primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("بازیابی JSON", color = colors.primary, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = { if (isProUnlocked) onRequestImportFile() else onOpenProUpgrade() },
                                        shape = RoundedCornerShape(appearance.buttonCorner),
                                        border = BorderStroke(1.dp, colors.outline),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 46.dp)
                                            .testTag("settings_import_file_button"),
                                    ) {
                                        Icon(
                                            imageVector = if (isProUnlocked) Icons.Filled.UploadFile else Icons.Filled.Lock,
                                            contentDescription = null,
                                            tint = if (isProUnlocked) colors.primary else colors.proGold,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "وارد کردن گزارش یا پشتیبان (CSV / XLS / JSON)",
                                            color = colors.primary,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        if (!isProUnlocked) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            ProBadgeChip("Pro")
                                        }
                                    }

                                    HorizontalDivider(color = colors.outlineVariant)

                                    SettingsSwitchRow(
                                        title = "حالت آزمایشی (داده‌های نمونه)",
                                        subtitle = "افزودن رکوردهای نمونه برای مشاهده گزارش‌ها و تقویم",
                                        checked = settings.isDemoModeEnabled,
                                        testTag = "switch_demo_mode",
                                        onCheckedChange = { enabled ->
                                            if (enabled) onToggleDemoMode(true) else showDisableDemoConfirm = true
                                        },
                                    )

                                    HorizontalDivider(color = colors.outlineVariant)

                                    OutlinedButton(
                                        onClick = { showDeleteAllConfirm = true },
                                        shape = RoundedCornerShape(appearance.buttonCorner),
                                        border = BorderStroke(1.dp, colors.error),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 46.dp)
                                            .testTag("delete_all_data_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteForever,
                                            contentDescription = null,
                                            tint = colors.error,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("پاکسازی کامل تمام اطلاعات", color = colors.error, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCategoryHub(
    proStatus: ProAccessStatus,
    onSelectCategory: (SettingsCategory) -> Unit,
    onOpenProUpgrade: () -> Unit,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    val isProUnlocked = proStatus.isProAccessible

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 760.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(if (appearance.compactCards) 10.dp else 12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "تنظیمات کاربان",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                    )
                    Text(
                        text = "یک بخش را برای مشاهده و ویرایش تنظیمات انتخاب کنید",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                Surface(
                    color = colors.secondaryContainer,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        text = "نسخه ${PersianFormatters.toPersianDigits(APP_VERSION_NAME)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }

        if (proStatus.accessSource == ProAccessSource.ONE_TIME_PREVIEW) {
            item {
                OneTimeProPreviewBanner(onUpgradeClick = onOpenProUpgrade)
            }
        }

        items(SettingsCategory.entries, key = { it.name }) { category ->
            val showLockedBadge = category.requiresPro && !isProUnlocked
            KarbanThemedCardSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 68.dp)
                    .clip(RoundedCornerShape(appearance.cardCorner))
                    .clickable { onSelectCategory(category) }
                    .testTag("settings_category_${category.name.lowercase()}"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (showLockedBadge) colors.proGoldContainer else colors.primaryContainer,
                            ),
                    ) {
                        Icon(
                            imageVector = category.icon,
                            contentDescription = null,
                            tint = if (showLockedBadge) colors.proGold else colors.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = category.titleFa,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (category.requiresPro) {
                                ProBadgeChip(label = if (isProUnlocked) "فعال" else "Pro")
                            }
                        }
                        Text(
                            text = category.subtitleFa,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (showLockedBadge) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "نیازمند نسخه حرفه‌ای",
                            tint = colors.proGold,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "باز کردن بخش ${category.titleFa}",
                        tint = colors.onSurfaceVariant,
                    )
                }
            }
        }

        item {
            Surface(
                color = colors.surfaceVariant,
                shape = RoundedCornerShape(appearance.cardCorner),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "کاربان • نسخه ${PersianFormatters.toPersianDigits(APP_VERSION_NAME)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "سازنده: جابر وجدانی",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsCategorySubpageHeader(
    category: SettingsCategory,
    isProUnlocked: Boolean,
    onBack: () -> Unit,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    KarbanThemedCardSurface(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("settings_category_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "بازگشت به فهرست تنظیمات",
                    tint = colors.primary,
                )
            }
            Icon(
                imageVector = category.icon,
                contentDescription = null,
                tint = colors.secondary,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.titleFa,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = category.subtitleFa,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (category.requiresPro) {
                ProBadgeChip(label = if (isProUnlocked) "فعال" else "Pro")
            }
        }
    }
}
