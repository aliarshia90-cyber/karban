package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlarmAdd
import androidx.compose.material.icons.filled.AlarmOn
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.billing.BillingStore
import com.example.domain.jalali.JALALI_WEEKDAY_SHORT_NAMES
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.APP_VERSION_CODE
import com.example.domain.model.APP_VERSION_NAME
import com.example.domain.model.AlertSoundOption
import com.example.domain.model.AppLockSettings
import com.example.domain.model.AppThemeOption
import com.example.domain.model.AppearanceCornerStyle
import com.example.domain.model.CustomAlarm
import com.example.domain.model.ProAccessSource
import com.example.domain.model.ProAccessStatus
import com.example.security.AppLockManager
import com.example.security.GeneratedPinCredentials
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.PersianTimePickerDialog
import com.example.ui.components.ProBadgeChip
import com.example.ui.components.ProFeatureLockedCard
import com.example.ui.theme.LocalKarbanAppearance
import com.example.ui.theme.LocalKarbanColors
import com.example.update.UpdateChecker
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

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
    onOpenProUpgrade: () -> Unit,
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Palette,
                    contentDescription = null,
                    tint = colors.secondary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "انتخاب پوسته و شخصی‌سازی ظاهر",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppThemeOption.entries.forEach { option ->
                    val locked = option.requiresPro && !isProUnlocked
                    val selected = selectedThemeOption == option && (!option.requiresPro || isProUnlocked)
                    val (swatchPrimary, swatchAccent) = when (option) {
                        AppThemeOption.CLASSIC_NAVY_TURQUOISE -> Color(0xFF0F2744) to Color(0xFF14B8A6)
                        AppThemeOption.PRO_BLUE -> Color(0xFF155EEF) to Color(0xFF0EA5E9)
                        AppThemeOption.PRO_MODERN_DARK -> Color(0xFF111827) to Color(0xFF22D3EE)
                        AppThemeOption.PRO_ELEGANT_PURPLE -> Color(0xFF6D28D9) to Color(0xFFDB2777)
                    }

                    Surface(
                        color = if (selected) colors.primaryContainer else colors.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { if (locked) onOpenProUpgrade() else onSelectAppTheme(option) }
                            .testTag("app_theme_${option.name.lowercase()}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = { if (locked) onOpenProUpgrade() else onSelectAppTheme(option) },
                            )
                            Box(modifier = Modifier.width(34.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(swatchPrimary)
                                        .border(1.5.dp, Color.White, CircleShape),
                                )
                                Box(
                                    modifier = Modifier
                                        .offset(x = 12.dp)
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(swatchAccent)
                                        .border(1.5.dp, Color.White, CircleShape),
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
                                        text = option.titleFa,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                                    )
                                    if (option.requiresPro) {
                                        if (locked) {
                                            Icon(
                                                imageVector = Icons.Filled.Lock,
                                                contentDescription = "نیازمند نسخه حرفه‌ای",
                                                tint = colors.proGold,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                        ProBadgeChip(label = if (isProUnlocked) "فعال" else "Pro")
                                    }
                                }
                                Text(
                                    text = option.descriptionFa,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.outlineVariant)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "انحنای کارت‌ها و دکمه‌ها",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                ProBadgeChip(label = if (isProUnlocked) "فعال" else "Pro")
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AppearanceCornerStyle.entries.forEach { style ->
                    val selected = if (isProUnlocked) cornerStyle == style else style == AppearanceCornerStyle.ROUNDED
                    Surface(
                        color = if (selected) colors.primaryContainer else colors.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        border = if (selected) BorderStroke(1.dp, colors.primary) else null,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (isProUnlocked) onSelectCornerStyle(style) else onOpenProUpgrade()
                            },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        ) {
                            if (!isProUnlocked) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = colors.proGold,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            Text(
                                text = style.titleFa,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable {
                        if (isProUnlocked) onToggleCompactCards(!compactCards) else onOpenProUpgrade()
                    },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "حالت فشرده کارت‌ها",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                        )
                        if (!isProUnlocked) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = colors.proGold,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    Text(
                        text = "نمایش اطلاعات بیشتر در صفحه با فاصله‌بندی کمتر",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = isProUnlocked && compactCards,
                    onCheckedChange = { checked ->
                        if (isProUnlocked) onToggleCompactCards(checked) else onOpenProUpgrade()
                    },
                )
            }

            if (!isProUnlocked) {
                Text(
                    text = "برای فعال‌سازی پوسته‌های اختصاصی، تغییر انحنای کارت‌ها و حالت فشرده به نسخه حرفه‌ای ارتقا دهید.",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = colors.proGold,
                    modifier = Modifier.clickable(onClick = onOpenProUpgrade),
                )
            }
        }
    }
}

@Composable
fun CustomAlarmsProSection(
    alarms: List<CustomAlarm>,
    isProUnlocked: Boolean,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onSaveAlarm: (CustomAlarm) -> Unit,
    onDeleteAlarm: (Long) -> Unit,
    onPreviewSound: (AlertSoundOption, Float) -> Unit,
    onOpenProUpgrade: () -> Unit,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    var editingAlarm by remember { mutableStateOf<CustomAlarm?>(null) }
    var isEditorOpen by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<CustomAlarm?>(null) }

    if (!isProUnlocked) {
        ProFeatureLockedCard(
            title = "زنگ‌ها و هشدارهای متعدد پیشرفته",
            description = "افزودن چندین زنگ نام‌گذاری‌شده با صدای اختصاصی، روزهای هفته و حجم صدا",
            onUpgradeClick = onOpenProUpgrade,
        )
        return
    }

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
            },
        )
    }

    pendingDelete?.let { target ->
        ConfirmActionDialog(
            title = "حذف زنگ سفارشی",
            message = "آیا از حذف زنگ «${target.label}» مطمئن هستید؟",
            onConfirm = {
                onDeleteAlarm(target.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AlarmOn,
                        contentDescription = null,
                        tint = colors.secondary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "زنگ‌های متعدد سفارشی",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary,
                    )
                    ProBadgeChip("Pro")
                }
                OutlinedButton(
                    onClick = {
                        editingAlarm = null
                        isEditorOpen = true
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.testTag("add_custom_alarm_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AlarmAdd,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("زنگ جدید", color = colors.primary, fontWeight = FontWeight.SemiBold)
                }
            }

            if (alarms.isEmpty()) {
                Text(
                    text = "هنوز زنگ سفارشی ثبت نشده است. می‌توانید برای استراحت، ثبت گزارش روزانه یا جلسات کاری زنگ بسازید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    alarms.forEach { alarm ->
                        val daysText = alarm.activeWeekdays
                            .sorted()
                            .mapNotNull { idx -> JALALI_WEEKDAY_SHORT_NAMES.getOrNull(idx) }
                            .joinToString("، ")
                        Surface(
                            color = colors.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${alarm.label} • ${PersianFormatters.formatTimeOfDay(alarm.minutesOfDay)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${alarm.sound.labelFa} • $daysText",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            editingAlarm = alarm
                                            isEditorOpen = true
                                        },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = "ویرایش زنگ",
                                            tint = colors.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    IconButton(onClick = { pendingDelete = alarm }) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "حذف زنگ",
                                            tint = colors.error,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Switch(
                                        checked = alarm.isEnabled,
                                        onCheckedChange = { enabled ->
                                            onSaveAlarm(alarm.copy(isEnabled = enabled))
                                        },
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomAlarmEditorDialog(
    initialAlarm: CustomAlarm?,
    onPreviewSound: (AlertSoundOption, Float) -> Unit,
    onSave: (CustomAlarm) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    var label by remember { mutableStateOf(initialAlarm?.label ?: "یادآور کاری") }
    var minutes by remember { mutableIntStateOf(initialAlarm?.minutesOfDay ?: (12 * 60)) }
    var weekdays by remember { mutableStateOf(initialAlarm?.activeWeekdays ?: listOf(0, 1, 2, 3, 4)) }
    var sound by remember { mutableStateOf(initialAlarm?.sound ?: AlertSoundOption.SOFT_CHIME) }
    var volume by remember { mutableFloatStateOf(initialAlarm?.volume ?: 0.85f) }
    var showTimePicker by remember { mutableStateOf(false) }

    if (showTimePicker) {
        PersianTimePickerDialog(
            title = "ساعت زنگ سفارشی",
            initialMinutes = minutes,
            onConfirm = { m ->
                minutes = m
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false },
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.onSurface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = if (initialAlarm == null) "افزودن زنگ جدید" else "ویرایش زنگ",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it.take(40) },
                    label = { Text("عنوان زنگ") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedButton(
                    onClick = { showTimePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AlarmOn,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ساعت: ${PersianFormatters.formatTimeOfDay(minutes)}",
                        color = colors.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Text(
                    text = "روزهای هفته",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurface,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    JALALI_WEEKDAY_SHORT_NAMES.forEachIndexed { idx, name ->
                        val selected = idx in weekdays
                        Surface(
                            color = if (selected) colors.primaryContainer else colors.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            border = if (selected) BorderStroke(1.dp, colors.primary) else null,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    val set = weekdays.toMutableSet()
                                    if (idx in set && set.size > 1) set.remove(idx) else set.add(idx)
                                    weekdays = set.sorted()
                                },
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                Text(
                    text = "صدا",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurface,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AlertSoundOption.entries.forEach { opt ->
                        val selected = sound == opt
                        Surface(
                            color = if (selected) colors.primaryContainer else colors.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            border = if (selected) BorderStroke(1.dp, colors.primary) else null,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { sound = opt },
                        ) {
                            Text(
                                text = opt.labelFa,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "بلندی: ${PersianFormatters.toPersianDigits((volume * 100f).roundToInt())}٪",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                    TextButton(onClick = { onPreviewSound(sound, volume) }) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تست", color = colors.primary, fontWeight = FontWeight.SemiBold)
                    }
                }
                Slider(
                    value = volume,
                    onValueChange = { volume = it.coerceIn(0f, 1f) },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.primary,
                        activeTrackColor = colors.primary,
                    ),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        CustomAlarm(
                            id = initialAlarm?.id ?: 0L,
                            label = label.trim().ifEmpty { "یادآور سفارشی" },
                            minutesOfDay = minutes,
                            activeWeekdays = weekdays,
                            isEnabled = initialAlarm?.isEnabled ?: true,
                            sound = sound,
                            volume = volume,
                            createdAt = initialAlarm?.createdAt ?: System.currentTimeMillis(),
                        ),
                    )
                },
                shape = RoundedCornerShape(appearance.buttonCorner),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
            ) {
                Text("ذخیره", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = colors.primary)
            }
        },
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
    onOpenProUpgrade: () -> Unit,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var generatedRecoveryToShow by remember { mutableStateOf<String?>(null) }

    if (!isProUnlocked) {
        ProFeatureLockedCard(
            title = "قفل برنامه با پین و اثر انگشت",
            description = "محافظت از سوابق کاری با کد پین امن، کد بازیابی یک‌بارمصرف و بیومتریک",
            onUpgradeClick = onOpenProUpgrade,
        )
        return
    }

    val configured = appLock.hasPinConfigured

    if (showPinSetupDialog) {
        SetupPinDialog(
            isChangeMode = configured,
            onPinCreated = { creds ->
                showPinSetupDialog = false
                onSetNewPin(creds)
                generatedRecoveryToShow = creds.recoveryCodePlain
            },
            onDismiss = { showPinSetupDialog = false },
        )
    }

    generatedRecoveryToShow?.let { recoveryPlain ->
        AlertDialog(
            onDismissRequest = {},
            containerColor = colors.surface,
            titleContentColor = colors.onSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("کد بازیابی یک‌بارمصرف", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "قفل برنامه با موفقیت تنظیم شد. در صورت فراموشی پین، فقط با این کد یک‌بارمصرف می‌توانید پین خود را بازیابی کنید. لطفاً آن را در جای امن نگهداری کنید:",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Surface(
                            color = colors.secondaryContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = recoveryPlain,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSecondaryContainer,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { generatedRecoveryToShow = null },
                    shape = RoundedCornerShape(appearance.buttonCorner),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                ) {
                    Text("یادداشت کردم", fontWeight = FontWeight.Bold)
                }
            },
        )
    }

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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = colors.secondary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "قفل امنیتی و حریم خصوصی",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary,
                )
                ProBadgeChip("Pro")
            }

            SettingsSwitchRow(
                title = "فعال‌سازی قفل برنامه با پین",
                subtitle = if (configured) "پین امنیتی تنظیم شده است" else "ابتدا یک کد پین ۴ تا ۸ رقمی بسازید",
                checked = appLock.isEnabled && configured,
                testTag = "switch_app_lock_enabled",
                onCheckedChange = { enabled ->
                    if (enabled && !configured) showPinSetupDialog = true
                    else onToggleLockEnabled(enabled)
                },
            )

            OutlinedButton(
                onClick = { showPinSetupDialog = true },
                shape = RoundedCornerShape(appearance.buttonCorner),
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .testTag("setup_or_change_pin_button"),
            ) {
                Text(
                    text = if (configured) "تغییر کد پین و دریافت کد بازیابی جدید" else "ساخت کد پین جدید",
                    color = colors.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            if (configured) {
                HorizontalDivider(color = colors.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Fingerprint,
                            contentDescription = null,
                            tint = colors.secondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Column {
                            Text(
                                text = "ورود با اثر انگشت / بیومتریک",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                            )
                            Text(
                                text = if (canUseBiometric) {
                                    "بازگشایی سریع هنگام ورود به برنامه"
                                } else {
                                    "سنسور بیومتریک در این دستگاه فعال یا پشتیبانی نشده است"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                    Switch(
                        checked = appLock.biometricEnabled && canUseBiometric,
                        enabled = canUseBiometric,
                        onCheckedChange = onToggleBiometric,
                        modifier = Modifier.testTag("switch_biometric_lock"),
                    )
                }

                Text(
                    text = "زمان قفل خودکار در پس‌زمینه",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                val timeoutOptions = listOf(
                    0 to "فوری",
                    30 to "۳۰ ثانیه",
                    60 to "۱ دقیقه",
                    300 to "۵ دقیقه",
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    timeoutOptions.forEach { (secs, label) ->
                        val selected = appLock.lockTimeoutSeconds == secs
                        Surface(
                            color = if (selected) colors.primaryContainer else colors.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            border = if (selected) BorderStroke(1.dp, colors.primary) else null,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onUpdateLockTimeout(secs) },
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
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
    onDismiss: () -> Unit,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.onSurface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = if (isChangeMode) "تغییر کد پین" else "تنظیم کد پین جدید",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "یک کد پین عددی بین ۴ تا ۸ رقم وارد کنید. پس از ثبت، یک کد بازیابی یک‌بارمصرف ساخته می‌شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = it.take(8)
                        error = null
                    },
                    label = { Text("کد پین (۴ تا ۸ رقم)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("setup_pin_input"),
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = {
                        confirmPin = it.take(8)
                        error = null
                    },
                    label = { Text("تکرار کد پین") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("setup_confirm_pin_input"),
                )
                error?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p1 = PersianFormatters.toLatinDigits(pin.trim())
                    val p2 = PersianFormatters.toLatinDigits(confirmPin.trim())
                    when {
                        !AppLockManager.isValidPinFormat(p1) -> error = "کد پین باید ۴ تا ۸ رقم عددی باشد."
                        p1 != p2 -> error = "تکرار کد پین مطابقت ندارد."
                        else -> {
                            scope.launch {
                                val creds = AppLockManager.createPinCredentials(p1)
                                onPinCreated(creds)
                            }
                        }
                    }
                },
                shape = RoundedCornerShape(appearance.buttonCorner),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                modifier = Modifier.testTag("setup_pin_submit"),
            ) {
                Text("ثبت پین", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = colors.primary)
            }
        },
    )
}

@Composable
fun UpdateAndProStatusSection(
    proStatus: ProAccessStatus,
    isCheckingUpdate: Boolean,
    onOpenProUpgrade: () -> Unit,
    onCheckForUpdate: () -> Unit,
) {
    val colors = LocalKarbanColors.current
    val appearance = LocalKarbanAppearance.current
    val isProUnlocked = proStatus.isProAccessible
    val isBazaarStore = BillingStore.fromConfig() == BillingStore.CAFE_BAZAAR
    val titleText = when (proStatus.accessSource) {
        ProAccessSource.PLAY_BILLING_PURCHASE,
        ProAccessSource.BAZAAR_BILLING_PURCHASE,
        -> "نسخه حرفه‌ای دائمی کاربان فعال است"
        ProAccessSource.ONE_TIME_PREVIEW -> "پیش‌نمایش یک‌بارمصرف نسخه حرفه‌ای فعال است"
        ProAccessSource.DEBUG_OVERRIDE -> "دسترسی آزمایشی نسخه حرفه‌ای (Debug)"
        ProAccessSource.NONE -> "ارتقا به کاربان حرفه‌ای (Pro)"
    }
    val subtitleText = when (proStatus.accessSource) {
        ProAccessSource.PLAY_BILLING_PURCHASE ->
            "تمامی ۱۴ قابلیت پیشرفته کاربان از جمله پوسته‌ها، نمودارها، PDF، اکسل و قفل امنیتی با خرید گوگل‌پلی فعال هستند."
        ProAccessSource.BAZAAR_BILLING_PURCHASE ->
            "تمامی ۱۴ قابلیت پیشرفته کاربان از جمله پوسته‌ها، نمودارها، PDF، اکسل و قفل امنیتی با خرید کافه‌بازار فعال هستند."
        ProAccessSource.ONE_TIME_PREVIEW ->
            "در حال آزمایش موقت تمام قابلیت‌های حرفه‌ای در اولین اجرا هستید. این پیش‌نمایش موقت است و خرید دائمی محسوب نمی‌شود."
        ProAccessSource.DEBUG_OVERRIDE ->
            "تست تمام امکانات حرفه‌ای از طریق گزینه توسعه‌دهنده (فقط در بیلد Debug) فعال است."
        ProAccessSource.NONE ->
            if (isBazaarStore) {
                "با پرداخت یک‌باره و دائمی از طریق کافه‌بازار، تمام ۱۴ قابلیت پیشرفته کاربان برای همیشه باز می‌شوند."
            } else {
                "با پرداخت یک‌باره و دائمی از طریق Google Play Billing، تمام ۱۴ قابلیت پیشرفته کاربان برای همیشه باز می‌شوند."
            }
    }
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = if (proStatus.hasPurchasedPro) Icons.Filled.Verified else Icons.Filled.WorkspacePremium,
                    contentDescription = null,
                    tint = colors.proGold,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                )
            }

            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )

            Button(
                onClick = onOpenProUpgrade,
                shape = RoundedCornerShape(appearance.buttonCorner),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (proStatus.hasPurchasedPro) colors.primary else colors.proGold,
                    contentColor = Color.White,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("settings_pro_upgrade_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.WorkspacePremium,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when (proStatus.accessSource) {
                        ProAccessSource.PLAY_BILLING_PURCHASE,
                        ProAccessSource.BAZAAR_BILLING_PURCHASE,
                        -> "مدیریت وضعیت نسخه حرفه‌ای"
                        ProAccessSource.ONE_TIME_PREVIEW -> "خرید دائمی یا مشاهده جزئیات پیش‌نمایش"
                        ProAccessSource.DEBUG_OVERRIDE -> "مدیریت خرید نسخه حرفه‌ای (Pro)"
                        ProAccessSource.NONE -> "مشاهده و خرید نسخه حرفه‌ای"
                    },
                    fontWeight = FontWeight.Bold,
                )
            }

            HorizontalDivider(color = colors.outlineVariant)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    tint = colors.secondary,
                    modifier = Modifier.size(20.dp),
                )
                Column {
                    Text(
                        text = "بررسی به‌روزرسانی برنامه",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                    )
                    Text(
                        text = "نسخه فعلی: ${PersianFormatters.toPersianDigits(APP_VERSION_NAME)} (${PersianFormatters.toPersianDigits(APP_VERSION_CODE)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }

            if (!UpdateChecker.isRemoteUpdateConfigured) {
                Text(
                    text = "نشانی بررسی نسخه جدید هنوز در پیکربندی انتشار ثبت نشده است؛ کاربان به‌صورت کامل آفلاین کار می‌کند.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            } else {
                OutlinedButton(
                    onClick = onCheckForUpdate,
                    enabled = !isCheckingUpdate,
                    shape = RoundedCornerShape(appearance.buttonCorner),
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .testTag("check_update_button"),
                ) {
                    Text(
                        text = if (isCheckingUpdate) "در حال بررسی..." else "بررسی نسخه جدید",
                        color = colors.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}
