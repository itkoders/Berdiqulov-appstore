package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.stringsFor
import com.example.data.local.DownloadTaskStatus
import com.example.di.AppContainer
import com.example.security.configureAppCheck
import com.example.ui.components.ItkodersBottomBar
import com.example.ui.navigation.Routes
import com.example.ui.screens.AboutStoreScreen
import com.example.ui.screens.AccountSettingsScreen
import com.example.ui.screens.AdminActivityLogsScreen
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AnalyticsDashboardScreen
import com.example.ui.screens.AnnouncementManagementScreen
import com.example.ui.screens.AppComparisonScreen
import com.example.ui.screens.AppDetailsScreen
import com.example.ui.screens.ApplicationModerationScreen
import com.example.ui.screens.BannerManagementScreen
import com.example.ui.screens.BetaManagementScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.CategoryAppsScreen
import com.example.ui.screens.CategoryManagementScreen
import com.example.ui.screens.CollectionsScreen
import com.example.ui.screens.DeveloperAnalyticsScreen
import com.example.ui.screens.DeveloperDashboardScreen
import com.example.ui.screens.DeveloperIdeStudioScreen
import com.example.ui.screens.DeveloperManagementScreen
import com.example.ui.screens.DeveloperPortfolioScreen
import com.example.ui.screens.DeveloperRegistrationScreen
import com.example.ui.screens.DownloadHistoryScreen
import com.example.ui.screens.DownloadManagerScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.FavoriteFoldersScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.GoogleLoginScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LanguageSelectionScreen
import com.example.ui.screens.NotificationSettingsScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PrivacySecuritySettingsScreen
import com.example.ui.screens.ReportsCenterScreen
import com.example.ui.screens.ReviewModerationScreen
import com.example.ui.screens.ScreenshotViewerScreen
import com.example.ui.screens.SearchResultsScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StoreUpdatesManagementScreen
import com.example.ui.screens.SubmissionHistoryScreen
import com.example.ui.screens.SubmitOrEditApplicationScreen
import com.example.ui.screens.SuperAdminDashboardScreen
import com.example.ui.screens.TariffManagementScreen
import com.example.ui.screens.ThemeSelectionScreen
import com.example.ui.screens.UpdateCenterScreen
import com.example.ui.screens.UserManagementScreen
import com.example.ui.screens.UserProfileScreen
import com.example.ui.theme.ItkodersTheme
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.AiAssistantViewModel
import com.example.ui.viewmodel.DeveloperViewModel
import com.example.ui.viewmodel.MarketplaceViewModel
import com.example.ui.viewmodel.SearchSortOption

class MainActivity : ComponentActivity() {
    private var pendingDeepLinkAppId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must run immediately after super.onCreate before any Firebase calls.
        configureAppCheck(this, intent)
        com.example.notifications.NotificationChannels.subscribeDefaultTopics(this)
        pendingDeepLinkAppId = extractDeepLinkAppId(intent)
        enableEdgeToEdge()

        val container = (application as ItkodersApp).container

        setContent {
            ItkodersStoreRoot(
                container = container,
                deepLinkAppId = pendingDeepLinkAppId,
                onDeepLinkConsumed = { pendingDeepLinkAppId = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingDeepLinkAppId = extractDeepLinkAppId(intent)
    }

    private fun extractDeepLinkAppId(intent: Intent?): String? {
        val extraId = intent?.getStringExtra("target_app_id")?.takeIf { it.isNotBlank() }
        if (extraId != null) return extraId
        val data = intent?.data ?: return null
        return when {
            data.scheme == "itkoders" && data.host == "app" -> data.lastPathSegment
            data.scheme == "https" && data.host == "itkoders.store" -> data.lastPathSegment
            else -> null
        }?.takeIf { it.isNotBlank() }
    }
}

@Composable
fun ItkodersStoreRoot(
    container: AppContainer,
    deepLinkAppId: String?,
    onDeepLinkConsumed: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    val credentialManager = remember { CredentialManager.create(context) }

    val marketplaceViewModel: MarketplaceViewModel = viewModel(
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MarketplaceViewModel(
                    appContext = context.applicationContext,
                    authRepository = container.authRepository,
                    catalogRepository = container.catalogRepository,
                    userDataRepository = container.userDataRepository,
                    downloadEngine = container.downloadEngine,
                    preferencesManager = container.preferencesManager
                ) as T
            }
        }
    )

