package com.example.ui.screens.settings

import android.Manifest
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import com.example.ui.theme.SadiAppTheme
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.auth.UserProfileRepository
import com.example.data.backup.BackupResult
import com.example.data.backup.RestorePreviewResult
import com.example.data.backup.RestoreStrategy
import com.example.data.backup.SadiBackupPayload
import com.example.data.security.BiometricHelper
import com.example.data.security.SecurityUtil
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.graphics.Color
import com.example.data.preferences.UserPreferences
import com.example.ui.components.AccountProfileCard
import com.example.ui.components.GlassCard
import com.example.ui.components.GlossyButton
import com.example.ui.components.GlossyTonalButton
import com.example.ui.components.SadiTopAppBar
import com.example.ui.components.bounceClick
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.util.BanglaUtil
import com.example.ui.util.LocationHelper
import com.example.ui.util.PrayerTimeUtil
import com.example.ui.viewmodels.AuthSessionViewModel
import com.example.ui.viewmodels.MainViewModel
import com.example.ui.viewmodels.UserProfileViewModel
import com.google.firebase.firestore.FirebaseFirestore
import com.saiddeveloper660.sadi.R
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    mainViewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToDeveloperGift: () -> Unit,
    authViewModel: AuthSessionViewModel? = null,
    onNavigateToAccount: (() -> Unit)? = null,
    showTopBar: Boolean = true,
    canNavigateBack: Boolean = true,
    topTitle: String = "সেটিংস ও নিরাপত্তা",
    onNotificationsClick: (() -> Unit)? = null,
    showAuthSectionInMainList: Boolean = true,
    topExtraItems: (LazyListScope.() -> Unit)? = null,
    bottomExtraItems: (LazyListScope.() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val prefs by mainViewModel.userPreferences.collectAsStateWithLifecycle()
    val isFetchingLocation by mainViewModel.isFetchingLocation.collectAsStateWithLifecycle()
    val useBangla = prefs.useBanglaNumerals
    val isBiometricCapable = remember { BiometricHelper.isBiometricAvailable(context) }

    // Location UI states
    var showCityPickerDialog by remember { mutableStateOf(false) }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            mainViewModel.setAutoLocationEnabled(true, context) { ok ->
                Toast.makeText(
                    context,
                    if (ok) strings.locationUpdatedMsg else strings.locationUnavailableMsg,
                    Toast.LENGTH_SHORT
                ).show()
            }
        } else {
            mainViewModel.setAutoLocationEnabled(false, context)
            Toast.makeText(context, strings.locationPermissionNeededMsg, Toast.LENGTH_SHORT).show()
        }
    }

    // Dialog States for Lock & PIN
    var showSetupPinDialog by remember { mutableStateOf(false) }
    var showDisablePinDialog by remember { mutableStateOf(false) }

    // Dialog States for Backup & Restore
    var showCreateBackupDialog by remember { mutableStateOf(false) }
    var pendingBackupPassword by remember { mutableStateOf<String?>(null) }
    var showRestorePasswordDialog by remember { mutableStateOf(false) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var restorePasswordInput by remember { mutableStateOf("") }
    var showRestoreConfirmDialog by remember { mutableStateOf(false) }
    var previewPayload by remember { mutableStateOf<SadiBackupPayload?>(null) }
    var selectedRestoreStrategy by remember { mutableStateOf(RestoreStrategy.MERGE) }
    var isRestoringInProgress by remember { mutableStateOf(false) }
    var restoreResultDialogMessage by remember { mutableStateOf<String?>(null) }
    var backupResultDialogMessage by remember { mutableStateOf<String?>(null) }

    // SAF Create Document Launcher
    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        mainViewModel.setSafPickerActive(false)
        if (uri != null) {
            coroutineScope.launch {
                try {
                    val outputStream = context.contentResolver.openOutputStream(uri)
                    if (outputStream != null) {
                        val result = mainViewModel.createBackup(outputStream, pendingBackupPassword)
                        when (result) {
                            is BackupResult.Success -> {
                                backupResultDialogMessage = result.messageBangla
                            }
                            is BackupResult.Error -> {
                                backupResultDialogMessage = result.errorMessageBangla
                            }
                        }
                    } else {
                        backupResultDialogMessage = "ফাইলের আউটপুট স্ট্রিম খুলতে ব্যর্থ হয়েছে।"
                    }
                } catch (e: Exception) {
                    backupResultDialogMessage = "ব্যাকআপ সংরক্ষণে ত্রুটি: ${e.localizedMessage ?: "অজানা"}"
                }
            }
        }
    }

    // SAF Open Document Launcher
    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        mainViewModel.setSafPickerActive(false)
        if (uri != null) {
            pendingRestoreUri = uri
            coroutineScope.launch {
                try {
                    val inputStream = context.contentResolver.openInputStream(uri)
                    if (inputStream != null) {
                        val preview = mainViewModel.inspectBackup(inputStream, password = null)
                        when (preview) {
                            is RestorePreviewResult.Valid -> {
                                previewPayload = preview.payload
                                showRestoreConfirmDialog = true
                            }
                            is RestorePreviewResult.PasswordRequired -> {
                                restorePasswordInput = ""
                                showRestorePasswordDialog = true
                            }
                            is RestorePreviewResult.Error -> {
                                restoreResultDialogMessage = preview.errorMessageBangla
                            }
                        }
                    } else {
                        restoreResultDialogMessage = "নির্বাচিত ব্যাকআপ ফাইলটি পড়া সম্ভব হয়নি।"
                    }
                } catch (e: Exception) {
                    restoreResultDialogMessage = "ফাইল যাচাই ত্রুটি: ${e.localizedMessage ?: "অজানা সমস্যা"}"
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        if (showTopBar) {
            SadiTopAppBar(
                title = topTitle,
                canNavigateBack = canNavigateBack,
                onNavigateBack = onNavigateBack,
                onNotificationsClick = onNotificationsClick,
                onLockClick = if (!canNavigateBack && prefs.isAppLockEnabled) { { mainViewModel.lock() } } else null
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .testTag("settings_lazy_list"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (topExtraItems != null) {
                topExtraItems()
            }

            if (showAuthSectionInMainList && authViewModel != null) {
                item(key = "settings_google_account") {
                    Spacer(modifier = Modifier.height(2.dp))
                    GoogleSignInAccountSection(
                        authViewModel = authViewModel,
                        useBangla = useBangla,
                        onNavigateToAccount = onNavigateToAccount
                    )
                }
            }

            item {
                if (!showAuthSectionInMainList || authViewModel == null) {
                    Spacer(modifier = Modifier.height(2.dp))
                }
                // Theme & Appearance section
                Text(
                    text = strings.appearanceSectionTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp)
                )

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Section header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = strings.colorThemeLabel,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = strings.appearanceSectionTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Theme cards horizontal scroll
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SadiAppTheme.entries.forEach { theme ->
                                val isSelected = prefs.appTheme.equals(theme.id, ignoreCase = true)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = if (isSelected) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { mainViewModel.setAppTheme(theme.id) }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        // Color Preview Dots
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .background(theme.primaryColorLight, CircleShape)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .background(theme.accentColorLight, CircleShape)
                                            )
                                        }

                                        Text(
                                            text = theme.titleBangla,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )

                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "নির্বাচিত",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        } else {
                                            Spacer(modifier = Modifier.height(16.dp))
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        // Dark mode option selector
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = strings.darkModeLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val currentMode = prefs.darkModeOption
                                val options = listOf(
                                    Triple("SYSTEM", strings.modeSystem, Icons.Default.Info),
                                    Triple("LIGHT", strings.modeLight, Icons.Default.LightMode),
                                    Triple("DARK", strings.modeDark, Icons.Default.DarkMode)
                                )

                                options.forEach { (key, label, icon) ->
                                    val isSelected = currentMode == key
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { mainViewModel.setDarkModeOption(key) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        // Language selection (Bangla, English, Arabic, Urdu, Hindi) with immediate UI update
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = strings.languageSectionTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = strings.languageInstantHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val activeCode = AppLanguage.fromCode(prefs.appLanguage).code
                            val rows = AppLanguage.entries.chunked(3)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                rows.forEach { rowLangs ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowLangs.forEach { lang ->
                                            val selected = activeCode == lang.code
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                                contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { mainViewModel.setAppLanguage(lang.code) }
                                                    .testTag("setting_language_${lang.code}")
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text(
                                                        text = lang.nativeLabel,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = lang.englishLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontSize = 9.sp,
                                                        color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                        repeat(3 - rowLangs.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        // Bangla numbers switch
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Language,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = strings.banglaNumeralsTitle,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (useBangla) strings.numeralsOnSubtitle else strings.numeralsOffSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Switch(
                                checked = prefs.useBanglaNumerals,
                                onCheckedChange = { mainViewModel.toggleBanglaNumerals(it) },
                                modifier = Modifier.testTag("setting_bangla_numerals_toggle")
                            )
                        }
                    }
                }
            }

            // Auto-Location & Prayer Region Settings
            item(key = "location_settings") {
                Text(
                    text = strings.locationSectionTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp)
                )

                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setting_auto_location_card"),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MyLocation,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = strings.autoLocationTitle,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = strings.autoLocationDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Switch(
                                checked = prefs.autoLocationEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled) {
                                        if (LocationHelper.hasLocationPermission(context)) {
                                            mainViewModel.setAutoLocationEnabled(true, context) { ok ->
                                                Toast.makeText(
                                                    context,
                                                    if (ok) strings.locationUpdatedMsg else strings.locationUnavailableMsg,
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        } else {
                                            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                        }
                                    } else {
                                        mainViewModel.setAutoLocationEnabled(false, context)
                                    }
                                },
                                modifier = Modifier.testTag("setting_auto_location_toggle")
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "${strings.currentLocationPrefix}: ${prefs.selectedCityName}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${String.format(Locale.US, "%.2f", prefs.latitude)}°, ${String.format(Locale.US, "%.2f", prefs.longitude)}°",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (prefs.autoLocationEnabled) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    ) {
                                        Text(
                                            text = strings.autoBadgeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlossyTonalButton(
                                onClick = {
                                    if (LocationHelper.hasLocationPermission(context)) {
                                        mainViewModel.setAutoLocationEnabled(true, context) { ok ->
                                            Toast.makeText(
                                                context,
                                                if (ok) strings.locationUpdatedMsg else strings.locationUnavailableMsg,
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    } else {
                                        locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                    }
                                },
                                enabled = !isFetchingLocation,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("setting_refresh_location_btn")
                            ) {
                                if (isFetchingLocation) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.refreshLocationBtn, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }

                            GlossyButton(
                                onClick = { showCityPickerDialog = true },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("setting_city_picker_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.chooseCityManuallyBtn, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Notifications & 3-Calendar Settings section
            item(key = "notification_calendar_settings") {
                NotificationSettingsCard(
                    prefs = prefs,
                    useBangla = useBangla,
                    mainViewModel = mainViewModel
                )
            }

            // Tasbih preferences section
            item {
                Text(
                    text = "তাসবিহ ও ফিডব্যাক",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp)
                )

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Vibration toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Vibration,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = "তাসবিহ কম্পন (হ্যাপটিক ফিডব্যাক)",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "প্রতি গণনায় ও লক্ষ্যপূরণে মৃদু কম্পন",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Switch(
                                checked = prefs.vibrationEnabled,
                                onCheckedChange = { mainViewModel.toggleVibration(it) },
                                modifier = Modifier.testTag("setting_vibration_toggle")
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                        // Sound toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VolumeUp,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = "তাসবিহ শব্দ সংকেত",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "গণনার সময় অডিও বিপ শব্দ বাজবে",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Switch(
                                checked = prefs.soundEnabled,
                                onCheckedChange = { mainViewModel.toggleSound(it) },
                                modifier = Modifier.testTag("setting_sound_toggle")
                            )
                        }
                    }
                }
            }

            // Security & App Lock section
            item {
                Text(
                    text = "ফিঙ্গারপ্রিন্ট ও অ্যাপ লক",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp)
                )

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Master App Lock Toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = "অ্যাপ লক সুরক্ষা",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (prefs.isAppLockEnabled) "লক সক্রিয় আছে (৪-সংখ্যার পিন)" else "নিষ্ক্রিয় (পিন সেট করুন)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Switch(
                                checked = prefs.isAppLockEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled) {
                                        showSetupPinDialog = true
                                    } else {
                                        showDisablePinDialog = true
                                    }
                                },
                                modifier = Modifier.testTag("setting_app_lock_toggle")
                            )
                        }

                        if (prefs.isAppLockEnabled) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                            // Biometric toggle
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Fingerprint,
                                        contentDescription = null,
                                        tint = if (isBiometricCapable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    )
                                    Column {
                                        Text(
                                            text = "বায়োমেট্রিক ও ফিঙ্গারপ্রিন্ট",
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = if (isBiometricCapable) "আঙুলের ছাপ দিয়ে দ্রুত আনলক করুন" else "এই ডিভাইসে ফিঙ্গারপ্রিন্ট সাপোর্ট নেই",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Switch(
                                    checked = prefs.isBiometricEnabled && isBiometricCapable,
                                    enabled = isBiometricCapable,
                                    onCheckedChange = { mainViewModel.setBiometricEnabled(it) },
                                    modifier = Modifier.testTag("setting_biometric_toggle")
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                            // Reopening lock requirement
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LockReset,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column {
                                        Text(
                                            text = "ব্যাকগ্রাউন্ড থেকে ফিরলে লক",
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "রিসেন্ট বা ব্যাকগ্রাউন্ড থেকে অ্যাপে ফিরলে প্রমাণীকরণ চাইবে",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Switch(
                                    checked = prefs.lockOnBackground,
                                    onCheckedChange = { mainViewModel.setLockOnBackground(it) },
                                    modifier = Modifier.testTag("setting_lock_on_background_toggle")
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                            // Auto-lock Policy Selector
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Timer,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "স্বয়ংক্রিয় লক সময়সূচি (Auto-lock)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                val timeoutOptions = listOf(
                                    0 to "অবিলম্বে (Immediately)",
                                    1 to "১ মিনিট পর",
                                    5 to "৫ মিনিট পর",
                                    15 to "১৫ মিনিট পর",
                                    30 to "৩০ মিনিট পর"
                                )

                                timeoutOptions.forEach { (minutes, label) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { mainViewModel.setAutoLockTimeoutMinutes(minutes) }
                                            .padding(vertical = 4.dp, horizontal = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = prefs.autoLockTimeoutMinutes == minutes,
                                            onClick = { mainViewModel.setAutoLockTimeoutMinutes(minutes) }
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                            // Change PIN & Security Question
                            GlossyButton(
                                onClick = { showSetupPinDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("setting_change_pin_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Password, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("পিন ও নিরাপত্তা প্রশ্ন পরিবর্তন করুন")
                            }
                        }
                    }
                }
            }

            // Local Backup & Restore System
            item {
                Text(
                    text = "স্থানীয় ব্যাকআপ ও রিস্টোর (Local Backup)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp)
                )

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Backup,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "ডিভাইসে সম্পূর্ণ ডেটা ব্যাকআপ",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "আপনার নামাজ রেকর্ড, কাজা খতিয়ান, তাসবিহ ও ব্যক্তিগত ডায়েরির পূর্ণাঙ্গ ব্যাকআপ নিজের মেমরিতে সংরক্ষণ করুন।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Last backup info card
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .padding(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "সর্বশেষ সফল ব্যাকআপ:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                val lastTimeStr = if (prefs.lastBackupTimestamp > 0L) {
                                    val sdf = SimpleDateFormat("dd MMMM yyyy, hh:mm a", Locale.getDefault())
                                    BanglaUtil.toBangla(sdf.format(Date(prefs.lastBackupTimestamp)), useBangla)
                                } else {
                                    "এখনও কোনো ব্যাকআপ নেওয়া হয়নি"
                                }
                                Text(
                                    text = "তারিখ ও সময়: $lastTimeStr",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "ফরম্যাট: সাদি JSON ব্যাকআপ (v2) • অফলাইন ও ব্যক্তিগত",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (prefs.lastBackupSizeFormatted.isNotBlank()) {
                                    Text(
                                        text = "আকার: ${prefs.lastBackupSizeFormatted}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Backup Action Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlossyButton(
                                onClick = { showCreateBackupDialog = true },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("setting_create_backup_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ব্যাকআপ তৈরি")
                            }

                            GlossyTonalButton(
                                onClick = {
                                    openDocumentLauncher.launch(
                                        arrayOf("application/json", "application/octet-stream", "*/*")
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("setting_restore_backup_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("রিস্টোর করুন")
                            }
                        }
                    }
                }
            }

            // "A Gift from the Developer" option
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setting_developer_gift_card"),
                    shape = RoundedCornerShape(20.dp),
                    tintColor = MaterialTheme.colorScheme.primaryContainer,
                    onClick = { onNavigateToDeveloperGift() }
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "🎁",
                                fontSize = 32.sp
                            )
                            Column {
                                Text(
                                    text = "ডেভেলপারের পক্ষ থেকে উপহার",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "সাদি অ্যাপ ব্যবহারকারীর জন্য বিশেষ আন্তরিক উপহার ও দোয়া",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Default.ArrowForwardIos,
                            contentDescription = "খুলুন",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // About Sadi
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "সাদি (Sadi) সম্পর্কে",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "সাদি একটি সম্পূর্ণ বিনামূল্যে, অফলাইন-ফার্স্ট, গোপনীয়তাবান্ধব এবং ওপেন সোর্স সালাত ট্র্যাকার ও ইসলামিক ব্যক্তিগত ডায়েরি।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "সংস্করণ: ১.০.১ • নিরাপদ ও বিজ্ঞাপনমুক্ত",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (bottomExtraItems != null) {
                bottomExtraItems()
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showCityPickerDialog) {
        AlertDialog(
            onDismissRequest = { showCityPickerDialog = false },
            title = { Text(strings.chooseCityManuallyBtn, fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(
                    modifier = Modifier.height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(PrayerTimeUtil.cityPresets, key = { it.id }) { city ->
                        val selected = prefs.selectedCityName == city.nameBangla
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    mainViewModel.setAutoLocationEnabled(false, context)
                                    mainViewModel.updatePrayerLocation(city.nameBangla, city.latitude, city.longitude)
                                    showCityPickerDialog = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(city.nameBangla, fontWeight = FontWeight.SemiBold)
                                if (selected) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCityPickerDialog = false }) {
                    Text(strings.closeBtn)
                }
            }
        )
    }

    // Setup PIN & Security Question Dialog
    if (showSetupPinDialog) {
        var pinInput by remember { mutableStateOf("") }
        var pinConfirmInput by remember { mutableStateOf("") }
        var selectedCategoryIndex by remember { mutableIntStateOf(prefs.securityQuestionCategory) }
        var answerInput by remember { mutableStateOf("") }
        var errorMessage by remember { mutableStateOf<String?>(null) }
        var dropdownExpanded by remember { mutableStateOf(false) }

        val categories = SecurityUtil.securityQuestionCategories

        AlertDialog(
            onDismissRequest = { showSetupPinDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(imageVector = Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("অ্যাপ লক ও পিন সেটআপ", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "৪-সংখ্যার একটি গোপন পিন নির্ধারণ করুন:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = {
                            if (it.length <= 4) pinInput = it.filter { c -> c.isDigit() }
                            errorMessage = null
                        },
                        label = { Text("৪-সংখ্যার পিন") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setup_pin_input")
                    )

                    OutlinedTextField(
                        value = pinConfirmInput,
                        onValueChange = {
                            if (it.length <= 4) pinConfirmInput = it.filter { c -> c.isDigit() }
                            errorMessage = null
                        },
                        label = { Text("পিন পুনরায় লিখুন (Confirm)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setup_confirm_pin_input")
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                    Text(
                        text = "পিন ভুলে গেলে পুনরুদ্ধারের জন্য একটি নিরাপত্তা প্রশ্ন নির্বাচন করুন:",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )

                    // Dropdown for Security Questions
                    val currentCategory = categories.find { it.id == selectedCategoryIndex } ?: categories.first()
                    ExposedDropdownMenuBox(
                        expanded = dropdownExpanded,
                        onExpandedChange = { dropdownExpanded = !dropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = currentCategory.titleBangla,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("নিরাপত্তা প্রশ্ন") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false }
                        ) {
                            categories.forEach { cat ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(text = cat.titleBangla, fontWeight = FontWeight.Medium)
                                            Text(text = cat.hintBangla, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    },
                                    onClick = {
                                        selectedCategoryIndex = cat.id
                                        dropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = answerInput,
                        onValueChange = {
                            answerInput = it
                            errorMessage = null
                        },
                        label = { Text("প্রশ্নের উত্তর") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setup_security_answer_input")
                    )

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (pinInput.length != 4) {
                            errorMessage = "পিন অবশ্যই ৪ সংখ্যার হতে হবে।"
                            return@Button
                        }
                        if (pinInput != pinConfirmInput) {
                            errorMessage = "উভয় পিন হুবহু এক হতে হবে।"
                            return@Button
                        }
                        if (answerInput.isBlank()) {
                            errorMessage = "নিরাপত্তা প্রশ্নের উত্তর প্রদান করা আবশ্যক।"
                            return@Button
                        }
                        mainViewModel.setAppLock(
                            pin = pinInput,
                            enabled = true,
                            questionCategory = selectedCategoryIndex,
                            answer = answerInput
                        )
                        showSetupPinDialog = false
                        Toast.makeText(context, "অ্যাপ লক সফলভাবে সক্রিয় করা হয়েছে!", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.testTag("confirm_setup_pin_button")
                ) {
                    Text("সংরক্ষণ করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSetupPinDialog = false }) {
                    Text("বাতিল")
                }
            }
        )
    }

    // Disable PIN Confirmation Dialog
    if (showDisablePinDialog) {
        var currentPinInput by remember { mutableStateOf("") }
        var errorMessage by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showDisablePinDialog = false },
            title = { Text("অ্যাপ লক নিষ্ক্রিয় করুন") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("অ্যাপ লক নিষ্ক্রিয় করতে বর্তমান ৪-সংখ্যার পিন দিন:")
                    OutlinedTextField(
                        value = currentPinInput,
                        onValueChange = {
                            if (it.length <= 4) currentPinInput = it.filter { c -> c.isDigit() }
                            errorMessage = null
                        },
                        label = { Text("বর্তমান পিন") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (errorMessage != null) {
                        Text(text = errorMessage ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val valid = SecurityUtil.verifyPin(currentPinInput, prefs.pinSalt, prefs.pinHash)
                        if (valid) {
                            mainViewModel.setAppLock("", enabled = false)
                            showDisablePinDialog = false
                            Toast.makeText(context, "অ্যাপ লক নিষ্ক্রিয় করা হয়েছে।", Toast.LENGTH_SHORT).show()
                        } else {
                            errorMessage = "ভুল পিন কোড!"
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("নিষ্ক্রিয় করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDisablePinDialog = false }) {
                    Text("বাতিল")
                }
            }
        )
    }

    // Create Backup Dialog (Options for encryption)
    if (showCreateBackupDialog) {
        var isEncryptionEnabled by remember { mutableStateOf(false) }
        var passwordInput by remember { mutableStateOf("") }
        var confirmPasswordInput by remember { mutableStateOf("") }
        var errorMessage by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showCreateBackupDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(imageVector = Icons.Default.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("ব্যাকআপ তৈরি ও অবস্থান নির্বাচন", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "এই ব্যাকআপে আপনার সকল নামাজ রেকর্ড, কাজা খতিয়ান, তাসবিহ সেশন ও ব্যক্তিগত ডায়েরি অন্তর্ভুক্ত থাকবে।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "পাসওয়ার্ড দ্বারা এনক্রিপ্ট করুন (AES-256)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Switch(
                            checked = isEncryptionEnabled,
                            onCheckedChange = { isEncryptionEnabled = it }
                        )
                    }

                    if (isEncryptionEnabled) {
                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = {
                                passwordInput = it
                                errorMessage = null
                            },
                            label = { Text("এনক্রিপশন পাসওয়ার্ড") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = confirmPasswordInput,
                            onValueChange = {
                                confirmPasswordInput = it
                                errorMessage = null
                            },
                            label = { Text("পাসওয়ার্ড নিশ্চিত করুন") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            text = "• এনক্রিপশন ছাড়া ব্যাকআপটি একটি সাধারণ পঠনযোগ্য JSON ফাইল হিসেবে সংরক্ষিত হবে।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Button(
                        onClick = {
                            if (isEncryptionEnabled) {
                                if (passwordInput.length < 4) {
                                    errorMessage = "পাসওয়ার্ড কমপক্ষে ৪ অক্ষরের হতে হবে।"
                                    return@Button
                                }
                                if (passwordInput != confirmPasswordInput) {
                                    errorMessage = "উভয় পাসওয়ার্ড এক হতে হবে।"
                                    return@Button
                                }
                                pendingBackupPassword = passwordInput
                            } else {
                                pendingBackupPassword = null
                            }
                            showCreateBackupDialog = false
                            val dateFormatted = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
                            val suggestedName = if (isEncryptionEnabled) {
                                "sadi_backup_${dateFormatted}.sadi"
                            } else {
                                "sadi_backup_${dateFormatted}.json"
                            }
                            try {
                                mainViewModel.setSafPickerActive(true)
                                createDocumentLauncher.launch(suggestedName)
                            } catch (e: Exception) {
                                mainViewModel.setSafPickerActive(false)
                                // Direct fallback: save to app external files & open share sheet
                                coroutineScope.launch {
                                    val (result, file) = mainViewModel.createBackupDirectFile(suggestedName, pendingBackupPassword)
                                    if (result is BackupResult.Success && file != null) {
                                        backupResultDialogMessage = "${result.messageBangla}\n\nফাইলটি ডিভাইস মেমরিতে সংরক্ষণ করা হয়েছে।"
                                        try {
                                            val shareIntent = mainViewModel.getShareBackupIntent(file)
                                            context.startActivity(android.content.Intent.createChooser(shareIntent, "ব্যাকআপ সংরক্ষণ বা শেয়ার করুন"))
                                        } catch (_: Exception) {}
                                    } else if (result is BackupResult.Error) {
                                        backupResultDialogMessage = result.errorMessageBangla
                                    }
                                }
                            }
                        },
                        modifier = Modifier.testTag("confirm_create_backup_location_button")
                    ) {
                        Text("সংরক্ষণের স্থান বাছুন")
                    }

                    OutlinedButton(
                        onClick = {
                            if (isEncryptionEnabled) {
                                if (passwordInput.length < 4) {
                                    errorMessage = "পাসওয়ার্ড কমপক্ষে ৪ অক্ষরের হতে হবে।"
                                    return@OutlinedButton
                                }
                                if (passwordInput != confirmPasswordInput) {
                                    errorMessage = "উভয় পাসওয়ার্ড এক হতে হবে।"
                                    return@OutlinedButton
                                }
                                pendingBackupPassword = passwordInput
                            } else {
                                pendingBackupPassword = null
                            }
                            showCreateBackupDialog = false
                            val dateFormatted = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
                            val suggestedName = if (isEncryptionEnabled) {
                                "sadi_backup_${dateFormatted}.sadi"
                            } else {
                                "sadi_backup_${dateFormatted}.json"
                            }
                            coroutineScope.launch {
                                val (result, file) = mainViewModel.createBackupDirectFile(suggestedName, pendingBackupPassword)
                                if (result is BackupResult.Success && file != null) {
                                    backupResultDialogMessage = "${result.messageBangla}\n\nফাইলটি মেমরিতে প্রস্তুত: ${file.name}"
                                    try {
                                        val shareIntent = mainViewModel.getShareBackupIntent(file)
                                        context.startActivity(android.content.Intent.createChooser(shareIntent, "ব্যাকআপ ফাইল ড্রাইভ/হোয়াটসঅ্যাপে সংরক্ষণ করুন"))
                                    } catch (_: Exception) {}
                                } else if (result is BackupResult.Error) {
                                    backupResultDialogMessage = result.errorMessageBangla
                                }
                            }
                        }
                    ) {
                        Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("সরাসরি ড্রাইভ / শেয়ার করুন")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateBackupDialog = false }) {
                    Text("বাতিল")
                }
            }
        )
    }

    // Password Prompt Dialog for Encrypted Backup
    if (showRestorePasswordDialog && pendingRestoreUri != null) {
        var errorMsg by remember { mutableStateOf<String?>(null) }
        var isVerifying by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = {
                showRestorePasswordDialog = false
                pendingRestoreUri = null
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("এনক্রিপ্টেড ব্যাকআপ পাসওয়ার্ড")
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "এই ব্যাকআপ ফাইলটি পাসওয়ার্ড দ্বারা এনক্রিপ্ট করা। ফাইলটি ডিক্রিপ্ট করতে পাসওয়ার্ড দিন:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = restorePasswordInput,
                        onValueChange = {
                            restorePasswordInput = it
                            errorMsg = null
                        },
                        label = { Text("ব্যাকআপের পাসওয়ার্ড") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (errorMsg != null) {
                        Text(text = errorMsg ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (restorePasswordInput.isBlank()) {
                            errorMsg = "পাসওয়ার্ড প্রদান করুন।"
                            return@Button
                        }
                        isVerifying = true
                        coroutineScope.launch {
                            try {
                                val uri = pendingRestoreUri ?: return@launch
                                val inputStream = context.contentResolver.openInputStream(uri)
                                if (inputStream != null) {
                                    val result = mainViewModel.inspectBackup(inputStream, restorePasswordInput)
                                    when (result) {
                                        is RestorePreviewResult.Valid -> {
                                            previewPayload = result.payload
                                            showRestorePasswordDialog = false
                                            showRestoreConfirmDialog = true
                                        }
                                        is RestorePreviewResult.Error -> {
                                            errorMsg = result.errorMessageBangla
                                        }
                                        is RestorePreviewResult.PasswordRequired -> {
                                            errorMsg = "ভুল পাসওয়ার্ড! আবার চেষ্টা করুন।"
                                        }
                                    }
                                }
                            } finally {
                                isVerifying = false
                            }
                        }
                    }
                ) {
                    if (isVerifying) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Text("যাচাই ও এগিয়ে যান")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showRestorePasswordDialog = false
                    pendingRestoreUri = null
                }) {
                    Text("বাতিল")
                }
            }
        )
    }

    // Confirmation & Restore Strategy Dialog
    if (showRestoreConfirmDialog && previewPayload != null) {
        val payload = previewPayload!!
        val manifest = payload.manifest
        val counts = manifest.recordCounts

        AlertDialog(
            onDismissRequest = {
                if (!isRestoringInProgress) {
                    showRestoreConfirmDialog = false
                    previewPayload = null
                }
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(imageVector = Icons.Default.Restore, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("ব্যাকআপ রিস্টোর নিশ্চিতকরণ", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "ব্যাকআপ ফাইলের বিবরণ:",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .padding(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "• নামাজের রেকর্ড: ${BanglaUtil.toBangla(counts.prayersCount, useBangla)} টি",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "• কাজা খতিয়ান: ${BanglaUtil.toBangla(counts.qadaCount, useBangla)} টি",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "• তাসবিহ সেশন: ${BanglaUtil.toBangla(counts.dhikrSessionsCount, useBangla)} টি",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "• ব্যক্তিগত ডায়েরি: ${BanglaUtil.toBangla(counts.diaryEntriesCount, useBangla)} টি",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Text(
                        text = "রিস্টোর পদ্ধতি নির্বাচন করুন:",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    // Strategy Radio Buttons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedRestoreStrategy = RestoreStrategy.MERGE }
                            .padding(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedRestoreStrategy == RestoreStrategy.MERGE,
                            onClick = { selectedRestoreStrategy = RestoreStrategy.MERGE }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("একত্রীকরণ (Merge - সুরক্ষিত)", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                            Text("বর্তমান ডেটা অক্ষুণ্ণ রেখে ব্যাকআপের ডেটা যোগ করবে।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedRestoreStrategy = RestoreStrategy.REPLACE }
                            .padding(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedRestoreStrategy == RestoreStrategy.REPLACE,
                            onClick = { selectedRestoreStrategy = RestoreStrategy.REPLACE }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("সম্পূর্ণ প্রতিস্থাপন (Replace)", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                            Text("বর্তমান ডেটা সম্পূর্ণ মুছে ব্যাকআপের ডেটা প্রতিস্থাপন করবে।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                            .padding(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text(
                                text = "রিস্টোর শুরুর আগে স্বয়ংক্রিয়ভাবে একটি অভ্যন্তরীণ রোলব্যাক স্ন্যাপশট নেওয়া হবে।",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isRestoringInProgress = true
                        coroutineScope.launch {
                            try {
                                val result = mainViewModel.restoreData(payload, selectedRestoreStrategy)
                                showRestoreConfirmDialog = false
                                previewPayload = null
                                when (result) {
                                    is BackupResult.Success -> {
                                        restoreResultDialogMessage = result.messageBangla
                                    }
                                    is BackupResult.Error -> {
                                        restoreResultDialogMessage = result.errorMessageBangla
                                    }
                                }
                            } finally {
                                isRestoringInProgress = false
                            }
                        }
                    },
                    modifier = Modifier.testTag("confirm_restore_execute_button")
                ) {
                    if (isRestoringInProgress) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Text("নিশ্চিত ও রিস্টোর করুন")
                    }
                }
            },
            dismissButton = {
                if (!isRestoringInProgress) {
                    TextButton(onClick = {
                        showRestoreConfirmDialog = false
                        previewPayload = null
                    }) {
                        Text("বাতিল")
                    }
                }
            }
        )
    }

    // Backup Result Notice Dialog
    if (backupResultDialogMessage != null) {
        AlertDialog(
            onDismissRequest = { backupResultDialogMessage = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("ব্যাকআপ সম্পন্ন")
                }
            },
            text = { Text(backupResultDialogMessage ?: "") },
            confirmButton = {
                Button(onClick = { backupResultDialogMessage = null }) {
                    Text("ঠিক আছে")
                }
            }
        )
    }

    // Restore Result Notice Dialog
    if (restoreResultDialogMessage != null) {
        AlertDialog(
            onDismissRequest = { restoreResultDialogMessage = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("রিস্টোর ফলাফল")
                }
            },
            text = { Text(restoreResultDialogMessage ?: "") },
            confirmButton = {
                Button(onClick = { restoreResultDialogMessage = null }) {
                    Text("ঠিক আছে")
                }
            }
        )
    }
}

@Composable
fun GoogleSignInAccountSection(
    authViewModel: AuthSessionViewModel,
    useBangla: Boolean,
    onNavigateToAccount: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val sessionState by authViewModel.sessionState.collectAsStateWithLifecycle()
    Text(
        text = "অ্যাকাউন্ট ও প্রোফাইল (Google Sign-In)",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
    )
    val signedInUser = sessionState.currentUser
    if (signedInUser == null) {
        AccountProfileCard(
            sessionState = sessionState,
            useBanglaNumerals = useBangla,
            onSignInClick = { authViewModel.startGoogleSignIn(context) },
            onSignOutConfirmed = { authViewModel.signOut(context) },
            onOpenAccountDetails = onNavigateToAccount
        )
    } else {
        val uid = signedInUser.uid
        key(uid) {
            val profileViewModel: UserProfileViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        UserProfileViewModel(
                            repository = UserProfileRepository(db),
                            currentUserId = uid
                        )
                    }
                }
            )
            LaunchedEffect(uid) {
                profileViewModel.syncProfileIfNeeded(signedInUser)
            }
            val profileState by profileViewModel.profileState.collectAsStateWithLifecycle()
            val isSyncing by profileViewModel.isSyncing.collectAsStateWithLifecycle()
            val syncMessage by profileViewModel.syncMessage.collectAsStateWithLifecycle()
            val syncError by profileViewModel.syncError.collectAsStateWithLifecycle()

            AccountProfileCard(
                sessionState = sessionState,
                useBanglaNumerals = useBangla,
                onSignInClick = { authViewModel.startGoogleSignIn(context) },
                onSignOutConfirmed = { authViewModel.signOut(context) },
                profileState = profileState,
                isSyncingProfile = isSyncing,
                syncMessage = syncMessage,
                syncError = syncError,
                onRetrySyncClick = { profileViewModel.syncProfileIfNeeded(signedInUser, force = true) },
                onOpenAccountDetails = onNavigateToAccount
            )
        }
    }
}
