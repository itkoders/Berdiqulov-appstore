package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAppStrings
import com.example.domain.model.AppStatus
import com.example.domain.model.CreatorApprovalStatus
import com.example.domain.model.MarketplaceApp
import com.example.domain.model.TariffPlan
import com.example.ui.components.FormatUtils
import com.example.ui.components.GlassCard
import com.example.ui.components.ItkodersTopBar
import com.example.ui.components.MarketplaceAppRow
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.viewmodel.DeveloperViewModel
import com.example.ui.viewmodel.MarketplaceViewModel

@Composable
fun DeveloperRegistrationScreen(
    developerViewModel: DeveloperViewModel,
    onBack: () -> Unit,
    onRegistered: () -> Unit
) {
    val strings = LocalAppStrings.current
    val uiState by developerViewModel.uiState.collectAsStateWithLifecycle()
    val profile by developerViewModel.developerProfile.collectAsStateWithLifecycle()

    LaunchedEffect(profile) {
        if (profile != null) {
            onRegistered()
        }
    }

    var studioName by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var supportEmail by remember { mutableStateOf("") }
    var website by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        ItkodersTopBar(title = strings.registerDeveloper, onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Creator (Dasturchi) Arizasi — Bepul", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "ITKODERS APP STORE dasturchilardan ro'yxatdan o'tish yoki nashr qilish uchun hech qanday to'lov olmaydi. Ro'yxatdan o'tganingizdan so'ng Super Admin (itkoders@gmail.com) akkountingizni tasdiqlagach ilova joylash ochiladi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item {
                OutlinedTextField(value = studioName, onValueChange = { studioName = it }, label = { Text("Studiya / Dasturchi nomi") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = supportEmail, onValueChange = { supportEmail = it }, label = { Text("Aloqa Email") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = website, onValueChange = { website = it }, label = { Text("Veb-sayt / GitHub (ixtiyoriy)") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Qisqacha bio") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
            }
            if (uiState.errorMessage != null) {
                item { Text(uiState.errorMessage!!, color = MaterialTheme.colorScheme.error) }
            }
            item {
                Button(
                    onClick = { developerViewModel.registerDeveloper(studioName, bio, supportEmail, website) },
                    enabled = !uiState.isSubmitting && studioName.isNotBlank() && supportEmail.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("register_dev_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (uiState.isSubmitting) CircularProgressIndicator(modifier = Modifier.size(20.dp))
                    else Text(strings.registerDeveloper)
                }
            }
        }
    }
}

@Composable
fun DeveloperDashboardScreen(
    developerViewModel: DeveloperViewModel,
    marketplaceViewModel: MarketplaceViewModel,
    onBack: () -> Unit,
    onRegisterDeveloper: () -> Unit,
    onSubmitApp: () -> Unit,
    onEditApp: (String) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenBeta: () -> Unit,
    onOpenIdeStudio: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val ext = LocalExtendedColors.current
    val profile by developerViewModel.developerProfile.collectAsStateWithLifecycle()
    val myApps by developerViewModel.myApps.collectAsStateWithLifecycle()
    val tariffPlans by marketplaceViewModel.tariffPlans.collectAsStateWithLifecycle()
    val isSuperAdmin by marketplaceViewModel.isSuperAdmin.collectAsStateWithLifecycle()

    val canPublishApps = isSuperAdmin || (profile?.isApprovedCreator == true)
    val activePlan: TariffPlan? = remember(tariffPlans, profile) {
        tariffPlans.firstOrNull { it.id == (profile?.assignedPlanId ?: "plan_starter") }
            ?: tariffPlans.firstOrNull()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        ItkodersTopBar(title = strings.developerCenter, onBack = onBack)
        if (profile == null) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(52.dp), tint = MaterialTheme.colorScheme.tertiary)
                    Text("Dasturchi (Creator) profili yaratilmagan", style = MaterialTheme.typography.titleLarge)
                    Text("APK yuborish va ilovalarni boshqarish uchun avval Creator sifatida ro'yxatdan o'ting. Super Admin (itkoders@gmail.com) tasdiqlagandan so'ng nashr qilish ochiladi.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = onRegisterDeveloper, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                        Text(strings.registerDeveloper)
                    }
                    OutlinedButton(onClick = onOpenIdeStudio, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Icon(Icons.Filled.Terminal, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ITKODERS IDE & Kod Muhitini Ochish")
                    }
                }
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(profile!!.studioName, style = MaterialTheme.typography.titleLarge)
                                if (profile!!.isApprovedCreator || isSuperAdmin) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(Icons.Filled.Verified, contentDescription = null, tint = ext.cyanAccent, modifier = Modifier.size(18.dp))
                                }
                            }
                            Text(profile!!.supportEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                Text("Ilovalar: ${myApps.size}/${activePlan?.maxAppsAllowed ?: 5}", style = MaterialTheme.typography.labelLarge)
                                Text("Yuklamalar: ${myApps.sumOf { it.downloadCount }}", style = MaterialTheme.typography.labelLarge)
                            }
                            if (activePlan != null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ext.cyanAccent.copy(alpha = 0.14f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("Tarif rejasi: ${activePlan.name} (${activePlan.priceLabel})", style = MaterialTheme.typography.labelLarge, color = ext.cyanAccent)
                                        Text("Limitlar: Max ${activePlan.maxAppsAllowed} ilova • ${activePlan.maxApkSizeMb} MB APK • Kunlik ${activePlan.maxDailyUploads} yuklama", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }

                if (!canPublishApps) {
                    val isRejected = profile!!.parsedApprovalStatus == CreatorApprovalStatus.REJECTED
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isRejected) MaterialTheme.colorScheme.errorContainer else ext.warningAmber.copy(alpha = 0.18f),
                            modifier = Modifier.fillMaxWidth().testTag("creator_approval_gate_banner")
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = if (isRejected) MaterialTheme.colorScheme.error else ext.warningAmber)
                                Column {
                                    Text(
                                        text = if (isRejected) "Creator arizangiz rad etilgan" else "Super Admin tasdiqlashi kutilmoqda",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = profile!!.adminNote.ifBlank {
                                            "Ilova joylash funksiyasi Super Admin (itkoders@gmail.com) tasdiqlaganidan keyin faollashadi."
                                        },
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Button(
                        onClick = onSubmitApp,
                        enabled = canPublishApps,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_new_app_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(if (canPublishApps) Icons.Filled.AddCircle else Icons.Filled.Lock, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (canPublishApps) strings.submitApp else "Tasdiqlash kutilmoqda")
                    }
                }
                item {
                    OutlinedButton(
                        onClick = onOpenIdeStudio,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_ide_studio_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Terminal, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ITKODERS IDE & Kod Muhiti")
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onOpenHistory, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tarix", maxLines = 1)
                        }
                        OutlinedButton(onClick = onOpenAnalytics, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Analytics, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Statistika", maxLines = 1)
                        }
                        OutlinedButton(onClick = onOpenBeta, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Beta", maxLines = 1)
                        }
                    }
                }
                item { SectionHeader(title = "Mening ilovalarim (${myApps.size})") }
                items(myApps, key = { it.id }) { app ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), onClick = { onEditApp(app.id) }) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${app.title} v${app.versionName}", style = MaterialTheme.typography.titleMedium)
                                Text("${app.packageName} • ${app.status}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                                if (app.adminFeedback.isNotBlank()) {
                                    Text("Admin izohi: ${app.adminFeedback}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Icon(Icons.Filled.Edit, contentDescription = "Edit")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SubmitOrEditApplicationScreen(
    existingAppId: String?,
    developerViewModel: DeveloperViewModel,
    marketplaceViewModel: MarketplaceViewModel,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val categories by marketplaceViewModel.categories.collectAsStateWithLifecycle()
    val myApps by developerViewModel.myApps.collectAsStateWithLifecycle()
    val uiState by developerViewModel.uiState.collectAsStateWithLifecycle()
    val existingApp: MarketplaceApp? = remember(myApps, existingAppId) { myApps.firstOrNull { it.id == existingAppId } }

    var title by remember(existingApp) { mutableStateOf(existingApp?.title.orEmpty()) }
    var packageName by remember(existingApp) { mutableStateOf(existingApp?.packageName.orEmpty()) }
    var shortDesc by remember(existingApp) { mutableStateOf(existingApp?.shortDescription.orEmpty()) }
    var description by remember(existingApp) { mutableStateOf(existingApp?.description.orEmpty()) }
    var categoryId by remember(existingApp, categories) { mutableStateOf(existingApp?.categoryId ?: categories.firstOrNull()?.id ?: "utilities") }
    var apkUrl by remember(existingApp) { mutableStateOf(existingApp?.apkUrl.orEmpty()) }
    var sha256 by remember(existingApp) { mutableStateOf(existingApp?.sha256.orEmpty()) }
    var certSha256 by remember(existingApp) { mutableStateOf(existingApp?.signingCertSha256.orEmpty()) }
    var versionName by remember(existingApp) { mutableStateOf(existingApp?.versionName ?: "1.0.0") }
    var versionCode by remember(existingApp) { mutableStateOf((existingApp?.versionCode ?: 1L).toString()) }
    var fileSizeBytes by remember(existingApp) { mutableStateOf((existingApp?.fileSizeBytes ?: 0L).toString()) }
    var minSdk by remember(existingApp) { mutableStateOf((existingApp?.minSdk ?: 24L).toString()) }
    var permissions by remember(existingApp) { mutableStateOf(existingApp?.permissions ?: emptyList()) }
    var changelog by remember(existingApp) { mutableStateOf(existingApp?.changelog.orEmpty()) }
    var isBeta by remember(existingApp) { mutableStateOf(existingApp?.hasBeta ?: false) }

    val apkPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) developerViewModel.inspectPickedApk(uri)
    }

    LaunchedEffect(uiState.inspectedApkResult) {
        uiState.inspectedApkResult?.let { info ->
            if (info.isValidApk) {
                if (packageName.isBlank()) packageName = info.packageName
                versionName = info.versionName
                versionCode = info.versionCode.toString()
                fileSizeBytes = info.fileSizeBytes.toString()
                minSdk = info.minSdk.toString()
                sha256 = info.sha256
                certSha256 = info.signingCertSha256
                permissions = info.permissions
            }
        }
    }

    LaunchedEffect(uiState.uploadedApkUrl) {
        if (uiState.uploadedApkUrl.isNotBlank()) {
            apkUrl = uiState.uploadedApkUrl
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        ItkodersTopBar(title = if (existingApp == null) strings.submitApp else "Ilovani tahrirlash", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("1. APK Faylini Tahlil Qilish va Yuklash", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*")) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("APK tanlash", maxLines = 1)
                            }
                            if (uiState.inspectedApkFile != null) {
                                Button(
                                    onClick = { developerViewModel.uploadStagedApkToStorage(packageName) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Cloud yuklash", maxLines = 1)
                                }
                            }
                        }
                        if (sha256.isNotBlank()) {
                            Text("SHA-256: $sha256", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }

            item {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Ilova nomi") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = packageName, onValueChange = { packageName = it }, label = { Text("Package Name (masalan: uz.itkoders.app)") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = shortDesc, onValueChange = { shortDesc = it }, label = { Text("Qisqa tavsif") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("To'liq tavsif") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Kategoriya:", style = MaterialTheme.typography.labelLarge)
                LazyRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories, key = { it.id }) { cat ->
                        FilterChip(
                            selected = categoryId == cat.id,
                            onClick = { categoryId = cat.id },
                            label = { Text(cat.nameUz) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = apkUrl, onValueChange = { apkUrl = it }, label = { Text("HTTPS APK URL") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = versionName, onValueChange = { versionName = it }, label = { Text("Versiya") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = versionCode, onValueChange = { versionCode = it }, label = { Text("Version Code") }, modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = changelog, onValueChange = { changelog = it }, label = { Text("O'zgarishlar (Changelog)") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Beta reliz sifatida belgilash")
                    Switch(checked = isBeta, onCheckedChange = { isBeta = it })
                }
            }

            if (uiState.statusMessage != null) {
                item { Text(uiState.statusMessage!!, color = LocalExtendedColors.current.verifiedGreen) }
            }
            if (uiState.errorMessage != null) {
                item { Text(uiState.errorMessage!!, color = MaterialTheme.colorScheme.error) }
            }

            item {
                val catName = categories.firstOrNull { it.id == categoryId }?.nameUz ?: categoryId
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            developerViewModel.submitApplication(
                                existingAppId = existingApp?.id,
                                title = title,
                                packageName = packageName,
                                shortDescription = shortDesc,
                                description = description,
                                categoryId = categoryId,
                                categoryName = catName,
                                apkUrl = apkUrl,
                                sha256 = sha256,
                                signingCertSha256 = certSha256,
                                versionName = versionName,
                                versionCode = versionCode.toLongOrNull() ?: 1L,
                                fileSizeBytes = fileSizeBytes.toLongOrNull() ?: 1024L,
                                minSdk = minSdk.toLongOrNull() ?: 24L,
                                permissions = permissions,
                                changelog = changelog,
                                submitForReview = false,
                                isBetaRelease = isBeta
                            )
                        },
                        enabled = !uiState.isSubmitting,
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) { Text("Qoralama") }

                    Button(
                        onClick = {
                            developerViewModel.submitApplication(
                                existingAppId = existingApp?.id,
                                title = title,
                                packageName = packageName,
                                shortDescription = shortDesc,
                                description = description,
                                categoryId = categoryId,
                                categoryName = catName,
                                apkUrl = apkUrl,
                                sha256 = sha256,
                                signingCertSha256 = certSha256,
                                versionName = versionName,
                                versionCode = versionCode.toLongOrNull() ?: 1L,
                                fileSizeBytes = fileSizeBytes.toLongOrNull() ?: 1024L,
                                minSdk = minSdk.toLongOrNull() ?: 24L,
                                permissions = permissions,
                                changelog = changelog,
                                submitForReview = true,
                                isBetaRelease = isBeta
                            )
                        },
                        enabled = !uiState.isSubmitting,
                        modifier = Modifier.weight(1f).height(50.dp).testTag("submit_app_for_review_btn")
                    ) {
                        if (uiState.isSubmitting) CircularProgressIndicator(modifier = Modifier.size(18.dp))
                        else Text("Moderatsiyaga yuborish")
                    }
                }
            }
        }
    }
}

@Composable
fun SubmissionHistoryScreen(
    developerViewModel: DeveloperViewModel,
    onBack: () -> Unit,
    onEditApp: (String) -> Unit
) {
    val myApps by developerViewModel.myApps.collectAsStateWithLifecycle()
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        ItkodersTopBar(title = "Yuborishlar tarixi", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(myApps, key = { it.id }) { app ->
                GlassCard(modifier = Modifier.fillMaxWidth(), onClick = { onEditApp(app.id) }) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(app.title, style = MaterialTheme.typography.titleMedium)
                            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                Text(app.status, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                        }
                        Text("v${app.versionName} (${app.versionCode}) • ${app.packageName}", style = MaterialTheme.typography.bodySmall)
                        if (app.adminFeedback.isNotBlank()) {
                            Text("Izoh: ${app.adminFeedback}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DeveloperPortfolioScreen(
    developerId: String,
    marketplaceViewModel: MarketplaceViewModel,
    onBack: () -> Unit,
    onOpenApp: (String) -> Unit
) {
    val devs by marketplaceViewModel.verifiedDevelopers.collectAsStateWithLifecycle()
    val apps by marketplaceViewModel.apps.collectAsStateWithLifecycle()
    val downloads by marketplaceViewModel.downloads.collectAsStateWithLifecycle()
    val dev = remember(devs, developerId) { devs.firstOrNull { it.id == developerId || it.userId == developerId } }
    val devApps = remember(apps, developerId) { apps.filter { it.developerId == developerId } }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        ItkodersTopBar(title = dev?.studioName ?: devApps.firstOrNull()?.developerName ?: "Dasturchi profili", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (dev != null) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(dev.studioName, style = MaterialTheme.typography.titleLarge)
                            if (dev.bio.isNotBlank()) Text(dev.bio, style = MaterialTheme.typography.bodyMedium)
                            if (dev.website.isNotBlank()) Text(dev.website, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                        }
                    }
                }
            }
            items(devApps, key = { it.id }) { app ->
                MarketplaceAppRow(
                    app = app,
                    downloadTask = downloads.firstOrNull { it.appId == app.id },
                    onClick = { onOpenApp(app.id) },
                    onDownloadClick = { marketplaceViewModel.startDownload(app) }
                )
            }
        }
    }
}

@Composable
fun DeveloperAnalyticsScreen(
    developerViewModel: DeveloperViewModel,
    onBack: () -> Unit
) {
    val myApps by developerViewModel.myApps.collectAsStateWithLifecycle()
    val totalDownloads = myApps.sumOf { it.downloadCount }
    val avgRating = if (myApps.isEmpty()) 0.0 else myApps.map { it.ratingAvg }.average()

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        ItkodersTopBar(title = "Dasturchi statistikasi", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    GlassCard(modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(FormatUtils.formatDownloads(totalDownloads), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text("Jami yuklamalar", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    GlassCard(modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("%.1f ★".format(avgRating), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text("O'rtacha reyting", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            items(myApps, key = { it.id }) { app ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.title, style = MaterialTheme.typography.titleMedium)
                            Text("${app.status} • v${app.versionName}", style = MaterialTheme.typography.bodySmall)
                        }
                        Text("${app.downloadCount} yuklama", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.tertiary)
                    }
                }
            }
        }
    }
}

@Composable
fun BetaManagementScreen(
    developerViewModel: DeveloperViewModel,
    onBack: () -> Unit,
    onEditApp: (String) -> Unit
) {
    val myApps by developerViewModel.myApps.collectAsStateWithLifecycle()
    val betaApps = remember(myApps) { myApps.filter { it.hasBeta } }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        ItkodersTopBar(title = "Beta dasturlarni boshqarish", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (betaApps.isEmpty()) {
                item { Text("Faol beta kanallari yo'q. Ilovani tahrirlash orqali Beta relizni yoqing.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(betaApps, key = { it.id }) { app ->
                GlassCard(modifier = Modifier.fillMaxWidth(), onClick = { onEditApp(app.id) }) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("${app.title} • Beta v${app.betaVersionName}", style = MaterialTheme.typography.titleMedium)
                        Text("Asosiy: v${app.versionName} • Code: ${app.betaVersionCode}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
