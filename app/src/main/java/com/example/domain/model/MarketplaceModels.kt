package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

enum class UserRole { USER, DEVELOPER, SUPER_ADMIN }

enum class CreatorApprovalStatus { PENDING, APPROVED, REJECTED }

enum class AppStatus { DRAFT, PENDING, APPROVED, REJECTED, SUSPENDED }

enum class SecurityStatus { VERIFIED, CHECKSUM_ONLY, PENDING_REVIEW, FLAGGED }

enum class ReportStatus { OPEN, REVIEWED, RESOLVED, DISMISSED }

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val role: String = UserRole.USER.name,
    val language: String = "uz",
    val themeMode: String = "DARK",
    val banned: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val parsedRole: UserRole
        get() = enumValues<UserRole>().firstOrNull { it.name == role } ?: UserRole.USER
}

@Keep
@IgnoreExtraProperties
data class DeveloperProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studioName: String = "",
    val bio: String = "",
    val website: String = "",
    val supportEmail: String = "",
    val logoUrl: String = "",
    val approvalStatus: String = CreatorApprovalStatus.PENDING.name,
    val assignedPlanId: String = "plan_starter",
    val adminNote: String = "",
    val verified: Boolean = false,
    val suspended: Boolean = false,
    val totalDownloads: Long = 0L,
    val averageRating: Double = 0.0,
    val appCount: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val parsedApprovalStatus: CreatorApprovalStatus
        get() = enumValues<CreatorApprovalStatus>().firstOrNull { it.name == approvalStatus }
            ?: if (verified) CreatorApprovalStatus.APPROVED else CreatorApprovalStatus.PENDING

    val isApprovedCreator: Boolean
        get() = parsedApprovalStatus == CreatorApprovalStatus.APPROVED && !suspended
}

