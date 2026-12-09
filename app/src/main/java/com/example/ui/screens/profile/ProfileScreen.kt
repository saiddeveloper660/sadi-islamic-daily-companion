package com.example.ui.screens.profile

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.saiddeveloper660.sadi.R
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.PaddingValues
import com.example.ui.components.EditUserProfileDialog
import com.example.ui.components.GlassCard
import com.example.ui.components.GlossyButton
import com.example.ui.components.GlossyTonalButton
import com.example.ui.components.GoldenMarkBadge
import com.example.ui.components.SadiBrandEmblem
import com.example.ui.components.SadiTopAppBar
import com.example.ui.components.UserProfileAvatar
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.SadiStrings
import com.example.ui.screens.settings.GoogleSignInAccountSection
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.theme.GoldBase
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldDark
import com.example.ui.theme.StatusMissedLight
import com.example.ui.theme.StatusPerformedLight
import com.example.ui.theme.StatusQadaLight
import com.example.ui.util.BanglaUtil
import com.example.ui.util.WorshipRatingCalculator
import com.example.ui.util.WorshipRatingSummary
import com.example.ui.viewmodels.AuthSessionViewModel
import com.example.ui.viewmodels.MainViewModel
import com.example.ui.viewmodels.ReportsViewModel
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

private const val DEVELOPER_NAME = "Abu Said"
private const val DEVELOPER_PHONE = "01581782822"
private const val DEVELOPER_EMAIL = "said675660@gmail.com"
private const val DEVELOPER_GITHUB_URL = "https://github.com/saiddeveloper660"

