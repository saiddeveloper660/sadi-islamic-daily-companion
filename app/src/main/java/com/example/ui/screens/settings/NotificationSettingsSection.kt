package com.example.ui.screens.settings

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AlarmOn
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.IntentCompat
import com.example.data.local.PrayerType
import com.example.data.preferences.UserPreferences
import com.example.notifications.NotificationHelper
import com.example.notifications.PrayerAlarmActivity
import com.example.notifications.PrayerAlarmPlayer
import com.example.ui.components.GlassCard
import com.example.ui.components.GlossyTonalButton
import com.example.ui.components.StylishIconBox
import com.example.ui.components.rememberEdgeLightSweepAngle
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.GoldBase
import com.example.ui.theme.NotoNaskhArabicFontFamily
import com.example.ui.util.BanglaUtil
import com.example.ui.util.CalendarUtil
import com.example.ui.util.PrayerTimeUtil
import com.example.ui.viewmodels.MainViewModel
import java.time.LocalDate
import java.time.LocalDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationSettingsCard(
    prefs: UserPreferences,
    useBangla: Boolean,
    mainViewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val sweepAngle = rememberEdgeLightSweepAngle()
    var showTimePickerDialog by remember { mutableStateOf(false) }
    var permissionDeniedNotice by remember { mutableStateOf(false) }
    var pendingPermissionAction by remember { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNotice = false
            when (pendingPermissionAction) {
                "ENABLE_MASTER" -> mainViewModel.setNotificationsEnabled(true)
                "ENABLE_PRAYER_ALERT" -> mainViewModel.setPrayerTimeAlertEnabled(true)
                "TEST_NOTIFY" -> {
                    val sent = mainViewModel.sendTestNotification()
                    Toast.makeText(
                        context,
                        if (sent) "টেস্ট নোটিফিকেশন পাঠানো হয়েছে!" else "নোটিফিকেশন পাঠানো যায়নি।",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        } else {
            permissionDeniedNotice = true
            when (pendingPermissionAction) {
                "ENABLE_PRAYER_ALERT" -> mainViewModel.setPrayerTimeAlertEnabled(false)
                else -> mainViewModel.setNotificationsEnabled(false)
            }
        }
        pendingPermissionAction = null
    }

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

    val liveTriple = remember(prefs.hijriDayOffset, useBangla) {
        CalendarUtil.getTripleCalendarDate(
            date = LocalDate.now(),
            hijriOffsetDays = prefs.hijriDayOffset,
            useBanglaNumerals = useBangla
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "নোটিফিকেশন ও ক্যালেন্ডার সেটিংস",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp)
        )

        // Dedicated Prayer Start & 15-Minute Follow-up Reminder System Card
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("setting_prayer_time_alert_card"),
            shape = RoundedCornerShape(18.dp),
            tintColor = if (prefs.prayerTimeAlertEnabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        StylishIconBox(
                            icon = Icons.Default.AlarmOn,
                            contentDescription = null,
                            accentColor = MaterialTheme.colorScheme.primary,
                            sweepAngleDeg = sweepAngle,
                            boxSize = 40.dp,
                            iconSize = 20.dp,
                            cornerRadius = 12.dp
                        )
                        Column {
                            Text(
                                text = strings.prayerAlertCardTitle,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (prefs.prayerTimeAlertEnabled) strings.prayerAlertStatusActive else strings.prayerAlertStatusInactive,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (prefs.prayerTimeAlertEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Switch(
                        checked = prefs.prayerTimeAlertEnabled,
                        onCheckedChange = { enable ->
                            if (!enable) {
                                permissionDeniedNotice = false
                                mainViewModel.setPrayerTimeAlertEnabled(false)
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !NotificationHelper.hasNotificationPermission(context)
                            ) {
                                pendingPermissionAction = "ENABLE_PRAYER_ALERT"
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                permissionDeniedNotice = false
                                mainViewModel.setPrayerTimeAlertEnabled(true)
                            }
                        },
                        modifier = Modifier.testTag("setting_prayer_time_alert_toggle")
                    )
                }

                Text(
                    text = strings.prayerAlertCardDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 17.sp
                )
            }
        }

        // Dedicated Prayer Time Alarm Card with Phone Alarm Tone Picker & 3D Preview
        val selectedToneTitle = prefs.prayerAlarmToneTitle.ifBlank { strings.alarmToneDefaultLabel }
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("setting_prayer_alarm_card"),
            shape = RoundedCornerShape(18.dp),
            tintColor = if (prefs.prayerAlarmEnabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                        StylishIconBox(
                            icon = Icons.Default.Alarm,
                            contentDescription = null,
                            accentColor = GoldBase,
                            sweepAngleDeg = sweepAngle,
                            boxSize = 40.dp,
                            iconSize = 20.dp,
                            cornerRadius = 12.dp
                        )
                        Column {
                            Text(
                                text = strings.prayerAlarmTitle,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (prefs.prayerAlarmEnabled) strings.prayerAlarmActiveStatus else strings.prayerAlarmInactiveStatus,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (prefs.prayerAlarmEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Switch(
                        checked = prefs.prayerAlarmEnabled,
                        onCheckedChange = { enable -> mainViewModel.setPrayerAlarmEnabled(enable) },
                        modifier = Modifier.testTag("setting_prayer_alarm_toggle")
                    )
                }

                Text(
                    text = strings.prayerAlarmDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 17.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlossyTonalButton(
                        onClick = {
                            val currentUri = PrayerAlarmPlayer.resolveAlarmUri(context, prefs.prayerAlarmToneUri)
                            val pickerIntent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, strings.selectAlarmToneBtn)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, currentUri)
                            }
                            runCatching { alarmTonePickerLauncher.launch(pickerIntent) }
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("setting_prayer_alarm_tone_btn")
                    ) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${strings.alarmToneLabel}: $selectedToneTitle",
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    GlossyTonalButton(
                        onClick = {
                            val schedule = PrayerTimeUtil.computeSchedule(
                                now = LocalDateTime.now(),
                                latitude = prefs.latitude,
                                longitude = prefs.longitude,
                                cityName = prefs.selectedCityName,
                                useHanafiAsr = prefs.useHanafiAsr,
                                useBanglaNumerals = useBangla
                            )
                            val target = schedule.nextPrayer
                            val formattedTime = schedule.slots.firstOrNull { it.prayerType == target }?.formattedStart.orEmpty()
                            context.startActivity(
                                PrayerAlarmActivity.createLaunchIntent(
                                    context = context,
                                    prayerType = target,
                                    formattedTime = formattedTime,
                                    logicalDate = BanglaUtil.todayDateString(),
                                    isPreview = true
                                )
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("setting_prayer_alarm_test_btn")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.previewAlarmBtn, fontSize = 12.sp)
                    }
                }
            }
        }

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Master Notification Switch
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
                            imageVector = if (prefs.notificationsEnabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "দৈনিক নোটিফিকেশন চালু",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (prefs.notificationsEnabled) "নির্ধারিত সময়ে ইসলামিক তারিখ ও নামাজ রিমাইন্ডার সক্রিয়" else "নিষ্ক্রিয় আছে (চালু করতে ট্যাপ করুন)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Switch(
                        checked = prefs.notificationsEnabled,
                        onCheckedChange = { enable ->
                            if (!enable) {
                                permissionDeniedNotice = false
                                mainViewModel.setNotificationsEnabled(false)
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !NotificationHelper.hasNotificationPermission(context)
                            ) {
                                pendingPermissionAction = "ENABLE_MASTER"
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                permissionDeniedNotice = false
                                mainViewModel.setNotificationsEnabled(true)
                            }
                        },
                        modifier = Modifier.testTag("setting_notifications_master_toggle")
                    )
                }

                // Graceful denied permission guidance
                AnimatedVisibility(visible = permissionDeniedNotice) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "নোটিফিকেশন দেখাতে অ্যান্ড্রয়েডের অনুমতি প্রয়োজন। অনুগ্রহ করে অ্যাপ সেটিংস থেকে নোটিফিকেশন অনুমতি দিন।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            OutlinedButton(
                                onClick = {
                                    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    runCatching { context.startActivity(intent) }
                                },
                                modifier = Modifier.testTag("setting_open_notification_permission")
                            ) {
                                Text("অ্যাপ নোটিফিকেশন সেটিংস খুলুন", fontSize = 12.sp)
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = prefs.notificationsEnabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        // Daily Date Notification Switch
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "দৈনিক তারিখ নোটিফিকেশন",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "প্রতিদিন ইংরেজি, বাংলা ও হিজরি তারিখ পাঠাবে",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prefs.dailyDateNotificationEnabled,
                                onCheckedChange = { mainViewModel.setDailyDateNotificationEnabled(it) },
                                modifier = Modifier.testTag("setting_daily_date_notify_toggle")
                            )
                        }

                        // Time Picker Row
                        if (prefs.dailyDateNotificationEnabled) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { showTimePickerDialog = true }
                                    .testTag("setting_notify_time_picker_row")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AccessTime,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Column {
                                            Text(
                                                text = "নোটিফিকেশনের সময়",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "ট্যাপ করে সময় পরিবর্তন করুন",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Text(
                                        text = formatNotificationTime(
                                            prefs.dailyNotificationHour,
                                            prefs.dailyNotificationMinute,
                                            useBangla
                                        ),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            // Customizable Date Fields inside Notification
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "নোটিফিকেশনে যা দেখানো হবে:",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                NotificationOptionRow(
                                    label = "ইংরেজি তারিখ (English Date)",
                                    checked = prefs.notifyShowEnglishDate,
                                    onCheckedChange = { mainViewModel.setNotifyShowEnglishDate(it) },
                                    testTag = "setting_notify_english_toggle"
                                )
                                NotificationOptionRow(
                                    label = "বাংলা সন ও তারিখ (Bengali Date)",
                                    checked = prefs.notifyShowBengaliDate,
                                    onCheckedChange = { mainViewModel.setNotifyShowBengaliDate(it) },
                                    testTag = "setting_notify_bengali_toggle"
                                )
                                NotificationOptionRow(
                                    label = "হিজরি / আরবি তারিখ (Hijri Date)",
                                    checked = prefs.notifyShowHijriDate,
                                    onCheckedChange = { mainViewModel.setNotifyShowHijriDate(it) },
                                    testTag = "setting_notify_hijri_toggle"
                                )
                                NotificationOptionRow(
                                    label = "সপ্তাহের বার (Weekday)",
                                    checked = prefs.notifyShowWeekday,
                                    onCheckedChange = { mainViewModel.setNotifyShowWeekday(it) },
                                    testTag = "setting_notify_weekday_toggle"
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        // Prayer Tracking Reminder Switch
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "নামাজ ট্র্যাকিং অনুস্মারক",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "দিনে অসমাপ্ত ওয়াক্ত থাকলে মৃদু স্মরণ করিয়ে দেবে",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prefs.prayerTrackingReminderEnabled,
                                onCheckedChange = { mainViewModel.setPrayerTrackingReminderEnabled(it) },
                                modifier = Modifier.testTag("setting_prayer_reminder_toggle")
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Hijri Day Offset Adjustment (Applies everywhere: Home, Widget, Notification)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "হিজরি তারিখ সমন্বয় (চাঁদ দেখা অনুযায়ী)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "স্থানীয় চাঁদ দেখার সাথে মেলাতে -২ থেকে +২ দিন সমন্বয় করুন",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(-2, -1, 0, 1, 2).forEach { offset ->
                            val isSelected = prefs.hijriDayOffset == offset
                            val label = when {
                                offset == 0 -> "স্বাভাবিক (০)"
                                offset > 0 -> "+${BanglaUtil.toBangla(offset, useBangla)} দিন"
                                else -> "${BanglaUtil.toBangla(offset, useBangla)} দিন"
                            }
                            FilterChip(
                                selected = isSelected,
                                onClick = { mainViewModel.setHijriDayOffset(offset) },
                                label = { Text(label, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("setting_hijri_offset_$offset")
                            )
                        }
                    }

                    // Live Triple Calendar Preview Box
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "আজকের ক্যালেন্ডার প্রিভিউ:",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = liveTriple.englishWithWeekday,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = liveTriple.bengaliWithWeekday,
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = liveTriple.hijriEnglishFormatted,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = liveTriple.hijriArabicFormatted,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = NotoNaskhArabicFontFamily,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Test Notification Action
                GlossyTonalButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !NotificationHelper.hasNotificationPermission(context)
                        ) {
                            pendingPermissionAction = "TEST_NOTIFY"
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            val sent = mainViewModel.sendTestNotification()
                            Toast.makeText(
                                context,
                                if (sent) "টেস্ট নোটিফিকেশন পাঠানো হয়েছে!" else "নোটিফিকেশন পাঠানো যায়নি।",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setting_test_notification_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("টেস্ট নোটিফিকেশন পাঠান")
                }
            }
        }
    }

    if (showTimePickerDialog) {
        DailyTimePickerDialog(
            initialHour = prefs.dailyNotificationHour,
            initialMinute = prefs.dailyNotificationMinute,
            onDismiss = { showTimePickerDialog = false },
            onConfirm = { hour, minute ->
                mainViewModel.setDailyNotificationTime(hour, minute)
                showTimePickerDialog = false
                Toast.makeText(
                    context,
                    "দৈনিক নোটিফিকেশনের সময় ${formatNotificationTime(hour, minute, useBangla)} নির্ধারণ করা হয়েছে।",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }
}

@Composable
private fun NotificationOptionRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DailyTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    val timePickerState = rememberTimePickerState(
        initialHour = initialHour.coerceIn(0, 23),
        initialMinute = initialMinute.coerceIn(0, 59),
        is24Hour = false
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "দৈনিক নোটিফিকেশনের সময় নির্বাচন করুন",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TimePicker(state = timePickerState)
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(timePickerState.hour, timePickerState.minute) },
                modifier = Modifier.testTag("confirm_notify_time_btn")
            ) {
                Text("সংরক্ষণ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}

private fun formatNotificationTime(hour: Int, minute: Int, useBangla: Boolean): String {
    val period = if (hour < 12) "সকাল/পূর্বাহ্ণ" else if (hour < 18) "বিকাল/অপরাহ্ণ" else "রাত/সন্ধ্যা"
    val displayHour = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    val raw = String.format("%02d:%02d", displayHour, minute)
    return "${BanglaUtil.toBangla(raw, useBangla)} ($period)"
}
