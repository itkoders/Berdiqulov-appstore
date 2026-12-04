package com.example.data.repository

import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.domain.model.DownloadCloudRecord
import com.example.domain.model.FavoriteEntry
import com.example.domain.model.FavoriteFolder
import com.example.domain.model.MarketplaceNotification
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class UserDataRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Google Sign-In required for user cloud sync.")

    fun observeFavorites(userId: String): Flow<List<FavoriteEntry>> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("users").document(userId).collection("favorites")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        FavoriteEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
        )
    }

    fun observeFavoriteFolders(userId: String): Flow<List<FavoriteFolder>> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("users").document(userId).collection("favorite_folders")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        FavoriteFolder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
        )
    }

    fun observeNotifications(userId: String): Flow<List<MarketplaceNotification>> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("users").document(userId).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        MarketplaceNotification::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        )
    }

    fun observeCloudDownloads(userId: String): Flow<List<DownloadCloudRecord>> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("users").document(userId).collection("downloads")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        DownloadCloudRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        )
    }

    suspend fun toggleFavorite(appId: String, folderId: String = ""): Result<Boolean> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/favorites/$appId"
        return try {
            val ref = db.collection("users").document(uid)
                .collection("favorites").document(appId)
            val snap = ref.get().await()
            if (snap.exists() && folderId.isBlank()) {
                ref.delete().await()
                Result.success(false)
            } else if (snap.exists()) {
                ref.update("folderId", folderId).await()
                Result.success(true)
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "appId" to appId,
                    "folderId" to folderId.ifBlank { null },
                    "createdAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createFavoriteFolder(name: String, colorHex: String = "#2979FF"): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/favorite_folders"
        return try {
            val clean = name.trim().take(60)
            require(clean.isNotEmpty()) { "Folder name required" }
            db.collection("users").document(uid).collection("favorite_folders")
                .document()
                .set(
                    mapOf(
                        "userId" to uid,
                        "name" to clean,
                        "colorHex" to colorHex,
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

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/notifications/$notificationId"
        return try {
            db.collection("users").document(uid)
                .collection("notifications").document(notificationId)
                .update("read", true)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncDownloadRecord(
        appId: String,
        appTitle: String,
        packageName: String,
        versionName: String,
        versionCode: Long,
        fileSizeBytes: Long,
        sha256: String,
        verified: Boolean,
        status: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val path = "users/$uid/downloads"
        return try {
            val docRef = db.collection("users").document(uid)
                .collection("downloads").document("${appId}_${versionCode}")
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "sha256" to sha256,
                        "verified" to verified,
                        "status" to status
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "appId" to appId,
                        "appTitle" to appTitle.take(80),
                        "packageName" to packageName.take(150),
                        "versionName" to versionName.take(40),
                        "versionCode" to versionCode.coerceAtLeast(1L),
                        "fileSizeBytes" to fileSizeBytes.coerceAtLeast(0L),
                        "sha256" to sha256,
                        "verified" to verified,
                        "status" to status.take(32),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
