package com.example.notifications

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlarmOff
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.example.data.local.AppDatabase
import com.example.data.local.PrayerStatus
import com.example.data.local.PrayerType
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.SadiRepository
import com.example.ui.components.GlossyButton
import com.example.ui.components.GlossyTonalButton
import com.example.ui.i18n.SadiStrings
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Emerald800
import com.example.ui.theme.Emerald900
import com.example.ui.theme.GoldBase
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.NotoNaskhArabicFontFamily
import com.example.ui.util.BanglaUtil
import com.example.widget.WidgetUpdater
import com.saiddeveloper660.sadi.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDateTime

class PrayerAlarmActivity : ComponentActivity() {

    companion object {
        const val EXTRA_PRAYER_TYPE = "alarm_extra_prayer_type"
        const val EXTRA_FORMATTED_TIME = "alarm_extra_formatted_time"
        const val EXTRA_LOGICAL_DATE = "alarm_extra_logical_date"
        const val EXTRA_IS_PREVIEW = "alarm_extra_is_preview"

        fun createLaunchIntent(
            context: Context,
            prayerType: PrayerType,
            formattedTime: String,
            logicalDate: String,
            isPreview: Boolean = false
        ): Intent {
            return Intent(context, PrayerAlarmActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_PRAYER_TYPE, prayerType.name)
                putExtra(EXTRA_FORMATTED_TIME, formattedTime)
                putExtra(EXTRA_LOGICAL_DATE, logicalDate)
                putExtra(EXTRA_IS_PREVIEW, isPreview)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockscreenFlags()

        val prayerType = PrayerType.fromName(intent.getStringExtra(EXTRA_PRAYER_TYPE))
        val formattedTime = intent.getStringExtra(EXTRA_FORMATTED_TIME).orEmpty()
        val logicalDate = intent.getStringExtra(EXTRA_LOGICAL_DATE).orEmpty().ifBlank { BanglaUtil.todayDateString() }
        val isPreview = intent.getBooleanExtra(EXTRA_IS_PREVIEW, false)

        val prefs = kotlinx.coroutines.runBlocking {
            UserPreferencesRepository(this@PrayerAlarmActivity).userPreferencesFlow.first()
        }
        val strings = SadiStrings.forLanguage(prefs.appLanguage)
        val localizedPrayerName = NotificationHelper.localizedPrayerName(prayerType, strings.language)
        val toneTitle = prefs.prayerAlarmToneTitle.ifBlank { strings.alarmToneDefaultLabel }

        if (isPreview) {
            PrayerAlarmPlayer.startAlarm(this, prefs.prayerAlarmToneUri, vibrate = prefs.vibrationEnabled)
        }

        setContent {
            MyApplicationTheme(themeName = prefs.appTheme, darkModeOption = "DARK") {
                PrayerAlarmScreen(
                    prayerName = localizedPrayerName,
                    prayerArabicName = prayerType.arabicName,
                    formattedTime = formattedTime,
                    toneTitle = toneTitle,
                    strings = strings,
                    onDismiss = {
                        PrayerAlarmPlayer.stopAlarm(this@PrayerAlarmActivity)
                        NotificationHelper.cancelPrayerAlarmNotification(this@PrayerAlarmActivity)
                        if (!isPreview) {
                            lifecycleScope.launch(Dispatchers.IO) {
                                val updatedPrefs = UserPreferencesRepository(this@PrayerAlarmActivity).userPreferencesFlow.first()
                                PrayerTimeAlertScheduler.syncSchedule(
                                    context = this@PrayerAlarmActivity,
                                    prefs = updatedPrefs,
                                    now = LocalDateTime.now(),
                                    scheduleNextStartFrom = LocalDateTime.now().plusMinutes(1)
                                )
                            }
                        }
                        finish()
                    },
                    onMarkPrayed = {
                        PrayerAlarmPlayer.stopAlarm(this@PrayerAlarmActivity)
                        NotificationHelper.cancelPrayerAlarmNotification(this@PrayerAlarmActivity)
                        lifecycleScope.launch(Dispatchers.IO) {
                            val repo = SadiRepository(AppDatabase.getDatabase(this@PrayerAlarmActivity))
                            repo.updatePrayerStatus(logicalDate, prayerType, PrayerStatus.PERFORMED_ON_TIME)
                            WidgetUpdater.refreshAllWidgets(this@PrayerAlarmActivity)
                            PrayerTimeAlertScheduler.onPrayerStatusChanged(
                                context = this@PrayerAlarmActivity,
                                prayerType = prayerType,
                                newStatus = PrayerStatus.PERFORMED_ON_TIME
                            )
                        }
                        finish()
                    }
                )
            }
        }
    }

    override fun onDestroy() {
        PrayerAlarmPlayer.stopAlarm(this)
        super.onDestroy()
    }

    private fun configureLockscreenFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            km?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }
    }
}

