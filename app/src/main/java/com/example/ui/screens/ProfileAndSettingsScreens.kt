package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.data.repository.AuthRepository
import com.example.ui.components.GlassCard
import com.example.ui.components.ItkodersAppLogo
import com.example.ui.components.ItkodersTopBar
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.theme.NeonViolet
import com.example.ui.viewmodel.AiAssistantUiState
import com.example.ui.viewmodel.AiAssistantViewModel
import com.example.ui.viewmodel.MarketplaceViewModel
import kotlinx.coroutines.launch

@Composable
fun UserProfileScreen(
    viewModel: MarketplaceViewModel,
    authRepository: AuthRepository,
    onSignIn: () -> Unit,
    onOpenAccountSettings: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenCollections: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAiAssistant: () -> Unit,
    onOpenDeveloperCenter: () -> Unit,
    onOpenSuperAdmin: () -> Unit,
    onOpenLanguage: () -> Unit,
    onOpenTheme: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenPrivacySecurity: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val strings = LocalAppStrings.current
    val ext = LocalExtendedColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val user by viewModel.currentUser.collectAsStateWithLifecycle()
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isSuperAdmin.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ItkodersTopBar(title = strings.navProfile) }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (user?.photoUrl != null) {
                            AsyncImage(
                                model = user?.photoUrl,
                                contentDescription = user?.displayName,
                                modifier = Modifier.size(62.dp).clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Surface(modifier = Modifier.size(62.dp), shape = CircleShape, color = ElectricBlue.copy(alpha = 0.2f)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.AccountCircle, contentDescription = null, modifier = Modifier.size(38.dp), tint = CyberCyan)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile?.displayName ?: user?.displayName ?: strings.welcomeGuest,
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = user?.email ?: strings.completelyFree,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (isAdmin) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Surface(shape = RoundedCornerShape(8.dp), color = ext.violetGlow.copy(alpha = 0.2f)) {
                                    Text("SUPER ADMIN", style = MaterialTheme.typography.labelSmall, color = ext.violetGlow, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                }
                            }
                        }
                    }

                    if (user == null) {
                        Button(
                            onClick = onSignIn,
                            modifier = Modifier.fillMaxWidth().testTag("profile_sign_in_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(strings.signInWithGoogle)
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = onOpenAccountSettings, modifier = Modifier.weight(1f)) {
                                Text(strings.accountSettings, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    authRepository.signOut(credentialManager, scope) {
                                        viewModel.showMessage("Hisobdan chiqildi")
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(strings.signOut, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        if (isAdmin) {
            item {
                ProfileMenuRow(
                    icon = Icons.Filled.AdminPanelSettings,
                    title = strings.superAdminPanel,
                    subtitle = "Ilovalarni tasdiqlash, foydalanuvchilar, loglar",
                    accent = ext.violetGlow,
                    onClick = onOpenSuperAdmin,
                    tag = "menu_super_admin"
                )
            }
        }

        item {
            ProfileMenuRow(
                icon = Icons.Filled.AutoAwesome,
                title = strings.aiAssistant,
                subtitle = "Ilova tavsiyasi va AI maslahatchi",
                accent = CyberCyan,
                onClick = onOpenAiAssistant,
                tag = "menu_ai_assistant"
            )
        }
        item {
            ProfileMenuRow(
                icon = Icons.Filled.Code,
                title = strings.developerCenter,
                subtitle = "Bepul ilova nashr qilish va statistika",
                accent = ElectricBlue,
                onClick = { if (user == null) onSignIn() else onOpenDeveloperCenter() },
                tag = "menu_developer_center"
            )
        }
        item {
            ProfileMenuRow(
                icon = Icons.Filled.Favorite,
                title = strings.favorites,
                subtitle = strings.favoriteFolders,
                onClick = onOpenFavorites,
                tag = "menu_favorites"
            )
        }
        item {
            ProfileMenuRow(
                icon = Icons.Filled.CollectionsBookmark,
                title = strings.collections,
                subtitle = "Redaksiya to'plamlari",
                onClick = onOpenCollections,
                tag = "menu_collections"
            )
        }
        item {
            ProfileMenuRow(
                icon = Icons.Filled.Notifications,
                title = strings.notifications,
                subtitle = strings.notificationSettings,
                onClick = onOpenNotifications,
                tag = "menu_notifications"
            )
        }
        item {
            ProfileMenuRow(
                icon = Icons.Filled.Language,
                title = strings.languageTitle,
                subtitle = prefs.language.nativeLabel,
                onClick = onOpenLanguage,
                tag = "menu_language"
            )
        }
        item {
            ProfileMenuRow(
                icon = Icons.Filled.DarkMode,
                title = strings.themeTitle,
                subtitle = prefs.themeMode.name,
                onClick = onOpenTheme,
                tag = "menu_theme"
            )
        }
        item {
            ProfileMenuRow(
                icon = Icons.Filled.Settings,
                title = strings.notificationSettings,
                subtitle = "Yangilanish va xavfsizlik xabarlari",
                onClick = onOpenNotificationSettings,
                tag = "menu_notif_settings"
            )
        }
        item {
            ProfileMenuRow(
                icon = Icons.Filled.PrivacyTip,
                title = strings.privacySecurity,
                subtitle = "SHA-256, Wi-Fi yuklash, shaxsiy ma'lumotlar",
                onClick = onOpenPrivacySecurity,
                tag = "menu_privacy"
            )
        }
        item {
            ProfileMenuRow(
                icon = Icons.Filled.Info,
                title = strings.aboutStore,
                subtitle = "ITKODERS APP STORE v1.0.0",
                onClick = onOpenAbout,
                tag = "menu_about"
            )
        }
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color = MaterialTheme.colorScheme.tertiary,
    onClick: () -> Unit,
    tag: String
) {
    GlassCard(modifier = Modifier.fillMaxWidth().testTag(tag), onClick = onClick) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(12.dp), color = accent.copy(alpha = 0.16f), modifier = Modifier.size(42.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = title, tint = accent)
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun AccountSettingsScreen(
    viewModel: MarketplaceViewModel,
    authRepository: AuthRepository,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val user by viewModel.currentUser.collectAsStateWithLifecycle()
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    var displayName by remember(profile) { mutableStateOf(profile?.displayName ?: user?.displayName.orEmpty()) }
    var confirmDelete by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        ItkodersTopBar(title = strings.accountSettings, onBack = onBack)
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                label = { Text("Ko'rinadigan ism") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Button(
                onClick = {
                    val uid = user?.uid ?: return@Button
                    scope.launch {
                        authRepository.updateUserProfilePreferences(uid, displayName = displayName)
                            .onSuccess { viewModel.showMessage("Profil yangilandi") }
                            .onFailure { viewModel.showMessage(it.localizedMessage ?: "Xatolik") }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(strings.submit)
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = { confirmDelete = true },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.Filled.DeleteForever, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.deleteAccount)
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(strings.deleteAccount) },
            text = { Text(strings.deleteAccountConfirm) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        scope.launch {
                            authRepository.deleteAccount(credentialManager)
                                .onSuccess { onBack() }
                                .onFailure { viewModel.showMessage(it.localizedMessage ?: "Qayta kirib o'chiring") }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(strings.deleteAccount) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(strings.cancel) } }
        )
    }
}

@Composable
fun AiAssistantScreen(
    aiViewModel: AiAssistantViewModel,
    marketplaceViewModel: MarketplaceViewModel,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val prefs by marketplaceViewModel.preferences.collectAsStateWithLifecycle()
    val apps by marketplaceViewModel.apps.collectAsStateWithLifecycle()
    val messages by aiViewModel.messages.collectAsStateWithLifecycle()
    val uiState by aiViewModel.uiState.collectAsStateWithLifecycle()
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        ItkodersTopBar(
            title = strings.aiAssistant,
            onBack = onBack,
            actions = {
                IconButton(onClick = { aiViewModel.clearChat() }) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear chat")
                }
            }
        )

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = CyberCyan)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.aiAssistant, style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                text = "Salom! Menga qanday bepul Android ilova kerakligini yozing — masalan: 'ofis va PDF uchun ilova', 'dasturlash o'rganish', yoki 'xavfsizlik vositalari'.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (msg.isUser) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (msg.isUser) ElectricBlue else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.padding(
                            start = if (msg.isUser) 44.dp else 0.dp,
                            end = if (msg.isUser) 0.dp else 44.dp
                        )
                    ) {
                        Text(
                            text = msg.text,
                            color = if (msg.isUser) Color.White else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            if (uiState == AiAssistantUiState.Loading) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("AI tahlil qilmoqda...", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (uiState is AiAssistantUiState.Error) {
                item {
                    Text(
                        text = (uiState as AiAssistantUiState.Error).message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text(strings.aiPromptHint) },
                modifier = Modifier.weight(1f).testTag("ai_prompt_input"),
                shape = RoundedCornerShape(16.dp),
                maxLines = 3
            )
            Surface(
                onClick = {
                    val prompt = input
                    input = ""
                    aiViewModel.sendPrompt(prompt, apps, prefs.language.code)
                },
                shape = CircleShape,
                color = ElectricBlue,
                modifier = Modifier.size(48.dp).testTag("ai_send_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.aiSend, tint = Color.White)
                }
            }
        }
    }
}

@Composable
fun LanguageSelectionScreen(
    viewModel: MarketplaceViewModel,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        ItkodersTopBar(title = strings.languageTitle, onBack = onBack)
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AppLanguage.entries.forEach { lang ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth().testTag("lang_option_${lang.code}"),
                    onClick = { viewModel.setLanguage(lang) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(lang.nativeLabel, style = MaterialTheme.typography.titleMedium)
                            Text(lang.code.uppercase(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        RadioButton(selected = prefs.language == lang, onClick = { viewModel.setLanguage(lang) })
                    }
                }
            }
        }
    }
}

@Composable
fun ThemeSelectionScreen(
    viewModel: MarketplaceViewModel,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val options = listOf(
        AppThemeMode.DARK to strings.darkPremium,
        AppThemeMode.LIGHT to strings.lightPremium,
        AppThemeMode.SYSTEM to strings.systemTheme
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        ItkodersTopBar(title = strings.themeTitle, onBack = onBack)
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            options.forEach { (mode, title) ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth().testTag("theme_option_${mode.wire}"),
                    onClick = { viewModel.setThemeMode(mode) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(title, style = MaterialTheme.typography.titleMedium)
                        RadioButton(selected = prefs.themeMode == mode, onClick = { viewModel.setThemeMode(mode) })
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationSettingsScreen(
    viewModel: MarketplaceViewModel,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    var permissionGranted by remember { mutableStateOf(Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionGranted = granted
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        ItkodersTopBar(title = strings.notificationSettings, onBack = onBack)
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permissionGranted) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Android bildirishnoma ruxsati", modifier = Modifier.weight(1f))
                        Button(onClick = { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                            Text("Ruxsat berish")
                        }
                    }
                }
            }
            PrefToggleCard("Ilova yangilanishlari", prefs.notifyUpdates) { v ->
                viewModel.updatePrivacyAndNotificationPrefs(prefs.personalizedRecs, prefs.wifiOnlyDownloads, v, prefs.notifyNewApps, prefs.notifySecurity, prefs.accessibleLargeText)
            }
            PrefToggleCard("Yangi ilovalar va aksiyalar", prefs.notifyNewApps) { v ->
                viewModel.updatePrivacyAndNotificationPrefs(prefs.personalizedRecs, prefs.wifiOnlyDownloads, prefs.notifyUpdates, v, prefs.notifySecurity, prefs.accessibleLargeText)
            }
            PrefToggleCard("Xavfsizlik ogohlantirishlari", prefs.notifySecurity) { v ->
                viewModel.updatePrivacyAndNotificationPrefs(prefs.personalizedRecs, prefs.wifiOnlyDownloads, prefs.notifyUpdates, prefs.notifyNewApps, v, prefs.accessibleLargeText)
            }
        }
    }
}

@Composable
fun PrivacySecuritySettingsScreen(
    viewModel: MarketplaceViewModel,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        ItkodersTopBar(title = strings.privacySecurity, onBack = onBack)
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = LocalExtendedColors.current.verifiedGreen)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Har bir yuklangan APK SHA-256 checksum, Package ID va signing certificate orqali tekshiriladi.", style = MaterialTheme.typography.bodyMedium)
                }
            }
            PrefToggleCard("Shaxsiylashtirilgan tavsiyalar", prefs.personalizedRecs) { v ->
                viewModel.updatePrivacyAndNotificationPrefs(v, prefs.wifiOnlyDownloads, prefs.notifyUpdates, prefs.notifyNewApps, prefs.notifySecurity, prefs.accessibleLargeText)
            }
            PrefToggleCard("Faqat Wi-Fi orqali yuklab olish", prefs.wifiOnlyDownloads) { v ->
                viewModel.updatePrivacyAndNotificationPrefs(prefs.personalizedRecs, v, prefs.notifyUpdates, prefs.notifyNewApps, prefs.notifySecurity, prefs.accessibleLargeText)
            }
            PrefToggleCard("Katta va o'qishga qulay shrift", prefs.accessibleLargeText) { v ->
                viewModel.updatePrivacyAndNotificationPrefs(prefs.personalizedRecs, prefs.wifiOnlyDownloads, prefs.notifyUpdates, prefs.notifyNewApps, prefs.notifySecurity, v)
            }
        }
    }
}

@Composable
private fun PrefToggleCard(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
fun AboutStoreScreen(onBack: () -> Unit) {
    val strings = LocalAppStrings.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        ItkodersTopBar(title = strings.aboutStore, onBack = onBack)
        Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth().height(170.dp)
            ) {
                Box {
                    Image(
                        painter = painterResource(id = R.drawable.img_splash_hero),
                        contentDescription = "ITKODERS Brand Art",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))))
                    )
                    Row(
                        modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ItkodersAppLogo(size = 56.dp, cornerRadius = 16.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(strings.appTitle, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                            Text("v1.0.0 • ${strings.completelyFree}", style = MaterialTheme.typography.bodySmall, color = CyberCyan)
                        }
                    }
                }
            }
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ochiq va xavfsiz Android ekotizimi", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "ITKODERS APP STORE — O'zbekiston va Markaziy Osiyo dasturchilari hamda foydalanuvchilari uchun 100% bepul, reklamasiz va Super Admin tomonidan tekshirilgan Android ilovalar bozori.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("Tillar: O'zbek (Lotin), Русский, English, Тоҷикӣ", style = MaterialTheme.typography.bodySmall)
                    Text("Aloqa: itkoders@gmail.com", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                }
            }
        }
    }
}