    val aiViewModel: AiAssistantViewModel = viewModel(
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AiAssistantViewModel(container.aiAssistantRepository) as T
            }
        }
    )

    val currentUser by marketplaceViewModel.currentUser.collectAsStateWithLifecycle()
    val isSuperAdmin by marketplaceViewModel.isSuperAdmin.collectAsStateWithLifecycle()
    val prefs by marketplaceViewModel.preferences.collectAsStateWithLifecycle()

    val uid = currentUser?.uid.orEmpty()
    val developerViewModel: DeveloperViewModel = viewModel(
        key = "dev_vm_$uid",
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return DeveloperViewModel(container.developerRepository, uid) as T
            }
        }
    )

    val adminViewModel: AdminViewModel = viewModel(
        key = "admin_vm_${uid}_$isSuperAdmin",
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AdminViewModel(container.adminRepository, isSuperAdmin) as T
            }
        }
    )

    LaunchedEffect(Unit) {
        container.authRepository.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = {},
            onUnauthenticated = {}
        )
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarMessage by marketplaceViewModel.snackbarMessage.collectAsStateWithLifecycle()
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        marketplaceViewModel.clearSnackbar()
    }

    val apps by marketplaceViewModel.apps.collectAsStateWithLifecycle()
    val categories by marketplaceViewModel.categories.collectAsStateWithLifecycle()
    val banners by marketplaceViewModel.banners.collectAsStateWithLifecycle()
    val collections by marketplaceViewModel.collections.collectAsStateWithLifecycle()
    val downloads by marketplaceViewModel.downloads.collectAsStateWithLifecycle()
    val recentIds by marketplaceViewModel.recentlyViewedIds.collectAsStateWithLifecycle()
    val searchHistory by marketplaceViewModel.searchHistory.collectAsStateWithLifecycle()
    val searchFilters by marketplaceViewModel.searchFilters.collectAsStateWithLifecycle()
    val favorites by marketplaceViewModel.favorites.collectAsStateWithLifecycle()
    val notifications by marketplaceViewModel.notifications.collectAsStateWithLifecycle()
    val isOnline by marketplaceViewModel.isOnline.collectAsStateWithLifecycle()
    val isRefreshing by marketplaceViewModel.isRefreshing.collectAsStateWithLifecycle()
    val userProfile by marketplaceViewModel.userProfile.collectAsStateWithLifecycle()
    val latestStoreRelease by marketplaceViewModel.latestStoreRelease.collectAsStateWithLifecycle()
    var dismissedStorePromptVersion by remember { mutableStateOf(0L) }

    LaunchedEffect(deepLinkAppId, currentRoute) {
        if (!deepLinkAppId.isNullOrBlank() && currentRoute != null && currentRoute != Routes.SPLASH) {
            navController.navigate(Routes.appDetails(deepLinkAppId))
            onDeepLinkConsumed()
        }
    }

    val mainTabRoutes = setOf(
        Routes.HOME,
        Routes.CATEGORIES,
        Routes.SEARCH,
        Routes.DOWNLOADS,
        Routes.PROFILE
    )
    val activeDownloadCount = remember(downloads) {
        downloads.count {
            it.parsedStatus == DownloadTaskStatus.DOWNLOADING || it.parsedStatus == DownloadTaskStatus.QUEUED
        }
    }

    CompositionLocalProvider(LocalAppStrings provides stringsFor(prefs.language)) {
        ItkodersTheme(themeMode = prefs.themeMode) {
            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (currentRoute in mainTabRoutes) {
                        ItkodersBottomBar(
                            currentRoute = currentRoute,
                            activeDownloadCount = activeDownloadCount,
                            onNavigate = { target ->
                                navController.navigate(target) {
                                    popUpTo(Routes.HOME) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.SPLASH
                    ) {
                        // 1. Splash
                        composable(Routes.SPLASH) {
                            SplashScreen(
                                onboardingCompleted = prefs.onboardingCompleted,
                                onNavigateNext = { done ->
                                    val dest = if (done) Routes.HOME else Routes.ONBOARDING
                                    navController.navigate(dest) {
                                        popUpTo(Routes.SPLASH) { inclusive = true }
                                    }
                                }
                            )
                        }

                        // 2. Onboarding
                        composable(Routes.ONBOARDING) {
                            OnboardingScreen(
                                currentLanguage = prefs.language,
                                onSelectLanguage = { marketplaceViewModel.setLanguage(it) },
                                onFinish = {
                                    marketplaceViewModel.completeOnboarding()
                                    navController.navigate(Routes.HOME) {
                                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                                    }
                                }
                            )
                        }

                        // 3. Home Dashboard
                        composable(Routes.HOME) {
                            val recommended = remember(apps, recentIds, favorites, prefs.personalizedRecs) {
                                marketplaceViewModel.recommendedApps(apps, recentIds, favorites)
                            }
                            val updates = remember(apps, downloads) {
                                marketplaceViewModel.detectAvailableUpdates(apps, downloads)
                            }
                            val updateIds = remember(updates) { updates.map { it.app.id }.toSet() }
                            HomeScreen(
                                userName = userProfile?.displayName ?: currentUser?.displayName,
                                isOnline = isOnline,
                                isRefreshing = isRefreshing,
                                unreadNotificationCount = notifications.count { !it.read },
                                apps = apps,
                                categories = categories,
                                banners = banners,
                                collections = collections,
                                downloads = downloads,
                                recentlyViewedIds = recentIds,
                                recommendedApps = recommended,
                                updatesCount = updates.size,
                                availableUpdateIds = updateIds,
                                latestStoreRelease = latestStoreRelease,
                                language = prefs.language,
                                onRefresh = { marketplaceViewModel.refreshCatalog() },
                                onOpenSearch = { navController.navigate(Routes.SEARCH) },
                                onOpenAiAssistant = { navController.navigate(Routes.AI_ASSISTANT) },
                                onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                                onOpenUpdateCenter = { navController.navigate(Routes.UPDATE_CENTER) },
                                onOpenCompare = { navController.navigate(Routes.compareApps()) },
                                onOpenCollections = { navController.navigate(Routes.COLLECTIONS) },
                                onOpenIdeStudio = { navController.navigate(Routes.DEVELOPER_IDE_STUDIO) },
                                onUpdateStore = { rel -> marketplaceViewModel.startStoreSelfUpdate(rel) },
                                onOpenApp = { id -> navController.navigate(Routes.appDetails(id)) },
                                onOpenCategory = { catId -> navController.navigate(Routes.categoryApps(catId)) },
                                onOpenSectionResults = { q, sec ->
                                    when (sec) {
                                        "downloads" -> marketplaceViewModel.updateSearchFilters { it.copy(sortBy = SearchSortOption.DOWNLOADS) }
                                        "updated" -> marketplaceViewModel.updateSearchFilters { it.copy(sortBy = SearchSortOption.RECENT_UPDATES) }
                                        else -> marketplaceViewModel.updateSearchFilters { it.copy(sortBy = SearchSortOption.POPULARITY) }
                                    }
                                    navController.navigate(Routes.searchResults(q, sec))
                                },
                                onDownloadApp = { app -> marketplaceViewModel.startDownload(app) },
                                onOpenLogin = { navController.navigate(Routes.GOOGLE_LOGIN) }
                            )
                        }

                        // 4. Categories
                        composable(Routes.CATEGORIES) {
                            CategoriesScreen(
                                categories = categories,
                                apps = apps,
                                language = prefs.language,
                                onSelectCategory = { catId -> navController.navigate(Routes.categoryApps(catId)) }
                            )
                        }

                        // 4b. Category Apps
                        composable(
                            route = Routes.CATEGORY_APPS,
                            arguments = listOf(navArgument("categoryId") { type = NavType.StringType })
                        ) { entry ->
                            val catId = entry.arguments?.getString("categoryId").orEmpty()
                            val category = categories.firstOrNull { it.id == catId }
                            val catApps = remember(apps, catId) { apps.filter { it.categoryId == catId } }
                            CategoryAppsScreen(
                                category = category,
                                apps = catApps,
                                downloads = downloads,
                                language = prefs.language,
                                onBack = { navController.popBackStack() },
                                onOpenApp = { id -> navController.navigate(Routes.appDetails(id)) },
                                onDownloadApp = { app -> marketplaceViewModel.startDownload(app) }
                            )
                        }

                        // 5. Search
                        composable(Routes.SEARCH) {
                            SearchScreen(
                                filters = searchFilters,
                                apps = apps,
                                categories = categories,
                                searchHistory = searchHistory,
                                language = prefs.language,
                                onQueryChange = { q -> marketplaceViewModel.updateSearchFilters { it.copy(query = q) } },
                                onCommitSearch = { q ->
                                    marketplaceViewModel.commitSearchQuery(q)
                                    navController.navigate(Routes.searchResults(q, ""))
                                },
                                onDeleteHistory = { marketplaceViewModel.deleteSearchHistoryItem(it) },
                                onClearHistory = { marketplaceViewModel.clearSearchHistory() },
                                onOpenApp = { id -> navController.navigate(Routes.appDetails(id)) },
                                onOpenAiAssistant = { navController.navigate(Routes.AI_ASSISTANT) }
                            )
                        }

                        // 6. Search Results
                        composable(
                            route = Routes.SEARCH_RESULTS,
                            arguments = listOf(
                                navArgument("query") { defaultValue = "" },
                                navArgument("section") { defaultValue = "" }
                            )
                        ) { entry ->
                            val section = entry.arguments?.getString("section").orEmpty()
                            val filtered = remember(apps, searchFilters, section) {
                                val base = when (section) {
                                    "featured" -> apps.filter { it.featured }.ifEmpty { apps }
                                    "editor" -> apps.filter { it.editorChoice }.ifEmpty { apps }
                                    "top100" -> apps.sortedByDescending { it.trendingScore }.take(100)
                                    else -> apps
                                }
                                marketplaceViewModel.filterApps(base, searchFilters)
                            }
                            SearchResultsScreen(
                                filters = searchFilters,
                                results = filtered,
                                downloads = downloads,
                                onUpdateFilters = { marketplaceViewModel.updateSearchFilters(it) },
                                onBack = { navController.popBackStack() },
                                onOpenApp = { id -> navController.navigate(Routes.appDetails(id)) },
                                onDownloadApp = { app -> marketplaceViewModel.startDownload(app) }
                            )
                        }

                        // 7. App Details
                        composable(
                            route = Routes.APP_DETAILS,
                            arguments = listOf(navArgument("appId") { type = NavType.StringType })
                        ) { entry ->
                            val appId = entry.arguments?.getString("appId").orEmpty()
                            AppDetailsScreen(
                                appId = appId,
                                viewModel = marketplaceViewModel,
                                onBack = { navController.popBackStack() },
                                onOpenDeveloper = { devId -> navController.navigate(Routes.developerPortfolio(devId)) },
                                onOpenScreenshot = { id, idx -> navController.navigate(Routes.screenshotViewer(id, idx)) },
                                onOpenApp = { id -> navController.navigate(Routes.appDetails(id)) },
                                onCompareWith = { id -> navController.navigate(Routes.compareApps(leftId = id)) },
                                onRequireSignIn = { navController.navigate(Routes.GOOGLE_LOGIN) }
                            )
                        }

                        // 8. Screenshot Viewer
                        composable(
                            route = Routes.SCREENSHOT_VIEWER,
                            arguments = listOf(
                                navArgument("appId") { type = NavType.StringType },
                                navArgument("initialIndex") { type = NavType.IntType }
                            )
                        ) { entry ->
                            ScreenshotViewerScreen(
                                appId = entry.arguments?.getString("appId").orEmpty(),
                                initialIndex = entry.arguments?.getInt("initialIndex") ?: 0,
                                viewModel = marketplaceViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // 9. App Comparison
                        composable(
                            route = Routes.COMPARE_APPS,
                            arguments = listOf(
                                navArgument("leftId") { defaultValue = "" },
                                navArgument("rightId") { defaultValue = "" }
                            )
                        ) { entry ->
                            AppComparisonScreen(
                                initialLeftId = entry.arguments?.getString("leftId").orEmpty(),
                                initialRightId = entry.arguments?.getString("rightId").orEmpty(),
                                viewModel = marketplaceViewModel,
                                onBack = { navController.popBackStack() },
                                onOpenApp = { id -> navController.navigate(Routes.appDetails(id)) }
                            )
                        }

                        // 10-13: Downloads & Updates
                        composable(Routes.DOWNLOADS) {
                            DownloadsScreen(
                                viewModel = marketplaceViewModel,
                                onOpenDownloadManager = { navController.navigate(Routes.DOWNLOAD_MANAGER) },
                                onOpenDownloadHistory = { navController.navigate(Routes.DOWNLOAD_HISTORY) },
                                onOpenUpdateCenter = { navController.navigate(Routes.UPDATE_CENTER) },
                                onOpenApp = { id -> navController.navigate(Routes.appDetails(id)) }
                            )
                        }
                        composable(Routes.DOWNLOAD_MANAGER) {
                            DownloadManagerScreen(
                                viewModel = marketplaceViewModel,
                                onBack = { navController.popBackStack() },
                                onOpenApp = { id -> navController.navigate(Routes.appDetails(id)) }
                            )
                        }
                        composable(Routes.DOWNLOAD_HISTORY) {
                            DownloadHistoryScreen(
                                viewModel = marketplaceViewModel,
                                onBack = { navController.popBackStack() },
                                onOpenApp = { id -> navController.navigate(Routes.appDetails(id)) }
                            )
                        }
                        composable(Routes.UPDATE_CENTER) {
                            UpdateCenterScreen(
                                viewModel = marketplaceViewModel,
                                onBack = { navController.popBackStack() },
                                onOpenApp = { id -> navController.navigate(Routes.appDetails(id)) }
                            )
                        }

                        // 14-17: Favorites, Collections, Notifications
                        composable(Routes.FAVORITES) {
                            FavoritesScreen(
                                viewModel = marketplaceViewModel,
                                onBack = { navController.popBackStack() },
                                onOpenFolders = { navController.navigate(Routes.FAVORITE_FOLDERS) },
                                onOpenApp = { id -> navController.navigate(Routes.appDetails(id)) },
                                onRequireSignIn = { navController.navigate(Routes.GOOGLE_LOGIN) }
                            )
                        }
                        composable(Routes.FAVORITE_FOLDERS) {
                            FavoriteFoldersScreen(
                                viewModel = marketplaceViewModel,
                                onBack = { navController.popBackStack() },
                                onOpenApp = { id -> navController.navigate(Routes.appDetails(id)) }
                            )
                        }
                        composable(Routes.COLLECTIONS) {
                            CollectionsScreen(
                                viewModel = marketplaceViewModel,
                                onBack = { navController.popBackStack() },
                                onOpenApp = { id -> navController.navigate(Routes.appDetails(id)) }
                            )
                        }
                        composable(Routes.NOTIFICATIONS) {
                            NotificationsScreen(
                                viewModel = marketplaceViewModel,
                                onBack = { navController.popBackStack() },
                                onOpenApp = { id -> navController.navigate(Routes.appDetails(id)) }
                            )
                        }

                        // 18-20: Profile & Auth
                        composable(Routes.PROFILE) {
                            UserProfileScreen(
                                viewModel = marketplaceViewModel,
                                authRepository = container.authRepository,
                                onSignIn = { navController.navigate(Routes.GOOGLE_LOGIN) },
                                onOpenAccountSettings = { navController.navigate(Routes.ACCOUNT_SETTINGS) },
                                onOpenFavorites = { navController.navigate(Routes.FAVORITES) },
                                onOpenCollections = { navController.navigate(Routes.COLLECTIONS) },
                                onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                                onOpenAiAssistant = { navController.navigate(Routes.AI_ASSISTANT) },
                                onOpenDeveloperCenter = { navController.navigate(Routes.DEVELOPER_DASHBOARD) },
                                onOpenSuperAdmin = { navController.navigate(Routes.ADMIN_DASHBOARD) },
                                onOpenLanguage = { navController.navigate(Routes.LANGUAGE_SELECTION) },
                                onOpenTheme = { navController.navigate(Routes.THEME_SELECTION) },
                                onOpenNotificationSettings = { navController.navigate(Routes.NOTIFICATION_SETTINGS) },
                                onOpenPrivacySecurity = { navController.navigate(Routes.PRIVACY_SECURITY) },
                                onOpenAbout = { navController.navigate(Routes.ABOUT_STORE) }
                            )
                        }
                        composable(Routes.GOOGLE_LOGIN) {
                            GoogleLoginScreen(
                                authRepository = container.authRepository,
                                onSuccess = { navController.popBackStack() },
                                onContinueAsGuest = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.ACCOUNT_SETTINGS) {
                            AccountSettingsScreen(
                                viewModel = marketplaceViewModel,
                                authRepository = container.authRepository,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // 21-28: Developer Center
                        composable(Routes.DEVELOPER_REGISTER) {
                            DeveloperRegistrationScreen(
                                developerViewModel = developerViewModel,
                                onBack = { navController.popBackStack() },
                                onRegistered = {
                                    navController.navigate(Routes.DEVELOPER_DASHBOARD) {
                                        popUpTo(Routes.DEVELOPER_REGISTER) { inclusive = true }
                                    }
                                }
                            )
                        }
                        composable(Routes.DEVELOPER_DASHBOARD) {
                            DeveloperDashboardScreen(
                                developerViewModel = developerViewModel,
                                marketplaceViewModel = marketplaceViewModel,
                                onBack = { navController.popBackStack() },
                                onRegisterDeveloper = { navController.navigate(Routes.DEVELOPER_REGISTER) },
                                onSubmitApp = { navController.navigate(Routes.SUBMIT_APP) },
                                onEditApp = { id -> navController.navigate(Routes.editApp(id)) },
                                onOpenHistory = { navController.navigate(Routes.SUBMISSION_HISTORY) },
                                onOpenAnalytics = { navController.navigate(Routes.DEVELOPER_ANALYTICS) },
                                onOpenBeta = { navController.navigate(Routes.BETA_MANAGEMENT) },
                                onOpenIdeStudio = { navController.navigate(Routes.DEVELOPER_IDE_STUDIO) }
                            )
                        }
                        composable(Routes.DEVELOPER_IDE_STUDIO) {
                            DeveloperIdeStudioScreen(
                                marketplaceViewModel = marketplaceViewModel,
                                onBack = { navController.popBackStack() },
                                onOpenApp = { id -> navController.navigate(Routes.appDetails(id)) }
                            )
                        }
                        composable(Routes.SUBMIT_APP) {
                            SubmitOrEditApplicationScreen(
                                existingAppId = null,
                                developerViewModel = developerViewModel,
                                marketplaceViewModel = marketplaceViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(
                            route = Routes.EDIT_APP,
                            arguments = listOf(navArgument("appId") { type = NavType.StringType })
                        ) { entry ->
                            SubmitOrEditApplicationScreen(
                                existingAppId = entry.arguments?.getString("appId"),
                                developerViewModel = developerViewModel,
                                marketplaceViewModel = marketplaceViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.SUBMISSION_HISTORY) {
                            SubmissionHistoryScreen(
                                developerViewModel = developerViewModel,
                                onBack = { navController.popBackStack() },
                                onEditApp = { id -> navController.navigate(Routes.editApp(id)) }
                            )
                        }
                        composable(
                            route = Routes.DEVELOPER_PORTFOLIO,
                            arguments = listOf(navArgument("developerId") { type = NavType.StringType })
                        ) { entry ->
                            DeveloperPortfolioScreen(
                                developerId = entry.arguments?.getString("developerId").orEmpty(),
                                marketplaceViewModel = marketplaceViewModel,
                                onBack = { navController.popBackStack() },
                                onOpenApp = { id -> navController.navigate(Routes.appDetails(id)) }
                            )
                        }
                        composable(Routes.DEVELOPER_ANALYTICS) {
                            DeveloperAnalyticsScreen(
                                developerViewModel = developerViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.BETA_MANAGEMENT) {
                            BetaManagementScreen(
                                developerViewModel = developerViewModel,
                                onBack = { navController.popBackStack() },
                                onEditApp = { id -> navController.navigate(Routes.editApp(id)) }
                            )
                        }

                        // 29-41: Super Admin Panel
                        composable(Routes.ADMIN_DASHBOARD) {
                            SuperAdminDashboardScreen(
                                adminViewModel = adminViewModel,
                                onBack = { navController.popBackStack() },
                                onNavigate = { navController.navigate(it) }
                            )
                        }
                        composable(Routes.ADMIN_MODERATION) {
                            ApplicationModerationScreen(adminViewModel, onBack = { navController.popBackStack() })
                        }
                        composable(Routes.ADMIN_USERS) {
                            UserManagementScreen(adminViewModel, onBack = { navController.popBackStack() })
                        }
                        composable(Routes.ADMIN_DEVELOPERS) {
                            DeveloperManagementScreen(adminViewModel, onBack = { navController.popBackStack() })
                        }
                        composable(Routes.ADMIN_TARIFFS) {
                            TariffManagementScreen(adminViewModel, onBack = { navController.popBackStack() })
                        }
                        composable(Routes.ADMIN_STORE_UPDATES) {
                            StoreUpdatesManagementScreen(
                                adminViewModel = adminViewModel,
                                marketplaceViewModel = marketplaceViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.ADMIN_CATEGORIES) {
                            CategoryManagementScreen(adminViewModel, marketplaceViewModel, onBack = { navController.popBackStack() })
                        }
                        composable(Routes.ADMIN_BANNERS) {
                            BannerManagementScreen(adminViewModel, marketplaceViewModel, onBack = { navController.popBackStack() })
                        }
                        composable(Routes.ADMIN_REVIEWS) {
                            ReviewModerationScreen(adminViewModel, onBack = { navController.popBackStack() })
                        }
                        composable(Routes.ADMIN_REPORTS) {
                            ReportsCenterScreen(adminViewModel, onBack = { navController.popBackStack() })
                        }
                        composable(Routes.ADMIN_ANALYTICS) {
                            AnalyticsDashboardScreen(adminViewModel, onBack = { navController.popBackStack() })
                        }
                        composable(Routes.ADMIN_LOGS) {
                            AdminActivityLogsScreen(adminViewModel, onBack = { navController.popBackStack() })
                        }
                        composable(Routes.ADMIN_ANNOUNCEMENTS) {
                            AnnouncementManagementScreen(adminViewModel, onBack = { navController.popBackStack() })
                        }

                        // 40-45: AI & Settings
                        composable(Routes.AI_ASSISTANT) {
                            AiAssistantScreen(
                                aiViewModel = aiViewModel,
                                marketplaceViewModel = marketplaceViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.LANGUAGE_SELECTION) {
                            LanguageSelectionScreen(marketplaceViewModel, onBack = { navController.popBackStack() })
                        }
                        composable(Routes.THEME_SELECTION) {
                            ThemeSelectionScreen(marketplaceViewModel, onBack = { navController.popBackStack() })
                        }
                        composable(Routes.NOTIFICATION_SETTINGS) {
                            NotificationSettingsScreen(marketplaceViewModel, onBack = { navController.popBackStack() })
                        }
                        composable(Routes.ABOUT_STORE) {
                            AboutStoreScreen(onBack = { navController.popBackStack() })
                        }
                        composable(Routes.PRIVACY_SECURITY) {
                            PrivacySecuritySettingsScreen(marketplaceViewModel, onBack = { navController.popBackStack() })
                        }
                    }

                    val rel = latestStoreRelease
                    if (
                        currentRoute == Routes.HOME &&
                        rel != null &&
                        rel.active &&
                        rel.versionCode > BuildConfig.VERSION_CODE &&
                        dismissedStorePromptVersion < rel.versionCode
                    ) {
                        AlertDialog(
                            onDismissRequest = {
                                if (!rel.mandatory) dismissedStorePromptVersion = rel.versionCode
                            },
                            title = { Text("Yangi versiya chiqdi: v${rel.versionName}") },
                            text = {
                                Column {
                                    Text(
                                        "ITKODERS APP STORE uchun yangi versiya tayyor (${BuildConfig.VERSION_NAME} -> ${rel.versionName}).",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    if (rel.changelog.isNotBlank()) {
                                        Text(
                                            rel.changelog,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        dismissedStorePromptVersion = rel.versionCode
                                        marketplaceViewModel.startStoreSelfUpdate(rel)
                                    }
                                ) { Text("Yangilash") }
                            },
                            dismissButton = {
                                if (!rel.mandatory) {
                                    TextButton(onClick = { dismissedStorePromptVersion = rel.versionCode }) {
                                        Text("Keyinroq")
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
