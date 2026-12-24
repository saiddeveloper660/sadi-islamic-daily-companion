package com.example.ui.screens.diary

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
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.DiaryEntry
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.SadiTopAppBar
import com.example.ui.theme.Emerald700
import com.example.ui.theme.GoldBase
import com.example.ui.theme.GoldDark
import com.example.ui.util.BanglaUtil
import com.example.ui.viewmodels.DiaryViewModel
import com.example.ui.viewmodels.MainViewModel

fun getMoodLabel(rating: Int): String {
    return when (rating) {
        5 -> "শোকরগুজার 🤲"
        4 -> "আনন্দিত 😊"
        3 -> "স্বাভাবিক 😐"
        2 -> "চিন্তিত 😟"
        1 -> "বিষণ্ণ 😔"
        else -> "সাধারণ"
    }
}

@Composable
fun DiaryScreen(
    diaryViewModel: DiaryViewModel,
    mainViewModel: MainViewModel,
    onNavigateToEdit: (String) -> Unit,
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
    val prefs by mainViewModel.userPreferences.collectAsStateWithLifecycle()
    val searchQuery by diaryViewModel.searchQuery.collectAsStateWithLifecycle()
    val entries by diaryViewModel.searchResults.collectAsStateWithLifecycle()
    val useBangla = prefs.useBanglaNumerals

    var deleteTargetEntry by remember { mutableStateOf<DiaryEntry?>(null) }

    BackHandler(enabled = canNavigateBack) { onNavigateBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
    ) {
        SadiTopAppBar(
            title = "দৈনিক ডায়েরি",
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

        Box(modifier = Modifier.weight(1f)) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Search bar
                item {
                    Spacer(modifier = Modifier.height(2.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { diaryViewModel.setSearchQuery(it) },
                        placeholder = { Text("ডায়েরি খুঁজুন (শিরোনাম বা বিষয়বস্তু)...") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "খুঁজুন",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { diaryViewModel.setSearchQuery("") }) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "মুছুন"
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("diary_search_field"),
                        singleLine = true
                    )
                }

                if (entries.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Book,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(48.dp)
                                )
                                Text(
                                    text = if (searchQuery.isEmpty()) "কোনো ডায়েরি এন্ট্রি নেই" else "কোনো ফলাফল পাওয়া যায়নি",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "আপনার প্রতিদিনের ব্যক্তিগত নোট, অনুভূতি ও নেক আমলের হিসাব নিরাপদে সংরক্ষণ করতে নিচের বোতামে ট্যাপ করে নতুন ডায়েরি লিখুন।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(entries, key = { it.date }) { entry ->
                        val date = BanglaUtil.parseDate(entry.date)
                        val checklistItems = entry.checklistJson.split(",").filter { it.isNotBlank() }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigateToEdit(entry.date) }
                                .testTag("diary_item_${entry.date}"),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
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
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = BanglaUtil.formatBengaliDate(date, useBangla),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = entry.title.ifBlank { "শিরোনামহীন ডায়েরি" },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (entry.moodRating > 0) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant
                                            ) {
                                                Text(
                                                    text = getMoodLabel(entry.moodRating),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }

                                        IconButton(
                                            onClick = { deleteTargetEntry = entry },
                                            modifier = Modifier.testTag("delete_diary_btn_${entry.date}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "ডায়েরি মুছুন",
                                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }

                                if (entry.content.isNotBlank()) {
                                    Text(
                                        text = entry.content,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                        lineHeight = 20.sp
                                    )
                                }

                                if (checklistItems.isNotEmpty()) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(top = 2.dp)
                                    ) {
                                        checklistItems.take(3).forEach { item ->
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text(
                                                        text = item.trim(),
                                                        fontSize = 10.sp,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                }
                                            }
                                        }
                                        if (checklistItems.size > 3) {
                                            Text(
                                                text = "+${BanglaUtil.toBangla(checklistItems.size - 3, useBangla)}",
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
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

            // New Diary Entry FAB
            FloatingActionButton(
                onClick = { onNavigateToEdit(BanglaUtil.todayDateString()) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(24.dp)
                    .testTag("diary_new_entry_fab"),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "নতুন ডায়েরি লিখুন"
                )
            }
        }
    }

    deleteTargetEntry?.let { entry ->
        ConfirmDialog(
            title = "ডায়েরি মুছে ফেলবেন?",
            message = "আপনি কি '${entry.date}' তারিখের সংরক্ষিত ডায়েরিটি স্থায়ীভাবে মুছে ফেলতে চান?",
            confirmText = "মুছে ফেলুন",
            cancelText = "বাতিল",
            onConfirm = {
                diaryViewModel.deleteEntry(entry.date)
                deleteTargetEntry = null
            },
            onDismiss = { deleteTargetEntry = null }
        )
    }
}
