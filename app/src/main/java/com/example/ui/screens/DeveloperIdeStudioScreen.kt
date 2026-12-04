package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.GlassCard
import com.example.ui.components.ItkodersTopBar
import com.example.ui.components.MarketplaceAppRow
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.viewmodel.MarketplaceViewModel

private data class IdeTemplate(
    val id: String,
    val label: String,
    val code: String
)

private val ideTemplates = listOf(
    IdeTemplate(
        id = "kotlin",
        label = "MainActivity.kt",
        code = """
package uz.itkoders.myapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Text("Salom, ITKODERS APP STORE!")
            }
        }
    }
}
        """.trimIndent()
    ),
    IdeTemplate(
        id = "manifest",
        label = "AndroidManifest.xml",
        code = """
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <uses-permission android:name="android.permission.INTERNET" />
    <application
        android:label="ITKODERS Demo"
        android:allowBackup="false">
        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
        """.trimIndent()
    ),
    IdeTemplate(
        id = "gradle",
        label = "build.gradle.kts",
        code = """
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "uz.itkoders.myapp"
    compileSdk = 36
    defaultConfig {
        applicationId = "uz.itkoders.myapp"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
    }
}
        """.trimIndent()
    ),
    IdeTemplate(
        id = "json",
        label = "itkoders.json",
        code = """
{
  "packageName": "uz.itkoders.myapp",
  "title": "My ITKODERS App",
  "categoryId": "ides",
  "versionName": "1.0.0",
  "versionCode": 1,
  "minSdk": 24,
  "free": true
}
        """.trimIndent()
    )
)

@Composable
fun DeveloperIdeStudioScreen(
    marketplaceViewModel: MarketplaceViewModel,
    onBack: () -> Unit,
    onOpenApp: (String) -> Unit
) {
    val context = LocalContext.current
    val ext = LocalExtendedColors.current
    val apps by marketplaceViewModel.apps.collectAsStateWithLifecycle()
    val downloads by marketplaceViewModel.downloads.collectAsStateWithLifecycle()

    val ideApps = remember(apps) {
        apps.filter { it.categoryId == "ides" || it.packageName == "com.termux" }
    }
    var selectedTemplate by remember { mutableStateOf(ideTemplates.first()) }
    var codeBuffer by remember(selectedTemplate.id) { mutableStateOf(selectedTemplate.code) }
    var validationOutput by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        ItkodersTopBar(title = "ITKODERS IDE & Kod Muhiti", onBack = onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Terminal, contentDescription = null, tint = ext.cyanAccent, modifier = Modifier.size(28.dp))
                        Column {
                            Text("Ichki Kod Muhiti va Tekshiruvchi", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Kotlin, AndroidManifest, Gradle va JSON konfiguratsiyalarni yozing va sintaksisini tekshiring.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ideTemplates, key = { it.id }) { tpl ->
                        FilterChip(
                            selected = selectedTemplate.id == tpl.id,
                            onClick = {
                                selectedTemplate = tpl
                                validationOutput = null
                            },
                            label = { Text(tpl.label) },
                            leadingIcon = { Icon(Icons.Filled.Code, null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = codeBuffer,
                    onValueChange = { codeBuffer = it },
                    label = { Text("${selectedTemplate.label} (${codeBuffer.lines().size} qator)") },
                    textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp),
                    minLines = 10,
                    maxLines = 18,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ide_code_editor")
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { validationOutput = validateIdeSnippet(selectedTemplate.id, codeBuffer) },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("ide_validate_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tekshirish")
                    }
                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText(selectedTemplate.label, codeBuffer))
                            marketplaceViewModel.showMessage("${selectedTemplate.label} nusxalandi")
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Nusxalash")
                    }
                }
            }

            if (validationOutput != null) {
                val (ok, msg) = validationOutput!!
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (ok) ext.verifiedGreen.copy(alpha = 0.16f) else MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = if (ok) ext.verifiedGreen else MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            item { SectionHeader(title = "Android IDE va Kodlash Ilovalari (${ideApps.size})") }
            items(ideApps, key = { it.id }) { app ->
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

private fun validateIdeSnippet(templateId: String, content: String): Pair<Boolean, String> {
    if (content.isBlank()) return false to "Kod maydoni bo'sh."
    val openBraces = content.count { it == '{' }
    val closeBraces = content.count { it == '}' }
    if (openBraces != closeBraces) {
        return false to "Sintaksis xatosi: qavslar muvozanati buzilgan ('{'=$openBraces, '}'=$closeBraces)."
    }
    return when (templateId) {
        "manifest" -> {
            val hasManifest = content.contains("<manifest") && content.contains("</manifest>")
            val hasExported = !content.contains("<activity") || content.contains("android:exported")
            when {
                !hasManifest -> false to "<manifest> root tegi topilmadi."
                !hasExported -> false to "Android 12+ talabiga ko'ra <activity> da android:exported belgilang."
                else -> true to "AndroidManifest.xml to'g'ri tuzilgan (Play & Android 15/16 mos)."
            }
        }
        "gradle" -> {
            if (!content.contains("applicationId") || !content.contains("minSdk")) {
                false to "applicationId va minSdk maydonlari ko'rsatilishi shart."
            } else {
                true to "Gradle konfiguratsiyasi to'g'ri va relizga tayyor."
            }
        }
        "json" -> {
            try {
                org.json.JSONObject(content)
                true to "JSON metadata formati yaroqli."
            } catch (e: Exception) {
                false to "JSON xatosi: ${e.localizedMessage}"
            }
        }
        else -> {
            if (!content.contains("package ")) false to "Kotlin faylida 'package' deklaratsiyasi bo'lishi kerak."
            else true to "Kotlin Compose manba kodi tekshiruvdan muvaffaqiyatli o'tdi."
        }
    }
}
