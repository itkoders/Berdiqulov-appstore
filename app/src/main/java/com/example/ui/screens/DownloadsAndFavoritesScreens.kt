package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.core.i18n.LocalAppStrings
import com.example.data.local.DownloadTaskEntity
import com.example.data.local.DownloadTaskStatus
import com.example.ui.components.FormatUtils
import com.example.ui.components.GlassCard
import com.example.ui.components.ItkodersTopBar
import com.example.ui.components.MarketplaceAppRow
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.viewmodel.MarketplaceViewModel

@Composable
fun DownloadsScreen(
    viewModel: MarketplaceViewModel,
    onOpenDownloadManager: () -> Unit,
    onOpenDownloadHistory: () -> Unit,
    onOpenUpdateCenter: () -> Unit,
    onOpenApp: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val latestStoreRelease by viewModel.latestStoreRelease.collectAsStateWithLifecycle()
    val updates = remember(apps, downloads) { viewModel.detectAvailableUpdates(apps, downloads) }
    val storeHasUpdate = latestStoreRelease != null && latestStoreRelease!!.versionCode > BuildConfig.VERSION_CODE

    val active = remember(downloads) {
        downloads.filter {
            it.parsedStatus in setOf(
                DownloadTaskStatus.QUEUED,
                DownloadTaskStatus.DOWNLOADING,
                DownloadTaskStatus.PAUSED,
                DownloadTaskStatus.VERIFYING,
                DownloadTaskStatus.FAILED
            )
        }
    }
    val completed = remember(downloads) { downloads.filter { it.parsedStatus == DownloadTaskStatus.COMPLETED } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ItkodersTopBar(title = strings.navDownloads) }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickNavTile(
                    icon = Icons.Filled.DownloadDone,
                    title = strings.downloadManager,
                    count = active.size.toString(),
                    onClick = onOpenDownloadManager,
                    modifier = Modifier.weight(1f).testTag("open_download_manager")
                )
                QuickNavTile(
                    icon = Icons.Filled.SystemUpdate,
                    title = strings.updateCenter,
                    count = (updates.size + if (storeHasUpdate) 1 else 0).toString(),
                    onClick = onOpenUpdateCenter,
                    modifier = Modifier.weight(1f).testTag("open_update_center")
                )
                QuickNavTile(
                    icon = Icons.Filled.History,
                    title = strings.downloadHistory,
                    count = completed.size.toString(),
                    onClick = onOpenDownloadHistory,
                    modifier = Modifier.weight(1f).testTag("open_download_history")
                )
            }
        }

        if (updates.isNotEmpty() || storeHasUpdate) {
            item { SectionHeader(title = "${strings.updateCenter} (${updates.size + if (storeHasUpdate) 1 else 0})", actionLabel = strings.seeAll, onActionClick = onOpenUpdateCenter) }
            if (storeHasUpdate && latestStoreRelease != null) {
                val rel = latestStoreRelease!!
                item {
                    GlassCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("ITKODERS APP STORE", style = MaterialTheme.typography.titleMedium)
                                Text("v${BuildConfig.VERSION_NAME} -> v${rel.versionName}", style = MaterialTheme.typography.bodySmall, color = LocalExtendedColors.current.verifiedGreen)
                            }
                            Button(onClick = { viewModel.startStoreSelfUpdate(rel) }) { Text(strings.update) }
                        }
                    }
                }
            }
            items(updates.take(3), key = { "upd_${it.app.id}" }) { item ->
                GlassCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(), onClick = { onOpenApp(item.app.id) }) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.app.title, style = MaterialTheme.typography.titleMedium)
                            Text("v${item.currentVersionName} -> v${item.app.versionName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                        }
                        Button(onClick = { viewModel.startDownload(item.app) }) { Text(strings.update) }
                    }
                }
            }
        }

        item { SectionHeader(title = "${strings.downloadManager} (${active.size})") }
        if (active.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                    Text(
                        text = "Faol yuklamalar yo'q. Istalgan ilovani yuklab olishni boshlang.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(active, key = { it.appId }) { task ->
                DownloadTaskCard(
                    task = task,
                    onClick = { onOpenApp(task.appId) },
                    onPause = { viewModel.pauseDownload(task.appId) },
                    onResume = { viewModel.resumeDownload(task.appId) },
                    onRetry = { viewModel.retryDownload(task.appId) },
                    onCancel = { viewModel.cancelDownload(task.appId) },
                    onInstall = { viewModel.installDownloadedApk(task.localFilePath) },
                    onDelete = { viewModel.deleteDownloadRecord(task.appId) }
                )
            }
        }

        item { SectionHeader(title = "${strings.downloadHistory} (${completed.size})") }
        items(completed, key = { "done_${it.appId}" }) { task ->
            DownloadTaskCard(
                task = task,
                onClick = { onOpenApp(task.appId) },
                onPause = {},
                onResume = {},
                onRetry = {},
                onCancel = {},
                onInstall = { viewModel.installDownloadedApk(task.localFilePath) },
                onDelete = { viewModel.deleteDownloadRecord(task.appId) }
            )
        }
    }
}

