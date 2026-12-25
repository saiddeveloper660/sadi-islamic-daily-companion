package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.auth.UserProfileRepository
import com.example.data.repository.PrayerHistoryFilter
import com.example.ui.components.SadiAmbientGlassBackdrop
import com.example.ui.components.SadiBottomNav
import com.example.ui.components.SadiLaunchSplashOverlay
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.SadiStrings
import com.example.ui.navigation.BottomNavItems
import com.example.ui.navigation.Screen
import com.example.ui.screens.account.AccountScreen
import com.example.ui.screens.diary.DiaryEditScreen
import com.example.ui.screens.diary.DiaryScreen
import com.example.ui.screens.features.AllFeaturesScreen
import com.example.ui.screens.features.AsmaUlHusnaScreen
import com.example.ui.screens.features.BookmarksScreen
import com.example.ui.screens.features.FeatureDetailScreen
import com.example.ui.screens.features.IslamicNamesScreen
import com.example.ui.screens.features.PracticeTrackerScreen
import com.example.ui.screens.features.PrayerTimesDetailScreen
import com.example.ui.screens.features.QuranReaderScreen
import com.example.ui.screens.features.ZakatCalculatorScreen
import com.example.ui.screens.gift.DeveloperGiftScreen
import com.example.ui.screens.history.HistoryTabScreen
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.lock.LockScreen
import com.example.ui.screens.notifications.NotificationsFeedScreen
import com.example.ui.screens.prayers.PrayersScreen
import com.example.ui.screens.profile.ProfileScreen
import com.example.ui.screens.qada.QadaLedgerScreen
import com.example.ui.screens.qibla.QiblaScreen
import com.example.ui.screens.reports.ReportsScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.stats.PrayerHistoryDetailScreen
import com.example.ui.screens.stats.PrayerStatsDashboardScreen
import com.example.ui.screens.tasbih.TasbihScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodels.AuthSessionViewModel
import com.example.ui.viewmodels.DiaryViewModel
import com.example.ui.viewmodels.MainViewModel
import com.example.ui.viewmodels.PrayerViewModel
import com.example.ui.viewmodels.QadaViewModel
import com.example.ui.viewmodels.ReportsViewModel
import com.example.ui.viewmodels.TasbihViewModel
import com.example.ui.viewmodels.UserProfileViewModel
import com.google.firebase.firestore.FirebaseFirestore
import com.saiddeveloper660.sadi.R
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private data class RootShellConfig(
    val appLanguage: String = "bn",
    val appTheme: String = "EMERALD_CLASSIC",
    val darkModeOption: String = "SYSTEM",
    val isAppLockEnabled: Boolean = false
)

class MainActivity : FragmentActivity() {
    private var lastBackgroundTimestamp: Long = 0L
    private var mainViewModelInstance: MainViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val mainViewModel: MainViewModel = viewModel()
            mainViewModelInstance = mainViewModel
            val isLocked by mainViewModel.isLocked.collectAsStateWithLifecycle()
            val shellConfigFlow = remember(mainViewModel) {
                mainViewModel.userPreferences
                    .map {
                        RootShellConfig(
                            appLanguage = it.appLanguage,
                            appTheme = it.appTheme,
                            darkModeOption = it.darkModeOption,
                            isAppLockEnabled = it.isAppLockEnabled
                        )
                    }
                    .distinctUntilChanged()
            }
            val shellConfig by shellConfigFlow.collectAsStateWithLifecycle(initialValue = RootShellConfig())

