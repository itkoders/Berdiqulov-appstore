package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.i18n.LocalAppStrings
import com.example.data.local.DownloadTaskEntity
import com.example.data.local.DownloadTaskStatus
import com.example.domain.model.MarketplaceApp
import com.example.ui.navigation.Routes
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.theme.NeonViolet

object FormatUtils {
    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 MB"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1.0 -> "%.1f MB".format(mb)
            kb >= 1.0 -> "%.0f KB".format(kb)
            else -> "$bytes B"
        }
    }

    fun formatSpeed(bytesPerSec: Long): String {
        if (bytesPerSec <= 0L) return ""
        val kbps = bytesPerSec / 1024.0
        val mbps = kbps / 1024.0
        return if (mbps >= 1.0) "%.1f MB/s".format(mbps) else "%.0f KB/s".format(kbps)
    }

    fun formatDownloads(count: Long): String = when {
        count >= 1_000_000L -> "%.1fM+".format(count / 1_000_000.0)
        count >= 1_000L -> "%.1fK+".format(count / 1_000.0)
        else -> count.toString()
    }

    fun parseHexColor(hex: String, fallback: Color = ElectricBlue): Color {
        return try {
            Color(android.graphics.Color.parseColor(hex))
        } catch (_: Exception) {
            fallback
        }
    }
}

fun categoryIcon(iconName: String): ImageVector = when (iconName) {
    "AutoAwesome" -> Icons.Filled.AutoAwesome
    "Code" -> Icons.Filled.Code
    "School" -> Icons.Filled.School
    "Bolt" -> Icons.Filled.Bolt
    "BusinessCenter" -> Icons.Filled.BusinessCenter
    "SportsEsports" -> Icons.Filled.SportsEsports
    "Build" -> Icons.Filled.Build
    "Shield" -> Icons.Filled.Shield
    "PlayCircle" -> Icons.Filled.PlayCircle
    else -> Icons.Filled.Apps
}

@Composable
fun ItkodersAppLogo(
    size: Dp = 64.dp,
    cornerRadius: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(cornerRadius),
        border = BorderStroke(
            1.5.dp,
            Brush.linearGradient(listOf(CyberCyan, ElectricBlue, NeonViolet))
        ),
        shadowElevation = 10.dp
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_itkoders_logo),
            contentDescription = "ITKODERS App Store Logo",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