@Composable
private fun QuickNavTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    count: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier, onClick = onClick) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
                Text(count, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(title, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun DownloadManagerScreen(
    viewModel: MarketplaceViewModel,
    onBack: () -> Unit,
    onOpenApp: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        ItkodersTopBar(title = strings.downloadManager, onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (downloads.isEmpty()) {
                item { Text("Navbat bo'sh", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(downloads, key = { it.appId }) { task ->
                DownloadTaskCard(
                    task = task,
                    onClick = { onOpenApp(task.appId) },
                    onPause = { viewModel.pauseDownload(task.appId) },
                    onResume = { viewModel.resumeDownload(task.appId) },
                    onRetry = { viewModel.retryDownload(task.appId) },
                    onCancel = { viewModel.cancelDownload(task.appId) },
                    onInstall = { viewModel.installDownloadedApk(task.localFilePath) },
                    onDelete = { viewModel.deleteDownloadRecord(task.appId) }
                )
            }
        }
    }
}

@Composable
fun DownloadHistoryScreen(
    viewModel: MarketplaceViewModel,
    onBack: () -> Unit,
    onOpenApp: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    val completed = remember(downloads, query) {
        downloads.filter {
            it.parsedStatus == DownloadTaskStatus.COMPLETED &&
                (query.isBlank() || it.title.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true))
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        ItkodersTopBar(title = strings.downloadHistory, onBack = onBack)
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text(strings.navSearch) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            singleLine = true,
            shape = RoundedCornerShape(14.dp)
        )
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(completed, key = { it.appId }) { task ->
                DownloadTaskCard(
                    task = task,
                    onClick = { onOpenApp(task.appId) },
                    onPause = {},
                    onResume = {},
                    onRetry = {},
                    onCancel = {},
                    onInstall = { viewModel.installDownloadedApk(task.localFilePath) },
                    onDelete = { viewModel.deleteDownloadRecord(task.appId) }
                )
            }
        }
    }
}

@Composable
private fun DownloadTaskCard(
    task: DownloadTaskEntity,
    onClick: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
    onInstall: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    val ext = LocalExtendedColors.current
    GlassCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(), onClick = onClick) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${task.title} v${task.versionName}", style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(task.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Text(task.status, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }

            if (task.parsedStatus in setOf(DownloadTaskStatus.DOWNLOADING, DownloadTaskStatus.QUEUED, DownloadTaskStatus.VERIFYING, DownloadTaskStatus.PAUSED)) {
                LinearProgressIndicator(
                    progress = { task.progressFraction },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${(task.progressFraction * 100).toInt()}% • ${FormatUtils.formatBytes(task.downloadedBytes)} / ${FormatUtils.formatBytes(task.totalBytes)}", style = MaterialTheme.typography.labelSmall)
                    Text(FormatUtils.formatSpeed(task.speedBytesPerSec), style = MaterialTheme.typography.labelSmall, color = ext.cyanAccent)
                }
            }

            if (task.computedSha256.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = ext.verifiedGreen, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("SHA-256: ${task.computedSha256.take(22)}...", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                }
            }
            if (task.errorMessage.isNotBlank()) {
                Text(task.errorMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                when (task.parsedStatus) {
                    DownloadTaskStatus.DOWNLOADING, DownloadTaskStatus.QUEUED -> {
                        OutlinedButton(onClick = onPause) {
                            Icon(Icons.Filled.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.pause)
                        }
                        IconButton(onClick = onCancel) { Icon(Icons.Filled.Close, contentDescription = strings.cancel) }
                    }
                    DownloadTaskStatus.PAUSED -> {
                        Button(onClick = onResume) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.resume)
                        }
                        IconButton(onClick = onCancel) { Icon(Icons.Filled.Close, contentDescription = strings.cancel) }
                    }
                    DownloadTaskStatus.FAILED -> {
                        Button(onClick = onRetry) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.retry)
                        }
                        IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, contentDescription = "Delete") }
                    }
                    DownloadTaskStatus.COMPLETED -> {
                        Button(onClick = onInstall) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.install)
                        }
                        IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, contentDescription = "Delete") }
                    }
                    else -> {
                        IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, contentDescription = "Delete") }
                    }
                }
            }
        }
    }
}