@Composable
fun PrayerAlarmScreen(
    prayerName: String,
    prayerArabicName: String,
    formattedTime: String,
    toneTitle: String,
    strings: SadiStrings,
    onDismiss: () -> Unit,
    onMarkPrayed: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "alarm_3d_pulse")
    val haloScale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_scale"
    )
    val badgeElevationScale by infiniteTransition.animateFloat(
        initialValue = 0.98f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "badge_scale"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF021C14),
                        Emerald900,
                        Color(0xFF042B20),
                        Color(0xFF01120D)
                    )
                )
            )
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .testTag("prayer_alarm_screen")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Pill Header
            Surface(
                shape = CircleShape,
                color = GoldBase.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.72f))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = GoldLight,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${strings.brandName} • ${strings.prayerAlarmTitle}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFEF08A)
                    )
                }
            }

            // 3D Pulsing Halo + Glossy Beveled App Logo Card
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(174.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(164.dp)
                        .graphicsLayer {
                            scaleX = haloScale
                            scaleY = haloScale
                        }
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    GoldBase.copy(alpha = 0.36f),
                                    Color(0xFF10B981).copy(alpha = 0.16f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                Box(
                    modifier = Modifier
                        .size(124.dp)
                        .graphicsLayer {
                            scaleX = badgeElevationScale
                            scaleY = badgeElevationScale
                        }
                        .shadow(
                            elevation = 22.dp,
                            shape = RoundedCornerShape(34.dp),
                            ambientColor = GoldBase.copy(alpha = 0.55f),
                            spotColor = Color(0xFF05CF0C).copy(alpha = 0.55f)
                        )
                        .clip(RoundedCornerShape(34.dp))
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.34f),
                                        Color.Transparent
                                    ),
                                    startY = 0f,
                                    endY = size.height * 0.44f
                                )
                            )
                            val cr = 34.dp.toPx()
                            drawRoundRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.85f),
                                        GoldLight.copy(alpha = 0.72f),
                                        Color(0xFF10B981).copy(alpha = 0.45f)
                                    )
                                ),
                                cornerRadius = CornerRadius(cr, cr),
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_sadi_launcher_art),
                        contentDescription = strings.brandName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("alarm_app_logo")
                    )
                }
            }

            // 3D Glassmorphic Prayer Call Card
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Emerald800.copy(alpha = 0.82f),
                border = BorderStroke(1.4.dp, GoldBase.copy(alpha = 0.65f)),
                shadowElevation = 14.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Emerald700.copy(alpha = 0.42f),
                                    Emerald900.copy(alpha = 0.76f)
                                )
                            )
                        )
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                ) {
                    Text(
                        text = prayerArabicName,
                        fontFamily = NotoNaskhArabicFontFamily,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldLight
                    )
                    Text(
                        text = if (formattedTime.isNotBlank()) "$prayerName • $formattedTime" else prayerName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = strings.alarmRingingMessage,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFECFDF5),
                        textAlign = TextAlign.Center,
                        lineHeight = 25.sp,
                        modifier = Modifier.testTag("alarm_message_text")
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.10f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = GoldLight,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "${strings.alarmToneLabel}: $toneTitle",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFD1FAE5)
                            )
                        }
                    }
                    Text(
                        text = strings.alarmNextCycleHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFA7F3D0),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // 3D Glossy Dismiss Button
            GlossyButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(18.dp),
                containerColor = GoldBase,
                contentColor = Color(0xFF042419),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 15.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("alarm_dismiss_button")
            ) {
                Icon(
                    imageVector = Icons.Default.AlarmOff,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.alarmDismissBtn,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            if (onMarkPrayed != null) {
                GlossyTonalButton(
                    onClick = onMarkPrayed,
                    shape = RoundedCornerShape(16.dp),
                    tintColor = Emerald700,
                    contentColor = Color(0xFFD1FAE5),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("alarm_mark_done_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.prayerAlertMarkDoneAction,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
