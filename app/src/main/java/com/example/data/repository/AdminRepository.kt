package com.example.data.repository

import com.example.data.local.InitialCatalogData
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.domain.model.AdminActionLog
import com.example.domain.model.AppStatus
import com.example.domain.model.CreatorApprovalStatus
import com.example.domain.model.DeveloperProfile
import com.example.domain.model.MarketplaceApp
import com.example.domain.model.MarketplaceBanner
import com.example.domain.model.MarketplaceCategory
import com.example.domain.model.MarketplaceReport
import com.example.domain.model.ReportStatus
import com.example.domain.model.SecurityStatus
import com.example.domain.model.StoreReleaseInfo
import com.example.domain.model.TariffPlan
import com.example.domain.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun requireAdmin(): Pair<String, String> {
        val user = auth.currentUser
            ?: throw IllegalStateException("Admin authentication required.")
        return user.uid to (user.email ?: "admin@itkoders.uz")
    }

    fun observeAllAppsAdmin(isAdmin: Boolean): Flow<List<MarketplaceApp>> = flow {
        if (!isAdmin) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("apps")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        MarketplaceApp::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    if (error is CancellationException && error.cause == null) throw error
                    handleFirestoreError(error, OperationType.LIST, "apps")
                    emit(emptyList())
                }
        )
    }

    fun observeAllUsersAdmin(isAdmin: Boolean): Flow<List<UserProfile>> = flow {
        if (!isAdmin) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { emit(emptyList()) }
        )
    }

    fun observeAllDevelopersAdmin(isAdmin: Boolean): Flow<List<DeveloperProfile>> = flow {
        if (!isAdmin) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("developers")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        DeveloperProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { emit(emptyList()) }
        )
    }

    fun observeAllReportsAdmin(isAdmin: Boolean): Flow<List<MarketplaceReport>> = flow {
        if (!isAdmin) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("reports")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        MarketplaceReport::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { emit(emptyList()) }
        )
    }

    fun observeAuditLogsAdmin(isAdmin: Boolean): Flow<List<AdminActionLog>> = flow {
        if (!isAdmin) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("admin_actions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        AdminActionLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { emit(emptyList()) }
        )
    }

    fun observeAllTariffPlansAdmin(isAdmin: Boolean): Flow<List<TariffPlan>> = flow {
        if (!isAdmin) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("tariff_plans")
                .snapshots()
                .map { snap ->
                    val list = snap.toObjects(
                        TariffPlan::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.sortOrder }
                    list.ifEmpty { InitialCatalogData.tariffPlans }
                }
                .catch { emit(InitialCatalogData.tariffPlans) }
        )
    }

    private suspend fun recordAudit(action: String, targetType: String, targetId: String, details: String) {
        val (adminId, adminEmail) = requireAdmin()
        db.collection("admin_actions").document().set(
            mapOf(
                "adminId" to adminId,
                "adminEmail" to adminEmail.take(160),
                "action" to action.take(80),
                "targetType" to targetType.take(60),
                "targetId" to targetId.take(128),
                "details" to details.take(600),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun moderateApp(
        app: MarketplaceApp,
        newStatus: AppStatus,
        feedback: String,
        securityStatus: SecurityStatus = SecurityStatus.VERIFIED
    ): Result<Unit> {
        val path = "apps/${app.id}"
        return try {
            requireAdmin()
            db.collection("apps").document(app.id).update(
                mapOf(
                    "status" to newStatus.name,
                    "securityStatus" to securityStatus.name,
                    "adminFeedback" to feedback.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (app.developerId.isNotBlank()) {
                val notifType = if (newStatus == AppStatus.APPROVED) "APPROVAL" else "REJECTION"
                db.collection("users").document(app.developerId)
                    .collection("notifications").document()
                    .set(
                        mapOf(
                            "userId" to app.developerId,
                            "type" to notifType,
                            "title" to "${app.title}: ${newStatus.name}",
                            "body" to feedback.ifBlank { "Status updated to ${newStatus.name}" }.take(600),
                            "targetAppId" to app.id,
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }

            recordAudit(
                action = "MODERATE_APP_${newStatus.name}",
                targetType = "APP",
                targetId = app.id,
                details = "${app.title} -> ${newStatus.name}. Feedback: $feedback"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleAppSpotlight(
        appId: String,
        featured: Boolean,
        editorChoice: Boolean,
        appOfTheDay: Boolean
    ): Result<Unit> {
        return try {
            requireAdmin()
            db.collection("apps").document(appId).update(
                mapOf(
                    "featured" to featured,
                    "editorChoice" to editorChoice,
                    "appOfTheDay" to appOfTheDay,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recordAudit("UPDATE_SPOTLIGHT", "APP", appId, "featured=$featured, editor=$editorChoice, aotd=$appOfTheDay")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "apps/$appId")
            Result.failure(e)
        }
    }

    suspend fun deleteAppAdmin(appId: String): Result<Unit> {
        return try {
            requireAdmin()
            db.collection("apps").document(appId).delete().await()
            recordAudit("DELETE_APP", "APP", appId, "Removed listing from marketplace")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "apps/$appId")
            Result.failure(e)
        }
    }

    suspend fun updateDeveloperVerification(developerId: String, verified: Boolean, suspended: Boolean): Result<Unit> {
        return try {
            requireAdmin()
            db.collection("developers").document(developerId).update(
                mapOf(
                    "verified" to verified,
                    "suspended" to suspended,
                    "approvalStatus" to if (verified) CreatorApprovalStatus.APPROVED.name else CreatorApprovalStatus.PENDING.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recordAudit("UPDATE_DEVELOPER", "DEVELOPER", developerId, "verified=$verified, suspended=$suspended")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "developers/$developerId")
            Result.failure(e)
        }
    }

    suspend fun approveOrRejectCreator(
        developerId: String,
        approvalStatus: CreatorApprovalStatus,
        assignedPlanId: String,
        adminNote: String
    ): Result<Unit> {
        return try {
            requireAdmin()
            val isApproved = approvalStatus == CreatorApprovalStatus.APPROVED
            db.collection("developers").document(developerId).update(
                mapOf(
                    "approvalStatus" to approvalStatus.name,
                    "verified" to isApproved,
                    "suspended" to false,
                    "assignedPlanId" to assignedPlanId.ifBlank { "plan_starter" },
                    "adminNote" to adminNote.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("users").document(developerId).collection("notifications").document().set(
                mapOf(
                    "userId" to developerId,
                    "type" to if (isApproved) "APPROVAL" else "REJECTION",
                    "title" to if (isApproved) "Creator akkountingiz tasdiqlandi!" else "Creator arizasi rad etildi",
                    "body" to adminNote.ifBlank {
                        if (isApproved) "Endi ITKODERS APP STORE'ga ilova joylashingiz mumkin ($assignedPlanId)." else "Ma'lumotlarni tekshirib qayta yuboring."
                    }.take(600),
                    "targetAppId" to "",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            recordAudit("CREATOR_${approvalStatus.name}", "DEVELOPER", developerId, "plan=$assignedPlanId, note=$adminNote")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "developers/$developerId")
            Result.failure(e)
        }
    }

    suspend fun saveTariffPlan(plan: TariffPlan): Result<Unit> {
        return try {
            requireAdmin()
            val id = plan.id.ifBlank { "plan_${System.currentTimeMillis()}" }
            val docRef = db.collection("tariff_plans").document(id)
            val snap = docRef.get().await()
            val payload = mutableMapOf<String, Any>(
                "name" to plan.name.trim().take(64),
                "description" to plan.description.trim().take(400),
                "priceLabel" to plan.priceLabel.trim().take(40),
                "maxAppsAllowed" to plan.maxAppsAllowed.coerceIn(1L, 10000L),
                "maxApkSizeMb" to plan.maxApkSizeMb.coerceIn(1L, 2048L),
                "maxDailyUploads" to plan.maxDailyUploads.coerceIn(1L, 1000L),
                "betaChannelEnabled" to plan.betaChannelEnabled,
                "priorityModeration" to plan.priorityModeration,
                "analyticsAccess" to plan.analyticsAccess,
                "active" to plan.active,
                "sortOrder" to plan.sortOrder,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!snap.exists()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
            }
            docRef.set(payload, com.google.firebase.firestore.SetOptions.merge()).await()
            recordAudit("UPSERT_TARIFF_PLAN", "TARIFF_PLAN", id, "${plan.name} (apps=${plan.maxAppsAllowed}, mb=${plan.maxApkSizeMb})")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "tariff_plans")
            Result.failure(e)
        }
    }

    suspend fun deleteTariffPlan(planId: String): Result<Unit> {
        return try {
            requireAdmin()
            db.collection("tariff_plans").document(planId).delete().await()
            recordAudit("DELETE_TARIFF_PLAN", "TARIFF_PLAN", planId, "Deleted tariff plan")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "tariff_plans/$planId")
            Result.failure(e)
        }
    }

    suspend fun publishAppVersionUpdate(
        app: MarketplaceApp,
        newVersionName: String,
        newVersionCode: Long,
        newApkUrl: String,
        changelog: String
    ): Result<Unit> {
        return try {
            requireAdmin()
            val cleanUrl = newApkUrl.ifBlank { app.apkUrl }
            db.collection("apps").document(app.id).update(
                mapOf(
                    "versionName" to newVersionName.trim().take(40),
                    "versionCode" to newVersionCode.coerceAtLeast(app.versionCode + 1L),
                    "apkUrl" to cleanUrl,
                    "changelog" to changelog.trim().take(2000),
                    "status" to AppStatus.APPROVED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recordAudit("PUBLISH_APP_UPDATE", "APP", app.id, "${app.title} -> v$newVersionName ($newVersionCode)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "apps/${app.id}")
            Result.failure(e)
        }
    }

    suspend fun publishStoreRelease(release: StoreReleaseInfo): Result<Unit> {
        return try {
            requireAdmin()
            db.collection("store_releases").document("latest").set(
                mapOf(
                    "versionName" to release.versionName.trim().take(40),
                    "versionCode" to release.versionCode.coerceAtLeast(1L),
                    "apkUrl" to release.apkUrl.trim(),
                    "sha256" to release.sha256.trim(),
                    "changelog" to release.changelog.trim().take(2000),
                    "fileSizeBytes" to release.fileSizeBytes,
                    "mandatory" to release.mandatory,
                    "active" to release.active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recordAudit("PUBLISH_STORE_RELEASE", "STORE_RELEASE", "latest", "v${release.versionName} (${release.versionCode})")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "store_releases/latest")
            Result.failure(e)
        }
    }

    suspend fun setUserBanStatus(userId: String, banned: Boolean): Result<Unit> {
        return try {
            requireAdmin()
            db.collection("users").document(userId).update(
                mapOf(
                    "banned" to banned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recordAudit("SET_USER_BAN", "USER", userId, "banned=$banned")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$userId")
            Result.failure(e)
        }
    }

    suspend fun resolveReport(reportId: String, status: ReportStatus, note: String): Result<Unit> {
        return try {
            requireAdmin()
            db.collection("reports").document(reportId).update(
                mapOf(
                    "status" to status.name,
                    "resolutionNote" to note.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recordAudit("RESOLVE_REPORT", "REPORT", reportId, "status=${status.name}: $note")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "reports/$reportId")
            Result.failure(e)
        }
    }

    suspend fun saveCategory(category: MarketplaceCategory): Result<Unit> {
        return try {
            requireAdmin()
            val id = category.id.ifBlank { category.slug }
            db.collection("categories").document(id).set(
                mapOf(
                    "slug" to category.slug,
                    "nameUz" to category.nameUz,
                    "nameRu" to category.nameRu,
                    "nameEn" to category.nameEn,
                    "nameTg" to category.nameTg,
                    "iconName" to category.iconName,
                    "sortOrder" to category.sortOrder,
                    "active" to category.active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recordAudit("UPSERT_CATEGORY", "CATEGORY", id, category.nameUz)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "categories")
            Result.failure(e)
        }
    }

    suspend fun saveBanner(banner: MarketplaceBanner): Result<Unit> {
        return try {
            requireAdmin()
            val id = banner.id.ifBlank { "banner_${System.currentTimeMillis()}" }
            db.collection("banners").document(id).set(
                mapOf(
                    "title" to banner.title,
                    "subtitle" to banner.subtitle,
                    "badge" to banner.badge,
                    "imageUrl" to banner.imageUrl,
                    "targetAppId" to banner.targetAppId,
                    "gradientStartHex" to banner.gradientStartHex,
                    "gradientEndHex" to banner.gradientEndHex,
                    "sortOrder" to banner.sortOrder,
                    "active" to banner.active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recordAudit("UPSERT_BANNER", "BANNER", id, banner.title)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "banners")
            Result.failure(e)
        }
    }

    suspend fun publishAnnouncement(title: String, body: String, audience: String, severity: String): Result<Unit> {
        return try {
            val (adminId, _) = requireAdmin()
            val doc = db.collection("announcements").document()
            doc.set(
                mapOf(
                    "title" to title.trim().take(120),
                    "body" to body.trim().take(600),
                    "targetAudience" to audience,
                    "severity" to severity,
                    "active" to true,
                    "createdBy" to adminId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recordAudit("PUBLISH_ANNOUNCEMENT", "ANNOUNCEMENT", doc.id, title)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "announcements")
            Result.failure(e)
        }
    }

    suspend fun syncInitialCatalogToCloud(): Result<Int> {
        return try {
            val (adminId, _) = requireAdmin()
            var count = 0
            for (cat in InitialCatalogData.categories) {
                db.collection("categories").document(cat.id).set(
                    mapOf(
                        "slug" to cat.slug,
                        "nameUz" to cat.nameUz,
                        "nameRu" to cat.nameRu,
                        "nameEn" to cat.nameEn,
                        "nameTg" to cat.nameTg,
                        "iconName" to cat.iconName,
                        "sortOrder" to cat.sortOrder,
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                count++
            }
            for (banner in InitialCatalogData.banners) {
                db.collection("banners").document(banner.id).set(
                    mapOf(
                        "title" to banner.title,
                        "subtitle" to banner.subtitle,
                        "badge" to banner.badge,
                        "imageUrl" to banner.imageUrl,
                        "targetAppId" to banner.targetAppId,
                        "gradientStartHex" to banner.gradientStartHex,
                        "gradientEndHex" to banner.gradientEndHex,
                        "sortOrder" to banner.sortOrder,
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            for (col in InitialCatalogData.collections) {
                db.collection("collections").document(col.id).set(
                    mapOf(
                        "titleUz" to col.titleUz,
                        "titleRu" to col.titleRu,
                        "titleEn" to col.titleEn,
                        "titleTg" to col.titleTg,
                        "subtitle" to col.subtitle,
                        "appIds" to col.appIds,
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            for (plan in InitialCatalogData.tariffPlans) {
                db.collection("tariff_plans").document(plan.id).set(
                    mapOf(
                        "name" to plan.name,
                        "description" to plan.description,
                        "priceLabel" to plan.priceLabel,
                        "maxAppsAllowed" to plan.maxAppsAllowed,
                        "maxApkSizeMb" to plan.maxApkSizeMb,
                        "maxDailyUploads" to plan.maxDailyUploads,
                        "betaChannelEnabled" to plan.betaChannelEnabled,
                        "priorityModeration" to plan.priorityModeration,
                        "analyticsAccess" to plan.analyticsAccess,
                        "active" to true,
                        "sortOrder" to plan.sortOrder,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                count++
            }
            for (app in InitialCatalogData.apps) {
                val seededApp = app.copy(developerId = adminId)
                db.collection("apps").document(app.id).set(seededApp.toCreateMap(true)).await()
                count++
            }
            recordAudit("BOOTSTRAP_CATALOG", "SYSTEM", "catalog", "Synced $count catalog documents")
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "catalog_bootstrap")
            Result.failure(e)
        }
    }
}
