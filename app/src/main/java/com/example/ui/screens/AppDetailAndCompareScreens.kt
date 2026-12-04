package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.i18n.LocalAppStrings
import com.example.data.local.DownloadTaskEntity
import com.example.data.local.DownloadTaskStatus
import com.example.domain.model.AppReview
import com.example.domain.model.AppVersionRecord
import com.example.domain.model.MarketplaceApp
import com.example.security.InstalledPackageState
import com.example.security.QrCodeGenerator
import com.example.ui.components.AppIconAvatar
import com.example.ui.components.FormatUtils
import com.example.ui.components.GlassCard
import com.example.ui.components.ItkodersTopBar
import com.example.ui.components.MarketplaceAppCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.viewmodel.MarketplaceViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppDetailsScreen(
    appId: String,
    viewModel: MarketplaceViewModel,
    onBack: () -> Unit,
    onOpenDeveloper: (String) -> Unit,
    onOpenScreenshot: (String, Int) -> Unit,
    onOpenApp: (String) -> Unit,
    onCompareWith: (String) -> Unit,
    onRequireSignIn: () -> Unit
) {
    val strings = LocalAppStrings.current
    val ext = LocalExtendedColors.current
    val context = LocalContext.current

    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val folders by viewModel.favoriteFolders.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()

    val app = remember(apps, appId) { apps.firstOrNull { it.id == appId || it.packageName == appId } }
    val downloadTask = remember(downloads, app) { downloads.firstOrNull { it.appId == (app?.id ?: appId) } }
    val isFavorite = remember(favorites, app) { favorites.any { it.appId == (app?.id ?: appId) } }

    val reviews by remember(appId) { viewModel.observeReviewsForApp(app?.id ?: appId) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val versions by remember(appId) { viewModel.observeVersionsForApp(app?.id ?: appId) }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    var showQrDialog by remember { mutableStateOf(false) }
    var showReviewDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showFolderDialog by remember { mutableStateOf(false) }
    var betaChannelSelected by remember { mutableStateOf(false) }

    LaunchedEffect(app?.id) {
        app?.id?.let { viewModel.recordAppViewed(it) }
    }

    if (app == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
        ) {
            ItkodersTopBar(title = strings.emptyStateTitle, onBack = onBack)
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(strings.emptyStateSubtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }

    val installedState: InstalledPackageState = remember(app.packageName, downloads) {
        viewModel.getInstalledState(app.packageName)
    }
    val hasUpdate = (installedState.isInstalled && installedState.versionCode < app.versionCode) ||
        (downloadTask != null && downloadTask.parsedStatus == DownloadTaskStatus.COMPLETED && downloadTask.versionCode < app.versionCode)
    val similarApps = remember(apps, app) {
        apps.filter { it.id != app.id && it.categoryId == app.categoryId }.take(6)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ItkodersTopBar(
                title = app.title,
                onBack = onBack,
                actions = {
                    IconButton(
                        onClick = {
                            if (currentUser == null) onRequireSignIn()
                            else if (folders.isNotEmpty() && !isFavorite) showFolderDialog = true
                            else viewModel.toggleFavorite(app.id)
                        },
                        modifier = Modifier.testTag("favorite_button")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = strings.favorites,
                            tint = if (isFavorite) Color(0xFFFF4D6D) else MaterialTheme.colorScheme.onBackground
                        )
                    }
                    IconButton(onClick = { showQrDialog = true }, modifier = Modifier.testTag("qr_share_button")) {
                        Icon(Icons.Filled.QrCode2, contentDescription = strings.qrCodeTitle)
                    }
                    IconButton(
                        onClick = {
                            val shareText = "${app.title} v${app.versionName} (${app.packageName}) — ITKODERS APP STORE\nhttps://itkoders.store/app/${app.id}"
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(intent, strings.shareApp))
                        },
                        modifier = Modifier.testTag("share_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = strings.shareApp)
                    }
                }
            )
        }

        // App Header Card
        item {
            GlassCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIconAvatar(app = app, size = 74.dp)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.title, style = MaterialTheme.typography.headlineSmall)
                            Text(
                                text = app.developerName,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.clickable {
                                    onOpenDeveloper(app.developerId.ifBlank { "dev_itkoders" })
                                }
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = ext.verifiedGreen.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = strings.freeBadge,
                                        color = ext.verifiedGreen,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = ext.cyanAccent.copy(alpha = 0.16f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Filled.Verified, contentDescription = null, tint = ext.cyanAccent, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(app.securityStatus, style = MaterialTheme.typography.labelSmall, color = ext.cyanAccent)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        MetricColumn(value = "%.1f ★".format(app.ratingAvg), label = "${app.ratingCount} sharh")
                        MetricColumn(value = FormatUtils.formatDownloads(app.downloadCount), label = strings.downloadsLabel)
                        MetricColumn(value = FormatUtils.formatBytes(app.fileSizeBytes), label = strings.sizeLabel)
                        MetricColumn(value = "v${app.versionName}", label = app.minAndroidVersion)
                    }

                    if (app.hasBeta) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ext.violetGlow.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Science, contentDescription = null, tint = ext.violetGlow)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text("${strings.betaBadge}: v${app.betaVersionName}", style = MaterialTheme.typography.labelLarge, color = ext.violetGlow)
                                        Text("Sinov talqinini yuklash", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                Switch(checked = betaChannelSelected, onCheckedChange = { betaChannelSelected = it })
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    DownloadActionBlock(
                        app = app,
                        task = downloadTask,
                        installedState = installedState,
                        hasUpdate = hasUpdate,
                        isBeta = betaChannelSelected,
                        onStartDownload = { viewModel.startDownload(app, betaChannelSelected) },
                        onPause = { viewModel.pauseDownload(app.id) },
                        onResume = { viewModel.resumeDownload(app.id) },
                        onRetry = { viewModel.retryDownload(app.id) },
                        onInstall = { path -> viewModel.installDownloadedApk(path) }
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onCompareWith(app.id) },
                            modifier = Modifier.weight(1f).testTag("compare_app_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.compareApps, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = {
                                if (currentUser == null) onRequireSignIn() else showReportDialog = true
                            },
                            modifier = Modifier.weight(1f).testTag("report_app_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.reportApp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // Screenshots Carousel
        if (app.screenshotUrls.isNotEmpty()) {
            item {
                SectionHeader(title = "Skrinshotlar")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(app.screenshotUrls) { index, url ->
                        Surface(
                            modifier = Modifier
                                .size(width = 180.dp, height = 300.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onOpenScreenshot(app.id, index) },
                            shape = RoundedCornerShape(18.dp),
                            tonalElevation = 4.dp
                        ) {
                            AsyncImage(
                                model = url,
                                contentDescription = "${app.title} screenshot ${index + 1}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }

        // Description & Metadata
        item {
            GlassCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(app.shortDescription, style = MaterialTheme.typography.titleMedium)
                    Text(app.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("Package ID: ${app.packageName}", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    Text("Kategoriya: ${app.categoryName}", style = MaterialTheme.typography.bodySmall)
                    if (app.tags.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            app.tags.forEach { tag ->
                                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                    Text("#$tag", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Security Profile (SHA-256 + Permissions)
        item {
            GlassCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Security, contentDescription = null, tint = ext.verifiedGreen)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.securityProfile, style = MaterialTheme.typography.titleMedium)
                    }
                    Text("Holat: ${app.securityStatus} • SHA-256 & Signing Certificate", style = MaterialTheme.typography.bodySmall, color = ext.verifiedGreen)
                    if (app.sha256.isNotBlank()) {
                        Text("SHA-256: ${app.sha256}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (app.signingCertSha256.isNotBlank()) {
                        Text("Signer: ${app.signingCertSha256.take(36)}...", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (app.permissions.isNotEmpty()) {
                        Text("${strings.permissionsLabel} (${app.permissions.size}):", style = MaterialTheme.typography.labelLarge)
                        app.permissions.take(10).forEach { perm ->
                            Text("• ${perm.substringAfterLast('.')}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Changelog & Version History
        item {
            GlassCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.changelogLabel, style = MaterialTheme.typography.titleMedium)
                    Text("v${app.versionName} (${app.versionCode}): ${app.changelog.ifBlank { "Barqaror reliz" }}", style = MaterialTheme.typography.bodyMedium)
                    versions.take(4).forEach { ver ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("v${ver.versionName} (code ${ver.versionCode})", style = MaterialTheme.typography.labelLarge)
                                if (ver.changelog.isNotBlank()) {
                                    Text(ver.changelog, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Reviews Section
        item {
            SectionHeader(
                title = "${strings.ratingLabel} va Sharhlar (${reviews.size})",
                actionLabel = strings.writeReview,
                onActionClick = {
                    if (currentUser == null) onRequireSignIn() else showReviewDialog = true
                }
            )
            if (reviews.isEmpty()) {
                GlassCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                    Text(
                        text = "Hozircha sharhlar yo'q. Birinchi bo'lib fikr bildiring!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    reviews.take(10).forEach { review ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(review.userName, style = MaterialTheme.typography.titleSmall)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("${review.rating} ★", color = ext.warningAmber, style = MaterialTheme.typography.labelLarge)
                                        IconButton(onClick = { viewModel.reportReview(app.id, review.id) }) {
                                            Icon(Icons.Filled.Flag, contentDescription = strings.reportApp, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                Text(review.comment, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }

        // Similar Apps
        if (similarApps.isNotEmpty()) {
            item {
                SectionHeader(title = strings.similarApps)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(similarApps, key = { it.id }) { sim ->
                        val simTask = downloads.firstOrNull { it.appId == sim.id }
                        MarketplaceAppCard(
                            app = sim,
                            downloadTask = simTask,
                            onClick = { onOpenApp(sim.id) },
                            onDownloadClick = { viewModel.startDownload(sim) }
                        )
                    }
                }
            }
        }
    }

    if (showQrDialog) {
        val qrBitmap = remember(app.id) { QrCodeGenerator.generateQrBitmap("https://itkoders.store/app/${app.id}") }
        AlertDialog(
            onDismissRequest = { showQrDialog = false },
            title = { Text(strings.qrCodeTitle) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    if (qrBitmap != null) {
                        Image(bitmap = qrBitmap, contentDescription = strings.qrCodeTitle, modifier = Modifier.size(210.dp).clip(RoundedCornerShape(14.dp)))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("itkoders://app/${app.id}", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                }
            },
            confirmButton = { TextButton(onClick = { showQrDialog = false }) { Text("OK") } }
        )
    }

    if (showReviewDialog) {
        var rating by remember { mutableIntStateOf(5) }
        var comment by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            title = { Text(strings.writeReview) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                        (1..5).forEach { star ->
                            IconButton(onClick = { rating = star }) {
                                Icon(
                                    imageVector = if (star <= rating) Icons.Filled.Star else Icons.Filled.StarOutline,
                                    contentDescription = "$star star",
                                    tint = ext.warningAmber
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("Sharhingiz") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.submitReview(app.id, rating, comment)
                        showReviewDialog = false
                    },
                    enabled = comment.isNotBlank()
                ) { Text(strings.submit) }
            },
            dismissButton = { TextButton(onClick = { showReviewDialog = false }) { Text(strings.cancel) } }
        )
    }

    if (showReportDialog) {
        var reason by remember { mutableStateOf("Xavfsizlik / Zararli APK") }
        var details by remember { mutableStateOf("") }
        val reasons = listOf("Xavfsizlik / Zararli APK", "Soxta ma'lumot", "Ishlamayapti", "Mualliflik huquqi")
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text(strings.reportApp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    reasons.forEach { option ->
                        FilterChip(selected = reason == option, onClick = { reason = option }, label = { Text(option) })
                    }
                    OutlinedTextField(
                        value = details,
                        onValueChange = { details = it },
                        label = { Text("Batafsil izoh") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.submitAppReport(app.id, reason, details)
                        showReportDialog = false
                    }
                ) { Text(strings.submit) }
            },
            dismissButton = { TextButton(onClick = { showReportDialog = false }) { Text(strings.cancel) } }
        )
    }

    if (showFolderDialog) {
        AlertDialog(
            onDismissRequest = { showFolderDialog = false },
            title = { Text(strings.favoriteFolders) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { viewModel.toggleFavorite(app.id, ""); showFolderDialog = false }) {
                        Text("Umumiy sevimlilar")
                    }
                    folders.forEach { folder ->
                        TextButton(onClick = { viewModel.toggleFavorite(app.id, folder.id); showFolderDialog = false }) {
                            Text(folder.name)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showFolderDialog = false }) { Text(strings.cancel) } }
        )
    }
}

@Composable
private fun MetricColumn(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DownloadActionBlock(
    app: MarketplaceApp,
    task: DownloadTaskEntity?,
    installedState: InstalledPackageState,
    hasUpdate: Boolean,
    isBeta: Boolean,
    onStartDownload: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onInstall: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val ext = LocalExtendedColors.current

    when (task?.parsedStatus) {
        DownloadTaskStatus.DOWNLOADING, DownloadTaskStatus.QUEUED, DownloadTaskStatus.VERIFYING -> {
            val pct = (task.progressFraction * 100).toInt()
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LinearProgressIndicator(
                    progress = { task.progressFraction },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp))
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = if (task.parsedStatus == DownloadTaskStatus.VERIFYING) "SHA-256 tekshirilmoqda..." else "$pct% • ${FormatUtils.formatBytes(task.downloadedBytes)} / ${FormatUtils.formatBytes(task.totalBytes)}",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Text(FormatUtils.formatSpeed(task.speedBytesPerSec), style = MaterialTheme.typography.labelMedium, color = ext.cyanAccent)
                }
                OutlinedButton(onClick = onPause, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Text(strings.pause)
                }
            }
        }
        DownloadTaskStatus.PAUSED -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = onResume, modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(14.dp)) {
                    Text(strings.resume)
                }
                OutlinedButton(onClick = onStartDownload, modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(14.dp)) {
                    Text(strings.retry)
                }
            }
        }
        DownloadTaskStatus.COMPLETED -> {
            if (hasUpdate) {
                val oldVersion = if (installedState.isInstalled) installedState.versionName else task.versionName
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Yangi versiya mavjud: v$oldVersion -> v${app.versionName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.verifiedGreen
                    )
                    Button(
                        onClick = onStartDownload,
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("update_apk_btn"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ext.verifiedGreen)
                    ) {
                        Text("${strings.update} (v${app.versionName})", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = ext.verifiedGreen, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("${strings.verifiedBadge} • Tayyor", style = MaterialTheme.typography.labelMedium, color = ext.verifiedGreen)
                    }
                    Button(
                        onClick = { onInstall(task.localFilePath) },
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("install_apk_btn"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ext.verifiedGreen)
                    ) {
                        Text(strings.install, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        DownloadTaskStatus.FAILED -> {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(task.errorMessage.ifBlank { "Yuklab olishda xatolik" }, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                Button(onClick = onRetry, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(14.dp)) {
                    Text(strings.retry)
                }
            }
        }
        else -> {
            Button(
                onClick = onStartDownload,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("download_apk_btn"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (hasUpdate) ext.verifiedGreen else ElectricBlue)
            ) {
                val label = when {
                    isBeta -> "${strings.betaBadge} ${strings.download} (v${app.betaVersionName})"
                    hasUpdate -> "${strings.update} (${installedState.versionName} -> ${app.versionName})"
                    installedState.isInstalled -> "${strings.installedBadge} (v${installedState.versionName}) • Qayta yuklash"
                    else -> "${strings.download} • ${FormatUtils.formatBytes(app.fileSizeBytes)}"
                }
                Text(label, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun ScreenshotViewerScreen(
    appId: String,
    initialIndex: Int,
    viewModel: MarketplaceViewModel,
    onBack: () -> Unit
) {
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val app = remember(apps, appId) { apps.firstOrNull { it.id == appId } }
    val urls = app?.screenshotUrls.orEmpty()
    val pagerState = rememberPagerState(initialPage = initialIndex.coerceIn(0, (urls.size - 1).coerceAtLeast(0))) {
        urls.size.coerceAtLeast(1)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        ItkodersTopBar(title = "${app?.title ?: ""} (${pagerState.currentPage + 1}/${urls.size.coerceAtLeast(1)})", onBack = onBack)
        if (urls.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Skrinshotlar mavjud emas", color = Color.White)
            }
        } else {
            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
                Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    AsyncImage(
                        model = urls[page],
                        contentDescription = "Screenshot ${page + 1}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp))
                    )
                }
            }
        }
    }
}

@Composable
fun AppComparisonScreen(
    initialLeftId: String,
    initialRightId: String,
    viewModel: MarketplaceViewModel,
    onBack: () -> Unit,
    onOpenApp: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    var leftId by remember(initialLeftId, apps) { mutableStateOf(initialLeftId.ifBlank { apps.getOrNull(0)?.id ?: "" }) }
    var rightId by remember(initialRightId, apps) { mutableStateOf(initialRightId.ifBlank { apps.getOrNull(1)?.id ?: "" }) }
    var pickingLeft by remember { mutableStateOf<Boolean?>(null) }

    val leftApp = apps.firstOrNull { it.id == leftId }
    val rightApp = apps.firstOrNull { it.id == rightId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        ItkodersTopBar(title = strings.compareApps, onBack = onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    GlassCard(modifier = Modifier.weight(1f), onClick = { pickingLeft = true }) {
                        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            if (leftApp != null) {
                                AppIconAvatar(app = leftApp, size = 48.dp)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(leftApp.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            } else {
                                Text("1-ilovani tanlang")
                            }
                        }
                    }
                    GlassCard(modifier = Modifier.weight(1f), onClick = { pickingLeft = false }) {
                        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            if (rightApp != null) {
                                AppIconAvatar(app = rightApp, size = 48.dp)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(rightApp.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            } else {
                                Text("2-ilovani tanlang")
                            }
                        }
                    }
                }
            }
            if (leftApp != null && rightApp != null) {
                val rows = listOf(
                    Triple(strings.versionLabel, "v${leftApp.versionName}", "v${rightApp.versionName}"),
                    Triple(strings.sizeLabel, FormatUtils.formatBytes(leftApp.fileSizeBytes), FormatUtils.formatBytes(rightApp.fileSizeBytes)),
                    Triple(strings.ratingLabel, "%.1f ★".format(leftApp.ratingAvg), "%.1f ★".format(rightApp.ratingAvg)),
                    Triple(strings.downloadsLabel, FormatUtils.formatDownloads(leftApp.downloadCount), FormatUtils.formatDownloads(rightApp.downloadCount)),
                    Triple(strings.minAndroidLabel, leftApp.minAndroidVersion, rightApp.minAndroidVersion),
                    Triple(strings.permissionsLabel, "${leftApp.permissions.size} ta", "${rightApp.permissions.size} ta"),
                    Triple(strings.securityProfile, leftApp.securityStatus, rightApp.securityStatus),
                    Triple("Narx", strings.freeBadge, strings.freeBadge)
                )
                items(rows) { (metric, leftVal, rightVal) ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(leftVal, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(metric, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                            Text(rightVal, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = { onOpenApp(leftApp.id) }, modifier = Modifier.weight(1f)) { Text(leftApp.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        Button(onClick = { onOpenApp(rightApp.id) }, modifier = Modifier.weight(1f)) { Text(rightApp.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                }
            }
        }
    }

    if (pickingLeft != null) {
        AlertDialog(
            onDismissRequest = { pickingLeft = null },
            title = { Text("Ilovani tanlang") },
            text = {
                LazyColumn(modifier = Modifier.height(320.dp)) {
                    items(apps) { candidate ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (pickingLeft == true) leftId = candidate.id else rightId = candidate.id
                                    pickingLeft = null
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIconAvatar(app = candidate, size = 36.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(candidate.title, style = MaterialTheme.typography.titleSmall)
                                Text(candidate.categoryName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pickingLeft = null }) { Text(strings.cancel) } }
        )
    }
}
