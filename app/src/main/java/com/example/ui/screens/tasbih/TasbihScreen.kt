package com.example.ui.screens.tasbih

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.graphicsLayer
import com.example.ui.components.bounceClick
import com.example.ui.components.rememberBreathingScale
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.lerp
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.GlassCard
import com.example.ui.components.GlossyButton
import com.example.ui.components.GlossyTonalButton
import com.example.ui.components.SadiTopAppBar
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Emerald700
import com.example.ui.theme.GoldBase
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldDark
import com.example.ui.theme.StatusPerformedLight
import com.example.ui.util.BanglaUtil
import com.example.ui.viewmodels.DefaultDhikrPresets
import com.example.ui.viewmodels.DhikrPreset
import com.example.ui.viewmodels.MainViewModel
import com.example.ui.viewmodels.TasbihViewModel

@Composable
fun TasbihScreen(
    tasbihViewModel: TasbihViewModel,
    mainViewModel: MainViewModel,
    onNavigateToSettings: () -> Unit = {},
    onNavigateToNotifications: (() -> Unit)? = null,
    canNavigateBack: Boolean = false,
    onNavigateBack: () -> Unit = {},
    onNavigateToAccount: (() -> Unit)? = null,
    isSignedIn: Boolean = false,
    userPhotoUrl: String? = null,
    userDisplayName: String? = null,
    modifier: Modifier = Modifier
) {
    val prefs by mainViewModel.userPreferences.collectAsStateWithLifecycle()
    val count by tasbihViewModel.count.collectAsStateWithLifecycle()
    val target by tasbihViewModel.target.collectAsStateWithLifecycle()
    val currentDhikr by tasbihViewModel.currentDhikr.collectAsStateWithLifecycle()
    val targetReached by tasbihViewModel.targetReached.collectAsStateWithLifecycle()
    val sessionHistory by tasbihViewModel.sessionHistory.collectAsStateWithLifecycle()
    val useBangla = prefs.useBanglaNumerals

    var showResetDialog by remember { mutableStateOf(false) }
    var showCustomTargetDialog by remember { mutableStateOf(false) }
    var customTargetInput by remember { mutableStateOf("") }
    var showCustomDhikrDialog by remember { mutableStateOf(false) }
    var customDhikrNameInput by remember { mutableStateOf("") }
    var customDhikrArabicInput by remember { mutableStateOf("") }
    var showHistoryDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = canNavigateBack) { onNavigateBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        SadiTopAppBar(
            title = "ডিজিটাল তাসবিহ",
            canNavigateBack = canNavigateBack,
            onNavigateBack = onNavigateBack,
            onSettingsClick = onNavigateToSettings,
            onNotificationsClick = onNavigateToNotifications,
            onLockClick = if (prefs.isAppLockEnabled) { { mainViewModel.lock() } } else null,
            onAccountClick = onNavigateToAccount,
            isSignedIn = isSignedIn,
            userPhotoUrl = userPhotoUrl,
            userDisplayName = userDisplayName
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(2.dp))
                // Dhikr Presets horizontal row
                Text(
                    text = "জিকির নির্বাচন করুন",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, bottom = 2.dp)
                )
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(DefaultDhikrPresets, key = { it.nameBangla }) { preset ->
                        val isSelected = currentDhikr.nameBangla == preset.nameBangla
                        FilterChip(
                            selected = isSelected,
                            onClick = { tasbihViewModel.selectPreset(preset) },
                            label = { Text(preset.nameBangla, fontSize = 13.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("dhikr_preset_${preset.nameBangla}")
                        )
                    }
                    item {
                        FilterChip(
                            selected = currentDhikr.meaningBangla == "কাস্টম জিকির",
                            onClick = { showCustomDhikrDialog = true },
                            label = { Text("+ কাস্টম", fontSize = 13.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("dhikr_preset_custom")
                        )
                    }
                }
            }

            // Target selector chips
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "গণনার লক্ষ্য:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(33, 100, 0).forEach { targetOption ->
                            val isSelected = target == targetOption
                            val label = when (targetOption) {
                                33 -> BanglaUtil.toBangla(33, useBangla)
                                100 -> BanglaUtil.toBangla(100, useBangla)
                                else -> "অসীম"
                            }
                            FilterChip(
                                selected = isSelected,
                                onClick = { tasbihViewModel.setTarget(targetOption) },
                                label = { Text(label, fontSize = 12.sp) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("target_chip_$targetOption")
                            )
                        }

                        // Custom target button
                        FilterChip(
                            selected = target !in listOf(33, 100, 0),
                            onClick = { showCustomTargetDialog = true },
                            label = {
                                Text(
                                    if (target !in listOf(33, 100, 0))
                                        BanglaUtil.toBangla(target, useBangla)
                                    else "অন্যান্য",
                                    fontSize = 12.sp
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("target_chip_custom")
                        )
                    }
                }
            }

            // Central Card with Arabic Calligraphy & Target Celebration
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    shadowElevation = 8.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Arabic display
                        Text(
                            text = currentDhikr.textArabic,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = currentDhikr.nameBangla,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (currentDhikr.meaningBangla.isNotEmpty() && currentDhikr.meaningBangla != "কাস্টম জিকির") {
                            Text(
                                text = "অর্থ: \"${currentDhikr.meaningBangla}\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }

                        // Target Reached Announcement with gentle pulse
                        AnimatedVisibility(visible = targetReached) {
                            val celebrationScale = rememberBreathingScale(0.985f, 1.015f)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = GoldContainer,
                                border = androidx.compose.foundation.BorderStroke(1.dp, GoldBase.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        scaleX = celebrationScale
                                        scaleY = celebrationScale
                                    }
                                    .padding(vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = GoldDark,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "আলহামদুলিল্লাহ! লক্ষ্য (${BanglaUtil.toBangla(target, useBangla)}) পূর্ণ হয়েছে",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldDark
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Large Circular 3D Glossy Tap Orb with Soft Shadow & Tactile Bounce
                        val buttonColor = if (targetReached) GoldBase else Emerald700
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(220.dp)
                                .bounceClick(scaleDown = 0.94f) {
                                    tasbihViewModel.increment(
                                        vibrationEnabled = prefs.vibrationEnabled,
                                        soundEnabled = prefs.soundEnabled
                                    )
                                }
                                .shadow(
                                    elevation = 14.dp,
                                    shape = CircleShape,
                                    ambientColor = buttonColor.copy(alpha = 0.36f),
                                    spotColor = buttonColor.copy(alpha = 0.48f)
                                )
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            lerp(buttonColor, Color.White, 0.22f),
                                            buttonColor,
                                            lerp(buttonColor, Color.Black, 0.18f)
                                        )
                                    )
                                )
                                .drawWithContent {
                                    drawContent()
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                Color.White.copy(alpha = 0.34f),
                                                Color.Transparent
                                            ),
                                            startY = 0f,
                                            endY = size.height * 0.48f
                                        ),
                                        size = Size(size.width, size.height * 0.48f)
                                    )
                                }
                                .border(3.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                                .testTag("tasbih_main_tap_button")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                AnimatedContent(
                                    targetState = count,
                                    transitionSpec = {
                                        if (targetState > initialState) {
                                            (slideInVertically { height -> height / 2 } + fadeIn()) togetherWith
                                                    (slideOutVertically { height -> -height / 2 } + fadeOut())
                                        } else {
                                            (slideInVertically { height -> -height / 2 } + fadeIn()) togetherWith
                                                    (slideOutVertically { height -> height / 2 } + fadeOut())
                                        }.using(SizeTransform(clip = false))
                                    },
                                    label = "tasbih_count_anim"
                                ) { displayedCount ->
                                    Text(
                                        text = BanglaUtil.toBangla(displayedCount, useBangla),
                                        fontSize = 56.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                }
                                Text(
                                    text = if (target > 0)
                                        "/ ${BanglaUtil.toBangla(target, useBangla)}"
                                    else "অসীম গণনা",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = "ট্যাপ করুন",
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.7f),
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Action Controls: Undo, Reset, New Session
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Undo button
                            GlossyTonalButton(
                                onClick = { tasbihViewModel.undo() },
                                enabled = count > 0,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tasbih_undo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Undo,
                                    contentDescription = "পূর্বাবস্থায় নিন",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("আগের সংখ্যা", fontSize = 11.5.sp, maxLines = 1)
                            }

                            // Reset button
                            GlossyTonalButton(
                                onClick = { showResetDialog = true },
                                enabled = count > 0,
                                shape = RoundedCornerShape(12.dp),
                                tintColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.error,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(0.85f)
                                    .testTag("tasbih_reset_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "রিসেট",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("রিসেট", fontSize = 11.5.sp, maxLines = 1)
                            }

                            // New Session button
                            GlossyButton(
                                onClick = { tasbihViewModel.startNewSession() },
                                shape = RoundedCornerShape(12.dp),
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tasbih_new_session_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "নতুন পর্ব",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("নতুন পর্ব", fontSize = 11.5.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Quick Toggles and History bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Vibration toggle
                        IconButton(
                            onClick = { mainViewModel.toggleVibration(!prefs.vibrationEnabled) },
                            modifier = Modifier.testTag("tasbih_vibrate_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Vibration,
                                contentDescription = "কম্পন টগল",
                                tint = if (prefs.vibrationEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            )
                        }

                        // Sound toggle
                        IconButton(
                            onClick = { mainViewModel.toggleSound(!prefs.soundEnabled) },
                            modifier = Modifier.testTag("tasbih_sound_toggle")
                        ) {
                            Icon(
                                imageVector = if (prefs.soundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                                contentDescription = "শব্দ টগল",
                                tint = if (prefs.soundEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            )
                        }
                    }

                    TextButton(
                        onClick = { showHistoryDialog = true },
                        modifier = Modifier.testTag("tasbih_view_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("অতীতের জিকির ইতিহাস (${BanglaUtil.toBangla(sessionHistory.size, useBangla)})")
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Reset confirmation dialog
    if (showResetDialog) {
        ConfirmDialog(
            title = "তাসবিহ গণনা রিসেট করবেন?",
            message = "বর্তমান গণনাটি রিসেট করে ০ তে ফিরিয়ে নেওয়া হবে। (পূর্বের সম্পন্ন পর্বগুলো ইতিহাসে সংরক্ষিত থাকবে)।",
            confirmText = "হ্যাঁ, রিসেট করুন",
            cancelText = "বাতিল",
            onConfirm = {
                tasbihViewModel.reset()
                showResetDialog = false
            },
            onDismiss = { showResetDialog = false }
        )
    }

    // Custom Target Dialog
    if (showCustomTargetDialog) {
        AlertDialog(
            onDismissRequest = { showCustomTargetDialog = false },
            title = { Text("কাস্টম লক্ষ্য নির্ধারণ") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "আপনার কাঙ্ক্ষিত গণনার সংখ্যা লিখুন (যেমন: ৫০, ৫০০):",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = customTargetInput,
                        onValueChange = { customTargetInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("লক্ষ্য সংখ্যা") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val num = customTargetInput.toIntOrNull()
                        if (num != null && num > 0) {
                            tasbihViewModel.setTarget(num)
                        }
                        showCustomTargetDialog = false
                    }
                ) {
                    Text("সংরক্ষণ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomTargetDialog = false }) {
                    Text("বাতিল")
                }
            }
        )
    }

    // Custom Dhikr Dialog
    if (showCustomDhikrDialog) {
        AlertDialog(
            onDismissRequest = { showCustomDhikrDialog = false },
            title = { Text("কাস্টম জিকির যোগ করুন") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customDhikrNameInput,
                        onValueChange = { customDhikrNameInput = it },
                        label = { Text("জিকিরের নাম (বাংলা)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = customDhikrArabicInput,
                        onValueChange = { customDhikrArabicInput = it },
                        label = { Text("আরবি পাঠ (ঐচ্ছিক)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (customDhikrNameInput.isNotBlank()) {
                            tasbihViewModel.setCustomDhikr(
                                customDhikrNameInput.trim(),
                                customDhikrArabicInput.trim()
                            )
                        }
                        showCustomDhikrDialog = false
                    }
                ) {
                    Text("শুরু করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDhikrDialog = false }) {
                    Text("বাতিল")
                }
            }
        )
    }

    // History dialog
    if (showHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = { Text("সংরক্ষিত জিকির ইতিহাস") },
            text = {
                if (sessionHistory.isEmpty()) {
                    Text("এখনও কোনো সংরক্ষিত জিকির পর্ব নেই।")
                } else {
                    LazyColumn(
                        modifier = Modifier.height(300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(sessionHistory, key = { it.id }) { session ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = session.dhikrName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = BanglaUtil.formatTimestamp(session.timestamp, useBangla),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "${BanglaUtil.toBangla(session.completedCount, useBangla)} বার",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistoryDialog = false }) {
                    Text("বন্ধ করুন")
                }
            }
        )
    }
}
