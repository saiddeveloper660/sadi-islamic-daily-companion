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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.SadiTopAppBar
import com.example.ui.util.BanglaUtil
import com.example.ui.viewmodels.DiaryViewModel
import com.example.ui.viewmodels.MainViewModel

val PresetChecklistOptions = listOf(
    "কুরআন তিলাওয়াত",
    "সকাল-সন্ধ্যার জিকির ও দোয়া",
    "দান / সদকা",
    "নফল রোজা",
    "পিতামাতার খেদমত",
    "তাহাজ্জুদ নামাজ",
    "দ্বীনি ইলম অর্জন"
)

@Composable
fun DiaryEditScreen(
    date: String,
    diaryViewModel: DiaryViewModel,
    mainViewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs by mainViewModel.userPreferences.collectAsStateWithLifecycle()
    val existingEntryFlow = remember(date) { diaryViewModel.getEntryForDate(date) }
    val existingEntry by existingEntryFlow.collectAsStateWithLifecycle()
    val useBangla = prefs.useBanglaNumerals

    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var moodRating by remember { mutableIntStateOf(0) }
    val selectedChecklist = remember { mutableStateListOf<String>() }
    var customChecklistInput by remember { mutableStateOf("") }
    var hasLoadedExisting by remember { mutableStateOf(false) }

    LaunchedEffect(existingEntry) {
        if (!hasLoadedExisting && existingEntry != null) {
            val entry = existingEntry!!
            title = entry.title
            content = entry.content
            moodRating = entry.moodRating
            selectedChecklist.clear()
            selectedChecklist.addAll(entry.checklistJson.split(",").filter { it.isNotBlank() })
            hasLoadedExisting = true
        }
    }

    val parsedDate = BanglaUtil.parseDate(date)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
    ) {
        SadiTopAppBar(
            title = "ডায়েরি লিখুন",
            canNavigateBack = true,
            onNavigateBack = onNavigateBack
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(2.dp))
                // Date banner
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "তারিখ",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = BanglaUtil.formatBengaliDate(parsedDate, useBangla),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Mood rating chips
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "আজকের দিনের অনুভূতি / মানসিক অবস্থা:",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            listOf(
                                Pair(5, "শোকরগুজার 🤲"),
                                Pair(4, "আনন্দিত 😊"),
                                Pair(3, "স্বাভাবিক 😐"),
                                Pair(2, "চিন্তিত 😟"),
                                Pair(1, "বিষণ্ণ 😔")
                            ).forEach { (score, label) ->
                                val isSelected = moodRating == score
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { moodRating = if (isSelected) 0 else score },
                                    label = { Text(label, fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    shape = RoundedCornerShape(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Title input
            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("ডায়েরির শিরোনাম") },
                    placeholder = { Text("যেমন: আজকের দিনের বিশেষ মুহূর্ত...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("diary_title_input"),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true
                )
            }

            // Routine / Islamic checklist
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "দৈনিক নেক আমল ও রুটিন চেকলিস্ট",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        PresetChecklistOptions.forEach { itemText ->
                            val isChecked = selectedChecklist.contains(itemText)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        if (isChecked) selectedChecklist.remove(itemText)
                                        else selectedChecklist.add(itemText)
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = {
                                        if (it) selectedChecklist.add(itemText)
                                        else selectedChecklist.remove(itemText)
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                                Text(
                                    text = itemText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // Custom checklist items added by user
                        selectedChecklist.filter { it !in PresetChecklistOptions }.forEach { customItem ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { selectedChecklist.remove(customItem) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = true,
                                    onCheckedChange = { selectedChecklist.remove(customItem) },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = MaterialTheme.colorScheme.secondary
                                    )
                                )
                                Text(
                                    text = customItem,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // Add custom checklist item row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customChecklistInput,
                                onValueChange = { customChecklistInput = it },
                                placeholder = { Text("অন্যান্য লক্ষ্য / আমল...") },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                singleLine = true
                            )
                            Button(
                                onClick = {
                                    if (customChecklistInput.isNotBlank()) {
                                        selectedChecklist.add(customChecklistInput.trim())
                                        customChecklistInput = ""
                                    }
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = "যোগ করুন")
                            }
                        }
                    }
                }
            }

            // Main Content input
            item {
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("দৈনিক আত্মবিশ্লেষণ ও ব্যক্তিগত নোট") },
                    placeholder = { Text("আজকের দিনের আত্মপর্যালোচনা, কৃতজ্ঞতা ও অনুভূতি এখানে লিখে রাখুন...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .testTag("diary_content_input"),
                    shape = RoundedCornerShape(14.dp),
                    maxLines = 15
                )
            }

            // Save button
            item {
                Button(
                    onClick = {
                        val checklistString = selectedChecklist.joinToString(",")
                        diaryViewModel.saveEntry(
                            date = date,
                            title = title,
                            content = content,
                            moodRating = moodRating,
                            checklistJson = checklistString
                        )
                        onNavigateBack()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("diary_save_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(imageVector = Icons.Default.Save, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "ডায়েরি সংরক্ষণ করুন",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(30.dp))
            }
        }
    }
}
