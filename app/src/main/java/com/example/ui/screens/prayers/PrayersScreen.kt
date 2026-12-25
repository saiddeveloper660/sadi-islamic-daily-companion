package com.example.ui.screens.prayers

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import com.example.ui.components.bounceClick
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.PrayerRecord
import com.example.data.local.PrayerStatus
import com.example.data.local.PrayerType
import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AlarmOn
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Switch
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.content.IntentCompat
import com.example.notifications.PrayerAlarmActivity
import com.example.notifications.PrayerAlarmPlayer
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.DateSelectorRow
import com.example.ui.components.GlassCard
import com.example.ui.components.GlossyButton
import com.example.ui.components.GlossyTonalButton
import com.example.ui.components.PrayerStatusChip
import com.example.ui.components.SadiTopAppBar
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.Emerald700
import com.example.ui.theme.GoldBase
import com.example.ui.theme.GoldDark
import com.example.ui.theme.StatusMissedLight
import com.example.ui.theme.StatusPerformedLight
import com.example.ui.theme.StatusQadaLight
import com.example.ui.util.BanglaUtil
import com.example.ui.util.LocationHelper
import com.example.ui.util.PrayerTimeUtil
import com.example.ui.viewmodels.MainViewModel
import com.example.ui.viewmodels.PrayerViewModel
import java.time.LocalDateTime

