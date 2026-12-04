package com.example.data.repository

import com.example.data.local.CachedAppDao
import com.example.data.local.CachedAppEntity
import com.example.data.local.CachedCategoryDao
import com.example.data.local.CachedCategoryEntity
import com.example.data.local.InitialCatalogData
import com.example.data.local.LocalSearchHistoryDao
import com.example.data.local.LocalSearchHistoryEntity
import com.example.data.local.RecentlyViewedDao
import com.example.data.local.RecentlyViewedEntity
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.domain.model.AnnouncementItem
import com.example.domain.model.AppCollection
import com.example.domain.model.AppReview
import com.example.domain.model.AppStatus
import com.example.domain.model.AppVersionRecord
import com.example.domain.model.DeveloperProfile
import com.example.domain.model.MarketplaceApp
import com.example.domain.model.MarketplaceBanner
import com.example.domain.model.MarketplaceCategory
import com.example.domain.model.ReportStatus
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class CatalogRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val cachedAppDao: CachedAppDao,
    private val cachedCategoryDao: CachedCategoryDao,
    private val recentlyViewedDao: RecentlyViewedDao,
    private val searchHistoryDao: LocalSearchHistoryDao
) {
    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    suspend fun ensureLocalCacheWarm() {
        if (cachedAppDao.count() == 0) {
            cachedAppDao.upsertAll(InitialCatalogData.apps.map { CachedAppEntity.fromDomain(it) })
        }
        if (cachedCategoryDao.count() == 0) {
            cachedCategoryDao.upsertAll(InitialCatalogData.categories.map { CachedCategoryEntity.fromDomain(it) })
        }
    }

    fun observeApprovedApps(): Flow<List<MarketplaceApp>> =
        db.collection("apps")
            .whereEqualTo("status", AppStatus.APPROVED.name)
            .snapshots()
            .map { snapshot ->
                val remote = snapshot.toObjects(
                    MarketplaceApp::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (remote.isNotEmpty()) {
                    repoScope.launch {
                        cachedAppDao.upsertAll(remote.map { CachedAppEntity.fromDomain(it) })
                    }
                    remote
                } else {
                    emptyList()
                }
            }
            .catch { error ->
                if (error is CancellationException && error.cause == null) throw error
                handleFirestoreError(error, OperationType.LIST, "apps")
                emit(emptyList())
            }

    fun observeCachedApps(): Flow<List<MarketplaceApp>> =
        cachedAppDao.observeAll()
            .onStart { ensureLocalCacheWarm() }
            .map { list -> list.map { it.toDomain() } }

    fun observeCategories(): Flow<List<MarketplaceCategory>> =
        db.collection("categories")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snapshot ->
                val remote = snapshot.toObjects(
                    MarketplaceCategory::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedBy { it.sortOrder }
                if (remote.isNotEmpty()) {
                    repoScope.launch {
                        cachedCategoryDao.upsertAll(remote.map { CachedCategoryEntity.fromDomain(it) })
                    }
                    remote
                } else {
                    InitialCatalogData.categories
                }
            }
            .catch { error ->
                if (error is CancellationException && error.cause == null) throw error
                handleFirestoreError(error, OperationType.LIST, "categories")
                emit(InitialCatalogData.categories)
            }

    fun observeCachedCategories(): Flow<List<MarketplaceCategory>> =
        cachedCategoryDao.observeAll()
            .onStart { ensureLocalCacheWarm() }
            .map { list -> list.map { it.toDomain() } }

    fun observeBanners(): Flow<List<MarketplaceBanner>> =
        db.collection("banners")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snapshot ->
                val list = snapshot.toObjects(
                    MarketplaceBanner::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedBy { it.sortOrder }
                list.ifEmpty { InitialCatalogData.banners }
            }
            .catch {
                emit(InitialCatalogData.banners)
            }

    fun observeCollections(): Flow<List<AppCollection>> =
        db.collection("collections")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snapshot ->
                val list = snapshot.toObjects(
                    AppCollection::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                list.ifEmpty { InitialCatalogData.collections }
            }
            .catch {
                emit(InitialCatalogData.collections)
            }

    fun observeAnnouncements(): Flow<List<AnnouncementItem>> =
        db.collection("announcements")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    AnnouncementItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { emit(emptyList()) }

    fun observeVerifiedDevelopers(): Flow<List<DeveloperProfile>> =
        db.collection("developers")
            .whereEqualTo("verified", true)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    DeveloperProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.totalDownloads }
            }
            .catch { emit(emptyList()) }

    fun observeTariffPlans(): Flow<List<com.example.domain.model.TariffPlan>> =
        db.collection("tariff_plans")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snapshot ->
                val list = snapshot.toObjects(
                    com.example.domain.model.TariffPlan::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedBy { it.sortOrder }
                list.ifEmpty { InitialCatalogData.tariffPlans }
            }
            .catch { emit(InitialCatalogData.tariffPlans) }

    fun observeLatestStoreRelease(): Flow<com.example.domain.model.StoreReleaseInfo?> =
        db.collection("store_releases")
            .document("latest")
            .snapshots()
            .map { snap ->
                snap.toObject(
                    com.example.domain.model.StoreReleaseInfo::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { emit(null) }

    fun observeAppReviews(appId: String): Flow<List<AppReview>> =
        db.collection("apps").document(appId).collection("reviews")
            .whereEqualTo("moderatedHidden", false)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    AppReview::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                if (error is CancellationException && error.cause == null) throw error
                handleFirestoreError(error, OperationType.LIST, "apps/$appId/reviews")
                emit(emptyList())
            }

    fun observeAppVersions(appId: String): Flow<List<AppVersionRecord>> =
        db.collection("apps").document(appId).collection("versions")
            .whereEqualTo("appStatus", AppStatus.APPROVED.name)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    AppVersionRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.versionCode }
            }
            .catch { emit(emptyList()) }

    fun observeRecentlyViewedIds(): Flow<List<String>> = recentlyViewedDao.observeRecentIds()

    suspend fun recordRecentlyViewed(appId: String) {
        if (appId.isNotBlank()) {
            recentlyViewedDao.upsert(RecentlyViewedEntity(appId, System.currentTimeMillis()))
        }
    }

    fun observeLocalSearchHistory(): Flow<List<String>> =
        searchHistoryDao.observeHistory().map { list -> list.map { it.query } }

    suspend fun saveSearchQuery(query: String) {
        val cleaned = query.trim().take(120)
        if (cleaned.isNotBlank()) {
            searchHistoryDao.upsert(LocalSearchHistoryEntity(cleaned, System.currentTimeMillis()))
        }
    }

    suspend fun deleteSearchQuery(query: String) {
        searchHistoryDao.deleteQuery(query)
    }

    suspend fun clearSearchHistory() {
        searchHistoryDao.clearAll()
    }

    suspend fun submitReview(appId: String, rating: Int, comment: String): Result<Unit> {
        val path = "apps/$appId/reviews"
        return try {
            val user = auth.currentUser
                ?: error("Sign in with Google to leave a rating or review.")
            val boundedRating = rating.coerceIn(1, 5)
            val cleanComment = comment.trim().take(1000)
            val reviewRef = db.collection("apps").document(appId)
                .collection("reviews").document(user.uid)
            val existing = reviewRef.get().await()
            if (existing.exists()) {
                reviewRef.update(
                    mapOf(
                        "rating" to boundedRating.toLong(),
                        "comment" to cleanComment,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                reviewRef.set(
                    mapOf(
                        "appId" to appId,
                        "userId" to user.uid,
                        "userName" to (user.displayName?.take(80)?.ifBlank { null } ?: "ITKODERS User"),
                        "rating" to boundedRating.toLong(),
                        "comment" to cleanComment,
                        "reportedCount" to 0L,
                        "moderatedHidden" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Recompute average rating on the app document if the document exists in Firestore
            val appDoc = db.collection("apps").document(appId).get().await()
            if (appDoc.exists()) {
                val allReviews = db.collection("apps").document(appId)
                    .collection("reviews")
                    .whereEqualTo("moderatedHidden", false)
                    .get()
                    .await()
                val ratings = allReviews.documents.mapNotNull { it.getLong("rating") }
                if (ratings.isNotEmpty()) {
                    val avg = ratings.average()
                    db.collection("apps").document(appId).update(
                        mapOf(
                            "ratingAvg" to avg,
                            "ratingCount" to ratings.size.toLong(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun reportReview(appId: String, reviewId: String): Result<Unit> {
        val path = "apps/$appId/reviews/$reviewId"
        return try {
            auth.currentUser ?: error("Sign in with Google to report content.")
            db.collection("apps").document(appId)
                .collection("reviews").document(reviewId)
                .update(
                    mapOf(
                        "reportedCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitReport(
        targetType: String,
        targetId: String,
        appId: String,
        reason: String,
        details: String
    ): Result<Unit> {
        val path = "reports"
        return try {
            val uid = auth.currentUser?.uid
                ?: error("Sign in with Google to submit a report.")
            val docRef = db.collection("reports").document()
            docRef.set(
                mapOf(
                    "reporterId" to uid,
                    "targetType" to targetType,
                    "targetId" to targetId,
                    "appId" to appId,
                    "reason" to reason.trim().take(120),
                    "details" to details.trim().take(1000),
                    "status" to ReportStatus.OPEN.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementDownloadCount(appId: String) {
        if (auth.currentUser == null) return
        try {
            val ref = db.collection("apps").document(appId)
            val snap = ref.get().await()
            if (snap.exists() && snap.getString("status") == AppStatus.APPROVED.name) {
                ref.update(
                    mapOf(
                        "downloadCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (_: Exception) {
            // Non-fatal telemetry increment
        }
    }
}
