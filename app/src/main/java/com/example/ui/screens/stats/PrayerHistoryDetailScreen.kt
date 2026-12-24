package com.example.ui.screens.stats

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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.PrayerStatus
import com.example.data.local.PrayerType
import com.example.data.repository.PrayerHistoryFilter
import com.example.data.repository.PrayerHistoryItem
import com.example.ui.components.BanglaDatePickerModal
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.PrayerStatusChip
import com.example.ui.components.SadiTopAppBar
import com.example.ui.theme.StatusMissedLight
import com.example.ui.theme.StatusPerformedLight
import com.example.ui.theme.StatusQadaLight
import com.example.ui.util.BanglaUtil
import com.example.ui.util.CalendarUtil
import com.example.ui.viewmodels.MainViewModel
import com.example.ui.viewmodels.ReportsViewModel
import java.time.LocalDate

@Composable
fun PrayerHistoryDetailScreen(
    initialFilter: PrayerHistoryFilter,
    reportsViewModel: ReportsViewModel,
    mainViewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs by mainViewModel.userPreferences.collectAsStateWithLifecycle()
    val dashboard by reportsViewModel.statsDashboard.collectAsStateWithLifecycle()
    val useBangla = prefs.useBanglaNumerals

    var activeFilter by remember(initialFilter) { mutableStateOf(initialFilter) }
    var prayerTypeFilter by remember { mutableStateOf<PrayerType?>(null) }

    var qazaCompletionTarget by remember { mutableStateOf<PrayerHistoryItem?>(null) }
    var selectedCompletionDate by remember { mutableStateOf(BanglaUtil.todayDateString()) }
    var showCompletionDatePicker by remember { mutableStateOf(false) }
    var revertTarget by remember { mutableStateOf<PrayerHistoryItem?>(null) }

    val filteredItems = remember(dashboard.historyItems, activeFilter, prayerTypeFilter) {
        dashboard.historyItems.filter { item ->
            val matchesStatus = when (activeFilter) {
                PrayerHistoryFilter.ALL -> true
                PrayerHistoryFilter.PERFORMED_ON_TIME -> item.status == PrayerStatus.PERFORMED_ON_TIME
                PrayerHistoryFilter.TOTAL_MISSED, PrayerHistoryFilter.TOTAL_QAZA ->
                    item.status == PrayerStatus.MISSED || item.status == PrayerStatus.QADA_COMPLETED
                PrayerHistoryFilter.QADA_COMPLETED -> item.status == PrayerStatus.QADA_COMPLETED
                PrayerHistoryFilter.REMAINING_QAZA -> item.status == PrayerStatus.MISSED
            }
            val matchesPrayer = prayerTypeFilter == null || item.prayerType == prayerTypeFilter
            matchesStatus && matchesPrayer
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
    ) {
        SadiTopAppBar(
            title = activeFilter.labelBangla,
            canNavigateBack = true,
            onNavigateBack = onNavigateBack
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Status filter chips
            item(key = "status_filters") {
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PrayerHistoryFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = { activeFilter = filter },
                            label = { Text(filter.labelBangla, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("history_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            // Prayer type filter chips
            item(key = "prayer_filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = prayerTypeFilter == null,
                        onClick = { prayerTypeFilter = null },
                        label = { Text("সব ওয়াক্ত", fontSize = 11.sp) },
                        shape = RoundedCornerShape(10.dp)
                    )
                    PrayerType.entries.forEach { type ->
                        FilterChip(
                            selected = prayerTypeFilter == type,
                            onClick = { prayerTypeFilter = if (prayerTypeFilter == type) null else type },
                            label = { Text("${type.banglaName} (${type.englishName})", fontSize = 11.sp) },
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
            }

            // Count summary bar
            item(key = "count_bar") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "মোট ফলাফল: ${BanglaUtil.toBangla(filteredItems.size, useBangla)} টি রেকর্ড",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            if (filteredItems.isEmpty()) {
                item(key = "empty_history") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (activeFilter == PrayerHistoryFilter.REMAINING_QAZA)
                                    Icons.Default.CheckCircle else Icons.Default.History,
                                contentDescription = null,
                                tint = if (activeFilter == PrayerHistoryFilter.REMAINING_QAZA)
                                    StatusPerformedLight else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "এই বিভাগে কোনো রেকর্ড পাওয়া যায়নি",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "আপনার নামাজ ও কাজা ট্র্যাক করা হলে এখানে বিস্তারিত তারিখ ও বারসহ ইতিহাস দেখা যাবে।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredItems, key = { it.uniqueKey }) { item ->
                    PrayerHistoryCard(
                        item = item,
                        useBangla = useBangla,
                        hijriOffset = prefs.hijriDayOffset,
                        onMarkQazaCompleted = {
                            selectedCompletionDate = BanglaUtil.todayDateString()
                            qazaCompletionTarget = item
                        },
                        onRevertQaza = { revertTarget = item }
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Complete Qaza Dialog
    qazaCompletionTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { qazaCompletionTarget = null },
            title = { Text("কাজা আদায় নিশ্চিত করুন") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${target.prayerType.banglaName} (${target.prayerType.englishName}) নামাজের কাজা আদায় সম্পন্ন হিসেবে সংরক্ষণ করবেন?",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "মূল ছুটে যাওয়ার তারিখ: ${target.originalDate} (${target.banglaWeekday})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { showCompletionDatePicker = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("আদায়ের তারিখ: $selectedCompletionDate")
                    }
                    Text(
                        text = "মূল ছুটে যাওয়ার তারিখটি স্থায়ীভাবে সংরক্ষিত থাকবে এবং আদায়ের তারিখ আলাদাভাবে যুক্ত হবে।",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        reportsViewModel.markHistoryItemAsQazaCompleted(
                            item = target,
                            completionDate = selectedCompletionDate
                        )
                        qazaCompletionTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusQadaLight),
                    modifier = Modifier.testTag("history_confirm_qada_complete_btn")
                ) {
                    Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("আদায় সম্পন্ন")
                }
            },
            dismissButton = {
                TextButton(onClick = { qazaCompletionTarget = null }) {
                    Text("বাতিল")
                }
            }
        )
    }

    if (showCompletionDatePicker) {
        BanglaDatePickerModal(
            initialDate = BanglaUtil.parseDate(selectedCompletionDate),
            onDateSelected = { picked ->
                showCompletionDatePicker = false
                picked?.let { selectedCompletionDate = it.toString() }
            },
            onDismiss = { showCompletionDatePicker = false }
        )
    }

    revertTarget?.let { target ->
        ConfirmDialog(
            title = "বাকি কাজায় ফেরত নেবেন?",
            message = "${target.prayerType.banglaName} (${target.originalDate}) নামাজটি আবার 'বাকি কাজা' হিসেবে চিহ্নিত করতে চান?",
            confirmText = "হ্যাঁ, ফেরত নিন",
            cancelText = "বাতিল",
            onConfirm = {
                reportsViewModel.revertHistoryItemToMissed(target)
                revertTarget = null
            },
            onDismiss = { revertTarget = null }
        )
    }
}

@Composable
private fun PrayerHistoryCard(
    item: PrayerHistoryItem,
    useBangla: Boolean,
    hijriOffset: Int,
    onMarkQazaCompleted: () -> Unit,
    onRevertQaza: () -> Unit
) {
    val calendarInfo = remember(item.originalDate, hijriOffset, useBangla) {
        CalendarUtil.getTripleCalendarDate(
            date = BanglaUtil.parseDate(item.originalDate),
            hijriOffsetDays = hijriOffset,
            useBanglaNumerals = useBangla
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_card_${item.uniqueKey}"),
        shape = RoundedCornerShape(16.dp),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = BanglaUtil.toBangla(item.prayerType.orderIndex, useBangla),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "${item.prayerType.banglaName} (${item.prayerType.englishName}) • ${item.prayerType.arabicName}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${item.banglaWeekday} (${item.englishWeekday})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                PrayerStatusChip(status = item.status)
            }

            // Original prayer date & calendar details
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "মূল তারিখ: ${calendarInfo.englishFormatted} (${item.originalDate})",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "বাংলা: ${calendarInfo.bengaliFormatted}  •  হিজরি: ${calendarInfo.hijriEnglishFormatted}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (item.status == PrayerStatus.QADA_COMPLETED && !item.completionDate.isNullOrBlank()) {
                val compParsed = remember(item.completionDate, hijriOffset, useBangla) {
                    CalendarUtil.getTripleCalendarDate(
                        date = BanglaUtil.parseDate(item.completionDate),
                        hijriOffsetDays = hijriOffset,
                        useBanglaNumerals = useBangla
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "কাজা আদায় সম্পন্ন",
                            tint = StatusPerformedLight,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "কাজা আদায়ের তারিখ: ${compParsed.englishFormatted} (${item.completionDate})",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = StatusPerformedLight
                        )
                    }
                    IconButton(
                        onClick = onRevertQaza,
                        modifier = Modifier.testTag("history_revert_qaza_${item.uniqueKey}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Restore,
                            contentDescription = "বাকি কাজায় ফেরত নিন",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (item.status == PrayerStatus.MISSED) {
                Button(
                    onClick = onMarkQazaCompleted,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusQadaLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_complete_qaza_${item.uniqueKey}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("কাজা আদায় সম্পন্ন হিসেবে চিহ্নিত করুন", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            if (!item.notes.isNullOrBlank()) {
                Text(
                    text = "মন্তব্য: ${item.notes}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
