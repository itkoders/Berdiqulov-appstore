package com.example.ui.viewmodel

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.i18n.AppLanguage
import com.example.data.local.DownloadTaskEntity
import com.example.data.local.DownloadTaskStatus
import com.example.data.local.LocalAppPreferences
import com.example.data.local.PreferencesManager
import com.example.data.repository.AuthRepository
import com.example.data.repository.CatalogRepository
import com.example.data.repository.UserDataRepository
import com.example.domain.model.AnnouncementItem
import com.example.domain.model.AppCollection
import com.example.domain.model.AppReview
import com.example.domain.model.AppStatus
import com.example.domain.model.AppVersionRecord
import com.example.domain.model.DeveloperProfile
import com.example.domain.model.FavoriteEntry
import com.example.domain.model.FavoriteFolder
import com.example.domain.model.MarketplaceApp
import com.example.domain.model.MarketplaceBanner
import com.example.domain.model.MarketplaceCategory
import com.example.domain.model.MarketplaceNotification
import com.example.domain.model.SecurityStatus
import com.example.domain.model.StoreReleaseInfo
import com.example.domain.model.TariffPlan
import com.example.domain.model.UserProfile
import com.example.downloads.ApkDownloadEngine
import com.example.security.ApkVerifier
import com.example.security.InstalledPackageState
import com.example.ui.theme.AppThemeMode
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SearchSortOption { POPULARITY, DOWNLOADS, RECENT_UPDATES, ALPHABETICAL }

data class SearchFilters(
    val query: String = "",
    val categoryId: String = "",
    val minRating: Double = 0.0,
    val maxSizeMb: Int = 500,
    val minSdk: Int = 21,
    val sortBy: SearchSortOption = SearchSortOption.POPULARITY
)

data class AppUpdateItem(
    val app: MarketplaceApp,
    val installedState: InstalledPackageState,
    val currentVersionName: String = installedState.versionName,
    val currentVersionCode: Long = installedState.versionCode
)

