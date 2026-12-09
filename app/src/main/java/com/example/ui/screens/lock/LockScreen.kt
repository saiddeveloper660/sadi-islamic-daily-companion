package com.example.ui.screens.lock

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.data.security.BiometricHelper
import com.example.data.security.SecurityUtil
import com.example.ui.util.BanglaUtil
import com.example.ui.viewmodels.MainViewModel
import kotlinx.coroutines.delay

@Composable
fun LockScreen(
    mainViewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val prefs by mainViewModel.userPreferences.collectAsStateWithLifecycle()
    val useBangla = prefs.useBanglaNumerals
    val failedAttempts by mainViewModel.failedAttempts.collectAsStateWithLifecycle()
    val lockoutUntil by mainViewModel.lockoutUntil.collectAsStateWithLifecycle()

    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var remainingSeconds by remember { mutableIntStateOf(0) }
    var showForgotPinDialog by remember { mutableStateOf(false) }

    val isBiometricCapable = remember { BiometricHelper.isBiometricAvailable(context) }
    val isBiometricEnabled = prefs.isBiometricEnabled && isBiometricCapable

    // Lockout countdown timer
    LaunchedEffect(lockoutUntil) {
        while (mainViewModel.isCurrentlyLockedOut()) {
            remainingSeconds = mainViewModel.remainingLockoutSeconds()
            delay(1000L)
        }
        remainingSeconds = 0
    }

    // Auto prompt biometric on first display if enabled and not locked out
    LaunchedEffect(Unit) {
        if (isBiometricEnabled && activity != null && !mainViewModel.isCurrentlyLockedOut()) {
            BiometricHelper.showBiometricPrompt(
                activity = activity,
                title = "সাদি অ্যাপ আনলক",
                subtitle = "আপনার ফিঙ্গারপ্রিন্ট দিয়ে অ্যাপটি আনলক করুন",
                negativeButtonText = "পিন ব্যবহার করুন",
                onSuccess = {
                    mainViewModel.unlockBiometric()
                },
                onError = { _, _ -> },
                onFailed = {
                    errorMessage = "বায়োমেট্রিক শনাক্তকরণ ব্যর্থ হয়েছে। পিন ব্যবহার করুন।"
                }
            )
        }
    }

    fun handleKeyPress(key: String) {
        if (mainViewModel.isCurrentlyLockedOut()) {
            errorMessage = "অপেক্ষা করুন: ${BanglaUtil.toBangla(remainingSeconds, useBangla)} সেকেন্ড বাকি।"
            return
        }

        if (enteredPin.length < 4) {
            val newPin = enteredPin + key
            enteredPin = newPin
            errorMessage = null

            if (newPin.length == 4) {
                val success = mainViewModel.unlock(newPin)
                if (!success) {
                    enteredPin = ""
                    if (mainViewModel.isCurrentlyLockedOut()) {
                        remainingSeconds = mainViewModel.remainingLockoutSeconds()
                        errorMessage = "খুব বেশি ভুল চেষ্টা! ৩০ সেকেন্ডের জন্য লক করা হয়েছে।"
                    } else {
                        val remaining = 5 - (failedAttempts + 1).coerceAtMost(5)
                        errorMessage = if (remaining > 0) {
                            "ভুল পিন কোড! আরও ${BanglaUtil.toBangla(remaining, useBangla)}টি প্রচেষ্টা বাকি আছে।"
                        } else {
                            "ভুল পিন কোড! অনুগ্রহ করে আবার চেষ্টা করুন।"
                        }
                    }
                }
            }
        }
    }

    fun handleBackspace() {
        if (enteredPin.isNotEmpty()) {
            enteredPin = enteredPin.dropLast(1)
            errorMessage = null
        }
    }

    fun triggerBiometric() {
        if (activity != null && isBiometricEnabled) {
            if (mainViewModel.isCurrentlyLockedOut()) {
                errorMessage = "লকআউট সক্রিয় রয়েছে। অপেক্ষা করুন।"
                return
            }
            BiometricHelper.showBiometricPrompt(
                activity = activity,
                title = "সাদি অ্যাপ আনলক",
                subtitle = "ফিঙ্গারপ্রিন্ট সেন্সরে আঙুল রাখুন",
                negativeButtonText = "পিন ব্যবহার করুন",
                onSuccess = {
                    mainViewModel.unlockBiometric()
                },
                onError = { _, errString ->
                    errorMessage = errString.toString()
                },
                onFailed = {
                    errorMessage = "বায়োমেট্রিক মেলেনি। পিন ব্যবহার করুন।"
                }
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        // Branding and emblem
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Mosque,
                    contentDescription = "সাদি আইকন",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(46.dp)
                )
            }

            Text(
                text = "সাদি (Sadi)",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = "আপনার ব্যক্তিগত ইবাদত ও সালাতের সুরক্ষিত খতিয়ান",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            // 4 Pin dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until 4) {
                    val isFilled = i < enteredPin.length
                    val isError = errorMessage != null
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isError -> MaterialTheme.colorScheme.error
                                    isFilled -> MaterialTheme.colorScheme.primary
                                    else -> Color.Transparent
                                }
                            )
                            .border(
                                width = 2.dp,
                                color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                shape = CircleShape
                            )
                    )
                }
            }

            AnimatedVisibility(visible = errorMessage != null) {
                Text(
                    text = errorMessage ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp, start = 8.dp, end = 8.dp)
                )
            }

            if (remainingSeconds > 0) {
                Text(
                    text = "পুনরায় চেষ্টা করার সময় বাকি: ${BanglaUtil.toBangla(remainingSeconds, useBangla)} সেকেন্ড",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Keypad Grid
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val keyRows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("bio", "0", "del")
            )

            keyRows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    row.forEach { key ->
                        when (key) {
                            "bio" -> {
                                if (isBiometricEnabled) {
                                    Box(
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
                                            .clickable { triggerBiometric() }
                                            .testTag("keypad_biometric"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Fingerprint,
                                            contentDescription = "বায়োমেট্রিক আনলক",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.size(72.dp))
                                }
                            }

                            "del" -> {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .clickable { handleBackspace() }
                                        .testTag("keypad_del"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                                        contentDescription = "মুছুন",
                                        tint = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }

                            else -> {
                                val displayNum = BanglaUtil.toBangla(key, useBangla)
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                        .clickable { handleKeyPress(key) }
                                        .testTag("keypad_$key"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = displayNum,
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // "Forgot PIN?" Option
        TextButton(
            onClick = { showForgotPinDialog = true },
            modifier = Modifier.testTag("lock_forgot_pin_button")
        ) {
            Icon(
                imageVector = Icons.Default.Security,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "পিন ভুলে গেছেন? নিরাপত্তা প্রশ্ন দিয়ে রিসেট করুন",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }

    // Security Question PIN Reset Dialog
    if (showForgotPinDialog) {
        val selectedCategory = SecurityUtil.securityQuestionCategories.find {
            it.id == prefs.securityQuestionCategory
        } ?: SecurityUtil.securityQuestionCategories.first()

        var answerInput by remember { mutableStateOf("") }
        var isAnswerVerified by remember { mutableStateOf(false) }
        var newPinInput by remember { mutableStateOf("") }
        var confirmPinInput by remember { mutableStateOf("") }
        var resetError by remember { mutableStateOf<String?>(null) }

        val hasConfiguredQuestion = prefs.securityAnswerHash.isNotBlank()

        AlertDialog(
            onDismissRequest = { showForgotPinDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(imageVector = Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("পিন রিসেট ও নিরাপত্তা প্রশ্ন", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!hasConfiguredQuestion) {
                        Text(
                            text = "কোনো নিরাপত্তা প্রশ্ন সেট করা নেই। আপনি যদি আপনার পিন ভুলে গিয়ে থাকেন, সেটিংস থেকে পরিবর্তন করতে হবে।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (!isAnswerVerified) {
                        Text(
                            text = "নির্ধারিত প্রশ্নের সঠিক উত্তর দিন:",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .padding(12.dp)
                        ) {
                            Column {
                                Text(
                                    text = selectedCategory.titleBangla,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = selectedCategory.hintBangla,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        OutlinedTextField(
                            value = answerInput,
                            onValueChange = {
                                answerInput = it
                                resetError = null
                            },
                            label = { Text("আপনার উত্তর") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("forgot_pin_answer_input")
                        )
                    } else {
                        Text(
                            text = "উত্তর সঠিক হয়েছে! এবার নতুন ৪-সংখ্যার পিন নির্ধারণ করুন:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )

                        OutlinedTextField(
                            value = newPinInput,
                            onValueChange = { if (it.length <= 4) newPinInput = it.filter { c -> c.isDigit() } },
                            label = { Text("নতুন ৪-সংখ্যার পিন") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reset_new_pin_input")
                        )

                        OutlinedTextField(
                            value = confirmPinInput,
                            onValueChange = { if (it.length <= 4) confirmPinInput = it.filter { c -> c.isDigit() } },
                            label = { Text("নতুন পিন নিশ্চিত করুন") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reset_confirm_pin_input")
                        )
                    }

                    if (resetError != null) {
                        Text(
                            text = resetError ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                if (!hasConfiguredQuestion) {
                    Button(onClick = { showForgotPinDialog = false }) {
                        Text("ঠিক আছে")
                    }
                } else if (!isAnswerVerified) {
                    Button(
                        onClick = {
                            if (answerInput.isBlank()) {
                                resetError = "অনুগ্রহ করে উত্তর প্রদান করুন।"
                                return@Button
                            }
                            val verified = mainViewModel.verifySecurityAnswer(answerInput)
                            if (verified) {
                                isAnswerVerified = true
                                resetError = null
                            } else {
                                resetError = "ভুল উত্তর! সঠিক উত্তর প্রদান করুন।"
                            }
                        },
                        modifier = Modifier.testTag("verify_answer_button")
                    ) {
                        Text("যাচাই করুন")
                    }
                } else {
                    Button(
                        onClick = {
                            if (newPinInput.length != 4) {
                                resetError = "পিন অবশ্যই ৪ সংখ্যার হতে হবে।"
                                return@Button
                            }
                            if (newPinInput != confirmPinInput) {
                                resetError = "উভয় পিন হুবহু এক হতে হবে।"
                                return@Button
                            }
                            val ok = mainViewModel.resetPinWithSecurityAnswer(answerInput, newPinInput)
                            if (ok) {
                                showForgotPinDialog = false
                            } else {
                                resetError = "পিন রিসেট ব্যর্থ হয়েছে।"
                            }
                        },
                        modifier = Modifier.testTag("save_reset_pin_button")
                    ) {
                        Text("পিন সংরক্ষণ করুন")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotPinDialog = false }) {
                    Text("বাতিল")
                }
            }
        )
    }
}
