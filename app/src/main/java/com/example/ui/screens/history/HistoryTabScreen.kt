package com.example.ui.screens.history

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.PrayerStatus
import com.example.data.repository.PrayerHistoryFilter
import com.example.data.repository.PrayerHistoryItem
import androidx.compose.foundation.layout.PaddingValues
import com.example.ui.components.GlassCard
import com.example.ui.components.GlossyButton
import com.example.ui.components.GlossyTonalButton
import com.example.ui.components.SadiTopAppBar
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.GoldBase
import com.example.ui.theme.GoldDark
import com.example.ui.theme.StatusMissedLight
import com.example.ui.theme.StatusPerformedLight
import com.example.ui.theme.StatusQadaLight
import com.example.ui.util.BanglaUtil
import com.example.ui.util.CalendarUtil
import com.example.ui.viewmodels.MainViewModel
import com.example.ui.viewmodels.ReportsViewModel
import java.time.LocalDate
import java.util.Locale

@Composable
fun HistoryTabScreen(
    reportsViewModel: ReportsViewModel,
    mainViewModel: MainViewModel,
    onNavigateToStatsDashboard: () -> Unit,
    onNavigateToQadaLedger: () -> Unit,
    onNavigateToReports: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs by mainViewModel.userPreferences.collectAsStateWithLifecycle()
    val dashboard by reportsViewModel.statsDashboard.collectAsStateWithLifecycle()
    val useBangla = prefs.useBanglaNumerals

    var selectedFilter by remember { mutableStateOf(PrayerHistoryFilter.ALL) }

    val filteredItems = remember(dashboard.historyItems, selectedFilter) {
        when (selectedFilter) {
            PrayerHistoryFilter.ALL -> dashboard.historyItems
            PrayerHistoryFilter.PERFORMED_ON_TIME -> dashboard.historyItems.filter { it.status == PrayerStatus.PERFORMED_ON_TIME }
            PrayerHistoryFilter.TOTAL_MISSED -> dashboard.historyItems.filter {
                it.status == PrayerStatus.MISSED || it.status == PrayerStatus.QADA_COMPLETED
            }
            PrayerHistoryFilter.TOTAL_QAZA -> dashboard.historyItems.filter {
                it.status == PrayerStatus.MISSED || it.status == PrayerStatus.QADA_COMPLETED
            }
            PrayerHistoryFilter.QADA_COMPLETED -> dashboard.historyItems.filter { it.status == PrayerStatus.QADA_COMPLETED }
            PrayerHistoryFilter.REMAINING_QAZA -> dashboard.historyItems.filter { it.status == PrayerStatus.MISSED }
        }
    }

    val allStats = dashboard.allTime

    val strings = LocalAppStrings.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        SadiTopAppBar(
            title = strings.historyScreenTitle,
            onNotificationsClick = onNavigateToNotifications,
            onLockClick = if (prefs.isAppLockEnabled) { { mainViewModel.lock() } } else null
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Summary Overview Card
            item(key = "history_summary_card") {
                Spacer(modifier = Modifier.height(4.dp))
                val pctStr = allStats.overallCompletionPercentage?.let {
                    "${BanglaUtil.toBangla(String.format(Locale.US, "%.1f", it), useBangla)}%"
                } ?: "—"

                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_summary_card"),
                    shape = RoundedCornerShape(20.dp),
                    tintColor = MaterialTheme.colorScheme.primaryContainer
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
                            Column {
                                Text(
                                    text = "সম্পূর্ণ নামাজ ও কাজা ইতিহাস",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "মোট সংগৃহীত ও আদায় করা কাজা রেকর্ড",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = pctStr,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HistoryMiniMetric("মোট", BanglaUtil.toBangla(allStats.totalRecorded, useBangla), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                            HistoryMiniMetric("সময়মতো", BanglaUtil.toBangla(allStats.performedOnTime, useBangla), StatusPerformedLight, Modifier.weight(1f))
                            HistoryMiniMetric("কাজা আদায়", BanglaUtil.toBangla(allStats.completedQaza, useBangla), StatusQadaLight, Modifier.weight(1f))
                            HistoryMiniMetric("বাকি কাজা", BanglaUtil.toBangla(allStats.remainingQaza, useBangla), StatusMissedLight, Modifier.weight(1f))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlossyButton(
                                onClick = onNavigateToStatsDashboard,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("history_open_dashboard_button")
                            ) {
                                Icon(Icons.Default.Assessment, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("পরিসংখ্যান", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            GlossyTonalButton(
                                onClick = onNavigateToQadaLedger,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("history_open_qada_button")
                            ) {
                                Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("কাজা খতিয়ান", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            GlossyTonalButton(
                                onClick = onNavigateToReports,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("history_open_reports_button")
                            ) {
                                Text("রিপোর্ট", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Filter Chips
            item(key = "history_filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val filters: List<Pair<PrayerHistoryFilter, String>> = listOf(
                        PrayerHistoryFilter.ALL to "সকল রেকর্ড",
                        PrayerHistoryFilter.QADA_COMPLETED to "আদায় করা কাজা",
                        PrayerHistoryFilter.REMAINING_QAZA to "বাকি কাজা",
                        PrayerHistoryFilter.PERFORMED_ON_TIME to "সময়মতো আদায়",
                        PrayerHistoryFilter.TOTAL_MISSED to "মোট ছুটে যাওয়া"
                    )
                    filters.forEach { (filter, label) ->
                        val active = selectedFilter == filter
                        FilterChip(
                            selected = active,
                            onClick = { selectedFilter = filter },
                            label = { Text(label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("history_tab_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            if (filteredItems.isEmpty()) {
                item(key = "history_empty") {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mosque,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "এই বিভাগে এখনও কোনো রেকর্ড নেই",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "নামাজ বা কাজা খতিয়ান থেকে নামাজ সংরক্ষণ করলে এখানে বিস্তারিত তারিখসহ দেখতে পাবেন।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredItems, key = { it.uniqueKey }) { entry ->
                    HistoryRecordCard(
                        entry = entry,
                        useBangla = useBangla,
                        onMarkCompleted = { reportsViewModel.markHistoryItemAsQazaCompleted(entry) },
                        onRevertMissed = { reportsViewModel.revertHistoryItemToMissed(entry) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun HistoryMiniMetric(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun HistoryRecordCard(
    entry: PrayerHistoryItem,
    useBangla: Boolean,
    onMarkCompleted: () -> Unit,
    onRevertMissed: () -> Unit
) {
    val parsedDate = runCatching { LocalDate.parse(entry.originalDate) }.getOrNull()
    val weekday = parsedDate?.let { CalendarUtil.getBanglaWeekday(it.dayOfWeek) } ?: ""
    val statusColor = when (entry.status) {
        PrayerStatus.PERFORMED_ON_TIME -> StatusPerformedLight
        PrayerStatus.QADA_COMPLETED -> StatusQadaLight
        PrayerStatus.MISSED -> StatusMissedLight
        PrayerStatus.NOT_RECORDED -> MaterialTheme.colorScheme.outline
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(statusColor.copy(alpha = 0.14f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = entry.prayerType.banglaName.take(1),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                    }
                    Column {
                        Text(
                            text = "${entry.prayerType.banglaName} (${entry.prayerType.arabicName})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "মূল তারিখ: ${BanglaUtil.toBangla(entry.originalDate, useBangla)} ($weekday)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = entry.status.banglaLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (entry.status == PrayerStatus.QADA_COMPLETED && !entry.completionDate.isNullOrBlank()) {
                Text(
                    text = "কাজা আদায়ের তারিখ: ${BanglaUtil.toBangla(entry.completionDate, useBangla)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = GoldDark
                )
            }

            if (entry.status == PrayerStatus.MISSED) {
                GlossyButton(
                    onClick = onMarkCompleted,
                    shape = RoundedCornerShape(10.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("কাজা আদায় হিসেবে চিহ্নিত করুন", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            } else if (entry.status == PrayerStatus.QADA_COMPLETED) {
                GlossyTonalButton(
                    onClick = onRevertMissed,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("বাকি কাজায় ফেরত নিন", fontSize = 12.sp)
                }
            }
        }
    }
}
