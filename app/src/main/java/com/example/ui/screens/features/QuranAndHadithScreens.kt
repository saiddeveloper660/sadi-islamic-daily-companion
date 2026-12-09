package com.example.ui.screens.features

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.content.IlmAmalContentData
import com.example.data.content.ServicesAndToolsData
import com.example.ui.components.GlassCard
import com.example.ui.components.GlossyTonalButton
import com.example.ui.components.SadiTopAppBar
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.screens.home.SolarPositionArc
import com.example.ui.theme.GoldBase
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldDark
import com.example.ui.theme.NotoNaskhArabicFontFamily
import com.example.ui.theme.StatusPerformedLight
import com.example.ui.util.BanglaUtil
import com.example.ui.util.CalendarUtil
import com.example.ui.util.LocationHelper
import com.example.ui.util.PrayerTimeUtil
import com.example.ui.viewmodels.MainViewModel
import java.time.LocalDateTime

@Composable
fun QuranReaderScreen(
    mainViewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs by mainViewModel.userPreferences.collectAsStateWithLifecycle()
    val useBangla = prefs.useBanglaNumerals
    val surahs = IlmAmalContentData.quranSurahs
    var selectedSurahIdx by remember { mutableIntStateOf(0) }
    val activeSurah = surahs[selectedSurahIdx]

    BackHandler { onNavigateBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
    ) {
        SadiTopAppBar(
            title = "আল-কুরআন (সূরা ও আয়াত)",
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    surahs.forEachIndexed { idx, surah ->
                        FilterChip(
                            selected = idx == selectedSurahIdx,
                            onClick = { selectedSurahIdx = idx },
                            label = { Text(surah.nameBangla, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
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
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = activeSurah.nameArabic,
                            fontFamily = NotoNaskhArabicFontFamily,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${activeSurah.nameBangla} (${activeSurah.meaningBangla})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${activeSurah.revelationPlace} • মোট আয়াত: ${BanglaUtil.toBangla(activeSurah.totalAyahsCount, useBangla)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            items(activeSurah.ayahs, key = { it.id }) { ayah ->
                val bookmarkKey = "ayah:${ayah.id}"
                val isSaved = bookmarkKey in prefs.bookmarkedItemIds
                val isDark = MaterialTheme.colorScheme.background.luminance() < 0.3f
                val bookmarkColor = if (isDark) GoldBase else GoldDark
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = BanglaUtil.toBangla(ayah.ayahNumber, useBangla),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            IconButton(onClick = { mainViewModel.toggleBookmark(bookmarkKey) }) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    contentDescription = "আয়াত বুকমার্ক করুন",
                                    tint = bookmarkColor
                                )
                            }
                        }

                        Text(
                            text = ayah.arabic,
                            fontFamily = NotoNaskhArabicFontFamily,
                            fontSize = 22.sp,
                            lineHeight = 36.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.End,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "উচ্চারণ: ${ayah.pronunciation}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = ayah.banglaMeaning,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 20.sp
                        )
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
fun PrayerTimesDetailScreen(
    mainViewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    onOpenQibla: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.3f
    val goldAccent = if (isDark) GoldBase else GoldDark
    val prefs by mainViewModel.userPreferences.collectAsStateWithLifecycle()
    val isFetchingLocation by mainViewModel.isFetchingLocation.collectAsStateWithLifecycle()
    val useBangla = prefs.useBanglaNumerals
    var showCityPicker by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            mainViewModel.setAutoLocationEnabled(true, context) { ok ->
                Toast.makeText(
                    context,
                    if (ok) strings.locationUpdatedMsg else strings.locationUnavailableMsg,
                    Toast.LENGTH_SHORT
                ).show()
            }
        } else {
            mainViewModel.setAutoLocationEnabled(false, context)
            Toast.makeText(context, strings.locationPermissionNeededMsg, Toast.LENGTH_SHORT).show()
        }
    }

    val now = remember { LocalDateTime.now() }
    val schedule = remember(now, prefs.latitude, prefs.longitude, prefs.selectedCityName, prefs.useHanafiAsr, useBangla) {
        PrayerTimeUtil.computeSchedule(
            now = now,
            latitude = prefs.latitude,
            longitude = prefs.longitude,
            cityName = prefs.selectedCityName,
            useHanafiAsr = prefs.useHanafiAsr,
            useBanglaNumerals = useBangla
        )
    }

    BackHandler { onNavigateBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        SadiTopAppBar(
            title = "নামাজের সময়সূচি ও সূর্যোদয়",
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
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    tintColor = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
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
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = schedule.cityName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (prefs.autoLocationEnabled) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    ) {
                                        Text(
                                            text = strings.autoBadgeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        if (LocationHelper.hasLocationPermission(context)) {
                                            mainViewModel.setAutoLocationEnabled(true, context) { ok ->
                                                Toast.makeText(
                                                    context,
                                                    if (ok) strings.locationUpdatedMsg else strings.locationUnavailableMsg,
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        } else {
                                            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                        }
                                    },
                                    enabled = !isFetchingLocation
                                ) {
                                    if (isFetchingLocation) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Default.MyLocation, contentDescription = strings.refreshLocationBtn, tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                OutlinedButton(onClick = { showCityPicker = true }, shape = RoundedCornerShape(10.dp)) {
                                    Text(strings.chooseCityManuallyBtn, fontSize = 12.sp)
                                }
                            }
                        }

                        SolarPositionArc(
                            sunProgress = schedule.sunProgressFraction,
                            moonProgress = schedule.moonProgressFraction,
                            isDaytime = schedule.isDaytime,
                            sunriseText = PrayerTimeUtil.formatTime12Hour(schedule.sunrise, useBangla),
                            sunsetText = PrayerTimeUtil.formatTime12Hour(schedule.sunset, useBangla)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("সেহরির শেষ সময়", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(PrayerTimeUtil.formatTime12Hour(schedule.sehriEnd, useBangla), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("ইফতার (মাগরিব)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(PrayerTimeUtil.formatTime12Hour(schedule.iftarTime, useBangla), fontWeight = FontWeight.Bold, color = goldAccent)
                                }
                            }
                        }
                    }
                }
            }

            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("আসরের ওয়াক্ত (হানাফি মাযহাব)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text("শাফেয়ী/জুমহুর সময়ের জন্য বন্ধ করুন", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = prefs.useHanafiAsr,
                            onCheckedChange = { mainViewModel.setUseHanafiAsr(it) }
                        )
                    }
                }
            }

            items(schedule.slots, key = { it.prayerType.name }) { slot ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    tintColor = if (slot.isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f) else null,
                    borderColor = if (slot.isCurrent) MaterialTheme.colorScheme.primary else null,
                    shadowElevation = if (slot.isCurrent) 5.dp else 2.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = if (slot.isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text("${slot.labelBangla} (${slot.labelEnglish})", fontWeight = FontWeight.Bold)
                                    Text("ওয়াক্ত: ${slot.formattedStart} — ${slot.formattedEnd}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (slot.isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "${BanglaUtil.toBangla(slot.remainingPercent, useBangla)}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (slot.isCurrent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { (slot.remainingPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = if (slot.isCurrent) GoldBase else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        Text(
                            text = slot.remainingDurationText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (slot.isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            item {
                GlossyTonalButton(
                    onClick = onOpenQibla,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("কিবলা কম্পাস দেখুন", fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showCityPicker) {
        AlertDialog(
            onDismissRequest = { showCityPicker = false },
            title = { Text("শহর নির্বাচন করুন", fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(modifier = Modifier.height(320.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PrayerTimeUtil.cityPresets, key = { it.id }) { city ->
                        val selected = prefs.selectedCityName == city.nameBangla
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    mainViewModel.setAutoLocationEnabled(false, context)
                                    mainViewModel.updatePrayerLocation(city.nameBangla, city.latitude, city.longitude)
                                    showCityPicker = false
                                }
                        ) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(city.nameBangla, fontWeight = FontWeight.SemiBold)
                                if (selected) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCityPicker = false }) { Text("বন্ধ করুন") }
            }
        )
    }
}

@Composable
fun FeatureDetailScreen(
    featureKey: String,
    mainViewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs by mainViewModel.userPreferences.collectAsStateWithLifecycle()
    val useBangla = prefs.useBanglaNumerals

    val strings = LocalAppStrings.current
    var selectedDuaFilter by remember { mutableStateOf("ALL") }

    val screenTitle = when (featureKey) {
        "hadith" -> "সহিহ হাদিস সংকলন"
        "duas" -> strings.duasScreenTitle
        "books" -> "ইসলামিক বই ও পাঠাগার"
        "articles" -> "ইসলামিক প্রবন্ধ"
        "quran_learning" -> "কুরআন ও তাজবিদ শিক্ষা"
        "inquiries" -> "ধর্মীয় জিজ্ঞাসা ও মাসাআলা"
        "marriage" -> "বিবাহ ও পারিবারিক নির্দেশনা"
        "hajj" -> "হজ্ব ও ওমরাহ গাইড"
        "prayer_guide" -> "নামাজ শিক্ষা ও রাকাত"
        "important_dates" -> "গুরুত্বপূর্ণ ইসলামিক দিন"
        else -> "ইসলামিক জ্ঞান"
    }

    BackHandler { onNavigateBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
    ) {
        SadiTopAppBar(
            title = screenTitle,
            canNavigateBack = true,
            onNavigateBack = onNavigateBack
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Spacer(modifier = Modifier.height(4.dp)) }

            when (featureKey) {
                "hadith" -> {
                    items(IlmAmalContentData.hadiths, key = { it.id }) { h ->
                        val bKey = "hadith:${h.id}"
                        val saved = bKey in prefs.bookmarkedItemIds
                        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.3f
                        val bookmarkColor = if (isDark) GoldBase else GoldDark
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            shadowElevation = 2.dp
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                        Text(h.topic, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                    }
                                    IconButton(onClick = { mainViewModel.toggleBookmark(bKey) }) {
                                        Icon(if (saved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, contentDescription = "বুকমার্ক", tint = bookmarkColor)
                                    }
                                }
                                Text(h.arabic, fontFamily = NotoNaskhArabicFontFamily, fontSize = 18.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text(h.banglaTranslation, style = MaterialTheme.typography.bodyMedium, lineHeight = 21.sp)
                                Text(h.narratorAndSource, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                "duas" -> {
                    item(key = "duas_filter_row") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val filters = listOf(
                                Triple("ALL", strings.duasFilterAll, "duas_filter_all"),
                                Triple("DURUD", strings.duasFilterDurud, "duas_filter_durud"),
                                Triple("ISTIGHFAR", strings.duasFilterIstighfar, "duas_filter_istighfar"),
                                Triple("MASNUN", strings.duasFilterMasnun, "duas_filter_masnun")
                            )
                            filters.forEach { (key, label, tag) ->
                                FilterChip(
                                    selected = selectedDuaFilter == key,
                                    onClick = { selectedDuaFilter = key },
                                    label = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.testTag(tag)
                                )
                            }
                        }
                    }

                    val filteredDuas = IlmAmalContentData.duas.filter { item ->
                        when (selectedDuaFilter) {
                            "DURUD" -> item.category.contains("দরুদ")
                            "ISTIGHFAR" -> item.category.contains("ইস্তিগফার")
                            "MASNUN" -> !item.category.contains("দরুদ") && !item.category.contains("ইস্তিগফার")
                            else -> true
                        }
                    }

                    items(filteredDuas, key = { it.id }) { d ->
                        val bKey = "dua:${d.id}"
                        val saved = bKey in prefs.bookmarkedItemIds
                        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.3f
                        val bookmarkColor = if (isDark) GoldBase else GoldDark
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dua_card_${d.id}"),
                            shape = RoundedCornerShape(18.dp),
                            shadowElevation = 2.dp
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(d.titleBangla, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("${d.category} • ${d.reference}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = { mainViewModel.toggleBookmark(bKey) }) {
                                        Icon(if (saved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, contentDescription = "বুকমার্ক", tint = bookmarkColor)
                                    }
                                }
                                Text(d.arabic, fontFamily = NotoNaskhArabicFontFamily, fontSize = 20.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
                                Text("উচ্চারণ: ${d.pronunciationBangla}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                Text("অর্থ: ${d.banglaMeaning}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (d.fazilatBangla.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isDark) GoldBase.copy(alpha = 0.16f) else GoldContainer.copy(alpha = 0.45f),
                                        border = BorderStroke(0.8.dp, GoldBase.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = strings.duasFazilatLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isDark) GoldBase else GoldDark
                                            )
                                            Text(
                                                text = d.fazilatBangla,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                lineHeight = 18.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                "important_dates" -> {
                    val todayTriple = CalendarUtil.getTripleCalendarDate(hijriOffsetDays = prefs.hijriDayOffset, useBanglaNumerals = useBangla)
                    item {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            tintColor = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("আজকের হিজরি তারিখ", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                Text(todayTriple.hijriBanglaFormatted, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(todayTriple.hijriArabicFormatted, fontFamily = NotoNaskhArabicFontFamily, fontSize = 18.sp)
                            }
                        }
                    }
                    items(ServicesAndToolsData.importantIslamicDates, key = { it.id }) { imp ->
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            shadowElevation = 2.dp
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(imp.titleBangla, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                        Text(imp.hijriDateLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                    }
                                }
                                Text(imp.descriptionBangla, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                else -> {
                    val entries = when (featureKey) {
                        "books" -> IlmAmalContentData.books
                        "articles" -> IlmAmalContentData.articles
                        "quran_learning" -> IlmAmalContentData.quranLearningLessons
                        "inquiries" -> ServicesAndToolsData.inquiriesFaq
                        "marriage" -> ServicesAndToolsData.marriageGuide
                        "hajj" -> ServicesAndToolsData.hajjGuide
                        "prayer_guide" -> ServicesAndToolsData.prayerInstructionGuide
                        else -> IlmAmalContentData.articles
                    }
                    items(entries, key = { it.id }) { entry ->
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            shadowElevation = 2.dp
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(entry.titleBangla, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(entry.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                Text(entry.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                entry.bodyParagraphs.forEach { para ->
                                    Text(para, style = MaterialTheme.typography.bodyMedium, lineHeight = 21.sp)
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
