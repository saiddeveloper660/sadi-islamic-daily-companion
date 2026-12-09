package com.example.ui.screens.qada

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.PrayerType
import com.example.data.local.QadaRecord
import androidx.compose.foundation.layout.PaddingValues
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.GlassCard
import com.example.ui.components.GlossyButton
import com.example.ui.components.SadiTopAppBar
import com.example.ui.theme.Emerald700
import com.example.ui.theme.GoldBase
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldDark
import com.example.ui.theme.StatusMissedLight
import com.example.ui.theme.StatusPerformedLight
import com.example.ui.theme.StatusQadaLight
import com.example.ui.util.BanglaUtil
import com.example.ui.viewmodels.MainViewModel
import com.example.ui.viewmodels.QadaViewModel
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QadaLedgerScreen(
    qadaViewModel: QadaViewModel,
    mainViewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs by mainViewModel.userPreferences.collectAsStateWithLifecycle()
    val qadaSummary by qadaViewModel.qadaSummary.collectAsStateWithLifecycle()
    val outstandingList by qadaViewModel.outstandingQadas.collectAsStateWithLifecycle()
    val completedList by qadaViewModel.completedQadas.collectAsStateWithLifecycle()
    val useBangla = prefs.useBanglaNumerals

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }
    var completeTargetQada by remember { mutableStateOf<QadaRecord?>(null) }
    var revertTargetQada by remember { mutableStateOf<QadaRecord?>(null) }
    var deleteTargetQada by remember { mutableStateOf<QadaRecord?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        SadiTopAppBar(
            title = "কাজা খতিয়ান",
            canNavigateBack = true,
            onNavigateBack = onNavigateBack
        )

        Box(modifier = Modifier.weight(1f)) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            item {
                Spacer(modifier = Modifier.height(2.dp))
                // Religious Authority Disclaimer
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    tintColor = MaterialTheme.colorScheme.surfaceVariant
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
                            text = "সাদি আপনার ব্যক্তিগত কাজা নামাজের নির্ভরযোগ্য খতিয়ান সংরক্ষণে সহায়ক। এটি কোনো ধর্মীয় কর্তৃত্ব বা ফতোয়া প্রদানকারী নয়। কাজা আদায়সংক্রান্ত শরয়ী দিকনির্দেশনার জন্য বিজ্ঞ আলেমের পরামর্শ নিন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            // Overview counters
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Total Outstanding Card
                    GlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qada_outstanding_stat_card"),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "মোট বাকি কাজা",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${BanglaUtil.toBangla(qadaSummary.totalOutstanding, useBangla)} ওয়াক্ত",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (qadaSummary.totalOutstanding > 0) StatusMissedLight else StatusPerformedLight
                            )
                            Text(
                                text = if (qadaSummary.totalOutstanding == 0) "আলহামদুলিল্লাহ শূন্য" else "আদায় করা আবশ্যক",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Total Completed Card
                    GlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qada_completed_stat_card"),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "আদায়কৃত কাজা",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${BanglaUtil.toBangla(qadaSummary.totalCompleted, useBangla)} ওয়াক্ত",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = StatusQadaLight
                            )
                            Text(
                                text = "খতিয়ানে সংরক্ষিত রেকর্ড",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Per-prayer breakdown chips
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "নামাজভিত্তিক বাকি কাজার হিসাব",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            PrayerType.entries.forEach { prayer ->
                                val count = qadaSummary.outstandingByPrayer[prayer] ?: 0
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = prayer.banglaName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (count > 0)
                                            StatusMissedLight.copy(alpha = 0.12f)
                                        else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.padding(top = 2.dp)
                                    ) {
                                        Text(
                                            text = BanglaUtil.toBangla(count, useBangla),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (count > 0) StatusMissedLight else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Tab selector: Outstanding vs Completed History
            item {
                TabRow(
                    selectedTabIndex = selectedTabIndex,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary
                ) {
                    Tab(
                        selected = selectedTabIndex == 0,
                        onClick = { selectedTabIndex = 0 },
                        text = {
                            Text(
                                text = "বাকি কাজা (${BanglaUtil.toBangla(outstandingList.size, useBangla)})",
                                fontWeight = if (selectedTabIndex == 0) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        modifier = Modifier.testTag("qada_tab_outstanding")
                    )
                    Tab(
                        selected = selectedTabIndex == 1,
                        onClick = { selectedTabIndex = 1 },
                        text = {
                            Text(
                                text = "আদায়কৃত ইতিহাস (${BanglaUtil.toBangla(completedList.size, useBangla)})",
                                fontWeight = if (selectedTabIndex == 1) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        modifier = Modifier.testTag("qada_tab_completed")
                    )
                }
            }

            // List items for selected tab
            if (selectedTabIndex == 0) {
                // Outstanding list
                if (outstandingList.isEmpty()) {
                    item {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = StatusPerformedLight,
                                    modifier = Modifier.size(48.dp)
                                )
                                Text(
                                    text = "আলহামদুলিল্লাহ! কোনো কাজা বাকি নেই",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "আপনার সকল ওয়াক্ত ওয়াক্তমতো আদায় অথবা পূর্বের কাজা সম্পন্ন হয়েছে।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(outstandingList, key = { it.id }) { qada ->
                        val prayerType = PrayerType.fromName(qada.prayerName)
                        val originalDate = BanglaUtil.parseDate(qada.originalMissedDate)

                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("qada_item_${qada.id}"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = prayerType.banglaName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = StatusMissedLight.copy(alpha = 0.12f)
                                        ) {
                                            Text(
                                                text = "বাকি",
                                                color = StatusMissedLight,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "ছুটে যাওয়ার তারিখ: ${BanglaUtil.formatBengaliDate(originalDate, useBangla)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (!qada.notes.isNullOrBlank()) {
                                        Text(
                                            text = "নোট: ${qada.notes}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    GlossyButton(
                                        onClick = { completeTargetQada = qada },
                                        shape = RoundedCornerShape(12.dp),
                                        containerColor = StatusQadaLight,
                                        contentColor = Color.White,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                        modifier = Modifier.testTag("btn_complete_qada_${qada.id}")
                                    ) {
                                        Text("আদায় সম্পন্ন", fontSize = 12.sp)
                                    }
                                    IconButton(
                                        onClick = { deleteTargetQada = qada },
                                        modifier = Modifier.testTag("btn_delete_qada_${qada.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "রেকর্ড মুছুন",
                                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Completed history list
                if (completedList.isEmpty()) {
                    item {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(48.dp)
                                )
                                Text(
                                    text = "এখনও কোনো কাজা আদায় রেকর্ড নেই",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "পূর্বে ছুটে যাওয়া নামাজ আদায় করার পর এখানে তালিকা দেখতে পাবেন।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(completedList, key = { it.id }) { qada ->
                        val prayerType = PrayerType.fromName(qada.prayerName)
                        val originalDate = BanglaUtil.parseDate(qada.originalMissedDate)
                        val completionDate = qada.completionDate?.let { BanglaUtil.parseDate(it) }

                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("qada_completed_item_${qada.id}"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = prayerType.banglaName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = StatusPerformedLight.copy(alpha = 0.12f)
                                        ) {
                                            Text(
                                                text = "আদায় সম্পন্ন",
                                                color = StatusPerformedLight,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "মূল ছুটে যাওয়ার তারিখ: ${BanglaUtil.formatBengaliDate(originalDate, useBangla)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (completionDate != null) {
                                        Text(
                                            text = "আদায়ের তারিখ: ${BanglaUtil.formatBengaliDate(completionDate, useBangla)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = StatusQadaLight,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    if (qada.completionTimestamp != null && qada.completionTimestamp > 0) {
                                        Text(
                                            text = "রেকর্ডকৃত: ${BanglaUtil.formatTimestamp(qada.completionTimestamp, useBangla)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { revertTargetQada = qada },
                                    modifier = Modifier.testTag("btn_revert_qada_${qada.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Restore,
                                        contentDescription = "সংশোধন / পূর্বাবস্থায় নিন",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
                .testTag("qada_add_historical_fab"),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "অতীতের কাজা যোগ করুন"
            )
        }
    }
}

    // Mark as completed confirmation dialog
    completeTargetQada?.let { qada ->
        val prayerType = PrayerType.fromName(qada.prayerName)
        AlertDialog(
            onDismissRequest = { completeTargetQada = null },
            title = {
                Text("কাজা আদায় সম্পন্ন করবেন?")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "আপনি কি ${prayerType.banglaName} নামাজের কাজা আদায় করেছেন?",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "ছুটে যাওয়া তারিখ: ${qada.originalMissedDate}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "আজকের তারিখ (${BanglaUtil.todayDateString()}) দিয়ে এটি সম্পন্ন হিসেবে সংরক্ষণ করা হবে।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        qadaViewModel.markQadaAsCompleted(qada.id)
                        completeTargetQada = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusQadaLight),
                    modifier = Modifier.testTag("confirm_complete_qada_btn")
                ) {
                    Text("হ্যাঁ, আদায় সম্পন্ন")
                }
            },
            dismissButton = {
                TextButton(onClick = { completeTargetQada = null }) {
                    Text("বাতিল")
                }
            }
        )
    }

    // Revert completed qada back to outstanding
    revertTargetQada?.let { qada ->
        val prayerType = PrayerType.fromName(qada.prayerName)
        ConfirmDialog(
            title = "পূর্বাবস্থায় ফেরত নেবেন?",
            message = "আপনি কি ${prayerType.banglaName} নামাজের কাজা আদায় রেকর্ডটি বাতিল করে পুনরায় 'বাকি কাজা' তালিকায় ফিরিয়ে নিতে চান?",
            confirmText = "হ্যাঁ, ফেরত নিন",
            cancelText = "বাতিল",
            onConfirm = {
                qadaViewModel.revertQadaCompletion(qada.id)
                revertTargetQada = null
            },
            onDismiss = { revertTargetQada = null }
        )
    }

    // Delete record dialog
    deleteTargetQada?.let { qada ->
        ConfirmDialog(
            title = "কাজা রেকর্ড মুছে ফেলবেন?",
            message = "আপনি কি এই কাজা রেকর্ডটি স্থায়ীভাবে মুছে ফেলতে চান?",
            confirmText = "মুছে ফেলুন",
            cancelText = "বাতিল",
            onConfirm = {
                qadaViewModel.deleteQada(qada.id)
                deleteTargetQada = null
            },
            onDismiss = { deleteTargetQada = null }
        )
    }

    // Add manual / historical Qada modal
    if (showAddDialog) {
        AddHistoricalQadaDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { prayer, date, isDone, notes ->
                qadaViewModel.addHistoricalQada(prayer, date, isDone, null, notes)
                showAddDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddHistoricalQadaDialog(
    onDismiss: () -> Unit,
    onAdd: (PrayerType, String, Boolean, String?) -> Unit
) {
    var selectedPrayer by remember { mutableStateOf(PrayerType.FAJR) }
    var missedDateStr by remember { mutableStateOf(BanglaUtil.todayDateString()) }
    var notes by remember { mutableStateOf("") }
    var expandedDropdown by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("অতীতের কাজা রেকর্ড যোগ করুন") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "অ্যাপ ব্যবহারের পূর্ববর্তী অথবা অতীতের ছুটে যাওয়া নামাজ খতিয়ানে যোগ করুন।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Prayer selector dropdown
                ExposedDropdownMenuBox(
                    expanded = expandedDropdown,
                    onExpandedChange = { expandedDropdown = !expandedDropdown }
                ) {
                    OutlinedTextField(
                        value = "${selectedPrayer.banglaName} (${selectedPrayer.arabicName})",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("নামাজ নির্বাচন করুন") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedDropdown) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = expandedDropdown,
                        onDismissRequest = { expandedDropdown = false }
                    ) {
                        PrayerType.entries.forEach { prayer ->
                            DropdownMenuItem(
                                text = { Text("${prayer.banglaName} (${prayer.arabicName})") },
                                onClick = {
                                    selectedPrayer = prayer
                                    expandedDropdown = false
                                }
                            )
                        }
                    }
                }

                // Date input field
                OutlinedTextField(
                    value = missedDateStr,
                    onValueChange = { missedDateStr = it },
                    label = { Text("ছুটে যাওয়ার তারিখ (YYYY-MM-DD)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("মন্তব্য (ঐচ্ছিক)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onAdd(selectedPrayer, missedDateStr.trim(), false, notes.trim().ifEmpty { null })
                },
                modifier = Modifier.testTag("confirm_add_historical_qada")
            ) {
                Text("খতিয়ানে যোগ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}
