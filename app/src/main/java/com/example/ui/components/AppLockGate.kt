package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.CompositionLocalProvider
import com.example.R
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AppLockSettings
import com.example.security.AppLockManager
import com.example.security.GeneratedPinCredentials

@Composable
fun AppLockGate(
    appLockSettings: AppLockSettings,
    canUseBiometric: Boolean,
    onUnlockSuccess: () -> Unit,
    onRequestBiometric: (onError: (String) -> Unit) -> Unit,
    onResetPinWithRecovery: (GeneratedPinCredentials) -> Unit
) {
    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showRecoveryDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (appLockSettings.biometricEnabled && canUseBiometric) {
            onRequestBiometric { msg -> errorMessage = msg }
        }
    }

    if (showRecoveryDialog) {
        PinRecoveryDialog(
            appLockSettings = appLockSettings,
            onRecoveredAndReset = { creds ->
                showRecoveryDialog = false
                onResetPinWithRecovery(creds)
                onUnlockSuccess()
            },
            onDismiss = { showRecoveryDialog = false }
        )
    }

    val verifyAndSubmit = {
        if (AppLockManager.verifyPin(enteredPin, appLockSettings)) {
            errorMessage = null
            enteredPin = ""
            onUnlockSuccess()
        } else {
            errorMessage = "کد پین واردشده نادرست است."
            enteredPin = ""
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("app_lock_gate"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 360.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(id = R.drawable.karban_icon_fg_1796648189034),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "کاربان قفل شده است",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "برای دسترسی به اطلاعات حضور و غیاب، کد پین خود را وارد کنید",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                // PIN Dots Indicator
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        val dotCount = maxOf(4, enteredPin.length.coerceAtMost(8))
                        for (i in 0 until dotCount) {
                            val filled = i < enteredPin.length
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (filled) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant
                                    )
                            )
                        }
                    }
                }

                errorMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }

                // Numeric Keypad
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9")
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        rows.forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                row.forEach { digit ->
                                    PinPadKey(
                                        label = PersianFormatters.toPersianDigits(digit),
                                        onClick = {
                                            if (enteredPin.length < 8) {
                                                errorMessage = null
                                                enteredPin += digit
                                            }
                                        },
                                        tag = "pin_key_$digit"
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            // Backspace
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        if (enteredPin.isNotEmpty()) {
                                            enteredPin = enteredPin.dropLast(1)
                                        }
                                    }
                                    .testTag("pin_key_backspace")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.Backspace,
                                        contentDescription = "حذف رقم"
                                    )
                                }
                            }

                            PinPadKey(
                                label = PersianFormatters.toPersianDigits("0"),
                                onClick = {
                                    if (enteredPin.length < 8) {
                                        errorMessage = null
                                        enteredPin += "0"
                                    }
                                },
                                tag = "pin_key_0"
                            )

                            // Submit
                            Surface(
                                shape = CircleShape,
                                color = if (enteredPin.length >= 4) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (enteredPin.length >= 4) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = enteredPin.length >= 4) { verifyAndSubmit() }
                                    .testTag("pin_key_submit")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = "تایید پین"
                                    )
                                }
                            }
                        }
                    }
                }

                if (appLockSettings.biometricEnabled && canUseBiometric) {
                    OutlinedButton(
                        onClick = { onRequestBiometric { msg -> errorMessage = msg } },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pin_biometric_button")
                    ) {
                        Icon(Icons.Outlined.Fingerprint, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("بازگشایی با اثر انگشت / بیومتریک")
                    }
                }

                if (appLockSettings.recoveryHash.isNotBlank()) {
                    TextButton(
                        onClick = { showRecoveryDialog = true },
                        modifier = Modifier.testTag("pin_forgot_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Key,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("فراموشی پین؟ بازیابی با کد یک‌بارمصرف")
                    }
                }
            }
        }
    }
}

@Composable
private fun PinPadKey(
    label: String,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PinRecoveryDialog(
    appLockSettings: AppLockSettings,
    onRecoveredAndReset: (GeneratedPinCredentials) -> Unit,
    onDismiss: () -> Unit
) {
    var recoveryInput by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var step2NewCredentials by remember { mutableStateOf<GeneratedPinCredentials?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val pendingGenerated = step2NewCredentials
    if (pendingGenerated != null) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("کد بازیابی جدید شما", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "پین جدید ثبت شد. این کد بازیابی یک‌بارمصرف را در جای امن یادداشت کنید (فقط همین یک‌بار نمایش داده می‌شود):",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = pendingGenerated.recoveryCodePlain,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { onRecoveredAndReset(pendingGenerated) }) {
                    Text("یادداشت کردم و ورود")
                }
            }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("بازیابی قفل برنامه", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "کد بازیابی یک‌بارمصرفی که هنگام ساخت پین نمایش داده شد (مانند KBN-XXXX-XXXX) را وارد کرده و پین جدید تعیین کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = recoveryInput,
                    onValueChange = {
                        recoveryInput = it
                        errorMsg = null
                    },
                    label = { Text("کد بازیابی یک‌بارمصرف") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newPin,
                    onValueChange = {
                        newPin = it.take(8)
                        errorMsg = null
                    },
                    label = { Text("پین جدید (۴ تا ۸ رقم)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = {
                        confirmPin = it.take(8)
                        errorMsg = null
                    },
                    label = { Text("تکرار پین جدید") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                errorMsg?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val normalizedPin = PersianFormatters.toLatinDigits(newPin.trim())
                    val normalizedConfirm = PersianFormatters.toLatinDigits(confirmPin.trim())
                    when {
                        !AppLockManager.verifyRecoveryCode(recoveryInput, appLockSettings) -> {
                            errorMsg = "کد بازیابی یک‌بارمصرف نادرست است."
                        }
                        !AppLockManager.isValidPinFormat(normalizedPin) -> {
                            errorMsg = "پین جدید باید بین ۴ تا ۸ رقم عددی باشد."
                        }
                        normalizedPin != normalizedConfirm -> {
                            errorMsg = "تکرار پین جدید مطابقت ندارد."
                        }
                        else -> {
                            step2NewCredentials = AppLockManager.createPinCredentials(normalizedPin)
                        }
                    }
                }
            ) {
                Text("تایید و تغییر پین")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}
