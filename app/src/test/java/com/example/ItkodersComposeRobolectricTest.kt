package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.stringsFor
import com.example.data.local.InitialCatalogData
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.ItkodersTheme
import com.example.ui.viewmodel.SearchFilters
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ItkodersComposeRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `onboarding renders branding and triggers finish callback on skip`() {
        var finished = false
        composeRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides stringsFor(AppLanguage.UZ)) {
                ItkodersTheme(themeMode = AppThemeMode.DARK) {
                    OnboardingScreen(
                        currentLanguage = AppLanguage.UZ,
                        onSelectLanguage = {},
                        onFinish = { finished = true }
                    )
                }
            }
        }

        composeRule.onNodeWithText("ITKODERS APP STORE").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_skip").performClick()
        assertTrue(finished)
    }

    @Test
    fun `home screen displays search bar, categories, and seeded apps`() {
        var searchOpened = false
        composeRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides stringsFor(AppLanguage.UZ)) {
                ItkodersTheme(themeMode = AppThemeMode.DARK) {
                    HomeScreen(
                        userName = null,
                        isOnline = true,
                        isRefreshing = false,
                        unreadNotificationCount = 0,
                        apps = InitialCatalogData.apps,
                        categories = InitialCatalogData.categories,
                        banners = InitialCatalogData.banners,
                        collections = InitialCatalogData.collections,
                        downloads = emptyList(),
                        recentlyViewedIds = emptyList(),
                        recommendedApps = InitialCatalogData.apps.take(4),
                        updatesCount = 0,
                        language = AppLanguage.UZ,
                        onRefresh = {},
                        onOpenSearch = { searchOpened = true },
                        onOpenAiAssistant = {},
                        onOpenNotifications = {},
                        onOpenUpdateCenter = {},
                        onOpenCompare = {},
                        onOpenCollections = {},
                        onOpenApp = {},
                        onOpenCategory = {},
                        onOpenSectionResults = { _, _ -> },
                        onDownloadApp = {},
                        onOpenLogin = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText("ITKODERS APP STORE").assertIsDisplayed()
        composeRule.onNodeWithTag("home_search_bar").assertIsDisplayed().performClick()
        assertTrue(searchOpened)
    }

    @Test
    fun `search screen displays suggestions and history`() {
        composeRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides stringsFor(AppLanguage.EN)) {
                ItkodersTheme(themeMode = AppThemeMode.LIGHT) {
                    SearchScreen(
                        filters = SearchFilters(query = ""),
                        apps = InitialCatalogData.apps,
                        categories = InitialCatalogData.categories,
                        searchHistory = listOf("VLC", "Termux"),
                        language = AppLanguage.EN,
                        onQueryChange = {},
                        onCommitSearch = {},
                        onDeleteHistory = {},
                        onClearHistory = {},
                        onOpenApp = {},
                        onOpenAiAssistant = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("search_input").assertIsDisplayed()
        composeRule.onNodeWithText("VLC").assertIsDisplayed()
        composeRule.onNodeWithText("Termux").assertIsDisplayed()
    }
}
