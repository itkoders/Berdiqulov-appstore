package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.data.local.DownloadTaskEntity
import com.example.domain.model.AppCollection
import com.example.domain.model.FavoriteEntry
import com.example.domain.model.MarketplaceApp
import com.example.domain.model.MarketplaceBanner
import com.example.domain.model.MarketplaceCategory
import com.example.domain.model.StoreReleaseInfo
import com.example.ui.components.AppIconAvatar
import com.example.ui.components.FormatUtils
import com.example.ui.components.GlassCard
import com.example.ui.components.ItkodersAppLogo
import com.example.ui.components.ItkodersTopBar
import com.example.ui.components.MarketplaceAppCard
import com.example.ui.components.MarketplaceAppRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.SkeletonAppRow
import com.example.ui.components.categoryIcon
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.theme.NeonViolet
import com.example.ui.viewmodel.SearchFilters
import com.example.ui.viewmodel.SearchSortOption

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    userName: String?,
    isOnline: Boolean,
    isRefreshing: Boolean,
    unreadNotificationCount: Int,
    apps: List<MarketplaceApp>,
    categories: List<MarketplaceCategory>,
    banners: List<MarketplaceBanner>,
    collections: List<AppCollection>,
    downloads: List<DownloadTaskEntity>,
    recentlyViewedIds: List<String>,
    recommendedApps: List<MarketplaceApp>,
    updatesCount: Int,
    availableUpdateIds: Set<String> = emptySet(),
    latestStoreRelease: StoreReleaseInfo? = null,
    language: AppLanguage,
    onRefresh: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAiAssistant: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenUpdateCenter: () -> Unit,
    onOpenCompare: () -> Unit,
    onOpenCollections: () -> Unit,
    onOpenIdeStudio: () -> Unit = {},
    onUpdateStore: (StoreReleaseInfo) -> Unit = {},
    onOpenApp: (String) -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenSectionResults: (String, String) -> Unit,
    onDownloadApp: (MarketplaceApp) -> Unit,
    onOpenLogin: () -> Unit
) {
    val strings = LocalAppStrings.current
    val ext = LocalExtendedColors.current
    val downloadById = remember(downloads) { downloads.associateBy { it.appId } }

    val appOfDay = remember(apps) {
        apps.firstOrNull { it.appOfTheDay } ?: apps.firstOrNull()
    }
    val featured = remember(apps) { apps.filter { it.featured }.ifEmpty { apps.take(6) } }
    val trending = remember(apps) { apps.sortedByDescending { it.trendingScore }.take(10) }
    val editorChoice = remember(apps) { apps.filter { it.editorChoice }.ifEmpty { apps.take(6) } }
    val mostDownloaded = remember(apps) { apps.sortedByDescending { it.downloadCount }.take(10) }
    val newReleases = remember(apps) { apps.sortedByDescending { it.createdAt?.seconds ?: 0L }.take(10) }
    val recentlyUpdated = remember(apps) { apps.sortedByDescending { it.versionCode }.take(10) }
    val recentlyViewed = remember(apps, recentlyViewedIds) {
        recentlyViewedIds.mapNotNull { id -> apps.firstOrNull { it.id == id } }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Brand Header with custom generated logo
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        ItkodersAppLogo(size = 44.dp, cornerRadius = 12.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = strings.appTitle,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (userName != null) "${strings.welcomeUser}, $userName" else strings.welcomeGuest,
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.cyanAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onOpenAiAssistant, modifier = Modifier.testTag("home_ai_button")) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = strings.aiAssistant, tint = ext.violetGlow)
                        }
                        IconButton(onClick = onOpenNotifications, modifier = Modifier.testTag("home_notifications_button")) {
                            BadgedBox(badge = {
                                if (unreadNotificationCount > 0) {
                                    Badge { Text(unreadNotificationCount.toString()) }
                                }
                            }) {
                                Icon(Icons.Filled.Notifications, contentDescription = strings.notifications)
                            }
                        }
                    }
                }
            }

            if (!isOnline) {
                item {
                    Surface(
                        color = ext.warningAmber.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.CloudOff, contentDescription = null, tint = ext.warningAmber)
                            Text(strings.offlineBanner, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            if (userName == null) {
                item {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        onClick = onOpenLogin
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = strings.guestBrowseNotice,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.signInWithGoogle,
                                style = MaterialTheme.typography.labelLarge,
                                color = ext.cyanAccent
                            )
                        }
                    }
                }
            }

            val storeHasUpdate = latestStoreRelease != null && latestStoreRelease.versionCode > BuildConfig.VERSION_CODE
            if (storeHasUpdate || updatesCount > 0) {
                item {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("home_play_update_banner"),
                        onClick = {
                            if (storeHasUpdate && latestStoreRelease != null) onUpdateStore(latestStoreRelease)
                            else onOpenUpdateCenter()
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            ext.verifiedGreen.copy(alpha = 0.16f),
                                            ext.cyanAccent.copy(alpha = 0.10f)
                                        )
                                    )
                                )
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SystemUpdate,
                                    contentDescription = strings.update,
                                    tint = ext.verifiedGreen,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = if (storeHasUpdate && latestStoreRelease != null) {
                                            "ITKODERS Store v${latestStoreRelease.versionName} chiqdi"
                                        } else {
                                            "$updatesCount ta ilova yangilanishi tayyor"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (storeHasUpdate && latestStoreRelease != null) {
                                            latestStoreRelease.changelog.ifBlank { "Yangi imkoniyatlar va tezlik yaxshilandi" }
                                        } else {
                                            "Play Market uslubida bir bosishda yangilang"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                onClick = {
                                    if (storeHasUpdate && latestStoreRelease != null) onUpdateStore(latestStoreRelease)
                                    else onOpenUpdateCenter()
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = ext.verifiedGreen
                            ) {
                                Text(
                                    text = strings.update,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Quick Search Bar + Action Chips
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        onClick = onOpenSearch,
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("home_search_bar")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = strings.searchPlaceholder,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            AssistChip(
                                onClick = { onOpenCategory("ides") },
                                label = { Text("IDElar") },
                                leadingIcon = { Icon(Icons.Filled.Code, null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                        item {
                            AssistChip(
                                onClick = onOpenIdeStudio,
                                label = { Text("IDE Studio") },
                                leadingIcon = { Icon(Icons.Filled.Terminal, null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                        item {
                            AssistChip(
                                onClick = onOpenAiAssistant,
                                label = { Text(strings.aiAssistant) },
                                leadingIcon = { Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                        item {
                            AssistChip(
                                onClick = onOpenUpdateCenter,
                                label = { Text("${strings.updateCenter}${if (updatesCount > 0) " ($updatesCount)" else ""}") },
                                leadingIcon = { Icon(Icons.Filled.SystemUpdate, null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                        item {
                            AssistChip(
                                onClick = onOpenCompare,
                                label = { Text(strings.compareApps) },
                                leadingIcon = { Icon(Icons.Filled.CompareArrows, null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                        item {
                            AssistChip(
                                onClick = { onOpenSectionResults("", "top100") },
                                label = { Text(strings.top100) },
                                leadingIcon = { Icon(Icons.Filled.Star, null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }
                }
            }

            // Promotional Banners Carousel with generated hero backdrop
            if (banners.isNotEmpty()) {
                item {
                    val pagerState = rememberPagerState(pageCount = { banners.size })
                    HorizontalPager(
                        state = pagerState,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        pageSpacing = 12.dp
                    ) { idx ->
                        val banner = banners[idx]
                        val c1 = FormatUtils.parseHexColor(banner.gradientStartHex, ElectricBlue)
                        val c2 = FormatUtils.parseHexColor(banner.gradientEndHex, NeonViolet)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(164.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .clickable {
                                    if (banner.targetAppId.isNotBlank()) onOpenApp(banner.targetAppId)
                                }
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_splash_hero),
                                contentDescription = banner.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(c1.copy(alpha = 0.85f), c2.copy(alpha = 0.72f))
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.White.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = banner.badge.ifBlank { "ITKODERS" },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = banner.title,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = banner.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.9f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Category Quick Chips
            if (categories.isNotEmpty()) {
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(categories, key = { it.id }) { cat ->
                            FilterChip(
                                selected = false,
                                onClick = { onOpenCategory(cat.id) },
                                label = { Text(cat.localizedName(language.code)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = categoryIcon(cat.iconName),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Skeleton while empty
            if (apps.isEmpty()) {
                items(3) {
                    SkeletonAppRow(modifier = Modifier.padding(horizontal = 16.dp))
                }
            }

            // Application of the Day
            if (appOfDay != null) {
                item {
                    SectionHeader(title = strings.appOfTheDay)
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        onClick = { onOpenApp(appOfDay.id) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.10f)
                                        )
                                    )
                                )
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIconAvatar(app = appOfDay, size = 68.dp)
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.appOfTheDay.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.cyanAccent
                                )
                                Text(
                                    text = appOfDay.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = appOfDay.shortDescription,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            val appOfDayHasUpdate = appOfDay.id in availableUpdateIds
                            Surface(
                                onClick = { onDownloadApp(appOfDay) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (appOfDayHasUpdate) ext.verifiedGreen else MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = if (appOfDayHasUpdate) strings.update else strings.download,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Featured Apps Carousel
            if (featured.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = strings.featuredApps,
                        actionLabel = strings.seeAll,
                        onActionClick = { onOpenSectionResults("", "featured") }
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(featured, key = { it.id }) { app ->
                            MarketplaceAppCard(
                                app = app,
                                downloadTask = downloadById[app.id],
                                hasUpdate = app.id in availableUpdateIds,
                                onClick = { onOpenApp(app.id) },
                                onDownloadClick = { onDownloadApp(app) }
                            )
                        }
                    }
                }
            }

            // Recommended for You
            if (recommendedApps.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = strings.recommendedForYou,
                        actionLabel = strings.seeAll,
                        onActionClick = { onOpenSectionResults("", "recommended") }
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(recommendedApps, key = { "rec_${it.id}" }) { app ->
                            MarketplaceAppCard(
                                app = app,
                                downloadTask = downloadById[app.id],
                                hasUpdate = app.id in availableUpdateIds,
                                onClick = { onOpenApp(app.id) },
                                onDownloadClick = { onDownloadApp(app) }
                            )
                        }
                    }
                }
            }

            // Trending & Top 100
            if (trending.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = strings.trendingNow,
                        actionLabel = strings.top100,
                        onActionClick = { onOpenSectionResults("", "top100") }
                    )
                }
                itemsIndexed(trending.take(4), key = { _, app -> "trend_${app.id}" }) { idx, app ->
                    MarketplaceAppRow(
                        app = app,
                        rank = idx + 1,
                        downloadTask = downloadById[app.id],
                        hasUpdate = app.id in availableUpdateIds,
                        onClick = { onOpenApp(app.id) },
                        onDownloadClick = { onDownloadApp(app) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            // Editor's Choice
            if (editorChoice.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = strings.editorChoice,
                        actionLabel = strings.seeAll,
                        onActionClick = { onOpenSectionResults("", "editor") }
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(editorChoice, key = { "ed_${it.id}" }) { app ->
                            MarketplaceAppCard(
                                app = app,
                                downloadTask = downloadById[app.id],
                                hasUpdate = app.id in availableUpdateIds,
                                onClick = { onOpenApp(app.id) },
                                onDownloadClick = { onDownloadApp(app) }
                            )
                        }
                    }
                }
            }

            // Collections
            if (collections.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = strings.collections,
                        actionLabel = strings.seeAll,
                        onActionClick = onOpenCollections
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(collections, key = { it.id }) { col ->
                            GlassCard(
                                modifier = Modifier.width(240.dp),
                                onClick = onOpenCollections
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = col.localizedTitle(language.code),
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = col.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Recently Viewed
            if (recentlyViewed.isNotEmpty()) {
                item {
                    SectionHeader(title = "Yaqinda ko'rilganlar")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(recentlyViewed, key = { "rv_${it.id}" }) { app ->
                            MarketplaceAppCard(
                                app = app,
                                downloadTask = downloadById[app.id],
                                onClick = { onOpenApp(app.id) },
                                onDownloadClick = { onDownloadApp(app) }
                            )
                        }
                    }
                }
            }

            // New Releases & Most Downloaded & Recently Updated
            if (newReleases.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "${strings.newReleases} & ${strings.mostDownloaded}",
                        actionLabel = strings.seeAll,
                        onActionClick = { onOpenSectionResults("", "downloads") }
                    )
                }
                items(mostDownloaded.take(3), key = { "md_${it.id}" }) { app ->
                    MarketplaceAppRow(
                        app = app,
                        downloadTask = downloadById[app.id],
                        onClick = { onOpenApp(app.id) },
                        onDownloadClick = { onDownloadApp(app) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            if (recentlyUpdated.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = strings.recentlyUpdated,
                        actionLabel = strings.seeAll,
                        onActionClick = { onOpenSectionResults("", "updated") }
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(recentlyUpdated, key = { "ru_${it.id}" }) { app ->
                            MarketplaceAppCard(
                                app = app,
                                downloadTask = downloadById[app.id],
                                hasUpdate = app.id in availableUpdateIds,
                                onClick = { onOpenApp(app.id) },
                                onDownloadClick = { onDownloadApp(app) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CategoriesScreen(
    categories: List<MarketplaceCategory>,
    apps: List<MarketplaceApp>,
    language: AppLanguage,
    onSelectCategory: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val ext = LocalExtendedColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Text(
            text = strings.navCategories,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        )
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 158.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(categories, key = { it.id }) { cat ->
                val count = apps.count { it.categoryId == cat.id }
                GlassCard(onClick = { onSelectCategory(cat.id) }) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = categoryIcon(cat.iconName),
                                    contentDescription = cat.localizedName(language.code),
                                    tint = ext.cyanAccent
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = cat.localizedName(language.code),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$count ta ilova",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryAppsScreen(
    category: MarketplaceCategory?,
    apps: List<MarketplaceApp>,
    downloads: List<DownloadTaskEntity>,
    language: AppLanguage,
    onBack: () -> Unit,
    onOpenApp: (String) -> Unit,
    onDownloadApp: (MarketplaceApp) -> Unit
) {
    val downloadById = remember(downloads) { downloads.associateBy { it.appId } }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        ItkodersTopBar(
            title = category?.localizedName(language.code) ?: "Kategoriya",
            onBack = onBack
        )
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(apps, key = { it.id }) { app ->
                MarketplaceAppRow(
                    app = app,
                    downloadTask = downloadById[app.id],
                    onClick = { onOpenApp(app.id) },
                    onDownloadClick = { onDownloadApp(app) }
                )
            }
        }
    }
}

@Composable
fun SearchScreen(
    filters: SearchFilters,
    apps: List<MarketplaceApp>,
    categories: List<MarketplaceCategory>,
    searchHistory: List<String>,
    language: AppLanguage,
    onQueryChange: (String) -> Unit,
    onCommitSearch: (String) -> Unit,
    onDeleteHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onOpenApp: (String) -> Unit,
    onOpenAiAssistant: () -> Unit
) {
    val strings = LocalAppStrings.current
    val suggestions = remember(filters.query, apps) {
        val q = filters.query.trim().lowercase()
        if (q.isEmpty()) emptyList()
        else apps.filter {
            it.title.lowercase().contains(q) ||
                it.developerName.lowercase().contains(q) ||
                it.categoryName.lowercase().contains(q)
        }.take(6)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        Text(text = strings.navSearch, style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = filters.query,
            onValueChange = onQueryChange,
            placeholder = { Text(strings.searchPlaceholder) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (filters.query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Filled.Clear, contentDescription = "Clear")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_input")
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                onClick = { onCommitSearch(filters.query) },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary
            ) {
                Text(
                    text = strings.navSearch,
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
            AssistChip(
                onClick = onOpenAiAssistant,
                label = { Text(strings.aiAssistant) },
                leadingIcon = { Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(16.dp)) }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (suggestions.isNotEmpty()) {
                item {
                    Text("Tezkor takliflar", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.tertiary)
                }
                items(suggestions, key = { "sug_${it.id}" }) { app ->
                    MarketplaceAppRow(app = app, onClick = { onOpenApp(app.id) })
                }
            }

            if (searchHistory.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Qidiruv tarixi", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = onClearHistory) { Text("Tozalash") }
                    }
                }
                items(searchHistory, key = { "hist_$it" }) { item ->
                    GlassCard(onClick = { onCommitSearch(item) }) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(item, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onDeleteHistory(item) }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Delete", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            item {
                Text("Kategoriyalar", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories, key = { it.id }) { cat ->
                        FilterChip(
                            selected = false,
                            onClick = { onCommitSearch(cat.localizedName(language.code)) },
                            label = { Text(cat.localizedName(language.code)) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SearchResultsScreen(
    filters: SearchFilters,
    results: List<MarketplaceApp>,
    downloads: List<DownloadTaskEntity>,
    onUpdateFilters: ((SearchFilters) -> SearchFilters) -> Unit,
    onBack: () -> Unit,
    onOpenApp: (String) -> Unit,
    onDownloadApp: (MarketplaceApp) -> Unit
) {
    val strings = LocalAppStrings.current
    val downloadById = remember(downloads) { downloads.associateBy { it.appId } }
    var searchText by remember(filters.query) { mutableStateOf(filters.query) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        ItkodersTopBar(title = "${strings.navSearch} (${results.size})", onBack = onBack)

        Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = searchText,
                onValueChange = {
                    searchText = it
                    onUpdateFilters { f -> f.copy(query = it) }
                },
                placeholder = { Text(strings.searchPlaceholder) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = filters.minRating >= 4.5,
                        onClick = {
                            onUpdateFilters { f -> f.copy(minRating = if (f.minRating >= 4.5) 0.0 else 4.5) }
                        },
                        label = { Text("4.5+ ★") }
                    )
                }
                item {
                    FilterChip(
                        selected = filters.maxSizeMb <= 30,
                        onClick = {
                            onUpdateFilters { f -> f.copy(maxSizeMb = if (f.maxSizeMb <= 30) 500 else 30) }
                        },
                        label = { Text("< 30 MB") }
                    )
                }
                SearchSortOption.entries.forEach { sortOpt ->
                    item {
                        FilterChip(
                            selected = filters.sortBy == sortOpt,
                            onClick = { onUpdateFilters { f -> f.copy(sortBy = sortOpt) } },
                            label = {
                                Text(
                                    when (sortOpt) {
                                        SearchSortOption.POPULARITY -> "Mashhur"
                                        SearchSortOption.DOWNLOADS -> "Yuklamalar"
                                        SearchSortOption.RECENT_UPDATES -> "Yangilangan"
                                        SearchSortOption.ALPHABETICAL -> "A-Z"
                                    }
                                )
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        if (results.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(strings.emptyStateTitle, style = MaterialTheme.typography.titleLarge)
                    Text(strings.emptyStateSubtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(results, key = { _, app -> app.id }) { idx, app ->
                    MarketplaceAppRow(
                        app = app,
                        rank = idx + 1,
                        downloadTask = downloadById[app.id],
                        onClick = { onOpenApp(app.id) },
                        onDownloadClick = { onDownloadApp(app) }
                    )
                }
            }
        }
    }
}
