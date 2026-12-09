package com.example.ui.screens.stats

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.repository.PeriodPrayerStats
import com.example.data.repository.PrayerHistoryFilter
import com.example.ui.components.SadiTopAppBar
import com.example.ui.theme.StatusMissedLight
import com.example.ui.theme.StatusPerformedLight
import com.example.ui.theme.StatusQadaLight
import com.example.ui.util.BanglaUtil
import com.example.ui.viewmodels.MainViewModel
import com.example.ui.viewmodels.ReportsViewModel
import java.util.Locale

@Composable
fun PrayerStatsDashboardScreen(
    reportsViewModel: ReportsViewModel,
    mainViewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    onOpenDetailedHistory: (PrayerHistoryFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs by mainViewModel.userPreferences.collectAsStateWithLifecycle()
    val dashboard by reportsViewModel.statsDashboard.collectAsStateWithLifecycle()
    val useBangla = prefs.useBanglaNumerals

    var selectedPeriodIndex by remember { mutableIntStateOf(4) } // Default: All Time
    val periods = remember(dashboard) {
        listOf(
            dashboard.daily,
            dashboard.weekly,
            dashboard.monthly,
            dashboard.yearly,
            dashboard.allTime
        )
    }
    val activeStats = periods.getOrElse(selectedPeriodIndex) { dashboard.allTime }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        SadiTopAppBar(
            title = "নামাজের সম্পূর্ণ পরিসংখ্যান",
            canNavigateBack = true,
            onNavigateBack = onNavigateBack
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Period selector chips: Daily, Weekly, Monthly, Yearly, All-Time
            item(key = "period_selector") {
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val labels = listOf("দৈনিক", "সাপ্তাহিক", "মাসিক", "বার্ষিক", "সর্বমোট")
                    labels.forEachIndexed { idx, label ->
                        FilterChip(
                            selected = selectedPeriodIndex == idx,
                            onClick = { selectedPeriodIndex = idx },
                            label = { Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("stats_period_chip_$idx")
                        )
                    }
                }
            }

            // Overall Completion & On-Time Percentage Hero Card
            item(key = "percentage_hero") {
                com.example.ui.components.GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stats_hero_card"),
                    shape = RoundedCornerShape(20.dp),
                    onClick = { onOpenDetailedHistory(PrayerHistoryFilter.ALL) }
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "সামগ্রিক নামাজ আদায়ের হার (${activeStats.labelBangla})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "সম্পূর্ণ ইতিহাস দেখুন",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        val overallPct = activeStats.overallCompletionPercentage
                        val onTimePct = activeStats.onTimePercentage

                        if (overallPct != null && onTimePct != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column {
                                    Text(
                                        text = "মোট সম্পন্ন (ওয়াক্তমতো + কাজা)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${BanglaUtil.toBangla(String.format(Locale.US, "%.1f", overallPct), useBangla)}%",
                                        style = MaterialTheme.typography.headlineLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "কেবল সময়মতো আদায়",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${BanglaUtil.toBangla(String.format(Locale.US, "%.1f", onTimePct), useBangla)}%",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = StatusPerformedLight
                                    )
                                }
                            }

                            val animatedOverall by animateFloatAsState(
                                targetValue = (overallPct / 100f).coerceIn(0f, 1f),
                                animationSpec = tween(durationMillis = 600),
                                label = "stats_overall_progress"
                            )
                            LinearProgressIndicator(
                                progress = { animatedOverall },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(CircleShape),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        } else {
                            Text(
                                text = "এই সময়ের মধ্যে এখনও কোনো নামাজ রেকর্ড করা হয়নি",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "পরবর্তীতে আদায় করা কাজা নামাজ কখনোই 'সময়মতো আদায়' হিসেবে গণনা করা হয় না। বিস্তারিত তালিকা দেখতে নিচের যেকোনো কার্ডে ট্যাপ করুন।",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Clickable Stat Cards (Row 1: Total Recorded & Performed On Time)
            item(key = "stat_row_1") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InteractiveStatTile(
                        title = "মোট রেকর্ডকৃত নামাজ",
                        value = "${BanglaUtil.toBangla(activeStats.totalRecorded, useBangla)} ওয়াক্ত",
                        subtitle = "সম্পূর্ণ ইতিহাস দেখুন",
                        icon = Icons.Default.Assessment,
                        accentColor = MaterialTheme.colorScheme.primary,
                        testTag = "stat_tile_total_recorded",
                        onClick = { onOpenDetailedHistory(PrayerHistoryFilter.ALL) },
                        modifier = Modifier.weight(1f)
                    )
                    InteractiveStatTile(
                        title = "সময়মতো আদায়",
                        value = "${BanglaUtil.toBangla(activeStats.performedOnTime, useBangla)} ওয়াক্ত",
                        subtitle = "শুধুমাত্র ওয়াক্তমতো",
                        icon = Icons.Default.CheckCircle,
                        accentColor = StatusPerformedLight,
                        testTag = "stat_tile_on_time",
                        onClick = { onOpenDetailedHistory(PrayerHistoryFilter.PERFORMED_ON_TIME) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Row 2: Total Missed & Total Qaza
            item(key = "stat_row_2") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InteractiveStatTile(
                        title = "মোট ছুটে যাওয়া নামাজ",
                        value = "${BanglaUtil.toBangla(activeStats.totalMissed, useBangla)} ওয়াক্ত",
                        subtitle = "বাকি + আদায়কৃত কাজা",
                        icon = Icons.Default.Close,
                        accentColor = StatusMissedLight,
                        testTag = "stat_tile_total_missed",
                        onClick = { onOpenDetailedHistory(PrayerHistoryFilter.TOTAL_MISSED) },
                        modifier = Modifier.weight(1f)
                    )
                    InteractiveStatTile(
                        title = "মোট কাজা নামাজ",
                        value = "${BanglaUtil.toBangla(activeStats.totalQaza, useBangla)} ওয়াক্ত",
                        subtitle = "সকল কাজা রেকর্ড",
                        icon = Icons.Default.Schedule,
                        accentColor = StatusQadaLight,
                        testTag = "stat_tile_total_qaza",
                        onClick = { onOpenDetailedHistory(PrayerHistoryFilter.TOTAL_QAZA) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Row 3: Completed Qaza & Remaining Qaza
            item(key = "stat_row_3") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InteractiveStatTile(
                        title = "আদায়কৃত কাজা",
                        value = "${BanglaUtil.toBangla(activeStats.completedQaza, useBangla)} ওয়াক্ত",
                        subtitle = "পরে কাজা সম্পন্ন হয়েছে",
                        icon = Icons.Default.History,
                        accentColor = StatusQadaLight,
                        testTag = "stat_tile_completed_qaza",
                        onClick = { onOpenDetailedHistory(PrayerHistoryFilter.QADA_COMPLETED) },
                        modifier = Modifier.weight(1f)
                    )
                    InteractiveStatTile(
                        title = "বাকি কাজা নামাজ",
                        value = "${BanglaUtil.toBangla(activeStats.remainingQaza, useBangla)} ওয়াক্ত",
                        subtitle = "ট্যাপ করে আদায় চিহ্নিত করুন",
                        icon = Icons.Default.Warning,
                        accentColor = StatusMissedLight,
                        testTag = "stat_tile_remaining_qaza",
                        onClick = { onOpenDetailedHistory(PrayerHistoryFilter.REMAINING_QAZA) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Multi-Period Comparison Summary Matrix (Daily, Weekly, Monthly, Yearly, All-Time)
            item(key = "period_comparison") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "দৈনিক, সাপ্তাহিক, মাসিক ও বার্ষিক তুলনামূলক হিসাব",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        periods.forEachIndexed { idx, period ->
                            if (idx > 0) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            }
                            PeriodComparisonRow(
                                stats = period,
                                useBangla = useBangla,
                                isSelected = idx == selectedPeriodIndex,
                                onClick = { selectedPeriodIndex = idx }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun InteractiveStatTile(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(accentColor.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "$title বিস্তারিত",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(16.dp)
                )
            }

            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PeriodComparisonRow(
    stats: PeriodPrayerStats,
    useBangla: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1.2f)) {
            Text(
                text = stats.labelBangla,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "মোট: ${BanglaUtil.toBangla(stats.totalRecorded, useBangla)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(
            modifier = Modifier.weight(1.8f),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            MiniStatBadge("আদায়", stats.performedOnTime, StatusPerformedLight, useBangla)
            MiniStatBadge("কাজা", stats.completedQaza, StatusQadaLight, useBangla)
            MiniStatBadge("বাকি", stats.remainingQaza, StatusMissedLight, useBangla)
        }
    }
}

@Composable
private fun MiniStatBadge(
    label: String,
    count: Int,
    color: Color,
    useBangla: Boolean
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = BanglaUtil.toBangla(count, useBangla),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
