package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.R
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AppLockSettings
import com.example.domain.model.LockMethod
import com.example.security.AppLockManager
import com.example.security.BiometricLockHelper
import com.example.security.GeneratedPatternCredentials
import com.example.security.GeneratedPinCredentials
import com.example.ui.theme.LocalKarbanColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AppLockGate(
    appLockSettings: AppLockSettings,
    onUnlockSuccess: () -> Unit,
    onResetPinWithRecovery: (GeneratedPinCredentials) -> Unit,
    onResetPatternWithRecovery: (GeneratedPatternCredentials) -> Unit = {},
    onUnlockAttemptFailed: () -> Unit = {},
) {
    val colors = LocalKarbanColors.current
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()

    var activeMethod by remember(appLockSettings.lockMethod) { mutableStateOf(appLockSettings.lockMethod) }
    var enteredPin by remember { mutableStateOf("") }
    var patternStatusText by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showRecoveryDialog by remember { mutableStateOf(false) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val lockoutState = AppLockManager.evaluateLockout(appLockSettings, nowMillis)
    LaunchedEffect(appLockSettings.lockoutUntilMillis) {
        nowMillis = System.currentTimeMillis()
        while (appLockSettings.lockoutUntilMillis > System.currentTimeMillis()) {
            delay(1_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val canUseBiometric = remember(context, appLockSettings.biometricEnabled) {
        appLockSettings.biometricEnabled && BiometricLockHelper.canUseBiometric(context)
    }

    fun triggerBiometric() {
        val fragActivity = activity ?: return
        BiometricLockHelper.authenticate(
            activity = fragActivity,
            onSuccess = {
                errorMessage = null
                enteredPin = ""
                onUnlockSuccess()
            },
            onError = { msg -> errorMessage = msg },
        )
    }

    LaunchedEffect(canUseBiometric) {
        if (canUseBiometric) {
            triggerBiometric()
        }
    }

    fun verifyPinAndSubmit() {
        val eval = AppLockManager.evaluateLockout(appLockSettings, System.currentTimeMillis())
        if (eval.isLockedOut) {
            nowMillis = System.currentTimeMillis()
            errorMessage = "تلاش‌های ناموفق زیاد. لطفاً ${PersianFormatters.toPersianDigits(eval.remainingSeconds.toInt())} ثانیه صبر کنید."
            enteredPin = ""
            return
        }
        scope.launch {
            val ok = AppLockManager.verifyPin(enteredPin, appLockSettings)
            if (ok) {
                errorMessage = null
                enteredPin = ""
                onUnlockSuccess()
            } else {
                onUnlockAttemptFailed()
                errorMessage = "کد پین واردشده نادرست است."
                enteredPin = ""
            }
        }
    }

    fun verifyPatternAndSubmit(nodes: List<Int>) {
        val eval = AppLockManager.evaluateLockout(appLockSettings, System.currentTimeMillis())
        if (eval.isLockedOut) {
            nowMillis = System.currentTimeMillis()
            errorMessage = "تلاش‌های ناموفق زیاد. لطفاً ${PersianFormatters.toPersianDigits(eval.remainingSeconds.toInt())} ثانیه صبر کنید."
            return
        }
        if (!AppLockManager.isValidPatternNodes(nodes)) {
            errorMessage = "الگو باید حداقل ۴ نقطه متمایز را به هم متصل کند."
            return
        }
        scope.launch {
            val ok = AppLockManager.verifyPattern(nodes, appLockSettings)
            if (ok) {
                errorMessage = null
                patternStatusText = null
                onUnlockSuccess()
            } else {
                onUnlockAttemptFailed()
                errorMessage = "الگوی واردشده نادرست است."
                patternStatusText = null
            }
        }
    }

    val effectiveMethod = when (activeMethod) {
        LockMethod.PIN -> if (appLockSettings.hasPinConfigured) LockMethod.PIN else LockMethod.PATTERN
        LockMethod.PATTERN -> if (appLockSettings.hasPatternConfigured) LockMethod.PATTERN else LockMethod.PIN
    }
    val dotCount = enteredPin.length.coerceIn(4, 8)

    Surface(
        color = colors.background,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 360.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(colors.primaryContainer),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.karban_logo),
                        contentDescription = "لوگوی کاربان",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape),
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "کاربان قفل شده است",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.onBackground,
                    )
                }

                Text(
                    text = if (effectiveMethod == LockMethod.PATTERN) {
                        "برای دسترسی به اطلاعات حضور و غیاب، الگوی ۳×۳ خود را بکشید"
                    } else {
                        "برای دسترسی به اطلاعات حضور و غیاب، کد پین خود را وارد کنید"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                if (lockoutState.isLockedOut) {
                    Surface(
                        color = colors.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lockout_cooldown_banner"),
                    ) {
                        Text(
                            text = "به دلیل تلاش‌های ناموفق متوالی، ورود به مدت ${PersianFormatters.toPersianDigits(lockoutState.remainingSeconds.toInt())} ثانیه محدود شده است.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.onErrorContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("app_lock_error_text"),
                    )
                }

                if (effectiveMethod == LockMethod.PATTERN) {
                    if (patternStatusText != null) {
                        Text(
                            text = patternStatusText.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.primary,
                        )
                    }
                    PatternLockGrid(
                        enabled = !lockoutState.isLockedOut,
                        isError = errorMessage != null,
                        testTagPrefix = "unlock_pattern_grid",
                        onPatternProgress = { nodes ->
                            errorMessage = null
                            patternStatusText = "نقاط انتخاب‌شده: ${PersianFormatters.toPersianDigits(nodes.size)}"
                        },
                        onPatternComplete = { nodes ->
                            verifyPatternAndSubmit(nodes)
                        },
                    )
                } else {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 8.dp),
                        ) {
                            for (i in 0 until dotCount) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (i < enteredPin.length) colors.primary else colors.outlineVariant
                                        ),
                                )
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            val rows = listOf(
                                listOf("1", "2", "3"),
                                listOf("4", "5", "6"),
                                listOf("7", "8", "9"),
                            )
                            rows.forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    row.forEach { digit ->
                                        KeypadDigitButton(
                                            digit = digit,
                                            enabled = !lockoutState.isLockedOut,
                                            onClick = {
                                                if (enteredPin.length < 8) {
                                                    errorMessage = null
                                                    enteredPin += digit
                                                }
                                            },
                                        )
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                Surface(
                                    color = colors.surfaceVariant,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .clickable(enabled = !lockoutState.isLockedOut) {
                                            if (enteredPin.isNotEmpty()) {
                                                enteredPin = enteredPin.dropLast(1)
                                            }
                                        }
                                        .testTag("lock_backspace_button"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                                            contentDescription = "حذف رقم",
                                            tint = colors.onSurfaceVariant,
                                        )
                                    }
                                }

                                KeypadDigitButton(
                                    digit = "0",
                                    enabled = !lockoutState.isLockedOut,
                                    onClick = {
                                        if (enteredPin.length < 8) {
                                            errorMessage = null
                                            enteredPin += "0"
                                        }
                                    },
                                )

                                val ready = enteredPin.length >= 4 && !lockoutState.isLockedOut
                                Surface(
                                    color = if (ready) colors.primary else colors.surfaceVariant,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .clickable(enabled = ready) { verifyPinAndSubmit() }
                                        .testTag("lock_submit_button"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "تایید پین",
                                            tint = if (ready) colors.onPrimary else colors.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (appLockSettings.hasPinConfigured && appLockSettings.hasPatternConfigured) {
                    TextButton(
                        onClick = {
                            errorMessage = null
                            activeMethod = if (effectiveMethod == LockMethod.PIN) LockMethod.PATTERN else LockMethod.PIN
                        },
                        modifier = Modifier.testTag("switch_unlock_method_button"),
                    ) {
                        Text(
                            text = if (effectiveMethod == LockMethod.PIN) {
                                "ورود با الگوی ۳×۳"
                            } else {
                                "ورود با کد پین عددی"
                            },
                            color = colors.secondary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                if (canUseBiometric && activity != null) {
                    OutlinedButton(
                        onClick = { triggerBiometric() },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("lock_biometric_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Fingerprint,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "بازگشایی با اثر انگشت / بیومتریک",
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }

                if (appLockSettings.recoveryHash.isNotBlank()) {
                    TextButton(
                        onClick = { showRecoveryDialog = true },
                        modifier = Modifier.testTag("lock_forgot_pin_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Key,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "فراموشی رمز؟ بازیابی با کد یک‌بارمصرف",
                            color = colors.primary,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }
            }
        }
    }

    if (showRecoveryDialog) {
        LockRecoveryDialog(
            appLockSettings = appLockSettings,
            targetMethod = effectiveMethod,
            onPinRecovered = { creds ->
                showRecoveryDialog = false
                onResetPinWithRecovery(creds)
                onUnlockSuccess()
            },
            onPatternRecovered = { creds ->
                showRecoveryDialog = false
                onResetPatternWithRecovery(creds)
                onUnlockSuccess()
            },
            onDismiss = { showRecoveryDialog = false },
        )
    }
}

@Composable
private fun KeypadDigitButton(
    digit: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = LocalKarbanColors.current
    Surface(
        color = colors.surface,
        shape = CircleShape,
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag("lock_digit_$digit"),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = PersianFormatters.toPersianDigits(digit),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = if (enabled) colors.onSurface else colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LockRecoveryDialog(
    appLockSettings: AppLockSettings,
    targetMethod: LockMethod,
    onPinRecovered: (GeneratedPinCredentials) -> Unit,
    onPatternRecovered: (GeneratedPatternCredentials) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalKarbanColors.current
    val scope = rememberCoroutineScope()

    var recoveryInput by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var drawnPattern by remember { mutableStateOf<List<Int>>(emptyList()) }
    var confirmPattern by remember { mutableStateOf<List<Int>>(emptyList()) }
    var pendingRecoveryCode by remember { mutableStateOf<String?>(null) }
    var pendingPinCreds by remember { mutableStateOf<GeneratedPinCredentials?>(null) }
    var pendingPatternCreds by remember { mutableStateOf<GeneratedPatternCredentials?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val recoveryPlain = pendingRecoveryCode
    if (recoveryPlain != null) {
        AlertDialog(
            onDismissRequest = {},
            containerColor = colors.surface,
            titleContentColor = colors.onSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("کد بازیابی جدید شما", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "قفل جدید ثبت شد. این کد بازیابی یک‌بارمصرف را در جای امن یادداشت کنید (فقط همین یک‌بار نمایش داده می‌شود):",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.secondaryContainer)
                                .padding(14.dp),
                        ) {
                            Text(
                                text = recoveryPlain,
                                color = colors.onSecondaryContainer,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingPinCreds?.let(onPinRecovered)
                        pendingPatternCreds?.let(onPatternRecovered)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                ) {
                    Text("یادداشت کردم و ورود", fontWeight = FontWeight.Bold)
                }
            },
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.onSurface,
        shape = RoundedCornerShape(24.dp),
        title = { Text("بازیابی قفل برنامه", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "کد بازیابی یک‌بارمصرف (KBN-XXXX-XXXX) را وارد کرده و قفل جدید تعیین کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = recoveryInput,
                    onValueChange = {
                        recoveryInput = it
                        errorMsg = null
                    },
                    label = { Text("کد بازیابی (KBN-XXXX-XXXX)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (targetMethod == LockMethod.PATTERN) {
                    Text(
                        text = if (drawnPattern.isEmpty()) {
                            "مرحله ۱: الگوی جدید را بکشید (حداقل ۴ نقطه)"
                        } else {
                            "مرحله ۲: الگوی جدید را دوباره برای تایید بکشید"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primary,
                    )
                    PatternLockGrid(
                        isError = errorMsg != null,
                        testTagPrefix = "recovery_pattern_grid",
                        onPatternComplete = { nodes ->
                            errorMsg = null
                            if (!AppLockManager.isValidPatternNodes(nodes)) {
                                errorMsg = "الگو باید حداقل ۴ نقطه متمایز داشته باشد."
                            } else if (drawnPattern.isEmpty()) {
                                drawnPattern = nodes
                            } else {
                                confirmPattern = nodes
                            }
                        },
                    )
                    if (drawnPattern.isNotEmpty() && confirmPattern.isNotEmpty()) {
                        Text(
                            text = if (drawnPattern == confirmPattern) "الگو تایید شد." else "تکرار الگو مطابقت ندارد.",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (drawnPattern == confirmPattern) colors.secondary else colors.error,
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = {
                            newPin = it.take(8)
                            errorMsg = null
                        },
                        label = { Text("پین جدید (۴ تا ۸ رقم)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = {
                            confirmPin = it.take(8)
                            errorMsg = null
                        },
                        label = { Text("تکرار پین جدید") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        color = colors.error,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        val ok = AppLockManager.verifyRecoveryCode(recoveryInput, appLockSettings)
                        if (!ok) {
                            errorMsg = "کد بازیابی یک‌بارمصرف نادرست است."
                            return@launch
                        }
                        if (targetMethod == LockMethod.PATTERN) {
                            when {
                                !AppLockManager.isValidPatternNodes(drawnPattern) ->
                                    errorMsg = "الگوی جدید باید حداقل ۴ نقطه متمایز داشته باشد."
                                drawnPattern != confirmPattern -> {
                                    errorMsg = "تکرار الگو با الگوی اول یکسان نیست."
                                    confirmPattern = emptyList()
                                }
                                else -> {
                                    val creds = AppLockManager.createPatternCredentials(drawnPattern)
                                    pendingPatternCreds = creds
                                    pendingRecoveryCode = creds.recoveryCodePlain
                                }
                            }
                        } else {
                            val normalizedPin = PersianFormatters.toLatinDigits(newPin.trim())
                            val normalizedConfirm = PersianFormatters.toLatinDigits(confirmPin.trim())
                            when {
                                !AppLockManager.isValidPinFormat(normalizedPin) ->
                                    errorMsg = "پین جدید باید بین ۴ تا ۸ رقم عددی باشد."
                                normalizedPin != normalizedConfirm ->
                                    errorMsg = "تکرار پین جدید مطابقت ندارد."
                                else -> {
                                    val creds = AppLockManager.createPinCredentials(normalizedPin)
                                    pendingPinCreds = creds
                                    pendingRecoveryCode = creds.recoveryCodePlain
                                }
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
            ) {
                Text("تایید و بازگشایی", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = colors.primary)
            }
        },
    )
}
