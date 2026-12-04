package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.i18n.AppLanguage
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "itkoders_prefs")

data class LocalAppPreferences(
    val language: AppLanguage = AppLanguage.UZ,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val onboardingCompleted: Boolean = false,
    val personalizedRecs: Boolean = true,
    val wifiOnlyDownloads: Boolean = false,
    val notifyUpdates: Boolean = true,
    val notifyNewApps: Boolean = true,
    val notifySecurity: Boolean = true,
    val accessibleLargeText: Boolean = false
)

class PreferencesManager(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val PERSONALIZED_RECS = booleanPreferencesKey("personalized_recs")
        val WIFI_ONLY = booleanPreferencesKey("wifi_only_downloads")
        val NOTIFY_UPDATES = booleanPreferencesKey("notify_updates")
        val NOTIFY_NEW_APPS = booleanPreferencesKey("notify_new_apps")
        val NOTIFY_SECURITY = booleanPreferencesKey("notify_security")
        val LARGE_TEXT = booleanPreferencesKey("accessible_large_text")
    }

    val preferencesFlow: Flow<LocalAppPreferences> = context.dataStore.data.map { prefs ->
        LocalAppPreferences(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            themeMode = AppThemeMode.fromWire(prefs[Keys.THEME_MODE]),
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
            personalizedRecs = prefs[Keys.PERSONALIZED_RECS] ?: true,
            wifiOnlyDownloads = prefs[Keys.WIFI_ONLY] ?: false,
            notifyUpdates = prefs[Keys.NOTIFY_UPDATES] ?: true,
            notifyNewApps = prefs[Keys.NOTIFY_NEW_APPS] ?: true,
            notifySecurity = prefs[Keys.NOTIFY_SECURITY] ?: true,
            accessibleLargeText = prefs[Keys.LARGE_TEXT] ?: false
        )
    }

    suspend fun setLanguage(lang: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = lang.code }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.wire }
    }

    suspend fun setOnboardingCompleted(done: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun updatePrivacyAndNotifications(
        personalizedRecs: Boolean,
        wifiOnly: Boolean,
        notifyUpdates: Boolean,
        notifyNewApps: Boolean,
        notifySecurity: Boolean,
        accessibleLargeText: Boolean
    ) {
        context.dataStore.edit {
            it[Keys.PERSONALIZED_RECS] = personalizedRecs
            it[Keys.WIFI_ONLY] = wifiOnly
            it[Keys.NOTIFY_UPDATES] = notifyUpdates
            it[Keys.NOTIFY_NEW_APPS] = notifyNewApps
            it[Keys.NOTIFY_SECURITY] = notifySecurity
            it[Keys.LARGE_TEXT] = accessibleLargeText
        }
    }
}
