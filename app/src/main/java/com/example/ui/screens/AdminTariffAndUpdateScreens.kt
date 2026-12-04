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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.BuildConfig
import com.example.domain.model.AppStatus
import com.example.domain.model.MarketplaceApp
import com.example.domain.model.StoreReleaseInfo
import com.example.domain.model.TariffPlan
import com.example.ui.components.GlassCard
import com.example.ui.components.ItkodersTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.MarketplaceViewModel

@Composable
fun TariffManagementScreen(
    adminViewModel: AdminViewModel,
    onBack: () -> Unit
) {
    val ext = LocalExtendedColors.current
    val plans by adminViewModel.tariffPlans.collectAsStateWithLifecycle()
    val statusMsg by adminViewModel.statusMessage.collectAsStateWithLifecycle()
    var editingPlan by remember { mutableStateOf<TariffPlan?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        ItkodersTopBar(
            title = "Tarif Rejalar va Limitlar",
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = {
                        editingPlan = TariffPlan(
                            id = "",
                            name = "",
                            description = "",
                            priceLabel = "Bepul",
                            maxAppsAllowed = 10L,
                            maxApkSizeMb = 150L,
                            maxDailyUploads = 5L,
                            sortOrder = (plans.size + 1).toLong()
                        )
                    },
                    modifier = Modifier.testTag("add_tariff_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Yangi tarif")
                }
            }
        )

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (statusMsg != null) {
                item {
                    Text(statusMsg!!, color = ext.verifiedGreen, style = MaterialTheme.typography.bodySmall)
                }
            }
            item {
                Button(
                    onClick = {
                        editingPlan = TariffPlan(
                            id = "",
                            name = "",
                            description = "",
                            priceLabel = "Bepul",
                            maxAppsAllowed = 10L,
                            maxApkSizeMb = 150L,
                            maxDailyUploads = 5L,
                            sortOrder = (plans.size + 1).toLong()
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Yangi Tarif Reja Yaratish")
                }
            }

            items(plans, key = { it.id }) { plan ->
                GlassCard(modifier = Modifier.fillMaxWidth(), onClick = { editingPlan = plan }) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(plan.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(plan.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Surface(shape = RoundedCornerShape(8.dp), color = ext.cyanAccent.copy(alpha = 0.16f)) {
                                Text(plan.priceLabel, color = ext.cyanAccent, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                        Text(
                            text = "Max ilova: ${plan.maxAppsAllowed} • Max APK: ${plan.maxApkSizeMb} MB • Kunlik: ${plan.maxDailyUploads}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = "Beta: ${if (plan.betaChannelEnabled) "Ha" else "Yo'q"} • Tezkor moderatsiya: ${if (plan.priorityModeration) "Ha" else "Yo'q"} • Faol: ${if (plan.active) "Ha" else "Yo'q"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = { editingPlan = plan }) {
                                Icon(Icons.Filled.Edit, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Limitlarni tahrirlash")
                            }
                            if (plan.id != "plan_starter") {
                                Spacer(modifier = Modifier.width(8.dp))
                                IconButton(onClick = { adminViewModel.deleteTariffPlan(plan.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "O'chirish", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingPlan?.let { target ->
        var name by remember(target) { mutableStateOf(target.name) }
        var desc by remember(target) { mutableStateOf(target.description) }
        var priceLabel by remember(target) { mutableStateOf(target.priceLabel) }
        var maxApps by remember(target) { mutableStateOf(target.maxAppsAllowed.toString()) }
        var maxMb by remember(target) { mutableStateOf(target.maxApkSizeMb.toString()) }
        var maxDaily by remember(target) { mutableStateOf(target.maxDailyUploads.toString()) }
        var betaEnabled by remember(target) { mutableStateOf(target.betaChannelEnabled) }
        var priorityMod by remember(target) { mutableStateOf(target.priorityModeration) }
        var analyticsEnabled by remember(target) { mutableStateOf(target.analyticsAccess) }
        var active by remember(target) { mutableStateOf(target.active) }

        AlertDialog(
            onDismissRequest = { editingPlan = null },
            title = { Text(if (target.id.isBlank()) "Yangi Tarif Reja" else "Tarif Limitlarini Boshqarish") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Tarif nomi") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Tavsif") }, maxLines = 2)
                    OutlinedTextField(value = priceLabel, onValueChange = { priceLabel = it }, label = { Text("Tarif yorlig'i (masalan: Bepul / VIP)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = maxApps, onValueChange = { maxApps = it }, label = { Text("Max ilova") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = maxMb, onValueChange = { maxMb = it }, label = { Text("Max MB") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = maxDaily, onValueChange = { maxDaily = it }, label = { Text("Kunlik") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Beta kanal ruxsati", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = betaEnabled, onCheckedChange = { betaEnabled = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Tezkor moderatsiya", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = priorityMod, onCheckedChange = { priorityMod = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Faol tarif", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        adminViewModel.saveTariffPlan(
                            target.copy(
                                name = name,
                                description = desc,
                                priceLabel = priceLabel.ifBlank { "Bepul" },
                                maxAppsAllowed = maxApps.toLongOrNull()?.coerceIn(1L, 10000L) ?: 5L,
                                maxApkSizeMb = maxMb.toLongOrNull()?.coerceIn(1L, 2048L) ?: 100L,
                                maxDailyUploads = maxDaily.toLongOrNull()?.coerceIn(1L, 1000L) ?: 3L,
                                betaChannelEnabled = betaEnabled,
                                priorityModeration = priorityMod,
                                analyticsAccess = analyticsEnabled,
                                active = active
                            )
                        )
                        editingPlan = null
                    },
                    enabled = name.trim().length >= 2
                ) { Text("Saqlash") }
            },
            dismissButton = { TextButton(onClick = { editingPlan = null }) { Text("Bekor qilish") } }
        )
    }
}

@Composable
fun StoreUpdatesManagementScreen(
    adminViewModel: AdminViewModel,
    marketplaceViewModel: MarketplaceViewModel,
    onBack: () -> Unit
) {
    val ext = LocalExtendedColors.current
    val apps by adminViewModel.allApps.collectAsStateWithLifecycle()
    val latestRelease by marketplaceViewModel.latestStoreRelease.collectAsStateWithLifecycle()
    val statusMsg by adminViewModel.statusMessage.collectAsStateWithLifecycle()

    var versionName by remember(latestRelease) { mutableStateOf(latestRelease?.versionName ?: "1.1.0") }
    var versionCode by remember(latestRelease) { mutableStateOf(((latestRelease?.versionCode ?: BuildConfig.VERSION_CODE.toLong()) + 1L).toString()) }
    var apkUrl by remember(latestRelease) { mutableStateOf(latestRelease?.apkUrl?.ifBlank { "https://itkoders.store/releases/itkoders-store.apk" } ?: "https://itkoders.store/releases/itkoders-store.apk") }
    var changelog by remember(latestRelease) { mutableStateOf("Play Market uslubida avtomatik yangilash, IDE Studio va Admin nazorati.") }
    var mandatory by remember(latestRelease) { mutableStateOf(latestRelease?.mandatory ?: false) }

    var bumpTargetApp by remember { mutableStateOf<MarketplaceApp?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        ItkodersTopBar(title = "Store va Ilova Yangilanishlari", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (statusMsg != null) {
                item { Text(statusMsg!!, color = ext.verifiedGreen, style = MaterialTheme.typography.bodySmall) }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.SystemUpdate, contentDescription = null, tint = ext.verifiedGreen)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ITKODERS APP STORE Yangi Versiya Chiqarish", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            "Joriy Store versiyasi: v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = versionName, onValueChange = { versionName = it }, label = { Text("Yangi versiya") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = versionCode, onValueChange = { versionCode = it }, label = { Text("Version Code") }, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(value = apkUrl, onValueChange = { apkUrl = it }, label = { Text("HTTPS Store APK URL") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = changelog, onValueChange = { changelog = it }, label = { Text("Yangilanish tavsifi") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Majburiy yangilanish (Play Market popup)")
                            Switch(checked = mandatory, onCheckedChange = { mandatory = it })
                        }
                        Button(
                            onClick = {
                                adminViewModel.publishStoreRelease(
                                    StoreReleaseInfo(
                                        id = "latest",
                                        versionName = versionName,
                                        versionCode = versionCode.toLongOrNull() ?: (BuildConfig.VERSION_CODE + 1L),
                                        apkUrl = apkUrl,
                                        changelog = changelog,
                                        fileSizeBytes = 18_500_000L,
                                        mandatory = mandatory,
                                        active = true
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ext.verifiedGreen),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Store Yangilanishini Nashr Qilish", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item { SectionHeader(title = "Katalog Ilovalari uchun Yangilanish Chiqarish") }
            items(apps.filter { it.parsedStatus == AppStatus.APPROVED }, key = { it.id }) { app ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.title, style = MaterialTheme.typography.titleMedium)
                            Text("Hozirgi: v${app.versionName} (${app.versionCode})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                        }
                        Button(onClick = { bumpTargetApp = app }) {
                            Text("Yangilash")
                        }
                    }
                }
            }
        }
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
fun AppUpdatePublishDialog(
    app: MarketplaceApp,
    onDismiss: () -> Unit,
    onPublish: (String, Long, String, String) -> Unit
) {
    var vName by remember(app) { mutableStateOf("${app.versionName}.1") }
    var vCode by remember(app) { mutableStateOf((app.versionCode + 1L).toString()) }
    var apkUrl by remember(app) { mutableStateOf(app.apkUrl) }
    var log by remember(app) { mutableStateOf("Tezlik oshirildi va yangi xavfsizlik tuzatishlari qo'shildi.") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${app.title}: Yangi Versiya") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = vName, onValueChange = { vName = it }, label = { Text("Yangi versiya nomi") }, singleLine = true)
                OutlinedTextField(value = vCode, onValueChange = { vCode = it }, label = { Text("Yangi Version Code") }, singleLine = true)
                OutlinedTextField(value = apkUrl, onValueChange = { apkUrl = it }, label = { Text("HTTPS APK URL") }, singleLine = true)
                OutlinedTextField(value = log, onValueChange = { log = it }, label = { Text("Changelog") }, minLines = 2)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onPublish(
                        vName,
                        vCode.toLongOrNull() ?: (app.versionCode + 1L),
                        apkUrl,
                        log
                    )
                },
                enabled = vName.isNotBlank()
            ) { Text("Chiqarish") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Bekor qilish") } }
    )
}