@Composable
fun ProfileScreen(
    mainViewModel: MainViewModel,
    authViewModel: AuthSessionViewModel,
    reportsViewModel: ReportsViewModel,
    onNavigateToDeveloperGift: () -> Unit,
    onNavigateToAccount: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    userPhotoUrl: String? = null,
    userDisplayName: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val prefs by mainViewModel.userPreferences.collectAsStateWithLifecycle()
    val dashboard by reportsViewModel.statsDashboard.collectAsStateWithLifecycle()
    val dhikrSessionsCount by reportsViewModel.dhikrSessionsCount.collectAsStateWithLifecycle()
    val diaryEntriesCount by reportsViewModel.diaryEntriesCount.collectAsStateWithLifecycle()
    val useBangla = prefs.useBanglaNumerals

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showRatingPreviewDialog by remember { mutableStateOf(false) }
    var isExportingPdf by remember { mutableStateOf(false) }

    val effectiveName = prefs.customProfileName.ifBlank { userDisplayName ?: strings.defaultUserName }
    val effectiveBio = prefs.customProfileBio.ifBlank { strings.defaultUserBio }
    val effectivePhoto = remember(prefs.customProfilePhotoPath, userPhotoUrl) {
        val localPath = prefs.customProfilePhotoPath
        if (localPath.isNotBlank() && File(localPath).exists()) {
            "file://$localPath"
        } else {
            userPhotoUrl
        }
    }

    val worshipRating = remember(dashboard, prefs, dhikrSessionsCount, diaryEntriesCount) {
        WorshipRatingCalculator.calculate(
            dashboard = dashboard,
            prefs = prefs,
            dhikrSessionsCount = dhikrSessionsCount,
            diaryEntriesCount = diaryEntriesCount
        )
    }

    val triggerShareProfile: () -> Unit = {
        val shareText = WorshipRatingCalculator.buildShareProfileText(
            userName = effectiveName,
            userBio = effectiveBio,
            rating = worshipRating,
            strings = strings,
            useBangla = useBangla
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${effectiveName} — ${strings.appInfoTitle}")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, strings.shareProfileBtn))
        }
    }

    val triggerExportPdf: () -> Unit = {
        if (!isExportingPdf) {
            isExportingPdf = true
            coroutineScope.launch {
                val result = WorshipRatingCalculator.exportProfileToPdf(
                    context = context,
                    userName = effectiveName,
                    userBio = effectiveBio,
                    rating = worshipRating,
                    strings = strings,
                    useBangla = useBangla
                )
                isExportingPdf = false
                result.onSuccess { pdfFile ->
                    Toast.makeText(context, strings.pdfExportSuccess, Toast.LENGTH_SHORT).show()
                    val sharePdfIntent = WorshipRatingCalculator.createPdfShareIntent(context, pdfFile)
                    runCatching {
                        context.startActivity(Intent.createChooser(sharePdfIntent, strings.exportPdfBtn))
                    }
                }.onFailure {
                    Toast.makeText(context, strings.pdfExportFailed, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        SadiTopAppBar(
            title = strings.profileSettingsTitle,
            onNotificationsClick = onNavigateToNotifications,
            onLockClick = if (prefs.isAppLockEnabled) { { mainViewModel.lock() } } else null
        )

        SettingsScreen(
            mainViewModel = mainViewModel,
            onNavigateBack = {},
            onNavigateToDeveloperGift = onNavigateToDeveloperGift,
            authViewModel = authViewModel,
            onNavigateToAccount = onNavigateToAccount,
            showTopBar = false,
            showAuthSectionInMainList = false,
            topExtraItems = {
                // 1. Worship & Practice Rating (with User Header inside) at the very top of Profile,
                //    followed immediately by Theme -> Dark Mode -> Language -> Location -> etc.
                item(key = "profile_worship_rating_card") {
                    Spacer(modifier = Modifier.height(4.dp))
                    ProfileWorshipRatingCard(
                        userName = effectiveName,
                        userBio = effectiveBio,
                        userPhoto = effectivePhoto,
                        onEditProfile = { showEditProfileDialog = true },
                        rating = worshipRating,
                        strings = strings,
                        useBangla = useBangla,
                        isExportingPdf = isExportingPdf,
                        onPreviewReport = { showRatingPreviewDialog = true },
                        onShareProfile = triggerShareProfile,
                        onExportPdf = triggerExportPdf
                    )
                }
            },
            bottomExtraItems = {
                // Bottom section 1: About the Developer
                item(key = "profile_developer_card") {
                    Text(
                        text = strings.developerSectionTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
                    )
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, GoldBase.copy(alpha = 0.38f), RoundedCornerShape(20.dp))
                            .testTag("profile_developer_card"),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .background(GoldContainer, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = GoldDark, modifier = Modifier.size(24.dp))
                                }
                                Column {
                                    Text(
                                        text = DEVELOPER_NAME,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = strings.developerRoleSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                            // Phone Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Text("${strings.contactPrefix}: $DEVELOPER_PHONE", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                }
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("Developer Phone", DEVELOPER_PHONE))
                                        Toast.makeText(context, "${strings.contactPrefix}: $DEVELOPER_PHONE", Toast.LENGTH_SHORT).show()
                                    }
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = strings.contactPrefix, modifier = Modifier.size(18.dp))
                                }
                            }

                            // Email Row
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text("${strings.emailPrefix}: $DEVELOPER_EMAIL", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }

                            // GitHub Profile & Support Actions
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GlossyTonalButton(
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(DEVELOPER_GITHUB_URL)).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        val opened = runCatching { context.startActivity(intent) }.isSuccess
                                        if (!opened) {
                                            Toast.makeText(context, "GitHub: $DEVELOPER_GITHUB_URL", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("profile_github_button")
                                ) {
                                    Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.githubProfileBtn, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }

                                GlossyButton(
                                    onClick = onNavigateToDeveloperGift,
                                    shape = RoundedCornerShape(12.dp),
                                    containerColor = GoldDark,
                                    contentColor = Color.White,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("profile_companion_button")
                                ) {
                                    Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.companionBtn, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }

                // Bottom section 2: App Info & Share with Friends Card
                item(key = "profile_app_share_card") {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_app_share_card"),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_sadi_launcher_art),
                                    contentDescription = strings.appInfoTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Column {
                                    Text(
                                        text = strings.appInfoTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = strings.appInfoSubtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                Text(
                                    text = strings.appInfoDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            GlossyButton(
                                onClick = {
                                    val shareText = "${strings.appInfoTitle}\n${strings.appInfoDesc}\n${strings.appInfoSubtitle}\nDeveloper: $DEVELOPER_NAME"
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, strings.appInfoTitle)
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(shareIntent, strings.shareAppBtn))
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_share_app_button")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.shareAppBtn, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }

                // Bottom section 3: Google Sign-In Account Card
                item(key = "settings_google_account") {
                    GoogleSignInAccountSection(
                        authViewModel = authViewModel,
                        useBangla = useBangla,
                        onNavigateToAccount = onNavigateToAccount
                    )
                }
            }
        )
    }

    if (showEditProfileDialog) {
        EditUserProfileDialog(
            initialName = effectiveName,
            initialBio = effectiveBio,
            initialPhotoSource = effectivePhoto,
            onDismiss = { showEditProfileDialog = false },
            onSave = { name, bio, photoPath ->
                mainViewModel.updateCustomProfile(name, bio, photoPath)
                showEditProfileDialog = false
            }
        )
    }

    if (showRatingPreviewDialog) {
        WorshipRatingPreviewDialog(
            userName = effectiveName,
            userBio = effectiveBio,
            userPhoto = effectivePhoto,
            rating = worshipRating,
            strings = strings,
            useBangla = useBangla,
            isExportingPdf = isExportingPdf,
            onShareProfile = {
                showRatingPreviewDialog = false
                triggerShareProfile()
            },
            onExportPdf = {
                showRatingPreviewDialog = false
                triggerExportPdf()
            },
            onDismiss = { showRatingPreviewDialog = false }
        )
    }
}

@Composable
private fun ProfileWorshipRatingCard(
    userName: String,
    userBio: String,
    userPhoto: String?,
    onEditProfile: () -> Unit,
    rating: WorshipRatingSummary,
    strings: SadiStrings,
    useBangla: Boolean,
    isExportingPdf: Boolean,
    onPreviewReport: () -> Unit,
    onShareProfile: () -> Unit,
    onExportPdf: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.3f
    val goldAccent = if (isDark) GoldBase else GoldDark
    val starsStr = String.format(Locale.US, "%.1f", rating.starsOutOfFive)
    val animatedProgress by animateFloatAsState(
        targetValue = (rating.scorePercent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 850),
        label = "worship_rating_progress"
    )
    val borderStroke = if (rating.hasGoldenMark) {
        BorderStroke(1.6.dp, GoldBase)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .border(borderStroke, RoundedCornerShape(20.dp))
            .testTag("profile_worship_rating_card"),
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 7.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Compact user header inside the top card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_user_header_card"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                UserProfileAvatar(
                    photoUrl = userPhoto,
                    displayName = userName,
                    size = 54.dp
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = userName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = userBio,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                GlossyTonalButton(
                    onClick = onEditProfile,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("profile_edit_info_button")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = strings.editLabel, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.editLabel, fontSize = 12.sp)
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            // Header row with title + Golden Mark badge if earned
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (rating.hasGoldenMark) Icons.Default.WorkspacePremium else Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = if (rating.hasGoldenMark) goldAccent else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = strings.worshipRatingTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (rating.hasGoldenMark) {
                    GoldenMarkBadge(
                        label = strings.goldenMarkBadge,
                        ratingText = starsStr,
                        modifier = Modifier.testTag("profile_golden_mark_badge")
                    )
                }
            }

            // Score circle + tier title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(72.dp)
                ) {
                    CircularProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier.fillMaxSize(),
                        strokeWidth = 6.dp,
                        color = if (rating.hasGoldenMark) GoldBase else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = starsStr,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = GoldBase,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = "${BanglaUtil.toBangla(rating.scorePercent, useBangla)}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = WorshipRatingCalculator.tierTitle(rating.tier, strings),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (rating.hasGoldenMark) goldAccent else MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${strings.ratingConsistencyLabel}: ${BanglaUtil.toBangla(rating.weeklyConsistencyPercent.roundToInt(), useBangla)}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Breakdown grid strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RatingMetricChip(
                    label = strings.ratingPerformedLabel,
                    value = BanglaUtil.toBangla(rating.performedOnTime, useBangla),
                    color = if (isDark) lerp(StatusPerformedLight, Color.White, 0.35f) else StatusPerformedLight,
                    modifier = Modifier.weight(1f)
                )
                RatingMetricChip(
                    label = strings.ratingMissedLabel,
                    value = BanglaUtil.toBangla(rating.remainingQaza, useBangla),
                    color = if (isDark) lerp(StatusMissedLight, Color.White, 0.35f) else StatusMissedLight,
                    modifier = Modifier.weight(1f)
                )
                RatingMetricChip(
                    label = strings.ratingQazaDoneLabel,
                    value = BanglaUtil.toBangla(rating.completedQaza, useBangla),
                    color = if (isDark) lerp(StatusQadaLight, Color.White, 0.35f) else StatusQadaLight,
                    modifier = Modifier.weight(1f)
                )
                RatingMetricChip(
                    label = strings.ratingDhikrAmalLabel,
                    value = BanglaUtil.toBangla(rating.dhikrSessionsCount + rating.todayPracticeCount, useBangla),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }

            // Gentle inspiring/motivating quote or commendation
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (rating.hasGoldenMark) {
                    if (isDark) GoldBase.copy(alpha = 0.18f) else GoldContainer.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = WorshipRatingCalculator.inspiringMessage(rating.tier, strings),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            // Preview, Share Profile & Export PDF action buttons
            GlossyTonalButton(
                onClick = onPreviewReport,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_preview_rating_button")
            ) {
                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = strings.previewRatingBtn,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlossyTonalButton(
                    onClick = onShareProfile,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_share_profile_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.shareProfileBtn,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                GlossyButton(
                    onClick = onExportPdf,
                    enabled = !isExportingPdf,
                    shape = RoundedCornerShape(12.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_export_pdf_button")
                ) {
                    if (isExportingPdf) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.exportPdfBtn,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun WorshipRatingPreviewDialog(
    userName: String,
    userBio: String,
    userPhoto: String?,
    rating: WorshipRatingSummary,
    strings: SadiStrings,
    useBangla: Boolean,
    isExportingPdf: Boolean,
    onShareProfile: () -> Unit,
    onExportPdf: () -> Unit,
    onDismiss: () -> Unit
) {
    val starsStr = String.format(Locale.US, "%.1f", rating.starsOutOfFive)
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = PDF Preview, 1 = Share Text Preview

    val shareTextExact = remember(userName, userBio, rating, strings, useBangla) {
        WorshipRatingCalculator.buildShareProfileText(
            userName = userName,
            userBio = userBio,
            rating = rating,
            strings = strings,
            useBangla = useBangla
        )
    }

    val tierTitleText = WorshipRatingCalculator.tierTitle(rating.tier, strings)
    val quoteText = WorshipRatingCalculator.inspiringMessage(rating.tier, strings)
    val statRows = listOf(
        "${strings.statRecorded}: ${BanglaUtil.toBangla(rating.totalRecorded, useBangla)}",
        "${strings.ratingPerformedLabel}: ${BanglaUtil.toBangla(rating.performedOnTime, useBangla)}",
        "${strings.ratingQazaDoneLabel}: ${BanglaUtil.toBangla(rating.completedQaza, useBangla)}",
        "${strings.ratingMissedLabel}: ${BanglaUtil.toBangla(rating.remainingQaza, useBangla)}",
        "${strings.ratingConsistencyLabel}: ${BanglaUtil.toBangla(rating.weeklyConsistencyPercent.roundToInt(), useBangla)}%",
        "${strings.ratingDhikrAmalLabel}: ${BanglaUtil.toBangla(rating.dhikrSessionsCount + rating.todayPracticeCount, useBangla)}"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("worship_rating_preview_dialog"),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = strings.previewDialogTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.previewDialogSubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = { Text(strings.previewPdfTab, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("preview_tab_pdf")
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = { Text(strings.previewShareTab, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("preview_tab_share")
                    )
                }

                if (selectedTab == 0) {
                    // Exact PDF Paper Sheet Replica matching WorshipRatingCalculator.exportProfileToPdf
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFBF9F5),
                        border = BorderStroke(1.dp, Color(0xFFD6CEBF)),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("preview_pdf_sheet")
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Emerald Header Banner (#064E3B)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF064E3B))
                                    .padding(horizontal = 14.dp, vertical = 14.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = "Sadi (সাদি) — Islamic Daily Companion",
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = strings.appInfoSubtitle,
                                        color = Color(0xFFA7F3D0),
                                        fontSize = 10.sp
                                    )
                                    Text(
                                        text = "Date: ${LocalDate.now()}  •  Developer: Abu Said",
                                        color = Color(0xFFA7F3D0),
                                        fontSize = 10.sp
                                    )
                                }
                            }
                            // Gold Accent Stripe (#C59B27)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .background(Color(0xFFC59B27))
                            )

                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // User Profile Box
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, Color(0xFFD6CEBF)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = userName,
                                                color = Color(0xFF042F24),
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (rating.hasGoldenMark) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = Color(0xFFFEF3C7)
                                                ) {
                                                    Text(
                                                        text = "★ ${strings.goldenMarkBadge}",
                                                        color = Color(0xFF946F12),
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (userBio.isNotBlank()) {
                                            Text(
                                                text = userBio,
                                                color = Color(0xFF334155),
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }

                                // Worship Rating Card
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, Color(0xFFD6CEBF)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = strings.worshipRatingTitle,
                                            color = Color(0xFF0D5C3A),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "$starsStr / 5.0 ★  (${BanglaUtil.toBangla(rating.scorePercent, useBangla)}%) — $tierTitleText",
                                            color = Color(0xFF042F24),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        statRows.chunked(2).forEach { pair ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = "• ${pair[0]}",
                                                    color = Color(0xFF334155),
                                                    fontSize = 10.5.sp,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (pair.size > 1) {
                                                    Text(
                                                        text = "• ${pair[1]}",
                                                        color = Color(0xFF334155),
                                                        fontSize = 10.5.sp,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                } else {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }

                                // Inspiring Islamic Message Box (#ECFDF5)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFECFDF5),
                                    border = BorderStroke(1.dp, Color(0xFFD6CEBF)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = quoteText,
                                        color = Color(0xFF334155),
                                        fontSize = 10.5.sp,
                                        lineHeight = 15.sp,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }

                                // About Sadi App Box
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, Color(0xFFD6CEBF)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = strings.appInfoTitle,
                                            color = Color(0xFF0D5C3A),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${strings.appInfoSubtitle}\n${strings.appInfoDesc}\nDeveloper: Abu Said | GitHub: github.com/saiddeveloper660",
                                            color = Color(0xFF334155),
                                            fontSize = 10.sp,
                                            lineHeight = 14.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Exact Share Text Preview matching WorshipRatingCalculator.buildShareProfileText
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("preview_share_text_card")
                    ) {
                        Text(
                            text = shareTextExact,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 18.sp,
                            modifier = Modifier
                                .padding(12.dp)
                                .testTag("preview_share_text_content")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = onShareProfile,
                    modifier = Modifier.testTag("profile_preview_share_button")
                ) {
                    Text(strings.shareProfileBtn)
                }
                Button(
                    onClick = onExportPdf,
                    enabled = !isExportingPdf,
                    modifier = Modifier.testTag("profile_preview_pdf_button")
                ) {
                    Text(strings.exportPdfBtn)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("profile_preview_close_button")
            ) {
                Text(strings.closeBtn)
            }
        }
    )
}

@Composable
private fun RatingMetricChip(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
