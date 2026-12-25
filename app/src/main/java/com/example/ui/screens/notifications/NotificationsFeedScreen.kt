package com.example.ui.screens.notifications

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AlarmOn
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.content.IslamicQuotesData
import com.example.notifications.NotificationHelper
import com.example.ui.components.GlassCard
import com.example.ui.components.GlossyTonalButton
import com.example.ui.components.SadiTopAppBar
import com.example.ui.components.StylishIconBox
import com.example.ui.components.rememberEdgeLightSweepAngle
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.GoldBase
import com.example.ui.theme.NotoNaskhArabicFontFamily
import com.example.ui.viewmodels.MainViewModel
import com.saiddeveloper660.sadi.R

@Composable
fun NotificationsFeedScreen(
    mainViewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToProfileSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val sweepAngle = rememberEdgeLightSweepAngle()
    val prefs by mainViewModel.userPreferences.collectAsStateWithLifecycle()
    val cards = IslamicQuotesData.notificationQuoteCards
    val quoteCardBlurMod = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.blur(2.5.dp, BlurredEdgeTreatment.Rectangle)
        } else {
            Modifier
        }
    }

    val prayerAlertPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            mainViewModel.setPrayerTimeAlertEnabled(true)
        } else {
            mainViewModel.setPrayerTimeAlertEnabled(false)
            Toast.makeText(
                context,
                "নোটিফিকেশন চালু করতে অ্যাপ সেটিংস থেকে অনুমতি দিন।",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    BackHandler { onNavigateBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        SadiTopAppBar(
            title = "নোটিফিকেশন ও বাণী",
            canNavigateBack = true,
            onNavigateBack = onNavigateBack
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Dedicated Prayer Start + 15-Minute Reminder Quick Toggle Card
            item(key = "prayer_alert_quick_toggle") {
                Spacer(modifier = Modifier.height(4.dp))
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notifications_feed_prayer_alert_card"),
                    shape = RoundedCornerShape(18.dp),
                    tintColor = if (prefs.prayerTimeAlertEnabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                StylishIconBox(
                                    icon = Icons.Default.AlarmOn,
                                    contentDescription = null,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    sweepAngleDeg = sweepAngle,
                                    boxSize = 38.dp,
                                    iconSize = 20.dp,
                                    cornerRadius = 12.dp
                                )
                                Column {
                                    Text(
                                        text = strings.prayerAlertCardTitle,
                                        style = MaterialTheme.typography.titleSmall,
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
                                        mainViewModel.setPrayerTimeAlertEnabled(false)
                                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !NotificationHelper.hasNotificationPermission(context)
                                    ) {
                                        prayerAlertPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        mainViewModel.setPrayerTimeAlertEnabled(true)
                                    }
                                },
                                modifier = Modifier.testTag("notifications_feed_prayer_alert_toggle")
                            )
                        }
                        Text(
                            text = strings.prayerAlertCardDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            // Quick Prayer Alarm Toggle Card
            item(key = "prayer_alarm_quick_toggle") {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notifications_feed_prayer_alarm_card"),
                    shape = RoundedCornerShape(18.dp),
                    tintColor = if (prefs.prayerAlarmEnabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            StylishIconBox(
                                icon = Icons.Default.Alarm,
                                contentDescription = null,
                                accentColor = GoldBase,
                                sweepAngleDeg = sweepAngle,
                                boxSize = 38.dp,
                                iconSize = 20.dp,
                                cornerRadius = 12.dp
                            )
                            Column {
                                Text(
                                    text = strings.prayerAlarmTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (prefs.prayerAlarmEnabled) strings.prayerAlarmActiveStatus else strings.prayerAlarmInactiveStatus,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (prefs.prayerAlarmEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = prefs.prayerAlarmEnabled,
                            onCheckedChange = { mainViewModel.setPrayerAlarmEnabled(it) },
                            modifier = Modifier.testTag("notifications_feed_prayer_alarm_toggle")
                        )
                    }
                }
            }

            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    tintColor = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = "দৈনিক অনুপ্রেরণামূলক বাণী",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = if (prefs.notificationsEnabled)
                                        "দৈনিক রিমাইন্ডার চালু আছে"
                                    else
                                        "প্রোফাইল > সেটিংস থেকে রিমাইন্ডার চালু করুন",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }

                        GlossyTonalButton(
                            onClick = onNavigateToProfileSettings,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("notifications_open_settings_button")
                        ) {
                            Icon(imageVector = Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("সেটিংস", fontSize = 11.sp)
                        }
                    }
                }
            }

            itemsIndexed(cards, key = { _, item -> item.id }) { index, item ->
                val bgDrawable = if (index % 2 == 0) R.drawable.img_quote_card_bg else R.drawable.img_quran_banner
                val bookmarkKey = "quote:${item.id}"
                val isSaved = bookmarkKey in prefs.bookmarkedItemIds

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notification_quote_card_${item.id}"),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, GoldBase.copy(alpha = 0.42f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = bgDrawable),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .matchParentSize()
                                .then(quoteCardBlurMod)
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xC8052B21),
                                            Color(0xDC041E17)
                                        )
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = GoldBase.copy(alpha = 0.25f),
                                    border = BorderStroke(0.8.dp, GoldBase.copy(alpha = 0.7f))
                                ) {
                                    Text(
                                        text = item.badgeBangla,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFDE68A),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }

                                Text(
                                    text = item.referenceBangla,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFD1FAE5)
                                )
                            }

                            Text(
                                text = item.arabicText,
                                fontFamily = NotoNaskhArabicFontFamily,
                                fontSize = 20.sp,
                                lineHeight = 32.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text(
                                text = item.banglaText,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFECFDF5),
                                textAlign = TextAlign.Center,
                                lineHeight = 22.sp,
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (item.reflectionBangla.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White.copy(alpha = 0.1f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = item.reflectionBangla,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFD1FAE5),
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { mainViewModel.toggleBookmark(bookmarkKey) }
                                ) {
                                    Icon(
                                        imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                        contentDescription = "বুকমার্ক করুন",
                                        tint = Color(0xFFFDE68A)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val shareBody = "${item.arabicText}\n\n${item.banglaText}\n(${item.referenceBangla})\n— সাদি ইসলামিক সঙ্গী"
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        clipboard?.setPrimaryClip(ClipData.newPlainText("সাদি বাণী", shareBody))
                                        Toast.makeText(context, "বাণী কপি করা হয়েছে", Toast.LENGTH_SHORT).show()
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "কপি করুন",
                                        tint = Color.White
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val shareBody = "${item.arabicText}\n\n${item.banglaText}\n(${item.referenceBangla})\n— সাদি (Sadi) অ্যাপ"
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareBody)
                                        }
                                        runCatching {
                                            context.startActivity(Intent.createChooser(intent, "বাণী শেয়ার করুন"))
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = "শেয়ার করুন",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}
