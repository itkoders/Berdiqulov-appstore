package com.example.ui.navigation

import android.net.Uri

object Routes {
    // 1-2: Startup
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"

    // 3-6: Main Discovery
    const val HOME = "home"
    const val CATEGORIES = "categories"
    const val CATEGORY_APPS = "category_apps/{categoryId}"
    const val SEARCH = "search"
    const val SEARCH_RESULTS = "search_results?query={query}&section={section}"

    // 7-9: App Details & Comparison
    const val APP_DETAILS = "app_details/{appId}"
    const val SCREENSHOT_VIEWER = "screenshot_viewer/{appId}/{initialIndex}"
    const val COMPARE_APPS = "compare_apps?leftId={leftId}&rightId={rightId}"

    // 10-13: Downloads & Updates
    const val DOWNLOADS = "downloads"
    const val DOWNLOAD_MANAGER = "download_manager"
    const val DOWNLOAD_HISTORY = "download_history"
    const val UPDATE_CENTER = "update_center"

    // 14-17: Favorites, Collections, Notifications
    const val FAVORITES = "favorites"
    const val FAVORITE_FOLDERS = "favorite_folders"
    const val COLLECTIONS = "collections"
    const val NOTIFICATIONS = "notifications"

    // 18-20: Profile & Auth
    const val PROFILE = "profile"
    const val GOOGLE_LOGIN = "google_login"
    const val ACCOUNT_SETTINGS = "account_settings"

    // 21-28: Developer Center
    const val DEVELOPER_REGISTER = "developer_register"
    const val DEVELOPER_DASHBOARD = "developer_dashboard"
    const val SUBMIT_APP = "submit_app"
    const val EDIT_APP = "edit_app/{appId}"
    const val SUBMISSION_HISTORY = "submission_history"
    const val DEVELOPER_PORTFOLIO = "developer_portfolio/{developerId}"
    const val DEVELOPER_ANALYTICS = "developer_analytics"
    const val BETA_MANAGEMENT = "beta_management"
    const val DEVELOPER_IDE_STUDIO = "developer_ide_studio"

    // 29-41: Super Admin Panel
    const val ADMIN_DASHBOARD = "admin_dashboard"
    const val ADMIN_MODERATION = "admin_moderation"
    const val ADMIN_USERS = "admin_users"
    const val ADMIN_DEVELOPERS = "admin_developers"
    const val ADMIN_TARIFFS = "admin_tariffs"
    const val ADMIN_STORE_UPDATES = "admin_store_updates"
    const val ADMIN_CATEGORIES = "admin_categories"
    const val ADMIN_BANNERS = "admin_banners"
    const val ADMIN_REVIEWS = "admin_reviews"
    const val ADMIN_REPORTS = "admin_reports"
    const val ADMIN_ANALYTICS = "admin_analytics"
    const val ADMIN_LOGS = "admin_logs"
    const val ADMIN_ANNOUNCEMENTS = "admin_announcements"

    // 40-45: AI & Settings
    const val AI_ASSISTANT = "ai_assistant"
    const val LANGUAGE_SELECTION = "language_selection"
    const val THEME_SELECTION = "theme_selection"
    const val NOTIFICATION_SETTINGS = "notification_settings"
    const val ABOUT_STORE = "about_store"
    const val PRIVACY_SECURITY = "privacy_security"

    fun appDetails(appId: String) = "app_details/${Uri.encode(appId)}"
    fun categoryApps(categoryId: String) = "category_apps/${Uri.encode(categoryId)}"
    fun searchResults(query: String = "", section: String = "") =
        "search_results?query=${Uri.encode(query)}&section=${Uri.encode(section)}"
    fun screenshotViewer(appId: String, index: Int) = "screenshot_viewer/${Uri.encode(appId)}/$index"
    fun compareApps(leftId: String = "", rightId: String = "") =
        "compare_apps?leftId=${Uri.encode(leftId)}&rightId=${Uri.encode(rightId)}"
    fun editApp(appId: String) = "edit_app/${Uri.encode(appId)}"
    fun developerPortfolio(developerId: String) = "developer_portfolio/${Uri.encode(developerId)}"
}