fun AppIconAvatar(
    app: MarketplaceApp,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    val gradient = when (app.categoryId) {
        "ai" -> listOf(Color(0xFF2979FF), Color(0xFF00E5FF))
        "ides" -> listOf(Color(0xFF5E35B1), Color(0xFF00B8D4))
        "education" -> listOf(Color(0xFF00BFA5), Color(0xFF1565FF))
        "security" -> listOf(Color(0xFF00C853), Color(0xFF00838F))
        "games" -> listOf(Color(0xFF7C4DFF), Color(0xFFFF4081))
        "business" -> listOf(Color(0xFF1E88E5), Color(0xFF3949AB))
        "utilities" -> listOf(Color(0xFF00ACC1), Color(0xFF5E35B1))
        "media" -> listOf(Color(0xFFFF6D00), Color(0xFFD500F9))
        else -> listOf(ElectricBlue, NeonViolet)
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.linearGradient(gradient)),
        contentAlignment = Alignment.Center
    ) {
        if (app.iconUrl.isNotBlank()) {
            AsyncImage(
                model = app.iconUrl,
                contentDescription = app.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            val icon = when (app.categoryId) {
                "ai" -> Icons.Filled.AutoAwesome
                "ides" -> Icons.Filled.Code
                "education" -> Icons.Filled.School
                "security" -> Icons.Filled.Shield
                "games" -> Icons.Filled.SportsEsports
                "business" -> Icons.Filled.BusinessCenter
                "utilities" -> Icons.Filled.Build
                "media" -> Icons.Filled.PlayCircle
                else -> Icons.Filled.Bolt
            }
            Icon(
                imageVector = icon,
                contentDescription = app.title,
                tint = Color.White,
                modifier = Modifier.size(size * 0.52f)
            )
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val ext = LocalExtendedColors.current
    val haptic = LocalHapticFeedback.current
    Card(
        modifier = modifier.then(
            if (onClick != null) {
                Modifier.clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            } else Modifier
        ),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = ext.glassSurface),
        border = BorderStroke(1.dp, ext.glassBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = if (ext.isDark) 2.dp else 4.dp)
    ) {
        content()
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (actionLabel != null && onActionClick != null) {
            TextButton(onClick = onActionClick) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
        }
    }
}

@Composable
fun MarketplaceAppCard(
    app: MarketplaceApp,
    downloadTask: DownloadTaskEntity?,
    hasUpdate: Boolean = false,
    onClick: () -> Unit,
    onDownloadClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val ext = LocalExtendedColors.current
    val hasNewerCatalogVersion = hasUpdate ||
        (downloadTask != null && downloadTask.parsedStatus == DownloadTaskStatus.COMPLETED && downloadTask.versionCode < app.versionCode)
    GlassCard(
        modifier = modifier
            .width(174.dp)
            .testTag("app_card_${app.id}"),
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                AppIconAvatar(app = app, size = 54.dp)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ext.verifiedGreen.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = if (hasNewerCatalogVersion) strings.update.uppercase() else strings.freeBadge,
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.verifiedGreen,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = app.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = app.developerName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = ext.warningAmber,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "%.1f".format(app.ratingAvg),
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    text = "• ${FormatUtils.formatBytes(app.fileSizeBytes)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (downloadTask != null && downloadTask.parsedStatus == DownloadTaskStatus.DOWNLOADING) {
                LinearProgressIndicator(
                    progress = { downloadTask.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            } else {
                Surface(
                    onClick = onDownloadClick,
                    shape = RoundedCornerShape(10.dp),
                    color = if (hasNewerCatalogVersion) ext.verifiedGreen.copy(alpha = 0.22f)
                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = when {
                                hasNewerCatalogVersion -> strings.update
                                downloadTask?.parsedStatus == DownloadTaskStatus.COMPLETED -> strings.install
                                downloadTask?.parsedStatus == DownloadTaskStatus.PAUSED -> strings.resume
                                else -> strings.download
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (hasNewerCatalogVersion) ext.verifiedGreen else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MarketplaceAppRow(
    app: MarketplaceApp,
    rank: Int? = null,
    downloadTask: DownloadTaskEntity? = null,
    hasUpdate: Boolean = false,
    onClick: () -> Unit,
    onDownloadClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val ext = LocalExtendedColors.current
    val hasNewerCatalogVersion = hasUpdate ||
        (downloadTask != null && downloadTask.parsedStatus == DownloadTaskStatus.COMPLETED && downloadTask.versionCode < app.versionCode)
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("app_row_${app.id}"),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (rank != null) {
                Text(
                    text = "#$rank",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (rank <= 3) ext.cyanAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(34.dp)
                )
            }
            AppIconAvatar(app = app, size = 54.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = app.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (app.securityStatus == "VERIFIED") {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = strings.verifiedBadge,
                            tint = ext.cyanAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (app.hasBeta) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ext.violetGlow.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = strings.betaBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.violetGlow,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = app.shortDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = null,
                            tint = ext.warningAmber,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text("%.1f".format(app.ratingAvg), style = MaterialTheme.typography.labelMedium)
                    }
                    Text(
                        text = "• ${FormatUtils.formatDownloads(app.downloadCount)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "• ${FormatUtils.formatBytes(app.fileSizeBytes)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (onDownloadClick != null) {
                Spacer(modifier = Modifier.width(8.dp))
                if (hasNewerCatalogVersion) {
                    Surface(
                        onClick = onDownloadClick,
                        shape = RoundedCornerShape(12.dp),
                        color = ext.verifiedGreen.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = strings.update,
                            color = ext.verifiedGreen,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                } else {
                    Surface(
                        onClick = onDownloadClick,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = strings.download,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SkeletonAppRow(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "alpha"
    )
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = alpha))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.6f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = alpha))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = alpha * 0.7f))
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItkodersTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {}
) {
    TopAppBar(
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back"
                    )
                }
            }
        },
        actions = { actions() },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background
        )
    )
}

@Composable
fun ItkodersBottomBar(
    currentRoute: String?,
    activeDownloadCount: Int,
    onNavigate: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val items = listOf(
        Triple(Routes.HOME, strings.navHome, Icons.Filled.Home to Icons.Outlined.Home),
        Triple(Routes.CATEGORIES, strings.navCategories, Icons.Filled.Category to Icons.Outlined.Category),
        Triple(Routes.SEARCH, strings.navSearch, Icons.Filled.Search to Icons.Outlined.Search),
        Triple(Routes.DOWNLOADS, strings.navDownloads, Icons.Filled.Download to Icons.Outlined.Download),
        Triple(Routes.PROFILE, strings.navProfile, Icons.Filled.Person to Icons.Outlined.Person)
    )
    NavigationBar(
        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp
    ) {
        items.forEach { (route, label, icons) ->
            val selected = currentRoute == route
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(route) },
                modifier = Modifier.testTag("nav_$route"),
                icon = {
                    val icon = if (selected) icons.first else icons.second
                    if (route == Routes.DOWNLOADS && activeDownloadCount > 0) {
                        BadgedBox(badge = { Badge { Text(activeDownloadCount.toString()) } }) {
                            Icon(icon, contentDescription = label)
                        }
                    } else {
                        Icon(icon, contentDescription = label)
                    }
                },
                label = {
                    Text(
                        text = label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.tertiary,
                    selectedTextColor = MaterialTheme.colorScheme.tertiary,
                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                )
            )
        }
    }
}