class MarketplaceViewModel(
    private val appContext: Context,
    private val authRepository: AuthRepository,
    private val catalogRepository: CatalogRepository,
    private val userDataRepository: UserDataRepository,
    private val downloadEngine: ApkDownloadEngine,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    val preferences: StateFlow<LocalAppPreferences> = preferencesManager.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), LocalAppPreferences())

    val currentUser: StateFlow<FirebaseUser?> = authRepository.authStateFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), authRepository.currentUser())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val userProfile: StateFlow<UserProfile?> = currentUser
        .flatMapLatest { user ->
            if (user == null) flowOf(null)
            else authRepository.observeUserProfile(user.uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val isSuperAdmin: StateFlow<Boolean> = combine(currentUser, userProfile) { user, profile ->
        authRepository.isSuperAdminUser(user, profile)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    private val remoteApps = catalogRepository.observeApprovedApps()
    private val cachedApps = catalogRepository.observeCachedApps()

    val apps: StateFlow<List<MarketplaceApp>> = combine(remoteApps, cachedApps) { remote, cached ->
        val merged = (remote + cached).distinctBy { it.id.ifBlank { it.packageName } }
        merged.sortedByDescending { it.trendingScore }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val categories: StateFlow<List<MarketplaceCategory>> =
        combine(catalogRepository.observeCategories(), catalogRepository.observeCachedCategories()) { remote, cached ->
            remote.ifEmpty { cached }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val banners: StateFlow<List<MarketplaceBanner>> = catalogRepository.observeBanners()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val collections: StateFlow<List<AppCollection>> = catalogRepository.observeCollections()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val announcements: StateFlow<List<AnnouncementItem>> = catalogRepository.observeAnnouncements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val verifiedDevelopers: StateFlow<List<DeveloperProfile>> = catalogRepository.observeVerifiedDevelopers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val tariffPlans: StateFlow<List<TariffPlan>> = catalogRepository.observeTariffPlans()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val latestStoreRelease: StateFlow<StoreReleaseInfo?> = catalogRepository.observeLatestStoreRelease()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val downloads: StateFlow<List<DownloadTaskEntity>> = downloadEngine.observeAllDownloads()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val recentlyViewedIds: StateFlow<List<String>> = catalogRepository.observeRecentlyViewedIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val searchHistory: StateFlow<List<String>> = catalogRepository.observeLocalSearchHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val favorites: StateFlow<List<FavoriteEntry>> = currentUser
        .flatMapLatest { user ->
            if (user == null) flowOf(emptyList())
            else userDataRepository.observeFavorites(user.uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val favoriteFolders: StateFlow<List<FavoriteFolder>> = currentUser
        .flatMapLatest { user ->
            if (user == null) flowOf(emptyList())
            else userDataRepository.observeFavoriteFolders(user.uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val notifications: StateFlow<List<MarketplaceNotification>> = currentUser
        .flatMapLatest { user ->
            if (user == null) flowOf(emptyList())
            else userDataRepository.observeNotifications(user.uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _searchFilters = MutableStateFlow(SearchFilters())
    val searchFilters: StateFlow<SearchFilters> = _searchFilters.asStateFlow()

    private val _isOnline = MutableStateFlow(checkOnline())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            catalogRepository.ensureLocalCacheWarm()
        }
    }

    fun refreshCatalog() {
        viewModelScope.launch {
            _isRefreshing.value = true
            _isOnline.value = checkOnline()
            catalogRepository.ensureLocalCacheWarm()
            _isRefreshing.value = false
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    private fun checkOnline(): Boolean {
        return try {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            true
        }
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch {
            preferencesManager.setLanguage(lang)
            currentUser.value?.uid?.let { uid ->
                authRepository.updateUserProfilePreferences(uid, language = lang.code)
            }
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            preferencesManager.setThemeMode(mode)
            currentUser.value?.uid?.let { uid ->
                authRepository.updateUserProfilePreferences(uid, themeMode = mode.wire)
            }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            preferencesManager.setOnboardingCompleted(true)
        }
    }

    fun updatePrivacyAndNotificationPrefs(
        personalizedRecs: Boolean,
        wifiOnly: Boolean,
        notifyUpdates: Boolean,
        notifyNewApps: Boolean,
        notifySecurity: Boolean,
        accessibleLargeText: Boolean
    ) {
        viewModelScope.launch {
            preferencesManager.updatePrivacyAndNotifications(
                personalizedRecs = personalizedRecs,
                wifiOnly = wifiOnly,
                notifyUpdates = notifyUpdates,
                notifyNewApps = notifyNewApps,
                notifySecurity = notifySecurity,
                accessibleLargeText = accessibleLargeText
            )
            currentUser.value?.uid?.let { uid ->
                authRepository.updateUserProfilePreferences(uid, notificationsEnabled = notifyUpdates || notifySecurity)
            }
            _snackbarMessage.value = "Sozlamalar saqlandi"
        }
    }

    fun updateSearchFilters(transform: (SearchFilters) -> SearchFilters) {
        _searchFilters.value = transform(_searchFilters.value)
    }

    fun commitSearchQuery(query: String) {
        updateSearchFilters { it.copy(query = query) }
        viewModelScope.launch {
            catalogRepository.saveSearchQuery(query)
        }
    }

    fun deleteSearchHistoryItem(query: String) {
        viewModelScope.launch { catalogRepository.deleteSearchQuery(query) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { catalogRepository.clearSearchHistory() }
    }

    fun filterApps(allApps: List<MarketplaceApp>, filters: SearchFilters): List<MarketplaceApp> {
        val q = filters.query.trim().lowercase()
        return allApps.filter { app ->
            val matchesQuery = q.isEmpty() ||
                app.title.lowercase().contains(q) ||
                app.developerName.lowercase().contains(q) ||
                app.categoryName.lowercase().contains(q) ||
                app.shortDescription.lowercase().contains(q) ||
                app.description.lowercase().contains(q) ||
                app.packageName.lowercase().contains(q) ||
                app.tags.any { it.lowercase().contains(q) }
            val matchesCategory = filters.categoryId.isBlank() || app.categoryId == filters.categoryId
            val matchesRating = app.ratingAvg >= filters.minRating
            val sizeMb = app.fileSizeBytes / 1_048_576.0
            val matchesSize = sizeMb <= filters.maxSizeMb
            val matchesSdk = app.minSdk <= 36 && filters.minSdk <= 36
            matchesQuery && matchesCategory && matchesRating && matchesSize && matchesSdk
        }.let { filtered ->
            when (filters.sortBy) {
                SearchSortOption.POPULARITY -> filtered.sortedByDescending { it.trendingScore }
                SearchSortOption.DOWNLOADS -> filtered.sortedByDescending { it.downloadCount }
                SearchSortOption.RECENT_UPDATES -> filtered.sortedByDescending { it.versionCode }
                SearchSortOption.ALPHABETICAL -> filtered.sortedBy { it.title.lowercase() }
            }
        }
    }

    fun recommendedApps(allApps: List<MarketplaceApp>, recentIds: List<String>, favs: List<FavoriteEntry>): List<MarketplaceApp> {
        if (!preferences.value.personalizedRecs) {
            return allApps.sortedByDescending { it.ratingAvg }.take(8)
        }
        val preferredCategories = (recentIds + favs.map { it.appId })
            .mapNotNull { id -> allApps.firstOrNull { it.id == id }?.categoryId }
            .toSet()
        return if (preferredCategories.isEmpty()) {
            allApps.sortedByDescending { it.trendingScore }.take(8)
        } else {
            allApps.sortedByDescending { app ->
                val catBoost = if (app.categoryId in preferredCategories) 100.0 else 0.0
                catBoost + app.trendingScore
            }.take(8)
        }
    }

    fun detectAvailableUpdates(
        allApps: List<MarketplaceApp>,
        downloadTasks: List<DownloadTaskEntity> = downloads.value
    ): List<AppUpdateItem> {
        val taskByAppId = downloadTasks.associateBy { it.appId }
        return allApps.mapNotNull { app ->
            val installed = ApkVerifier.getInstalledState(appContext, app.packageName)
            val downloaded = taskByAppId[app.id]
            when {
                installed.isInstalled && installed.versionCode < app.versionCode -> {
                    AppUpdateItem(
                        app = app,
                        installedState = installed,
                        currentVersionName = installed.versionName,
                        currentVersionCode = installed.versionCode
                    )
                }
                downloaded != null &&
                    downloaded.parsedStatus == DownloadTaskStatus.COMPLETED &&
                    downloaded.versionCode < app.versionCode -> {
                    AppUpdateItem(
                        app = app,
                        installedState = installed,
                        currentVersionName = downloaded.versionName,
                        currentVersionCode = downloaded.versionCode
                    )
                }
                else -> null
            }
        }
    }

    fun getInstalledState(packageName: String): InstalledPackageState =
        ApkVerifier.getInstalledState(appContext, packageName)

    fun recordAppViewed(appId: String) {
        viewModelScope.launch { catalogRepository.recordRecentlyViewed(appId) }
    }

    fun observeReviewsForApp(appId: String): kotlinx.coroutines.flow.Flow<List<AppReview>> =
        catalogRepository.observeAppReviews(appId)

    fun observeVersionsForApp(appId: String): kotlinx.coroutines.flow.Flow<List<AppVersionRecord>> =
        catalogRepository.observeAppVersions(appId)

    fun startDownload(app: MarketplaceApp, isBeta: Boolean = false) {
        viewModelScope.launch {
            downloadEngine.enqueueDownload(app, isBeta)
            _snackbarMessage.value = "${app.title} yuklab olish navbatiga qo'shildi"
        }
    }

    fun startStoreSelfUpdate(release: StoreReleaseInfo) {
        if (release.apkUrl.isBlank()) {
            _snackbarMessage.value = "ITKODERS APP STORE yangi versiyasi (${release.versionName}) tez orada yuklanadi"
            return
        }
        val selfApp = MarketplaceApp(
            id = "com.aistudio.itkodersstore.selfupdate",
            packageName = appContext.packageName,
            title = "ITKODERS APP STORE",
            developerId = "dev_itkoders_official",
            developerName = "ITKODERS Official",
            categoryId = "utilities",
            categoryName = "Utilitlar",
            apkUrl = release.apkUrl,
            sha256 = release.sha256,
            versionName = release.versionName,
            versionCode = release.versionCode,
            fileSizeBytes = release.fileSizeBytes,
            changelog = release.changelog,
            status = AppStatus.APPROVED.name,
            securityStatus = SecurityStatus.VERIFIED.name
        )
        viewModelScope.launch {
            downloadEngine.enqueueDownload(selfApp, false)
            _snackbarMessage.value = "ITKODERS APP STORE v${release.versionName} yuklab olinmoqda..."
        }
    }

    fun pauseDownload(appId: String) = downloadEngine.pauseDownload(appId)
    fun resumeDownload(appId: String) = downloadEngine.resumeDownload(appId)
    fun retryDownload(appId: String) = downloadEngine.retryDownload(appId)
    fun cancelDownload(appId: String) = downloadEngine.cancelDownload(appId)
    fun deleteDownloadRecord(appId: String) = downloadEngine.deleteHistoryItem(appId)

    fun installDownloadedApk(filePath: String) {
        val result = downloadEngine.launchSystemPackageInstaller(filePath)
        result.onFailure { err ->
            _snackbarMessage.value = err.localizedMessage ?: "O'rnatishni boshlab bo'lmadi"
        }
    }

    fun toggleFavorite(appId: String, folderId: String = "") {
        viewModelScope.launch {
            val res = userDataRepository.toggleFavorite(appId, folderId)
            res.onSuccess { added ->
                _snackbarMessage.value = if (added) "Sevimlilarga qo'shildi" else "Sevimlilardan olib tashlandi"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Google orqali kiring"
            }
        }
    }

    fun createFavoriteFolder(name: String, colorHex: String = "#2979FF") {
        viewModelScope.launch {
            userDataRepository.createFavoriteFolder(name, colorHex)
                .onSuccess { _snackbarMessage.value = "Papka yaratildi" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Xatolik" }
        }
    }

    fun submitReview(appId: String, rating: Int, comment: String) {
        viewModelScope.launch {
            catalogRepository.submitReview(appId, rating, comment)
                .onSuccess { _snackbarMessage.value = "Sharhingiz saqlandi" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Google orqali kiring" }
        }
    }

    fun reportReview(appId: String, reviewId: String) {
        viewModelScope.launch {
            catalogRepository.reportReview(appId, reviewId)
                .onSuccess { _snackbarMessage.value = "Sharh bo'yicha shikoyat yuborildi" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Xatolik" }
        }
    }

    fun submitAppReport(appId: String, reason: String, details: String) {
        viewModelScope.launch {
            catalogRepository.submitReport("APP", appId, appId, reason, details)
                .onSuccess { _snackbarMessage.value = "Shikoyat moderatorga yuborildi" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Google orqali kiring" }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { userDataRepository.markNotificationRead(id) }
    }
}