@Keep
@IgnoreExtraProperties
data class TariffPlan(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val priceLabel: String = "Bepul",
    val maxAppsAllowed: Long = 5L,
    val maxApkSizeMb: Long = 100L,
    val maxDailyUploads: Long = 3L,
    val betaChannelEnabled: Boolean = true,
    val priorityModeration: Boolean = false,
    val analyticsAccess: Boolean = true,
    val active: Boolean = true,
    val sortOrder: Long = 1L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoreReleaseInfo(
    @DocumentId val id: String = "latest",
    val versionName: String = "1.0.0",
    val versionCode: Long = 1L,
    val apkUrl: String = "",
    val sha256: String = "",
    val changelog: String = "",
    val fileSizeBytes: Long = 0L,
    val mandatory: Boolean = false,
    val active: Boolean = true,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MarketplaceApp(
    @DocumentId val id: String = "",
    val packageName: String = "",
    val title: String = "",
    val shortDescription: String = "",
    val description: String = "",
    val developerId: String = "",
    val developerName: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val iconUrl: String = "",
    val apkUrl: String = "",
    val sha256: String = "",
    val signingCertSha256: String = "",
    val versionName: String = "1.0.0",
    val versionCode: Long = 1L,
    val fileSizeBytes: Long = 0L,
    val minAndroidVersion: String = "Android 7.0+",
    val minSdk: Long = 24L,
    val permissions: List<String> = emptyList(),
    val screenshotUrls: List<String> = emptyList(),
    val changelog: String = "",
    val status: String = AppStatus.PENDING.name,
    val securityStatus: String = SecurityStatus.PENDING_REVIEW.name,
    val adminFeedback: String = "",
    val downloadCount: Long = 0L,
    val ratingAvg: Double = 0.0,
    val ratingCount: Long = 0L,
    val featured: Boolean = false,
    val trendingScore: Double = 0.0,
    val editorChoice: Boolean = false,
    val appOfTheDay: Boolean = false,
    val hasBeta: Boolean = false,
    val betaVersionName: String = "",
    val betaVersionCode: Long = 0L,
    val betaApkUrl: String = "",
    val betaSha256: String = "",
    val tags: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val parsedStatus: AppStatus
        get() = enumValues<AppStatus>().firstOrNull { it.name == status } ?: AppStatus.PENDING

    val parsedSecurityStatus: SecurityStatus
        get() = enumValues<SecurityStatus>().firstOrNull { it.name == securityStatus }
            ?: SecurityStatus.PENDING_REVIEW

    fun toCreateMap(includeTimestamps: Boolean = true): Map<String, Any> {
        val base = mutableMapOf<String, Any?>(
            "packageName" to packageName,
            "title" to title,
            "shortDescription" to shortDescription,
            "description" to description,
            "developerId" to developerId,
            "developerName" to developerName,
            "categoryId" to categoryId,
            "categoryName" to categoryName,
            "iconUrl" to iconUrl.ifBlank { null },
            "apkUrl" to apkUrl,
            "sha256" to sha256,
            "signingCertSha256" to signingCertSha256.ifBlank { null },
            "versionName" to versionName,
            "versionCode" to versionCode,
            "fileSizeBytes" to fileSizeBytes,
            "minAndroidVersion" to minAndroidVersion,
            "minSdk" to minSdk,
            "permissions" to permissions.take(40),
            "screenshotUrls" to screenshotUrls.take(10),
            "changelog" to changelog,
            "status" to status,
            "securityStatus" to securityStatus,
            "adminFeedback" to adminFeedback.ifBlank { null },
            "downloadCount" to downloadCount,
            "ratingAvg" to ratingAvg,
            "ratingCount" to ratingCount,
            "featured" to featured,
            "trendingScore" to trendingScore,
            "editorChoice" to editorChoice,
            "appOfTheDay" to appOfTheDay,
            "hasBeta" to hasBeta,
            "betaVersionName" to betaVersionName.ifBlank { null },
            "betaVersionCode" to (if (hasBeta) betaVersionCode else null),
            "betaApkUrl" to betaApkUrl.ifBlank { null },
            "betaSha256" to betaSha256.ifBlank { null },
            "tags" to tags.take(12)
        )
        if (includeTimestamps) {
            base["createdAt"] = FieldValue.serverTimestamp()
            base["updatedAt"] = FieldValue.serverTimestamp()
        }
        @Suppress("UNCHECKED_CAST")
        return base.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class AppVersionRecord(
    @DocumentId val id: String = "",
    val appId: String = "",
    val developerId: String = "",
    val appStatus: String = AppStatus.PENDING.name,
    val versionName: String = "",
    val versionCode: Long = 1L,
    val apkUrl: String = "",
    val sha256: String = "",
    val signingCertSha256: String = "",
    val fileSizeBytes: Long = 0L,
    val changelog: String = "",
    val betaChannel: Boolean = false,
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MarketplaceCategory(
    @DocumentId val id: String = "",
    val slug: String = "",
    val nameUz: String = "",
    val nameRu: String = "",
    val nameEn: String = "",
    val nameTg: String = "",
    val iconName: String = "Apps",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun localizedName(langCode: String): String = when (langCode) {
        "ru" -> nameRu.ifBlank { nameEn }
        "en" -> nameEn.ifBlank { nameUz }
        "tg" -> nameTg.ifBlank { nameUz }
        else -> nameUz.ifBlank { nameEn }
    }
}

@Keep
@IgnoreExtraProperties
data class AppReview(
    @DocumentId val id: String = "",
    val appId: String = "",
    val userId: String = "",
    val userName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    val reportedCount: Long = 0L,
    val moderatedHidden: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FavoriteEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val appId: String = "",
    val folderId: String = "",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FavoriteFolder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val colorHex: String = "#2979FF",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppCollection(
    @DocumentId val id: String = "",
    val titleUz: String = "",
    val titleRu: String = "",
    val titleEn: String = "",
    val titleTg: String = "",
    val subtitle: String = "",
    val appIds: List<String> = emptyList(),
    val active: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun localizedTitle(langCode: String): String = when (langCode) {
        "ru" -> titleRu.ifBlank { titleEn }
        "en" -> titleEn.ifBlank { titleUz }
        "tg" -> titleTg.ifBlank { titleUz }
        else -> titleUz.ifBlank { titleEn }
    }
}

@Keep
@IgnoreExtraProperties
data class MarketplaceBanner(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val badge: String = "",
    val imageUrl: String = "",
    val targetAppId: String = "",
    val gradientStartHex: String = "#1565FF",
    val gradientEndHex: String = "#7C4DFF",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MarketplaceNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "ANNOUNCEMENT",
    val title: String = "",
    val body: String = "",
    val targetAppId: String = "",
    val read: Boolean = false,
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AnnouncementItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val targetAudience: String = "ALL",
    val severity: String = "INFO",
    val active: Boolean = true,
    val createdBy: String = "",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MarketplaceReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "APP",
    val targetId: String = "",
    val appId: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = ReportStatus.OPEN.name,
    val resolutionNote: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminActionLog(
    @DocumentId val id: String = "",
    val adminId: String = "",
    val adminEmail: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val details: String = "",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DownloadCloudRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val appId: String = "",
    val appTitle: String = "",
    val packageName: String = "",
    val versionName: String = "",
    val versionCode: Long = 1L,
    val fileSizeBytes: Long = 0L,
    val sha256: String = "",
    val verified: Boolean = false,
    val status: String = "COMPLETED",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SearchHistoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val query: String = "",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPreferencesCloud(
    @DocumentId val id: String = "",
    val userId: String = "",
    val language: String = "uz",
    val themeMode: String = "DARK",
    val personalizedRecs: Boolean = true,
    val wifiOnlyDownloads: Boolean = false,
    val notifyUpdates: Boolean = true,
    val notifyNewApps: Boolean = true,
    val notifySecurity: Boolean = true,
    val updatedAt: Timestamp? = null
)
