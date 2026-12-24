package com.example.ui.screens.reports

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.SadiTopAppBar
import com.example.ui.components.StatCard
import com.example.ui.theme.Emerald700
import com.example.ui.theme.GoldBase
import com.example.ui.theme.StatusMissedLight
import com.example.ui.theme.StatusPerformedLight
import com.example.ui.theme.StatusQadaLight
import com.example.ui.theme.StatusUnrecordedLight
import com.example.ui.util.BanglaUtil
import com.example.ui.viewmodels.MainViewModel
import com.example.ui.viewmodels.ReportTimeRange
import com.example.ui.viewmodels.ReportsViewModel
import kotlinx.coroutines.launch

@Composable
fun ReportsScreen(
    reportsViewModel: ReportsViewModel,
    mainViewModel: MainViewModel,
    onNavigateToSettings: () -> Unit = {},
    onNavigateToStatsDashboard: () -> Unit = {},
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
    val coroutineScope = rememberCoroutineScope()
    val prefs by mainViewModel.userPreferences.collectAsStateWithLifecycle()
    val selectedRange by reportsViewModel.selectedRange.collectAsStateWithLifecycle()
    val report by reportsViewModel.report.collectAsStateWithLifecycle()
    val qadaSummary by reportsViewModel.qadaSummary.collectAsStateWithLifecycle()
    val useBangla = prefs.useBanglaNumerals

    BackHandler(enabled = canNavigateBack) { onNavigateBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
    ) {
        SadiTopAppBar(
            title = "নামাজের রিপোর্ট",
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(2.dp))
                // Time Range Filter Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReportTimeRange.entries.forEach { range ->
                        val isSelected = selectedRange == range
                        FilterChip(
                            selected = isSelected,
                            onClick = { reportsViewModel.selectRange(range) },
                            label = { Text(range.labelBangla, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("report_range_${range.name}")
                        )
                    }
                }
            }

            // Quick link to Full Prayer History Dashboard
            item(key = "full_dashboard_cta") {
                Button(
                    onClick = onNavigateToStatsDashboard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reports_open_full_dashboard_button")
                ) {
                    Icon(imageVector = Icons.Default.Assessment, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("সম্পূর্ণ পরিসংখ্যান ও বিস্তারিত ইতিহাস খুলুন", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Disclaimer Banner
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(20.dp)
                                .padding(top = 2.dp)
                        )
                        Text(
                            text = "পরিসংখ্যান ও শতাংশ কেবল আপনার ব্যক্তিগত অভ্যাস পর্যবেক্ষণ ও আত্মউন্নয়নের সহায়ক। এটি কোনো ধর্মীয় মর্যাদা বা ইবাদতের মূল্যায়নের মাপকাঠি নয়।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            // Main Percentage Card with Transparent Math
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "সময়মতো আদায়ের হার (${selectedRange.labelBangla})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        val pct = report.onTimePercentageOfRecorded
                        if (pct != null) {
                            val pctText = String.format("%.1f", pct)
                            Text(
                                text = "${BanglaUtil.toBangla(pctText, useBangla)}%",
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val animatedProgress by animateFloatAsState(
                                targetValue = (pct / 100f).coerceIn(0f, 1f),
                                animationSpec = tween(durationMillis = 750),
                                label = "report_pct_progress"
                            )
                            LinearProgressIndicator(
                                progress = { animatedProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(CircleShape),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        } else {
                            Text(
                                text = "কোনো রেকর্ড পাওয়া যায়নি",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "এই সময়ের মধ্যে কোনো নামাজ রেকর্ড করা হয়নি। তাই বিভ্রান্তিকর ০% না দেখিয়ে 'তথ্য নেই' নির্দেশ করা হলো।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Formula explanation
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "গাণিতিক সূত্রের ব্যাখ্যা:",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "শতাংশ = (সময়মতো আদায় ÷ মোট রেকর্ডকৃত নামাজ) × ১০০%\nমোট রেকর্ডকৃত নামাজ = সময়মতো আদায় (${BanglaUtil.toBangla(report.onTimeCount, useBangla)}) + কাজা আদায় (${BanglaUtil.toBangla(report.qadaCompletedCount, useBangla)}) + বাকি কাজা (${BanglaUtil.toBangla(report.missedOutstandingCount, useBangla)}) = ${BanglaUtil.toBangla(report.recordedTotal, useBangla)} ওয়াক্ত।\nঅনির্ধারিত ওয়াক্তসমূহকে কখনই অনুপস্থিত বা ছুটে গেছে ধরে গণনায় আনা হয় না।",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }
            }

            // Stat Cards Grid (2 rows of 2 columns)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatCard(
                        title = "সময়মতো আদায়",
                        value = "${BanglaUtil.toBangla(report.onTimeCount, useBangla)} ওয়াক্ত",
                        icon = Icons.Default.CheckCircle,
                        iconTint = StatusPerformedLight,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "কাজা আদায় সম্পন্ন",
                        value = "${BanglaUtil.toBangla(report.qadaCompletedCount, useBangla)} ওয়াক্ত",
                        icon = Icons.Default.History,
                        iconTint = StatusQadaLight,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatCard(
                        title = "ছুটে যাওয়া (বাকি কাজা)",
                        value = "${BanglaUtil.toBangla(report.missedOutstandingCount, useBangla)} ওয়াক্ত",
                        icon = Icons.Default.Close,
                        iconTint = StatusMissedLight,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "অনির্ধারিত ওয়াক্ত",
                        value = "${BanglaUtil.toBangla(report.unrecordedCount, useBangla)} ওয়াক্ত",
                        icon = Icons.Default.RadioButtonUnchecked,
                        iconTint = StatusUnrecordedLight,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Explanatory card for unrecorded prayers
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "অনির্ধারিত ওয়াক্ত হলো নির্বাচিত সময়ের মধ্যকার ওয়াক্ত যা এখনও আদায় বা কাজা হিসেবে চিহ্নিত করা হয়নি। অ্যাপ শুরুর আগের তারিখ বা অনির্ধারিত ওয়াক্তকে কখনই কাজা বা মিস হিসেবে গণ্য করা হয় না।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Overall Qada Status
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "সর্বমোট বাকি কাজা (খতিয়ান অনুযায়ী)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${BanglaUtil.toBangla(qadaSummary.totalOutstanding, useBangla)} ওয়াক্ত",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (qadaSummary.totalOutstanding > 0) StatusMissedLight else StatusPerformedLight
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "সর্বমোট কাজা আদায়",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${BanglaUtil.toBangla(qadaSummary.totalCompleted, useBangla)} ওয়াক্ত",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = StatusQadaLight
                            )
                        }
                    }
                }
            }

            // Export to CSV button
            item {
                OutlinedButton(
                    onClick = {
                        coroutineScope.launch {
                            val csvData = reportsViewModel.getExportData()
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            val clip = ClipData.newPlainText("সাদি ডেটা ব্যাকআপ", csvData)
                            clipboard?.setPrimaryClip(clip)

                            // Also trigger Android share sheet
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "সাদি নামাজ ট্র্যাকার রিপোর্ট ও ব্যাকআপ")
                                putExtra(Intent.EXTRA_TEXT, csvData)
                            }
                            try {
                                context.startActivity(Intent.createChooser(shareIntent, "রিপোর্ট শেয়ার বা সংরক্ষণ করুন"))
                            } catch (_: Exception) {}

                            Toast.makeText(context, "CSV ডেটা ক্লিপবোর্ডে কপি করা হয়েছে!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier
                        .bounceClick()
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("report_export_csv_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(imageVector = Icons.Default.Share, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "CSV ফরম্যাটে রিপোর্ট ও ব্যাকআপ এক্সপোর্ট করুন",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
