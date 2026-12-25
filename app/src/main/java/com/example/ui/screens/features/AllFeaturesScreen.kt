package com.example.ui.screens.features

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.HelpCenter
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.GlassCard
import com.example.ui.components.SadiTopAppBar
import com.example.ui.components.StylishIconBox
import com.example.ui.components.bounceOnPress
import com.example.ui.components.glassSurface
import com.example.ui.components.rememberEdgeLightSweepAngle
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.navigation.Screen
import com.example.ui.screens.home.BecomeCompanionBannerCard
import com.example.ui.theme.GoldDark
import com.example.ui.viewmodels.MainViewModel

private data class FeatureTile(
    val id: String,
    val title: String,
    val icon: ImageVector,
    val route: String,
    val accentColor: Color
)

@Composable
fun AllFeaturesScreen(
    mainViewModel: MainViewModel,
    onNavigateToRoute: (String) -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToDeveloperGift: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs by mainViewModel.userPreferences.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val sweepAngle = rememberEdgeLightSweepAngle()

    val primaryAccent = MaterialTheme.colorScheme.primary
    val secondaryAccent = MaterialTheme.colorScheme.secondary
    val emeraldAccent = Color(0xFF059669)
    val tealAccent = Color(0xFF0D9488)
    val indigoAccent = Color(0xFF4F46E5)
    val roseAccent = Color(0xFFDB2777)
    val skyAccent = Color(0xFF0284C7)

    val ilmAmalItems = listOf(
        FeatureTile("quran", strings.featQuran, Icons.Default.MenuBook, Screen.QuranReader.route, emeraldAccent),
        FeatureTile("hadith", strings.featHadith, Icons.Default.LibraryBooks, Screen.FeatureDetail.createRoute("hadith"), primaryAccent),
        FeatureTile("prayer_times", strings.featPrayerTimes, Icons.Default.Schedule, Screen.PrayerTimesDetail.route, skyAccent),
        FeatureTile("books", strings.featBooks, Icons.Default.Book, Screen.FeatureDetail.createRoute("books"), indigoAccent),
        FeatureTile("articles", strings.featArticles, Icons.Default.Newspaper, Screen.FeatureDetail.createRoute("articles"), tealAccent),
        FeatureTile("quran_learning", strings.featQuranLearning, Icons.Default.School, Screen.FeatureDetail.createRoute("quran_learning"), GoldDark),
        FeatureTile("duas", strings.featDuas, Icons.Default.VolunteerActivism, Screen.FeatureDetail.createRoute("duas"), roseAccent),
        FeatureTile("dhikr", strings.featDhikr, Icons.Default.EventNote, Screen.Tasbih.route, secondaryAccent)
    )

    val servicesItems = listOf(
        FeatureTile("practice_tracker", strings.featPracticeTracker, Icons.Default.Checklist, Screen.PracticeTracker.route, emeraldAccent),
        FeatureTile("inquiries", strings.featInquiries, Icons.Default.HelpCenter, Screen.FeatureDetail.createRoute("inquiries"), indigoAccent),
        FeatureTile("zakat", strings.featZakat, Icons.Default.Calculate, Screen.ZakatCalculator.route, GoldDark),
        FeatureTile("marriage", strings.featMarriage, Icons.Default.Favorite, Screen.FeatureDetail.createRoute("marriage"), roseAccent),
        FeatureTile("hajj", strings.featHajj, Icons.Default.FlightTakeoff, Screen.FeatureDetail.createRoute("hajj"), tealAccent)
    )

    val toolsItems = listOf(
        FeatureTile("tasbih", strings.featTasbih, Icons.Default.AutoAwesome, Screen.Tasbih.route, primaryAccent),
        FeatureTile("qibla", strings.featQibla, Icons.Default.Explore, Screen.Qibla.route, skyAccent),
        FeatureTile("prayer_instruction", strings.featPrayerGuide, Icons.Default.Mosque, Screen.FeatureDetail.createRoute("prayer_guide"), emeraldAccent),
        FeatureTile("asma_ul_husna", strings.featAsma, Icons.Default.Star, Screen.AsmaUlHusna.route, GoldDark),
        FeatureTile("islamic_names", strings.featIslamicNames, Icons.Default.Person, Screen.IslamicNames.route, indigoAccent),
        FeatureTile("important_dates", strings.featImportantDates, Icons.Default.DateRange, Screen.FeatureDetail.createRoute("important_dates"), tealAccent),
        FeatureTile("bookmarks", strings.featBookmarks, Icons.Default.Bookmark, Screen.Bookmarks.route, roseAccent)
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        SadiTopAppBar(
            title = strings.allFeaturesTitle,
            onNotificationsClick = onNavigateToNotifications,
            onLockClick = if (prefs.isAppLockEnabled) { { mainViewModel.lock() } } else null
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .testTag("all_features_lazy_list"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "cat_ilm_amal") {
                Spacer(modifier = Modifier.height(4.dp))
                FeatureCategoryCard(
                    title = strings.ilmAmalTitle,
                    subtitle = strings.ilmAmalSubtitle,
                    tiles = ilmAmalItems,
                    sweepAngleDeg = sweepAngle,
                    onTileClick = { onNavigateToRoute(it.route) }
                )
            }

            item(key = "cat_services") {
                FeatureCategoryCard(
                    title = strings.servicesTitle,
                    subtitle = strings.servicesSubtitle,
                    tiles = servicesItems,
                    sweepAngleDeg = sweepAngle,
                    onTileClick = { onNavigateToRoute(it.route) }
                )
            }

            item(key = "cat_tools") {
                FeatureCategoryCard(
                    title = strings.toolsTitle,
                    subtitle = strings.toolsSubtitle,
                    tiles = toolsItems,
                    sweepAngleDeg = sweepAngle,
                    onTileClick = { onNavigateToRoute(it.route) }
                )
            }

            item(key = "all_features_companion") {
                BecomeCompanionBannerCard(
                    onNavigateToDeveloperGift = onNavigateToDeveloperGift,
                    testTag = "all_features_companion_card"
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun FeatureCategoryCard(
    title: String,
    subtitle: String,
    tiles: List<FeatureTile>,
    sweepAngleDeg: Float,
    onTileClick: (FeatureTile) -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Responsive 4-column grid inside LazyColumn without nested scrollable conflict
            val rows = tiles.chunked(4)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { rowTiles ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowTiles.forEach { tile ->
                            FeatureGridTile(
                                tile = tile,
                                sweepAngleDeg = sweepAngleDeg,
                                onClick = { onTileClick(tile) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(4 - rowTiles.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureGridTile(
    tile: FeatureTile,
    sweepAngleDeg: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.3f
    val interactionSource = androidx.compose.runtime.remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .glassSurface(
                shape = RoundedCornerShape(18.dp),
                tintColor = lerp(scheme.surface, tile.accentColor, if (isDark) 0.15f else 0.07f),
                shadowElevation = 0.dp,
                borderWidth = 0.dp,
                borderColor = Color.Transparent,
                glassAlpha = if (isDark) 0.56f else 0.72f,
                cornerRadiusDp = 18.dp
            )
            .bounceOnPress(interactionSource = interactionSource, scaleDown = 0.95f)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
            .testTag("feature_tile_${tile.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            StylishIconBox(
                icon = tile.icon,
                contentDescription = tile.title,
                accentColor = tile.accentColor,
                sweepAngleDeg = sweepAngleDeg,
                boxSize = 44.dp,
                iconSize = 22.dp,
                cornerRadius = 14.dp
            )
            Text(
                text = tile.title,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 13.sp
            )
        }
    }
}