@Composable
fun UpdateCenterScreen(
    viewModel: MarketplaceViewModel,
    onBack: () -> Unit,
    onOpenApp: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val ext = LocalExtendedColors.current
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val latestStoreRelease by viewModel.latestStoreRelease.collectAsStateWithLifecycle()
    val updates = remember(apps, downloads) { viewModel.detectAvailableUpdates(apps, downloads) }
    val storeHasUpdate = latestStoreRelease != null && latestStoreRelease!!.versionCode > BuildConfig.VERSION_CODE

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        ItkodersTopBar(
            title = strings.updateCenter,
            onBack = onBack,
            actions = {
                if (updates.isNotEmpty()) {
                    TextButton(onClick = { updates.forEach { viewModel.startDownload(it.app) } }) {
                        Text("Barchasini yangilash")
                    }
                }
            }
        )
        if (updates.isEmpty() && !storeHasUpdate) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = ext.verifiedGreen, modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Barcha ilovalar eng so'nggi versiyada", style = MaterialTheme.typography.titleMedium)
                    Text("Qurilmada o'rnatilgan va yuklangan katalog ilovalari tekshirildi.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (storeHasUpdate && latestStoreRelease != null) {
                    val rel = latestStoreRelease!!
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("ITKODERS APP STORE (Asosiy ilova)", style = MaterialTheme.typography.titleMedium)
                                        Text("v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) -> v${rel.versionName} (${rel.versionCode})", style = MaterialTheme.typography.labelMedium, color = ext.verifiedGreen)
                                        Text("Hajmi: ${FormatUtils.formatBytes(rel.fileSizeBytes)}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Button(onClick = { viewModel.startStoreSelfUpdate(rel) }) {
                                        Text(strings.update)
                                    }
                                }
                                if (rel.changelog.isNotBlank()) {
                                    Text(rel.changelog, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                items(updates, key = { it.app.id }) { item ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpenApp(item.app.id) }) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.app.title, style = MaterialTheme.typography.titleMedium)
                                    Text("${item.currentVersionName} (${item.currentVersionCode}) -> ${item.app.versionName} (${item.app.versionCode})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                                    Text("Hajmi: ${FormatUtils.formatBytes(item.app.fileSizeBytes)}", style = MaterialTheme.typography.bodySmall)
                                }
                                Button(onClick = { viewModel.startDownload(item.app) }) {
                                    Text(strings.update)
                                }
                            }
                            if (item.app.changelog.isNotBlank()) {
                                Text(item.app.changelog, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FavoritesScreen(
    viewModel: MarketplaceViewModel,
    onBack: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenApp: (String) -> Unit,
    onRequireSignIn: () -> Unit
) {
    val strings = LocalAppStrings.current
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val favApps = remember(favorites, apps) {
        val ids = favorites.map { it.appId }.toSet()
        apps.filter { it.id in ids }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        ItkodersTopBar(
            title = strings.favorites,
            onBack = onBack,
            actions = {
                IconButton(onClick = onOpenFolders) {
                    Icon(Icons.Filled.Folder, contentDescription = strings.favoriteFolders)
                }
            }
        )
        if (currentUser == null) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(strings.guestBrowseNotice, style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = onRequireSignIn) { Text(strings.signInWithGoogle) }
                }
            }
        } else if (favApps.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Sevimlilar ro'yxati bo'sh", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(favApps, key = { it.id }) { app ->
                    MarketplaceAppRow(
                        app = app,
                        downloadTask = downloads.firstOrNull { it.appId == app.id },
                        onClick = { onOpenApp(app.id) },
                        onDownloadClick = { viewModel.startDownload(app) }
                    )
                }
            }
        }
    }
}

