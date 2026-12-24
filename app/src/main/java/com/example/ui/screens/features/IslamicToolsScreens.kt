package com.example.ui.screens.features

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.content.IlmAmalContentData
import com.example.data.content.IslamicQuotesData
import com.example.data.content.ServicesAndToolsData
import com.example.ui.components.SadiTopAppBar
import com.example.ui.theme.GoldBase
import com.example.ui.theme.GoldDark
import com.example.ui.theme.NotoNaskhArabicFontFamily
import com.example.ui.theme.StatusPerformedLight
import com.example.ui.util.BanglaUtil
import com.example.ui.viewmodels.MainViewModel
import java.time.LocalDate
import java.util.Locale

@Composable
fun PracticeTrackerScreen(
    mainViewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    onOpenPrayers: () -> Unit,
    onOpenDiary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs by mainViewModel.userPreferences.collectAsStateWithLifecycle()
    val useBangla = prefs.useBanglaNumerals
    val todayIso = remember { LocalDate.now().toString() }
    val completedSet = if (prefs.practiceTrackerDate == todayIso) prefs.completedPracticeIds else emptySet()
    val itemsList = ServicesAndToolsData.dailyPracticeItems
    val completedCount = itemsList.count { it.id in completedSet }
    val progress = if (itemsList.isNotEmpty()) completedCount.toFloat() / itemsList.size else 0f

    BackHandler { onNavigateBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
    ) {
        SadiTopAppBar(
            title = "দৈনিক আমল ট্র্যাকার",
            canNavigateBack = true,
            onNavigateBack = onNavigateBack
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("আজকের সুন্নাহ ও নফল আমল", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${BanglaUtil.toBangla(completedCount, useBangla)} / ${BanglaUtil.toBangla(itemsList.size, useBangla)} টি সম্পন্ন",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                        )
                    }
                }
            }

            items(itemsList, key = { it.id }) { item ->
                val checked = item.id in completedSet
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { mainViewModel.togglePracticeItem(todayIso, item.id) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { mainViewModel.togglePracticeItem(todayIso, item.id) }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.titleBangla, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                            Text(item.subtitleBangla, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onOpenPrayers, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                        Text("ফরজ নামাজ", fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = onOpenDiary, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                        Text("দৈনিক ডায়েরি", fontSize = 12.sp)
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun ZakatCalculatorScreen(
    mainViewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs by mainViewModel.userPreferences.collectAsStateWithLifecycle()
    val useBangla = prefs.useBanglaNumerals

    var cashBank by remember { mutableStateOf("") }
    var goldValue by remember { mutableStateOf("") }
    var silverValue by remember { mutableStateOf("") }
    var businessAssets by remember { mutableStateOf("") }
    var debts by remember { mutableStateOf("") }
    var nisabThreshold by remember { mutableStateOf("95000") } // ~52.5 tola silver BDT estimate
    var familyMembers by remember { mutableStateOf("4") }
    var fitraPerPerson by remember { mutableStateOf("115") }

    val totalAssets = (cashBank.toDoubleOrNull() ?: 0.0) +
        (goldValue.toDoubleOrNull() ?: 0.0) +
        (silverValue.toDoubleOrNull() ?: 0.0) +
        (businessAssets.toDoubleOrNull() ?: 0.0)
    val totalDebts = debts.toDoubleOrNull() ?: 0.0
    val netZakatable = (totalAssets - totalDebts).coerceAtLeast(0.0)
    val nisab = (nisabThreshold.toDoubleOrNull() ?: 95000.0).coerceAtLeast(1.0)
    val isEligible = netZakatable >= nisab
    val zakatDue = if (isEligible) netZakatable * 0.025 else 0.0
    val totalFitra = (familyMembers.toIntOrNull() ?: 0).coerceAtLeast(0) *
        (fitraPerPerson.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)

    BackHandler { onNavigateBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
    ) {
        SadiTopAppBar(
            title = "যাকাত ও ফিতরা ক্যালকুলেটর",
            canNavigateBack = true,
            onNavigateBack = onNavigateBack
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("zakat_result_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Calculate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("প্রদেয় যাকাত (২.৫%)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "৳ ${BanglaUtil.toBangla(String.format(Locale.US, "%,.0f", zakatDue), useBangla)}",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (isEligible)
                                "নিসাব পূর্ণ হয়েছে • নিট যাকাতযোগ্য সম্পদ: ৳ ${BanglaUtil.toBangla(String.format(Locale.US, "%,.0f", netZakatable), useBangla)}"
                            else
                                "নিট সম্পদ নিসাব (৳ ${BanglaUtil.toBangla(String.format(Locale.US, "%,.0f", nisab), useBangla)})-এর কম।",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isEligible) StatusPerformedLight else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("সম্পদ ও ঋণের হিসাব (টাকায়)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        NumericMoneyField("নগদ টাকা ও ব্যাংক ব্যালেন্স", cashBank, { cashBank = it }, "zakat_cash_input")
                        NumericMoneyField("স্বর্ণের বর্তমান বাজারমূল্য", goldValue, { goldValue = it }, "zakat_gold_input")
                        NumericMoneyField("রুপার বর্তমান বাজারমূল্য", silverValue, { silverValue = it }, "zakat_silver_input")
                        NumericMoneyField("ব্যবসার পণ্য ও বিনিয়োগ", businessAssets, { businessAssets = it }, "zakat_business_input")
                        NumericMoneyField("তাৎক্ষণিক ঋণ ও দেনা (বাদ যাবে)", debts, { debts = it }, "zakat_debts_input")
                        NumericMoneyField("বর্তমান রুপার নিসাব মূল্য (৫২.৫ তোলা)", nisabThreshold, { nisabThreshold = it }, "zakat_nisab_input")
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("সদকাতুল ফিতরা হিসাব", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = GoldDark)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumericMoneyField("পরিবারের সদস্য", familyMembers, { familyMembers = it }, "fitra_members_input", Modifier.weight(1f))
                            NumericMoneyField("জনপ্রতি ফিতরা (৳)", fitraPerPerson, { fitraPerPerson = it }, "fitra_rate_input", Modifier.weight(1f))
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "মোট ফিতরা: ৳ ${BanglaUtil.toBangla(String.format(Locale.US, "%,.0f", totalFitra), useBangla)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(12.dp)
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
private fun NumericMoneyField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            onValueChange(input.filter { it.isDigit() || it == '.' })
        },
        label = { Text(label, fontSize = 12.sp) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
fun AsmaUlHusnaScreen(
    mainViewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs by mainViewModel.userPreferences.collectAsStateWithLifecycle()
    val useBangla = prefs.useBanglaNumerals
    var query by remember { mutableStateOf("") }

    val names = remember(query) {
        if (query.isBlank()) ServicesAndToolsData.asmaUlHusna99
        else ServicesAndToolsData.asmaUlHusna99.filter {
            it.banglaPronunciation.contains(query, ignoreCase = true) ||
                it.banglaMeaning.contains(query, ignoreCase = true) ||
                it.arabic.contains(query)
        }
    }

    BackHandler { onNavigateBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
    ) {
        SadiTopAppBar(
            title = "আসমাউল হুসনা (৯৯ নাম)",
            canNavigateBack = true,
            onNavigateBack = onNavigateBack
        )

        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text("নাম বা অর্থ খুঁজুন...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("asma_search_input")
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(names, key = { it.number }) { item ->
                val bKey = "asma:${item.number}"
                val saved = bKey in prefs.bookmarkedItemIds
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = BanglaUtil.toBangla(item.number, useBangla),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column {
                                Text(item.banglaPronunciation, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Text(item.banglaMeaning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = item.arabic,
                                fontFamily = NotoNaskhArabicFontFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            IconButton(onClick = { mainViewModel.toggleBookmark(bKey) }) {
                                Icon(if (saved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, contentDescription = "বুকমার্ক", tint = GoldDark)
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
fun IslamicNamesScreen(
    mainViewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs by mainViewModel.userPreferences.collectAsStateWithLifecycle()
    var genderFilter by remember { mutableStateOf("ALL") }
    var search by remember { mutableStateOf("") }

    val filtered = remember(genderFilter, search) {
        ServicesAndToolsData.islamicNames.filter { item ->
            val genderOk = genderFilter == "ALL" || item.gender == genderFilter
            val searchOk = search.isBlank() ||
                item.nameBangla.contains(search, ignoreCase = true) ||
                item.meaningBangla.contains(search, ignoreCase = true)
            genderOk && searchOk
        }
    }

    BackHandler { onNavigateBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
    ) {
        SadiTopAppBar(
            title = "ইসলামিক নাম (ছেলে ও মেয়ে)",
            canNavigateBack = true,
            onNavigateBack = onNavigateBack
        )

        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text("নাম বা অর্থ লিখুন...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL" to "সব নাম", "BOY" to "ছেলেদের নাম", "GIRL" to "মেয়েদের নাম").forEach { (key, label) ->
                    FilterChip(
                        selected = genderFilter == key,
                        onClick = { genderFilter = key },
                        label = { Text(label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("names_filter_${key.lowercase()}")
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered, key = { it.id }) { item ->
                val bKey = "name:${item.id}"
                val saved = bKey in prefs.bookmarkedItemIds
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(item.nameBangla, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (item.gender == "BOY") MaterialTheme.colorScheme.primaryContainer else GoldBase.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = if (item.gender == "BOY") "ছেলে" else "মেয়ে",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text("অর্থ: ${item.meaningBangla}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(item.nameArabic, fontFamily = NotoNaskhArabicFontFamily, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            IconButton(onClick = { mainViewModel.toggleBookmark(bKey) }) {
                                Icon(if (saved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, contentDescription = "সংরক্ষণ করুন", tint = GoldDark)
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
fun BookmarksScreen(
    mainViewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs by mainViewModel.userPreferences.collectAsStateWithLifecycle()
    val savedKeys = prefs.bookmarkedItemIds.toList().sorted()

    val resolvedItems = remember(savedKeys) {
        savedKeys.mapNotNull { key ->
            when {
                key.startsWith("quote:") -> {
                    val id = key.removePrefix("quote:")
                    IslamicQuotesData.notificationQuoteCards.find { it.id == id }?.let {
                        Triple(key, "${it.badgeBangla} • ${it.referenceBangla}", "${it.arabicText}\n${it.banglaText}")
                    }
                }
                key.startsWith("ayah:") -> {
                    val id = key.removePrefix("ayah:")
                    IlmAmalContentData.quranSurahs.flatMap { s ->
                        s.ayahs.map { a -> s to a }
                    }.find { it.second.id == id }?.let { (s, a) ->
                        Triple(key, "${s.nameBangla} • আয়াত ${a.ayahNumber}", "${a.arabic}\n${a.banglaMeaning}")
                    }
                }
                key.startsWith("hadith:") -> {
                    val id = key.removePrefix("hadith:")
                    IlmAmalContentData.hadiths.find { it.id == id }?.let {
                        Triple(key, "হাদিস • ${it.narratorAndSource}", "${it.arabic}\n${it.banglaTranslation}")
                    }
                }
                key.startsWith("dua:") -> {
                    val id = key.removePrefix("dua:")
                    IlmAmalContentData.duas.find { it.id == id }?.let {
                        Triple(key, "দোয়া • ${it.titleBangla}", "${it.arabic}\n${it.banglaMeaning}")
                    }
                }
                key.startsWith("asma:") -> {
                    val num = key.removePrefix("asma:").toIntOrNull()
                    ServicesAndToolsData.asmaUlHusna99.find { it.number == num }?.let {
                        Triple(key, "আসমাউল হুসনা #${it.number}", "${it.arabic} — ${it.banglaPronunciation} (${it.banglaMeaning})")
                    }
                }
                key.startsWith("name:") -> {
                    val id = key.removePrefix("name:")
                    ServicesAndToolsData.islamicNames.find { it.id == id }?.let {
                        Triple(key, "ইসলামিক নাম", "${it.nameBangla} (${it.nameArabic}) — ${it.meaningBangla}")
                    }
                }
                else -> null
            }
        }
    }

    BackHandler { onNavigateBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
    ) {
        SadiTopAppBar(
            title = "বুকমার্কস (সংরক্ষিত)",
            canNavigateBack = true,
            onNavigateBack = onNavigateBack
        )

        if (resolvedItems.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.BookmarkBorder, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                    Text("এখনও কোনো বুকমার্ক নেই", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("কুরআন, হাদিস, দোয়া বা নামের পাশে বুকমার্ক আইকনে ট্যাপ করে এখানে সংরক্ষণ করুন।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { Spacer(modifier = Modifier.height(4.dp)) }
                items(resolvedItems, key = { it.first }) { (key, title, body) ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text(body, style = MaterialTheme.typography.bodyMedium, lineHeight = 20.sp)
                            }
                            IconButton(onClick = { mainViewModel.toggleBookmark(key) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "সরান", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}
