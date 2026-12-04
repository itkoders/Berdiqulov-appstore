package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAppStrings
import com.example.domain.model.AppStatus
import com.example.domain.model.CreatorApprovalStatus
import com.example.domain.model.DeveloperProfile
import com.example.domain.model.MarketplaceApp
import com.example.domain.model.MarketplaceBanner
import com.example.domain.model.MarketplaceCategory
import com.example.domain.model.ReportStatus
import com.example.ui.components.GlassCard
import com.example.ui.components.ItkodersTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.navigation.Routes
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.MarketplaceViewModel

@Composable
fun SuperAdminDashboardScreen(
    adminViewModel: AdminViewModel,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val apps by adminViewModel.allApps.collectAsStateWithLifecycle()
    val users by adminViewModel.allUsers.collectAsStateWithLifecycle()
    val devs by adminViewModel.allDevelopers.collectAsStateWithLifecycle()
    val reports by adminViewModel.allReports.collectAsStateWithLifecycle()
    val tariffs by adminViewModel.tariffPlans.collectAsStateWithLifecycle()
    val busy by adminViewModel.busy.collectAsStateWithLifecycle()
    val statusMsg by adminViewModel.statusMessage.collectAsStateWithLifecycle()

    val pendingCount = apps.count { it.parsedStatus == AppStatus.PENDING }
    val pendingCreators = devs.count { it.parsedApprovalStatus == CreatorApprovalStatus.PENDING }
    val openReports = reports.count { it.status == ReportStatus.OPEN.name }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        ItkodersTopBar(title = strings.superAdminPanel, onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatMiniCard("Ilova kutmoqda", pendingCount.toString(), Modifier.weight(1f))
                    StatMiniCard("Creator arizasi", pendingCreators.toString(), Modifier.weight(1f))
                    StatMiniCard("Shikoyatlar", openReports.toString(), Modifier.weight(1f))
                }
            }
            item {
                Button(
                    onClick = { adminViewModel.syncInitialCatalog() },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sync_catalog_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.CloudSync, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Firestore Katalogini Sinxronlash")
                }
            }
            if (statusMsg != null) {
                item {
                    Text(statusMsg!!, color = LocalExtendedColors.current.verifiedGreen, style = MaterialTheme.typography.bodySmall)
                }
            }
            val menus = listOf(
                Triple(Routes.ADMIN_DEVELOPERS, "Creatorlar va Tasdiqlash ($pendingCreators kutmoqda)", Icons.Filled.Code),
                Triple(Routes.ADMIN_TARIFFS, "Tarif Rejalar va Limitlar (${tariffs.size})", Icons.Filled.Tune),
                Triple(Routes.ADMIN_STORE_UPDATES, "Store va Ilova Yangilanishlari", Icons.Filled.SystemUpdate),
                Triple(Routes.ADMIN_MODERATION, "Ilovalar Moderatsiyasi ($pendingCount kutmoqda)", Icons.Filled.VerifiedUser),
                Triple(Routes.ADMIN_USERS, "Foydalanuvchilar (${users.size})", Icons.Filled.People),
                Triple(Routes.ADMIN_CATEGORIES, "Kategoriyalar boshqaruvi", Icons.Filled.Category),
                Triple(Routes.ADMIN_BANNERS, "Bannerlar boshqaruvi", Icons.Filled.Image),
                Triple(Routes.ADMIN_REVIEWS, "Sharhlar moderatsiyasi", Icons.Filled.RateReview),
                Triple(Routes.ADMIN_REPORTS, "Shikoyatlar markazi ($openReports)", Icons.Filled.Report),
                Triple(Routes.ADMIN_ANALYTICS, "Platforma statistikasi", Icons.Filled.Analytics),
                Triple(Routes.ADMIN_LOGS, "Admin harakatlar jurnali", Icons.Filled.History),
                Triple(Routes.ADMIN_ANNOUNCEMENTS, "Tizim e'lonlari (FCM)", Icons.Filled.Campaign)
            )
            items(menus) { (route, title, icon) ->
                GlassCard(modifier = Modifier.fillMaxWidth(), onClick = { onNavigate(route) }) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.tertiary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(title, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniCard(label: String, value: String, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun ApplicationModerationScreen(adminViewModel: AdminViewModel, onBack: () -> Unit) {
    val strings = LocalAppStrings.current
    val apps by adminViewModel.allApps.collectAsStateWithLifecycle()
    var feedbackTargetId by remember { mutableStateOf<String?>(null) }
    var bumpTargetApp by remember { mutableStateOf<MarketplaceApp?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        ItkodersTopBar(title = "Ilovalar Moderatsiyasi", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(apps, key = { it.id }) { app ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${app.title} v${app.versionName} (${app.versionCode})", style = MaterialTheme.typography.titleMedium)
                                Text("${app.packageName} • ${app.developerName}", style = MaterialTheme.typography.bodySmall)
                            }
                            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                Text(app.status, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { adminViewModel.moderateApp(app, AppStatus.APPROVED, "Tasdiqlandi") },
                                colors = ButtonDefaults.buttonColors(containerColor = LocalExtendedColors.current.verifiedGreen)
                            ) { Text(strings.approve) }
                            OutlinedButton(onClick = { feedbackTargetId = app.id }) { Text(strings.reject) }
                            IconButton(onClick = { bumpTargetApp = app }) {
                                Icon(Icons.Filled.SystemUpdate, contentDescription = "Yangi versiya chiqarish")
                            }
                            IconButton(onClick = { adminViewModel.deleteApp(app.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete")
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Featured", style = MaterialTheme.typography.labelSmall)
                            Switch(checked = app.featured, onCheckedChange = { adminViewModel.toggleSpotlight(app.id, it, app.editorChoice, app.appOfTheDay) })
                            Text("Editor", style = MaterialTheme.typography.labelSmall)
                            Switch(checked = app.editorChoice, onCheckedChange = { adminViewModel.toggleSpotlight(app.id, app.featured, it, app.appOfTheDay) })
                        }
                    }
                }
            }
        }
    }

    if (feedbackTargetId != null) {
        val target = apps.firstOrNull { it.id == feedbackTargetId }
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { feedbackTargetId = null },
            title = { Text("Rad etish sababi") },
            text = { OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Izoh") }) },
            confirmButton = {
                Button(onClick = {
                    if (target != null) adminViewModel.moderateApp(target, AppStatus.REJECTED, reason)
                    feedbackTargetId = null
                }) { Text(strings.reject) }
            },
            dismissButton = { TextButton(onClick = { feedbackTargetId = null }) { Text(strings.cancel) } }
        )
    }

    bumpTargetApp?.let { app ->
        AppUpdatePublishDialog(
            app = app,
            onDismiss = { bumpTargetApp = null },
            onPublish = { vName, vCode, url, log ->
                adminViewModel.publishAppVersionUpdate(app, vName, vCode, url, log)
                bumpTargetApp = null
            }
        )
    }
}

@Composable
fun UserManagementScreen(adminViewModel: AdminViewModel, onBack: () -> Unit) {
    val users by adminViewModel.allUsers.collectAsStateWithLifecycle()
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        ItkodersTopBar(title = "Foydalanuvchilar", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(users, key = { it.id }) { u ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(u.displayName, style = MaterialTheme.typography.titleMedium)
                            Text("${u.email} • ${u.role}", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (u.banned) "Blok" else "Faol", style = MaterialTheme.typography.labelSmall)
                            Spacer(modifier = Modifier.width(6.dp))
                            Switch(checked = u.banned, onCheckedChange = { adminViewModel.setUserBanned(u.id, it) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DeveloperManagementScreen(adminViewModel: AdminViewModel, onBack: () -> Unit) {
    val ext = LocalExtendedColors.current
    val devs by adminViewModel.allDevelopers.collectAsStateWithLifecycle()
    val tariffs by adminViewModel.tariffPlans.collectAsStateWithLifecycle()
    var reviewingDev by remember { mutableStateOf<DeveloperProfile?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        ItkodersTopBar(title = "Creatorlar va Tasdiqlash", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (devs.isEmpty()) {
                item { Text("Hozircha ro'yxatdan o'tgan Creatorlar yo'q", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(devs, key = { it.id }) { dev ->
                val planName = tariffs.firstOrNull { it.id == dev.assignedPlanId }?.name ?: dev.assignedPlanId
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(dev.studioName, style = MaterialTheme.typography.titleMedium)
                                Text(dev.supportEmail, style = MaterialTheme.typography.bodySmall)
                                Text("Tarif: $planName", style = MaterialTheme.typography.labelMedium, color = ext.cyanAccent)
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = when (dev.parsedApprovalStatus) {
                                    CreatorApprovalStatus.APPROVED -> ext.verifiedGreen.copy(alpha = 0.2f)
                                    CreatorApprovalStatus.REJECTED -> MaterialTheme.colorScheme.errorContainer
                                    CreatorApprovalStatus.PENDING -> ext.warningAmber.copy(alpha = 0.2f)
                                }
                            ) {
                                Text(dev.parsedApprovalStatus.name, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                        if (dev.adminNote.isNotBlank()) {
                            Text("Izoh: ${dev.adminNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Button(
                                onClick = { reviewingDev = dev },
                                colors = ButtonDefaults.buttonColors(containerColor = ext.verifiedGreen)
                            ) { Text("Tasdiqlash / Tarif") }
                            OutlinedButton(
                                onClick = {
                                    adminViewModel.approveOrRejectCreator(
                                        dev.id,
                                        CreatorApprovalStatus.REJECTED,
                                        dev.assignedPlanId,
                                        "Super Admin tomonidan rad etildi"
                                    )
                                }
                            ) { Text("Rad etish") }
                            Spacer(modifier = Modifier.weight(1f))
                            Text("Blok", style = MaterialTheme.typography.labelSmall)
                            Switch(checked = dev.suspended, onCheckedChange = { adminViewModel.updateDeveloper(dev.id, dev.verified, it) })
                        }
                    }
                }
            }
        }
    }

    reviewingDev?.let { dev ->
        var selectedPlanId by remember(dev) { mutableStateOf(dev.assignedPlanId.ifBlank { tariffs.firstOrNull()?.id ?: "plan_starter" }) }
        var note by remember(dev) { mutableStateOf(dev.adminNote.ifBlank { "Creator akkountingiz tasdiqlandi." }) }
        AlertDialog(
            onDismissRequest = { reviewingDev = null },
            title = { Text("${dev.studioName} — Creator Tasdiqlash") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tarif rejasini tanlang:", style = MaterialTheme.typography.labelLarge)
                    tariffs.forEach { plan ->
                        FilterChip(
                            selected = selectedPlanId == plan.id,
                            onClick = { selectedPlanId = plan.id },
                            label = { Text("${plan.name} (${plan.maxAppsAllowed} ilova, ${plan.maxApkSizeMb} MB)") }
                        )
                    }
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Admin izohi") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        adminViewModel.approveOrRejectCreator(dev.id, CreatorApprovalStatus.APPROVED, selectedPlanId, note)
                        reviewingDev = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.verifiedGreen)
                ) { Text("Tasdiqlash") }
            },
            dismissButton = { TextButton(onClick = { reviewingDev = null }) { Text("Bekor qilish") } }
        )
    }
}

@Composable
fun CategoryManagementScreen(
    adminViewModel: AdminViewModel,
    marketplaceViewModel: MarketplaceViewModel,
    onBack: () -> Unit
) {
    val categories by marketplaceViewModel.categories.collectAsStateWithLifecycle()
    var slug by remember { mutableStateOf("") }
    var nameUz by remember { mutableStateOf("") }
    var nameRu by remember { mutableStateOf("") }
    var nameEn by remember { mutableStateOf("") }
    var nameTg by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        ItkodersTopBar(title = "Kategoriyalar", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = slug, onValueChange = { slug = it }, label = { Text("Slug (masalan: finance)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = nameUz, onValueChange = { nameUz = it }, label = { Text("Nomi (O'zbek)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = nameRu, onValueChange = { nameRu = it }, label = { Text("Название (Рус)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text("Name (Eng)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = nameTg, onValueChange = { nameTg = it }, label = { Text("Ном (Тоҷ)") }, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                adminViewModel.saveCategory(
                                    MarketplaceCategory(id = slug, slug = slug, nameUz = nameUz, nameRu = nameRu, nameEn = nameEn, nameTg = nameTg, sortOrder = categories.size.toLong() + 1L)
                                )
                                slug = ""; nameUz = ""; nameRu = ""; nameEn = ""; nameTg = ""
                            },
                            enabled = slug.isNotBlank() && nameUz.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Kategoriya qo'shish") }
                    }
                }
            }
            items(categories, key = { it.id }) { cat ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("${cat.nameUz} (${cat.slug})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(14.dp))
                }
            }
        }
    }
}

@Composable
fun BannerManagementScreen(
    adminViewModel: AdminViewModel,
    marketplaceViewModel: MarketplaceViewModel,
    onBack: () -> Unit
) {
    val banners by marketplaceViewModel.banners.collectAsStateWithLifecycle()
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var targetAppId by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        ItkodersTopBar(title = "Bannerlar", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Banner sarlavhasi") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Tavsif") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = targetAppId, onValueChange = { targetAppId = it }, label = { Text("Maqsadli App ID") }, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                adminViewModel.saveBanner(MarketplaceBanner(title = title, subtitle = subtitle, badge = "PROMO", targetAppId = targetAppId))
                                title = ""; subtitle = ""; targetAppId = ""
                            },
                            enabled = title.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Banner saqlash") }
                    }
                }
            }
            items(banners, key = { it.id }) { b ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(b.title, style = MaterialTheme.typography.titleMedium)
                        Text(b.subtitle, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
fun ReviewModerationScreen(adminViewModel: AdminViewModel, onBack: () -> Unit) {
    val reports by adminViewModel.allReports.collectAsStateWithLifecycle()
    val reviewReports = remember(reports) { reports.filter { it.targetType == "REVIEW" } }
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        ItkodersTopBar(title = "Sharhlar Moderatsiyasi", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (reviewReports.isEmpty()) {
                item { Text("Shikoyat qilingan sharhlar yo'q", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(reviewReports, key = { it.id }) { rep ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Sharh ID: ${rep.targetId} • ${rep.reason}", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { adminViewModel.resolveReport(rep.id, ReportStatus.RESOLVED, "Ko'rib chiqildi") }) { Text("Hal qilish") }
                            OutlinedButton(onClick = { adminViewModel.resolveReport(rep.id, ReportStatus.DISMISSED, "Rad etildi") }) { Text("Yopish") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReportsCenterScreen(adminViewModel: AdminViewModel, onBack: () -> Unit) {
    val reports by adminViewModel.allReports.collectAsStateWithLifecycle()
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        ItkodersTopBar(title = "Shikoyatlar Markazi", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (reports.isEmpty()) {
                item { Text("Shikoyatlar yo'q", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(reports, key = { it.id }) { rep ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${rep.targetType}: ${rep.targetId} (${rep.status})", style = MaterialTheme.typography.titleSmall)
                        Text(rep.reason, style = MaterialTheme.typography.bodyMedium)
                        if (rep.details.isNotBlank()) Text(rep.details, style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { adminViewModel.resolveReport(rep.id, ReportStatus.RESOLVED, "Chora ko'rildi") }) { Text("Hal qilish") }
                            OutlinedButton(onClick = { adminViewModel.resolveReport(rep.id, ReportStatus.DISMISSED, "Asossiz") }) { Text("Rad etish") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AnalyticsDashboardScreen(adminViewModel: AdminViewModel, onBack: () -> Unit) {
    val apps by adminViewModel.allApps.collectAsStateWithLifecycle()
    val users by adminViewModel.allUsers.collectAsStateWithLifecycle()
    val devs by adminViewModel.allDevelopers.collectAsStateWithLifecycle()
    val totalDownloads = apps.sumOf { it.downloadCount }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        ItkodersTopBar(title = "Platforma Statistikasi", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatMiniCard("Ilovalar", apps.size.toString(), Modifier.weight(1f))
                    StatMiniCard("Foydalanuvchilar", users.size.toString(), Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatMiniCard("Dasturchilar", devs.size.toString(), Modifier.weight(1f))
                    StatMiniCard("Yuklamalar", totalDownloads.toString(), Modifier.weight(1f))
                }
            }
            item { SectionHeader(title = "Eng ommabop ilovalar") }
            items(apps.sortedByDescending { it.downloadCount }.take(10), key = { it.id }) { app ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(app.title, style = MaterialTheme.typography.titleSmall)
                        Text("${app.downloadCount} • ${app.status}", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminActivityLogsScreen(adminViewModel: AdminViewModel, onBack: () -> Unit) {
    val logs by adminViewModel.auditLogs.collectAsStateWithLifecycle()
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        ItkodersTopBar(title = "Admin Harakatlar Jurnali", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(logs, key = { it.id }) { log ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${log.action} • ${log.targetType}:${log.targetId}", style = MaterialTheme.typography.titleSmall)
                        Text("${log.adminEmail} — ${log.details}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun AnnouncementManagementScreen(adminViewModel: AdminViewModel, onBack: () -> Unit) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        ItkodersTopBar(title = "Tizim E'lonlari", onBack = onBack)
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("E'lon sarlavhasi") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Matn") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
            Button(
                onClick = {
                    adminViewModel.publishAnnouncement(title, body, "ALL", "INFO")
                    title = ""; body = ""
                },
                enabled = title.isNotBlank() && body.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) { Text("E'lon nashr qilish") }
        }
    }
}