@Composable
fun FavoriteFoldersScreen(
    viewModel: MarketplaceViewModel,
    onBack: () -> Unit,
    onOpenApp: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val folders by viewModel.favoriteFolders.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    var showCreateDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        ItkodersTopBar(
            title = strings.favoriteFolders,
            onBack = onBack,
            actions = {
                IconButton(onClick = { showCreateDialog = true }) {
                    Icon(Icons.Filled.Add, contentDescription = "Create folder")
                }
            }
        )
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(folders, key = { it.id }) { folder ->
                val folderApps = favorites.filter { it.folderId == folder.id }.mapNotNull { fav -> apps.firstOrNull { it.id == fav.appId } }
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Folder, contentDescription = null, tint = FormatUtils.parseHexColor(folder.colorHex))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("${folder.name} (${folderApps.size})", style = MaterialTheme.typography.titleMedium)
                        }
                        folderApps.forEach { app ->
                            TextButton(onClick = { onOpenApp(app.id) }) { Text(app.title) }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Yangi papka") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Papka nomi") }) },
            confirmButton = {
                Button(onClick = { viewModel.createFavoriteFolder(name); showCreateDialog = false }, enabled = name.isNotBlank()) {
                    Text(strings.submit)
                }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text(strings.cancel) } }
        )
    }
}

@Composable
fun CollectionsScreen(
    viewModel: MarketplaceViewModel,
    onBack: () -> Unit,
    onOpenApp: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val collections by viewModel.collections.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        ItkodersTopBar(title = strings.collections, onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            items(collections, key = { it.id }) { col ->
                val colApps = col.appIds.mapNotNull { id -> apps.firstOrNull { it.id == id } }
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CollectionsBookmark, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(col.localizedTitle(prefs.language.code), style = MaterialTheme.typography.titleMedium)
                                if (col.subtitle.isNotBlank()) {
                                    Text(col.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        colApps.forEach { app ->
                            MarketplaceAppRow(
                                app = app,
                                downloadTask = downloads.firstOrNull { it.appId == app.id },
                                onClick = { onOpenApp(app.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(
    viewModel: MarketplaceViewModel,
    onBack: () -> Unit,
    onOpenApp: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val announcements by viewModel.announcements.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        ItkodersTopBar(title = strings.notifications, onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (announcements.isNotEmpty()) {
                item { SectionHeader(title = "Tizim e'lonlari") }
                items(announcements, key = { "ann_${it.id}" }) { ann ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(ann.title, style = MaterialTheme.typography.titleSmall)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(ann.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            if (notifications.isNotEmpty()) {
                item { SectionHeader(title = "Shaxsiy xabarlar") }
                items(notifications, key = { it.id }) { notif ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            viewModel.markNotificationRead(notif.id)
                            if (notif.targetAppId.isNotBlank()) onOpenApp(notif.targetAppId)
                        }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(notif.title, style = MaterialTheme.typography.titleSmall, fontWeight = if (notif.read) FontWeight.Normal else FontWeight.Bold)
                            Text(notif.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