@Composable
fun PrayersScreen(
    prayerViewModel: PrayerViewModel,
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
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.3f
    val prefs by mainViewModel.userPreferences.collectAsStateWithLifecycle()
    val selectedDate by prayerViewModel.selectedDate.collectAsStateWithLifecycle()
    val daySummary by prayerViewModel.dayPrayerSummary.collectAsStateWithLifecycle()
    val useBangla = prefs.useBanglaNumerals

    var resetPrayerTarget by remember { mutableStateOf<PrayerType?>(null) }
    var notePrayerTarget by remember { mutableStateOf<Pair<PrayerType, PrayerRecord?>?>(null) }
    var noteInputText by remember { mutableStateOf("") }

    val isToday = selectedDate == BanglaUtil.todayDateString()
    val prayerSchedule = remember(
        prefs.latitude,
        prefs.longitude,
        prefs.selectedCityName,
        prefs.useHanafiAsr,
        useBangla,
        selectedDate
    ) {
        PrayerTimeUtil.computeSchedule(
            now = LocalDateTime.now(),
            latitude = prefs.latitude,
            longitude = prefs.longitude,
            cityName = prefs.selectedCityName,
            useHanafiAsr = prefs.useHanafiAsr,
            useBanglaNumerals = useBangla
        )
    }

    val performedTextColor = if (isDark) Color(0xFF6EE7B7) else StatusPerformedLight
    val qadaTextColor = if (isDark) Color(0xFFFCD34D) else StatusQadaLight
    val missedTextColor = if (isDark) Color(0xFFFCA5A5) else StatusMissedLight

    val alarmTonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.let {
                IntentCompat.getParcelableExtra(it, RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            }
            val uriStr = uri?.toString().orEmpty()
            val title = PrayerAlarmPlayer.resolveToneTitle(
                context = context,
                toneUriString = uriStr,
                fallbackTitle = strings.alarmToneDefaultLabel
            )
            mainViewModel.setPrayerAlarmTone(uriStr, title)
        }
    }

    val openAlarmTonePicker: () -> Unit = {
        val currentUri = PrayerAlarmPlayer.resolveAlarmUri(context, prefs.prayerAlarmToneUri)
        val pickerIntent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, strings.selectAlarmToneBtn)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
            putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, currentUri)
        }
        runCatching { alarmTonePickerLauncher.launch(pickerIntent) }
    }

    BackHandler(enabled = canNavigateBack) { onNavigateBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        SadiTopAppBar(
            title = strings.prayersScreenTitle,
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
                .padding(horizontal = 16.dp)
                .testTag("prayers_lazy_list"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                DateSelectorRow(
                    currentDateStr = selectedDate,
                    onPreviousDay = { prayerViewModel.goToPreviousDay() },
                    onNextDay = { prayerViewModel.goToNextDay() },
                    onSelectDate = { prayerViewModel.setDate(it) },
                    useBanglaDigits = useBangla
                )
            }

            // Compact Location & Live Prayer Window Strip
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    tintColor = lerp(scheme.surface, scheme.primary, if (isDark) 0.14f else 0.06f),
                    shadowElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = scheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = prefs.selectedCityName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (prefs.autoLocationEnabled) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = scheme.primary.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = strings.autoBadgeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.primary,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }

                        val activeLabel = prayerSchedule.currentPrayer?.let {
                            "${it.banglaName} • ${prayerSchedule.activeCountdownFormatted}"
                        } ?: "${strings.nextPrayerPrefix}: ${prayerSchedule.nextPrayer.banglaName}"

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = scheme.primary.copy(alpha = if (isDark) 0.22f else 0.12f)
                            ) {
                                Text(
                                    text = activeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.primary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                            if (prefs.autoLocationEnabled && LocationHelper.hasLocationPermission(context)) {
                                IconButton(
                                    onClick = {
                                        mainViewModel.refreshDeviceLocation(context) { ok ->
                                            Toast.makeText(
                                                context,
                                                if (ok) strings.locationUpdatedMsg else strings.locationUnavailableMsg,
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MyLocation,
                                        contentDescription = strings.refreshLocationBtn,
                                        tint = scheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Interactive Prayer Time Alarm Control Card (Alarm Button + Tone Picker + Preview)
            item {
                val activeToneTitle = prefs.prayerAlarmToneTitle.ifBlank { strings.alarmToneDefaultLabel }
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("prayers_alarm_card"),
                    shape = RoundedCornerShape(18.dp),
                    tintColor = if (prefs.prayerAlarmEnabled) {
                        lerp(scheme.surface, GoldBase, if (isDark) 0.16f else 0.10f)
                    } else {
                        scheme.surface
                    },
                    borderColor = if (prefs.prayerAlarmEnabled) GoldBase else null,
                    shadowElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (prefs.prayerAlarmEnabled) GoldBase.copy(alpha = 0.22f) else scheme.primaryContainer,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (prefs.prayerAlarmEnabled) Icons.Default.AlarmOn else Icons.Default.Alarm,
                                            contentDescription = strings.prayerAlarmTitle,
                                            tint = if (prefs.prayerAlarmEnabled) (if (isDark) GoldBase else GoldDark) else scheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = strings.prayerAlarmTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onSurface
                                    )
                                    Text(
                                        text = if (prefs.prayerAlarmEnabled) strings.prayerAlarmActiveStatus else strings.prayerAlarmInactiveStatus,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (prefs.prayerAlarmEnabled) (if (isDark) GoldBase else GoldDark) else scheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (prefs.prayerAlarmEnabled) {
                                GlossyButton(
                                    onClick = { mainViewModel.setPrayerAlarmEnabled(false) },
                                    shape = RoundedCornerShape(12.dp),
                                    containerColor = GoldDark,
                                    contentColor = Color.White,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("prayers_alarm_button")
                                ) {
                                    Icon(Icons.Default.AlarmOn, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.prayerAlarmBtnLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                GlossyTonalButton(
                                    onClick = { mainViewModel.setPrayerAlarmEnabled(true) },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("prayers_alarm_button")
                                ) {
                                    Icon(Icons.Default.Alarm, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.prayerAlarmBtnLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GlossyTonalButton(
                                onClick = openAlarmTonePicker,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("prayers_alarm_tone_btn")
                            ) {
                                Icon(Icons.Default.MusicNote, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "${strings.alarmToneLabel}: $activeToneTitle",
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            GlossyTonalButton(
                                onClick = {
                                    val target = prayerSchedule.nextPrayer
                                    val nextTime = prayerSchedule.slots.firstOrNull { it.prayerType == target }?.formattedStart.orEmpty()
                                    context.startActivity(
                                        PrayerAlarmActivity.createLaunchIntent(
                                            context = context,
                                            prayerType = target,
                                            formattedTime = nextTime,
                                            logicalDate = BanglaUtil.todayDateString(),
                                            isPreview = true
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("prayers_alarm_test_btn")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(strings.previewAlarmBtn, fontSize = 11.5.sp)
                            }
                        }
                    }
                }
            }

            if (!isToday) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        GlossyTonalButton(
                            onClick = { prayerViewModel.goToToday() },
                            modifier = Modifier.testTag("prayer_go_today_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Today,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("আজকের তারিখে ফিরুন")
                        }
                    }
                }
            }

            // Summary bar
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    tintColor = lerp(scheme.surface, scheme.primary, if (isDark) 0.16f else 0.08f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "সময়মতো আদায়",
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant
                            )
                            Text(
                                text = BanglaUtil.toBangla(daySummary.performedOnTimeCount, useBangla),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = performedTextColor
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "কাজা আদায়",
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant
                            )
                            Text(
                                text = BanglaUtil.toBangla(daySummary.qadaCompletedCount, useBangla),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = qadaTextColor
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "ছুটে গেছে (বাকি)",
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant
                            )
                            Text(
                                text = BanglaUtil.toBangla(daySummary.missedCount, useBangla),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = missedTextColor
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val unrecorded = (5 - daySummary.totalRecorded).coerceAtLeast(0)
                            Text(
                                text = "অনির্ধারিত",
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant
                            )
                            Text(
                                text = BanglaUtil.toBangla(unrecorded, useBangla),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurface
                            )
                        }
                    }
                }
            }

            // Prayer cards
            items(PrayerType.entries, key = { it.name }) { prayer ->
                val record = when (prayer) {
                    PrayerType.FAJR -> daySummary.fajr
                    PrayerType.DHUHR -> daySummary.dhuhr
                    PrayerType.ASR -> daySummary.asr
                    PrayerType.MAGHRIB -> daySummary.maghrib
                    PrayerType.ISHA -> daySummary.isha
                }
                val currentStatus = PrayerStatus.fromName(record?.status)

                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("prayer_card_${prayer.name.lowercase()}"),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Header: Name, Arabic, Status
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = BanglaUtil.toBangla(prayer.orderIndex, useBangla),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = prayer.banglaName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "(${prayer.arabicName})",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = "${BanglaUtil.toBangla(prayer.fardRakat, useBangla)} রাকাত ফরজ",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            PrayerStatusChip(status = currentStatus)
                        }

                        // Display note if available
                        if (!record?.notes.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "মন্তব্য: ${record?.notes}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // State selection buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // On-Time button
                            if (currentStatus == PrayerStatus.PERFORMED_ON_TIME) {
                                GlossyButton(
                                    onClick = {
                                        prayerViewModel.updatePrayer(prayer, PrayerStatus.PERFORMED_ON_TIME)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    containerColor = StatusPerformedLight,
                                    contentColor = Color.White,
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("prayer_btn_ontime_${prayer.name.lowercase()}")
                                ) {
                                    Text(
                                        text = "আদায়",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            } else {
                                GlossyTonalButton(
                                    onClick = {
                                        prayerViewModel.updatePrayer(prayer, PrayerStatus.PERFORMED_ON_TIME)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    tintColor = lerp(scheme.surface, StatusPerformedLight, if (isDark) 0.22f else 0.11f),
                                    contentColor = performedTextColor,
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("prayer_btn_ontime_${prayer.name.lowercase()}")
                                ) {
                                    Text(
                                        text = "আদায়",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }

                            // Missed button
                            if (currentStatus == PrayerStatus.MISSED) {
                                GlossyButton(
                                    onClick = {
                                        prayerViewModel.updatePrayer(prayer, PrayerStatus.MISSED)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    containerColor = StatusMissedLight,
                                    contentColor = Color.White,
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("prayer_btn_missed_${prayer.name.lowercase()}")
                                ) {
                                    Text(
                                        text = "ছুটে গেছে",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            } else {
                                GlossyTonalButton(
                                    onClick = {
                                        prayerViewModel.updatePrayer(prayer, PrayerStatus.MISSED)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    tintColor = lerp(scheme.surface, StatusMissedLight, if (isDark) 0.20f else 0.09f),
                                    contentColor = missedTextColor,
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("prayer_btn_missed_${prayer.name.lowercase()}")
                                ) {
                                    Text(
                                        text = "ছুটে গেছে",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }

                            // Qada Completed button
                            if (currentStatus == PrayerStatus.QADA_COMPLETED) {
                                GlossyButton(
                                    onClick = {
                                        prayerViewModel.updatePrayer(prayer, PrayerStatus.QADA_COMPLETED)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    containerColor = StatusQadaLight,
                                    contentColor = Color.White,
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("prayer_btn_qada_${prayer.name.lowercase()}")
                                ) {
                                    Text(
                                        text = "কাজা আদায়",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            } else {
                                GlossyTonalButton(
                                    onClick = {
                                        prayerViewModel.updatePrayer(prayer, PrayerStatus.QADA_COMPLETED)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    tintColor = lerp(scheme.surface, StatusQadaLight, if (isDark) 0.22f else 0.11f),
                                    contentColor = qadaTextColor,
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("prayer_btn_qada_${prayer.name.lowercase()}")
                                ) {
                                    Text(
                                        text = "কাজা আদায়",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Secondary actions: Note and Reset
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    notePrayerTarget = Pair(prayer, record)
                                    noteInputText = record?.notes ?: ""
                                },
                                modifier = Modifier.testTag("prayer_note_btn_${prayer.name.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (record?.notes.isNullOrBlank()) "নোট যোগ করুন" else "নোট সম্পাদনা",
                                    fontSize = 12.sp
                                )
                            }

                            if (currentStatus != PrayerStatus.NOT_RECORDED) {
                                TextButton(
                                    onClick = { resetPrayerTarget = prayer },
                                    modifier = Modifier.testTag("prayer_reset_btn_${prayer.name.lowercase()}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "অনির্ধারিত করুন",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Confirmation dialog before resetting an existing record
    resetPrayerTarget?.let { targetPrayer ->
        ConfirmDialog(
            title = "নামাজ রেকর্ড মুছে ফেলবেন?",
            message = "আপনি কি ${targetPrayer.banglaName} নামাজের বর্তমান রেকর্ডটি মুছে অনির্ধারিত অবস্থায় ফিরিয়ে নিতে চান?",
            confirmText = "হ্যাঁ, মুছে ফেলুন",
            cancelText = "না, রাখুন",
            onConfirm = {
                prayerViewModel.updatePrayer(targetPrayer, PrayerStatus.NOT_RECORDED)
                resetPrayerTarget = null
            },
            onDismiss = { resetPrayerTarget = null }
        )
    }

    // Note input dialog
    notePrayerTarget?.let { (prayer, record) ->
        AlertDialog(
            onDismissRequest = { notePrayerTarget = null },
            title = {
                Text("${prayer.banglaName} নামাজের মন্তব্য")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "যেমন: জামাতে আদায়, ঘরে একাকী, সফরে ছিলাম ইত্যাদি।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = noteInputText,
                        onValueChange = { noteInputText = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("prayer_note_textfield"),
                        placeholder = { Text("এখানে নোট লিখুন...") },
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val currentStatus = PrayerStatus.fromName(record?.status)
                        val statusToSave = if (currentStatus == PrayerStatus.NOT_RECORDED)
                            PrayerStatus.PERFORMED_ON_TIME
                        else currentStatus
                        prayerViewModel.updatePrayer(
                            prayerType = prayer,
                            newStatus = statusToSave,
                            notes = noteInputText.trim()
                        )
                        notePrayerTarget = null
                    },
                    modifier = Modifier.testTag("prayer_note_save_btn")
                ) {
                    Text("সংরক্ষণ করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { notePrayerTarget = null }) {
                    Text("বাতিল")
                }
            }
        )
    }
}
