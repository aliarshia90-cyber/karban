package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Remove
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
import androidx.compose.ui.unit.dp
import com.example.domain.jalali.JALALI_WEEKDAY_NAMES
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.JalaliDateFormat
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.APP_VERSION_NAME
import com.example.domain.model.AlertSoundOption
import com.example.domain.model.AppThemeOption
import com.example.domain.model.AppearanceCornerStyle
import com.example.domain.model.AudioSettings
import com.example.domain.model.CustomAlarm
import com.example.domain.model.OvertimeRule
import com.example.domain.model.ReminderSettings
import com.example.domain.model.ThemeMode
import com.example.domain.model.WorkSettings
import com.example.security.GeneratedPinCredentials
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.PersianTimePickerDialog
import com.example.ui.components.ProBadgeChip
import com.example.ui.theme.LocalKarbanAppearance
import com.example.ui.theme.LocalKarbanColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: WorkSettings,
    today: JalaliDate,
    isProUnlocked: Boolean,
    customAlarms: List<CustomAlarm>,
    canUseBiometric: Boolean,
    isAmbientPlaying: Boolean,
    isCheckingUpdate: Boolean,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectAppTheme: (AppThemeOption) -> Unit,
    onSelectCornerStyle: (AppearanceCornerStyle) -> Unit,
    onToggleCompactCards: (Boolean) -> Unit,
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
    onToggleLockEnabled: (Boolean) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onUpdateLockTimeout: (Int) -> Unit,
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
    var showDisableDemoConfirm by remember { mutableStateOf(false) }
    var showDeleteAllConfirm by remember { mutableStateOf(false) }
    var showExpectedStartPicker by remember { mutableStateOf(false) }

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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(if (appearance.compactCards) 10.dp else 14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "تنظیمات کاربان",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                    )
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

            item {
                UpdateAndProStatusSection(
                    isProUnlocked = isProUnlocked,
                    isCheckingUpdate = isCheckingUpdate,
                    onOpenProUpgrade = onOpenProUpgrade,
                    onCheckForUpdate = onCheckForUpdate,
                )
            }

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
                AppLockProSection(
                    appLock = settings.appLock,
                    isProUnlocked = isProUnlocked,
                    canUseBiometric = canUseBiometric,
                    onSetNewPin = onSetNewPin,
                    onToggleLockEnabled = onToggleLockEnabled,
                    onToggleBiometric = onToggleBiometric,
                    onUpdateLockTimeout = onUpdateLockTimeout,
                    onOpenProUpgrade = onOpenProUpgrade,
                )
            }

            item {
                PrayerAndAboutLinksSection(
                    prayerSettings = settings.prayer,
                    onOpenPrayerTimes = onOpenPrayerTimes,
                    onOpenAbout = onOpenAbout,
                    onReplayIntro = onReplayIntro,
                )
            }

            // Work hours & schedule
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

            // Overtime rules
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

            // Leave Quota & Jalali Format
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

            // Backup, Restore, Import & Demo Mode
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
                            imageVector = Icons.Filled.UploadFile,
                            contentDescription = null,
                            tint = colors.primary,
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

            // Developer credit footer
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
}

@Composable
private fun SettingsBasicCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    Surface(
        color = colors.surface,
        shape = RoundedCornerShape(appearance.cardCorner),
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(appearance.cardPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.primary,
            )
            content()
        }
    }
}

@Composable
private fun SettingsStepperRow(
    label: String,
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
) {
    val colors = LocalKarbanColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = colors.onSurface,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = colors.secondary,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
                color = colors.surfaceVariant,
                shape = CircleShape,
                modifier = Modifier.size(44.dp),
            ) {
                IconButton(onClick = onDecrement) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = "کاهش $label",
                        tint = colors.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Surface(
                color = colors.surfaceVariant,
                shape = CircleShape,
                modifier = Modifier.size(44.dp),
            ) {
                IconButton(onClick = onIncrement) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "افزایش $label",
                        tint = colors.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
