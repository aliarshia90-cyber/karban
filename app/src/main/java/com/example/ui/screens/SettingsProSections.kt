package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAlarm
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AlertSoundOption
import com.example.domain.model.AppLockSettings
import com.example.domain.model.AppThemeOption
import com.example.domain.model.AppearanceCornerStyle
import com.example.domain.model.CustomAlarm
import com.example.security.AppLockManager
import com.example.security.GeneratedPinCredentials
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.PersianTimePickerDialog
import com.example.ui.components.ProBadgeChip
import com.example.ui.components.ProFeatureLockedCard
import com.example.ui.theme.Navy900
import com.example.ui.theme.Obsidian900
import com.example.ui.theme.ProBlue700
import com.example.ui.theme.Purple700
import com.example.ui.theme.Turquoise500
import com.example.ui.theme.karbanAppearance
import com.example.ui.theme.karbanColors
import com.example.update.UpdateChecker

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProThemeAndAppearanceSection(
    selectedThemeOption: AppThemeOption,
    cornerStyle: AppearanceCornerStyle,
    compactCards: Boolean,
    isProUnlocked: Boolean,
    onSelectAppTheme: (AppThemeOption) -> Unit,
    onSelectCornerStyle: (AppearanceCornerStyle) -> Unit,
    onToggleCompactCards: (Boolean) -> Unit,
    onOpenProUpgrade: () -> Unit
) {
    val colors = MaterialTheme.karbanColors
    val appearance = MaterialTheme.karbanAppearance

    Card(
        shape = RoundedCornerShape(appearance.cardCornerDp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(appearance.cardPaddingDp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Outlined.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text(
                    text = "انتخاب پوسته و شخصی‌سازی ظاهر",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            AppThemeOption.entries.forEach { option ->
                val locked = option.requiresPro && !isProUnlocked
                val selected = selectedThemeOption == option && (!option.requiresPro || isProUnlocked)
                val swatchColor = when (option) {
                    AppThemeOption.CLASSIC_NAVY_TURQUOISE -> Navy900
                    AppThemeOption.PRO_BLUE -> ProBlue700
                    AppThemeOption.PRO_MODERN_DARK -> Obsidian900
                    AppThemeOption.PRO_ELEGANT_PURPLE -> Purple700
                }
                val accentColor = when (option) {
                    AppThemeOption.CLASSIC_NAVY_TURQUOISE -> Turquoise500
                    AppThemeOption.PRO_BLUE -> Color(0xFF0EA5E9)
                    AppThemeOption.PRO_MODERN_DARK -> Color(0xFF22D3EE)
                    AppThemeOption.PRO_ELEGANT_PURPLE -> Color(0xFFDB2777)
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            if (locked) onOpenProUpgrade() else onSelectAppTheme(option)
                        }
                        .testTag("app_theme_${option.name}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = {
                                if (locked) onOpenProUpgrade() else onSelectAppTheme(option)
                            }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(1.dp, Color.White, CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(accentColor)
                                    .border(1.dp, Color.White, CircleShape)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = option.titleFa,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (option.requiresPro) {
                                    if (locked) {
                                        Icon(
                                            imageVector = Icons.Outlined.Lock,
                                            contentDescription = "قفل نسخه حرفه‌ای",
                                            tint = colors.proGold,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    ProBadgeChip(label = if (isProUnlocked) "فعال" else "Pro")
                                }
                            }
                            Text(
                                text = option.descriptionFa,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "انحنای کارت‌ها و دکمه‌ها",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                ProBadgeChip(label = if (isProUnlocked) "فعال" else "Pro")
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AppearanceCornerStyle.entries.forEach { style ->
                    val chipSelected = if (isProUnlocked) cornerStyle == style else style == AppearanceCornerStyle.ROUNDED
                    FilterChip(
                        selected = chipSelected,
                        onClick = {
                            if (isProUnlocked) onSelectCornerStyle(style) else onOpenProUpgrade()
                        },
                        leadingIcon = if (!isProUnlocked) {
                            {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = colors.proGold,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        } else null,
                        label = { Text(style.titleFa) },
                        modifier = Modifier.testTag("corner_style_${style.name}")
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = !isProUnlocked, onClick = onOpenProUpgrade)
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "حالت فشرده کارت‌ها",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (!isProUnlocked) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = "نیازمند نسخه حرفه‌ای",
                                tint = colors.proGold,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Text(
                        text = "نمایش اطلاعات بیشتر در صفحه با فاصله‌بندی کمتر",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = isProUnlocked && compactCards,
                    onCheckedChange = { checked ->
                        if (isProUnlocked) onToggleCompactCards(checked) else onOpenProUpgrade()
                    },
                    modifier = Modifier.testTag("compact_cards_switch")
                )
            }

            if (!isProUnlocked) {
                Text(
                    text = "برای فعال‌سازی پوسته‌های اختصاصی، تغییر انحنای کارت‌ها و حالت فشرده به نسخه حرفه‌ای ارتقا دهید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.proGold,
                    modifier = Modifier
                        .clickable(onClick = onOpenProUpgrade)
                        .testTag("personalization_pro_prompt")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomAlarmsProSection(
    alarms: List<CustomAlarm>,
    isProUnlocked: Boolean,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onSaveAlarm: (CustomAlarm) -> Unit,
    onDeleteAlarm: (Long) -> Unit,
    onPreviewSound: (AlertSoundOption, Float) -> Unit,
    onOpenProUpgrade: () -> Unit
) {
    if (!isProUnlocked) {
        ProFeatureLockedCard(
            title = "زنگ‌ها و هشدارهای متعدد پیشرفته",
            description = "افزودن چندین زنگ نام‌گذاری‌شده با صدای اختصاصی، روزهای هفته و حجم صدا",
            onUpgradeClick = onOpenProUpgrade,
            modifier = Modifier.testTag("custom_alarms_locked_card")
        )
        return
    }

    val appearance = MaterialTheme.karbanAppearance
    var editingAlarm by remember { mutableStateOf<CustomAlarm?>(null) }
    var isEditorOpen by remember { mutableStateOf(false) }
    var pendingDeleteAlarm by remember { mutableStateOf<CustomAlarm?>(null) }

    if (isEditorOpen) {
        CustomAlarmEditorDialog(
            initialAlarm = editingAlarm,
            onPreviewSound = onPreviewSound,
            onSave = { alarm ->
                if (!hasNotificationPermission) onRequestNotificationPermission()
                onSaveAlarm(alarm)
                isEditorOpen = false
                editingAlarm = null
            },
            onDismiss = {
                isEditorOpen = false
                editingAlarm = null
            }
        )
    }

    pendingDeleteAlarm?.let { target ->
        ConfirmActionDialog(
            title = "حذف زنگ سفارشی",
            message = "آیا از حذف زنگ «${target.label}» مطمئن هستید؟",
            onConfirm = {
                onDeleteAlarm(target.id)
                pendingDeleteAlarm = null
            },
            onDismiss = { pendingDeleteAlarm = null }
        )
    }

    Card(
        shape = RoundedCornerShape(appearance.cardCornerDp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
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
                    Icon(Icons.Outlined.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Text(
                        text = "زنگ‌های متعدد سفارشی",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    ProBadgeChip(label = "Pro")
                }
                OutlinedButton(
                    onClick = {
                        editingAlarm = null
                        isEditorOpen = true
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("add_custom_alarm_button")
                ) {
                    Icon(Icons.Outlined.AddAlarm, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("زنگ جدید")
                }
            }

            if (alarms.isEmpty()) {
                Text(
                    text = "هنوز زنگ سفارشی ثبت نشده است. می‌توانید برای استراحت، ثبت گزارش روزانه یا جلسات کاری زنگ بسازید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                alarms.forEach { alarm ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${alarm.label} • ${PersianFormatters.formatTimeOfDay(alarm.minutesOfDay)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                val daysText = alarm.activeWeekdays.sorted()
                                    .mapNotNull { JalaliDate.WEEKDAY_SHORT_NAMES.getOrNull(it) }
                                    .joinToString("، ")
                                Text(
                                    text = "${alarm.sound.titleFa} • $daysText",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        editingAlarm = alarm
                                        isEditorOpen = true
                                    }
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "ویرایش زنگ")
                                }
                                IconButton(onClick = { pendingDeleteAlarm = alarm }) {
                                    Icon(
                                        Icons.Outlined.Delete,
                                        contentDescription = "حذف زنگ",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                                Switch(
                                    checked = alarm.isEnabled,
                                    onCheckedChange = { enabled ->
                                        onSaveAlarm(alarm.copy(isEnabled = enabled))
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomAlarmEditorDialog(
    initialAlarm: CustomAlarm?,
    onPreviewSound: (AlertSoundOption, Float) -> Unit,
    onSave: (CustomAlarm) -> Unit,
    onDismiss: () -> Unit
) {
    var label by remember(initialAlarm) { mutableStateOf(initialAlarm?.label ?: "یادآور کاری") }
    var minutes by remember(initialAlarm) { mutableIntStateOf(initialAlarm?.minutesOfDay ?: (12 * 60)) }
    var weekdays by remember(initialAlarm) {
        mutableStateOf(initialAlarm?.activeWeekdays ?: setOf(0, 1, 2, 3, 4))
    }
    var sound by remember(initialAlarm) { mutableStateOf(initialAlarm?.sound ?: AlertSoundOption.SOFT_CHIME) }
    var volume by remember(initialAlarm) { mutableFloatStateOf(initialAlarm?.volume ?: 0.85f) }
    var showTimePicker by remember { mutableStateOf(false) }

    if (showTimePicker) {
        PersianTimePickerDialog(
            title = "ساعت زنگ سفارشی",
            initialMinutes = minutes,
            onConfirm = {
                minutes = it
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialAlarm == null) "افزودن زنگ جدید" else "ویرایش زنگ",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it.take(40) },
                    label = { Text("عنوان زنگ") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { showTimePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Alarm, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ساعت: ${PersianFormatters.formatTimeOfDay(minutes)}")
                }
                Text("روزهای هفته", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    JalaliDate.WEEKDAY_SHORT_NAMES.forEachIndexed { idx, name ->
                        FilterChip(
                            selected = weekdays.contains(idx),
                            onClick = {
                                weekdays = weekdays.toMutableSet().apply {
                                    if (contains(idx) && size > 1) remove(idx) else add(idx)
                                }
                            },
                            label = { Text(name) }
                        )
                    }
                }
                Text("صدا", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AlertSoundOption.entries.forEach { opt ->
                        FilterChip(
                            selected = sound == opt,
                            onClick = { sound = opt },
                            label = { Text(opt.titleFa) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "بلندی: ${PersianFormatters.toPersianDigits((volume * 100).toInt())}٪",
                        style = MaterialTheme.typography.bodySmall
                    )
                    TextButton(onClick = { onPreviewSound(sound, volume) }) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("تست")
                    }
                }
                Slider(value = volume, onValueChange = { volume = it }, valueRange = 0f..1f)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val saved = (initialAlarm ?: CustomAlarm(label = label, minutesOfDay = minutes)).copy(
                        label = label.trim().ifBlank { "یادآور سفارشی" },
                        minutesOfDay = minutes,
                        activeWeekdays = weekdays,
                        sound = sound,
                        volume = volume,
                        isEnabled = initialAlarm?.isEnabled ?: true
                    )
                    onSave(saved)
                }
            ) {
                Text("ذخیره")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppLockProSection(
    appLock: AppLockSettings,
    isProUnlocked: Boolean,
    canUseBiometric: Boolean,
    onSetNewPin: (GeneratedPinCredentials) -> Unit,
    onToggleLockEnabled: (Boolean) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onUpdateLockTimeout: (Int) -> Unit,
    onOpenProUpgrade: () -> Unit
) {
    if (!isProUnlocked) {
        ProFeatureLockedCard(
            title = "قفل برنامه با پین و اثر انگشت",
            description = "محافظت از سوابق کاری با کد پین امن، کد بازیابی یک‌بارمصرف و بیومتریک",
            onUpgradeClick = onOpenProUpgrade,
            modifier = Modifier.testTag("app_lock_locked_card")
        )
        return
    }

    val appearance = MaterialTheme.karbanAppearance
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var generatedRecoveryToShow by remember { mutableStateOf<String?>(null) }

    if (showPinSetupDialog) {
        SetupPinDialog(
            isChangeMode = appLock.hasPinConfigured,
            onPinCreated = { creds ->
                showPinSetupDialog = false
                onSetNewPin(creds)
                generatedRecoveryToShow = creds.recoveryCodePlain
            },
            onDismiss = { showPinSetupDialog = false }
        )
    }

    generatedRecoveryToShow?.let { code ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text("کد بازیابی یک‌بارمصرف", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "قفل برنامه با موفقیت تنظیم شد. در صورت فراموشی پین، فقط با این کد یک‌بارمصرف می‌توانید پین خود را بازیابی کنید. لطفاً آن را در جای امن نگهداری کنید:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = code,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { generatedRecoveryToShow = null },
                    modifier = Modifier.testTag("recovery_code_ack_button")
                ) {
                    Text("یادداشت کردم")
                }
            }
        )
    }

    Card(
        shape = RoundedCornerShape(appearance.cardCornerDp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(appearance.cardPaddingDp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text(
                    text = "قفل امنیتی و حریم خصوصی",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                ProBadgeChip(label = "Pro")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("فعال‌سازی قفل برنامه با پین", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = if (appLock.hasPinConfigured) "پین امنیتی تنظیم شده است" else "ابتدا یک کد پین ۴ تا ۸ رقمی بسازید",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = appLock.isEnabled && appLock.hasPinConfigured,
                    onCheckedChange = { enable ->
                        if (enable && !appLock.hasPinConfigured) {
                            showPinSetupDialog = true
                        } else {
                            onToggleLockEnabled(enable)
                        }
                    },
                    modifier = Modifier.testTag("app_lock_enable_switch")
                )
            }

            OutlinedButton(
                onClick = { showPinSetupDialog = true },
                shape = RoundedCornerShape(appearance.buttonCornerDp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup_or_change_pin_button")
            ) {
                Text(if (appLock.hasPinConfigured) "تغییر کد پین و دریافت کد بازیابی جدید" else "ساخت کد پین جدید")
            }

            if (appLock.hasPinConfigured) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Column {
                            Text("ورود با اثر انگشت / بیومتریک", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = if (canUseBiometric) "بازگشایی سریع هنگام ورود به برنامه" else "این دستگاه سنسور بیومتریک فعال ندارد",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = appLock.biometricEnabled && canUseBiometric,
                        enabled = canUseBiometric,
                        onCheckedChange = onToggleBiometric,
                        modifier = Modifier.testTag("biometric_lock_switch")
                    )
                }

                Text("زمان قفل خودکار در پس‌زمینه", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                val options = listOf(
                    0 to "فوری",
                    30 to "۳۰ ثانیه",
                    60 to "۱ دقیقه",
                    300 to "۵ دقیقه"
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    options.forEach { (secs, label) ->
                        FilterChip(
                            selected = appLock.lockTimeoutSeconds == secs,
                            onClick = { onUpdateLockTimeout(secs) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SetupPinDialog(
    isChangeMode: Boolean,
    onPinCreated: (GeneratedPinCredentials) -> Unit,
    onDismiss: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isChangeMode) "تغییر کد پین" else "تنظیم کد پین جدید",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "یک کد پین عددی بین ۴ تا ۸ رقم وارد کنید. پس از ثبت، یک کد بازیابی یک‌بارمصرف ساخته می‌شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = it.take(8)
                        error = null
                    },
                    label = { Text("کد پین (۴ تا ۸ رقم)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_pin_input")
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = {
                        confirmPin = it.take(8)
                        error = null
                    },
                    label = { Text("تکرار کد پین") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_confirm_pin_input")
                )
                error?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p1 = PersianFormatters.toLatinDigits(pin.trim())
                    val p2 = PersianFormatters.toLatinDigits(confirmPin.trim())
                    when {
                        !AppLockManager.isValidPinFormat(p1) -> {
                            error = "کد پین باید ۴ تا ۸ رقم عددی باشد."
                        }
                        p1 != p2 -> {
                            error = "تکرار کد پین مطابقت ندارد."
                        }
                        else -> {
                            onPinCreated(AppLockManager.createPinCredentials(p1))
                        }
                    }
                },
                modifier = Modifier.testTag("setup_pin_submit_button")
            ) {
                Text("ثبت پین")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}

@Composable
fun UpdateAndProStatusSection(
    isProUnlocked: Boolean,
    isCheckingUpdate: Boolean,
    updateStatusMessage: String?,
    onOpenProUpgrade: () -> Unit,
    onCheckForUpdate: () -> Unit
) {
    val colors = MaterialTheme.karbanColors
    val appearance = MaterialTheme.karbanAppearance

    Card(
        shape = RoundedCornerShape(appearance.cardCornerDp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(appearance.cardPaddingDp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isProUnlocked) Icons.Outlined.Verified else Icons.Outlined.WorkspacePremium,
                    contentDescription = null,
                    tint = colors.proGold
                )
                Text(
                    text = if (isProUnlocked) "نسخه حرفه‌ای کاربان فعال است" else "ارتقا به کاربان حرفه‌ای (Pro)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = if (isProUnlocked) {
                    "شما به تمامی پوسته‌ها، گزارش‌های PDF و اکسل، قفل بیومتریک، موسیقی سفارشی و زنگ‌های متعدد دسترسی دارید."
                } else {
                    "با پرداخت یک‌باره و دائمی از کافه‌بازار، تمام ۱۳ قابلیت پیشرفته کاربان را باز کنید."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onOpenProUpgrade,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isProUnlocked) MaterialTheme.colorScheme.primary else colors.proGold,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(appearance.buttonCornerDp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_open_pro_button")
            ) {
                Icon(Icons.Outlined.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isProUnlocked) "مدیریت وضعیت نسخه حرفه‌ای" else "مشاهده و خرید نسخه حرفه‌ای")
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Outlined.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "بررسی به‌روزرسانی برنامه",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "نسخه فعلی: ${PersianFormatters.toPersianDigits(BuildConfig.VERSION_NAME)} (${PersianFormatters.toPersianDigits(BuildConfig.VERSION_CODE)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!UpdateChecker.isRemoteUpdateConfigured) {
                Text(
                    text = "نشانی بررسی نسخه جدید هنوز در پیکربندی انتشار ثبت نشده است؛ کاربان به‌صورت کامل آفلاین کار می‌کند.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                OutlinedButton(
                    onClick = onCheckForUpdate,
                    enabled = !isCheckingUpdate,
                    shape = RoundedCornerShape(appearance.buttonCornerDp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("check_update_button")
                ) {
                    Text(if (isCheckingUpdate) "در حال بررسی..." else "بررسی نسخه جدید")
                }
            }

            updateStatusMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