            val currentLang = AppLanguage.fromCode(shellConfig.appLanguage)
            val appStrings = SadiStrings.forLanguage(shellConfig.appLanguage)
            val layoutDirection = if (currentLang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

            MyApplicationTheme(
                themeName = shellConfig.appTheme,
                darkModeOption = shellConfig.darkModeOption
            ) {
                CompositionLocalProvider(
                    LocalAppStrings provides appStrings,
                    LocalLayoutDirection provides layoutDirection
                ) {
                    // Protect sensitive records and diary in recent apps switcher when app lock is active
                    LaunchedEffect(isLocked, shellConfig.isAppLockEnabled) {
                        try {
                            if (shellConfig.isAppLockEnabled) {
                                window.setFlags(
                                    WindowManager.LayoutParams.FLAG_SECURE,
                                    WindowManager.LayoutParams.FLAG_SECURE
                                )
                            } else {
                                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                            }
                        } catch (_: Exception) {}
                    }

                    SadiApp(mainViewModel = mainViewModel)
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        lastBackgroundTimestamp = System.currentTimeMillis()
    }

    override fun onResume() {
        super.onResume()
        if (mainViewModelInstance?.isSafPickerActive?.value == true) {
            mainViewModelInstance?.setSafPickerActive(false)
            return
        }
        if (lastBackgroundTimestamp > 0L) {
            val elapsed = System.currentTimeMillis() - lastBackgroundTimestamp
            mainViewModelInstance?.checkBackgroundTimeout(elapsed)
        }
    }
}

@Composable
fun SadiApp(mainViewModel: MainViewModel) {
    val isLocked by mainViewModel.isLocked.collectAsStateWithLifecycle()

    if (isLocked) {
        LockScreen(mainViewModel = mainViewModel)
    } else {
        val context = LocalContext.current
        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route

        val prayerViewModel: PrayerViewModel = viewModel()
        val qadaViewModel: QadaViewModel = viewModel()
        val tasbihViewModel: TasbihViewModel = viewModel()
        val diaryViewModel: DiaryViewModel = viewModel()
        val reportsViewModel: ReportsViewModel = viewModel()
        val authViewModel: AuthSessionViewModel = viewModel()

        val sessionState by authViewModel.sessionState.collectAsStateWithLifecycle()
        val autoLocationFlow = remember(mainViewModel) {
            mainViewModel.userPreferences
                .map { it.autoLocationEnabled }
                .distinctUntilChanged()
        }
        val autoLocationEnabled by autoLocationFlow.collectAsStateWithLifecycle(initialValue = false)
        val signedInUser = sessionState.currentUser

        LaunchedEffect(Unit) {
            authViewModel.tryStartupAutoSignIn(context)
        }

        LaunchedEffect(autoLocationEnabled) {
            if (autoLocationEnabled) {
                mainViewModel.syncAutoLocationIfPermitted(context)
            }
        }

        if (signedInUser != null) {
            val uid = signedInUser.uid
            key(uid) {
                val profileViewModel: UserProfileViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId)
                            UserProfileViewModel(
                                repository = UserProfileRepository(db),
                                currentUserId = uid
                            )
                        }
                    }
                )
                LaunchedEffect(uid) {
                    profileViewModel.syncProfileIfNeeded(signedInUser)
                }
            }
        }

        val isSignedIn = signedInUser != null
        val userPhotoUrl = signedInUser?.photoUrl?.toString()
        val userDisplayName = signedInUser?.displayName

        val showBottomBar = BottomNavItems.any { it.route == currentRoute }

        SadiAmbientGlassBackdrop {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onBackground,
                    bottomBar = {
                        if (showBottomBar) {
                            SadiBottomNav(
                                currentRoute = currentRoute,
                                onNavigateToRoute = { route ->
                                    navController.navigate(route) {
                                        popUpTo(Screen.Home.route) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = Screen.Home.route,
                        modifier = Modifier.padding(innerPadding),
                enterTransition = {
                    fadeIn(animationSpec = tween(160)) + slideIntoContainer(
                        AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(190, easing = FastOutSlowInEasing)
                    )
                },
                exitTransition = {
                    fadeOut(animationSpec = tween(140))
                },
                popEnterTransition = {
                    fadeIn(animationSpec = tween(160)) + slideIntoContainer(
                        AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(190, easing = FastOutSlowInEasing)
                    )
                },
                popExitTransition = {
                    fadeOut(animationSpec = tween(140))
                }
            ) {
                composable(Screen.Home.route) {
                    HomeScreen(
                        mainViewModel = mainViewModel,
                        prayerViewModel = prayerViewModel,
                        qadaViewModel = qadaViewModel,
                        tasbihViewModel = tasbihViewModel,
                        reportsViewModel = reportsViewModel,
                        onNavigateToPrayers = { navController.navigate(Screen.Prayers.route) },
                        onNavigateToQada = { navController.navigate(Screen.QadaLedger.route) },
                        onNavigateToTasbih = { navController.navigate(Screen.Tasbih.route) },
                        onNavigateToDiary = { navController.navigate(Screen.Diary.route) },
                        onNavigateToStatsDashboard = { navController.navigate(Screen.PrayerStatsDashboard.route) },
                        onNavigateToQibla = { navController.navigate(Screen.Qibla.route) },
                        onNavigateToPrayerTimes = { navController.navigate(Screen.PrayerTimesDetail.route) },
                        onNavigateToNotifications = { navController.navigate(Screen.NotificationsFeed.route) },
                        onNavigateToAllFeatures = {
                            navController.navigate(Screen.AllFeatures.route) {
                                popUpTo(Screen.Home.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onNavigateToZakat = { navController.navigate(Screen.ZakatCalculator.route) },
                        onNavigateToQuran = { navController.navigate(Screen.QuranReader.route) },
                        onNavigateToDeveloperGift = { navController.navigate(Screen.DeveloperGift.route) },
                        onNavigateToProfile = {
                            navController.navigate(Screen.Profile.route) {
                                popUpTo(Screen.Home.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        userPhotoUrl = userPhotoUrl,
                        userDisplayName = userDisplayName
                    )
                }

                composable(Screen.Prayers.route) {
                    PrayersScreen(
                        prayerViewModel = prayerViewModel,
                        mainViewModel = mainViewModel,
                        onNavigateToNotifications = { navController.navigate(Screen.NotificationsFeed.route) },
                        onNavigateToAccount = { navController.navigate(Screen.Account.route) },
                        isSignedIn = isSignedIn,
                        userPhotoUrl = userPhotoUrl,
                        userDisplayName = userDisplayName
                    )
                }

                composable(Screen.AllFeatures.route) {
                    AllFeaturesScreen(
                        mainViewModel = mainViewModel,
                        onNavigateToRoute = { route -> navController.navigate(route) },
                        onNavigateToNotifications = { navController.navigate(Screen.NotificationsFeed.route) },
                        onNavigateToDeveloperGift = { navController.navigate(Screen.DeveloperGift.route) }
                    )
                }

                composable(Screen.History.route) {
                    HistoryTabScreen(
                        reportsViewModel = reportsViewModel,
                        mainViewModel = mainViewModel,
                        onNavigateToStatsDashboard = { navController.navigate(Screen.PrayerStatsDashboard.route) },
                        onNavigateToQadaLedger = { navController.navigate(Screen.QadaLedger.route) },
                        onNavigateToReports = { navController.navigate(Screen.Reports.route) },
                        onNavigateToNotifications = { navController.navigate(Screen.NotificationsFeed.route) }
                    )
                }

                composable(Screen.Profile.route) {
                    ProfileScreen(
                        mainViewModel = mainViewModel,
                        authViewModel = authViewModel,
                        reportsViewModel = reportsViewModel,
                        onNavigateToDeveloperGift = { navController.navigate(Screen.DeveloperGift.route) },
                        onNavigateToAccount = { navController.navigate(Screen.Account.route) },
                        onNavigateToNotifications = { navController.navigate(Screen.NotificationsFeed.route) },
                        userPhotoUrl = userPhotoUrl,
                        userDisplayName = userDisplayName
                    )
                }

                composable(Screen.Tasbih.route) {
                    TasbihScreen(
                        tasbihViewModel = tasbihViewModel,
                        mainViewModel = mainViewModel,
                        onNavigateToNotifications = { navController.navigate(Screen.NotificationsFeed.route) },
                        canNavigateBack = true,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToAccount = { navController.navigate(Screen.Account.route) },
                        isSignedIn = isSignedIn,
                        userPhotoUrl = userPhotoUrl,
                        userDisplayName = userDisplayName
                    )
                }

                composable(Screen.Diary.route) {
                    DiaryScreen(
                        diaryViewModel = diaryViewModel,
                        mainViewModel = mainViewModel,
                        onNavigateToEdit = { date ->
                            navController.navigate(Screen.DiaryEdit.createRoute(date))
                        },
                        onNavigateToNotifications = { navController.navigate(Screen.NotificationsFeed.route) },
                        canNavigateBack = true,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToAccount = { navController.navigate(Screen.Account.route) },
                        isSignedIn = isSignedIn,
                        userPhotoUrl = userPhotoUrl,
                        userDisplayName = userDisplayName
                    )
                }

                composable(Screen.Reports.route) {
                    ReportsScreen(
                        reportsViewModel = reportsViewModel,
                        mainViewModel = mainViewModel,
                        onNavigateToStatsDashboard = { navController.navigate(Screen.PrayerStatsDashboard.route) },
                        onNavigateToNotifications = { navController.navigate(Screen.NotificationsFeed.route) },
                        canNavigateBack = true,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToAccount = { navController.navigate(Screen.Account.route) },
                        isSignedIn = isSignedIn,
                        userPhotoUrl = userPhotoUrl,
                        userDisplayName = userDisplayName
                    )
                }

                composable(Screen.Qibla.route) {
                    QiblaScreen(
                        mainViewModel = mainViewModel,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable(Screen.NotificationsFeed.route) {
                    NotificationsFeedScreen(
                        mainViewModel = mainViewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToProfileSettings = {
                            navController.navigate(Screen.Profile.route) {
                                popUpTo(Screen.Home.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }

                composable(Screen.PrayerTimesDetail.route) {
                    PrayerTimesDetailScreen(
                        mainViewModel = mainViewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onOpenQibla = { navController.navigate(Screen.Qibla.route) }
                    )
                }

                composable(Screen.QuranReader.route) {
                    QuranReaderScreen(
                        mainViewModel = mainViewModel,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable(Screen.PracticeTracker.route) {
                    PracticeTrackerScreen(
                        mainViewModel = mainViewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onOpenPrayers = { navController.navigate(Screen.Prayers.route) },
                        onOpenDiary = { navController.navigate(Screen.Diary.route) }
                    )
                }

                composable(Screen.ZakatCalculator.route) {
                    ZakatCalculatorScreen(
                        mainViewModel = mainViewModel,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable(Screen.AsmaUlHusna.route) {
                    AsmaUlHusnaScreen(
                        mainViewModel = mainViewModel,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable(Screen.IslamicNames.route) {
                    IslamicNamesScreen(
                        mainViewModel = mainViewModel,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable(Screen.Bookmarks.route) {
                    BookmarksScreen(
                        mainViewModel = mainViewModel,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = Screen.FeatureDetail.route,
                    arguments = listOf(navArgument("featureKey") { type = NavType.StringType })
                ) { backStackEntry ->
                    val featureKey = backStackEntry.arguments?.getString("featureKey") ?: "hadith"
                    FeatureDetailScreen(
                        featureKey = featureKey,
                        mainViewModel = mainViewModel,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable(Screen.PrayerStatsDashboard.route) {
                    PrayerStatsDashboardScreen(
                        reportsViewModel = reportsViewModel,
                        mainViewModel = mainViewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onOpenDetailedHistory = { filter ->
                            navController.navigate(Screen.PrayerHistoryDetail.createRoute(filter.name))
                        }
                    )
                }

                composable(
                    route = Screen.PrayerHistoryDetail.route,
                    arguments = listOf(navArgument("filter") { type = NavType.StringType })
                ) { backStackEntry ->
                    val filterStr = backStackEntry.arguments?.getString("filter")
                    val initialFilter = PrayerHistoryFilter.fromName(filterStr)
                    PrayerHistoryDetailScreen(
                        initialFilter = initialFilter,
                        reportsViewModel = reportsViewModel,
                        mainViewModel = mainViewModel,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable(Screen.Settings.route) {
                    SettingsScreen(
                        mainViewModel = mainViewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToDeveloperGift = { navController.navigate(Screen.DeveloperGift.route) },
                        authViewModel = authViewModel,
                        onNavigateToAccount = { navController.navigate(Screen.Account.route) }
                    )
                }

                composable(Screen.Account.route) {
                    AccountScreen(
                        authViewModel = authViewModel,
                        mainViewModel = mainViewModel,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable(Screen.DeveloperGift.route) {
                    DeveloperGiftScreen(
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable(Screen.QadaLedger.route) {
                    QadaLedgerScreen(
                        qadaViewModel = qadaViewModel,
                        mainViewModel = mainViewModel,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = Screen.DiaryEdit.route,
                    arguments = listOf(navArgument("date") { type = NavType.StringType })
                ) { backStackEntry ->
                    val date = backStackEntry.arguments?.getString("date") ?: ""
                    DiaryEditScreen(
                        date = date,
                        diaryViewModel = diaryViewModel,
                        mainViewModel = mainViewModel,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
        }

                SadiLaunchSplashOverlay()
                }
            }
        }
    }
}
