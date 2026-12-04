package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.domain.model.AppStatus
import com.example.domain.model.DeveloperProfile
import com.example.domain.model.MarketplaceApp
import com.example.domain.model.SecurityStatus
import com.example.security.ApkInspectionResult
import com.example.security.ApkVerifier
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder

class DeveloperRepository(
    private val context: Context,
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val okHttpClient: OkHttpClient
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Google Sign-In required for developer operations.")

    fun observeMyDeveloperProfile(userId: String): Flow<DeveloperProfile?> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(null)
            return@flow
        }
        emitAll(
            db.collection("developers").document(userId)
                .snapshots()
                .map { snap ->
                    snap.toObject(
                        DeveloperProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
        )
    }

    fun observeMySubmittedApps(userId: String): Flow<List<MarketplaceApp>> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("apps")
                .whereEqualTo("developerId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        MarketplaceApp::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
        )
    }

    suspend fun registerDeveloper(
        studioName: String,
        bio: String,
        supportEmail: String,
        website: String
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "developers/$uid"
        return try {
            val payload = mapOf(
                "userId" to uid,
                "studioName" to studioName.trim().take(80),
                "bio" to bio.trim().take(600),
                "supportEmail" to supportEmail.trim().take(160),
                "website" to website.trim().take(256).ifBlank { null },
                "approvalStatus" to com.example.domain.model.CreatorApprovalStatus.PENDING.name,
                "assignedPlanId" to "plan_starter",
                "adminNote" to "",
                "verified" to false,
                "suspended" to false,
                "totalDownloads" to 0L,
                "averageRating" to 0.0,
                "appCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("developers").document(uid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun inspectSelectedApkUri(uri: Uri): Result<Pair<File, ApkInspectionResult>> =
        withContext(Dispatchers.IO) {
            try {
                val stagingDir = File(context.cacheDir, "apk_staging").apply { mkdirs() }
                val tempFile = File(stagingDir, "upload_${System.currentTimeMillis()}.apk")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    tempFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext Result.failure(IllegalStateException("Could not open selected APK file"))

                val inspection = ApkVerifier.inspectApkFile(context, tempFile)
                if (!inspection.isValidApk) {
                    tempFile.delete()
                    return@withContext Result.failure(
                        IllegalArgumentException(inspection.errorReason ?: "Invalid APK file")
                    )
                }
                Result.success(tempFile to inspection)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun uploadApkToFirebaseStorage(
        apkFile: File,
        appId: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val user = auth.currentUser ?: error("Sign in required before uploading APK")
            val idToken = user.getIdToken(false).await().token
                ?: error("Missing auth ID token")
            val bucket = FirebaseApp.getInstance().options.storageBucket
                ?: error("Firebase storage bucket not configured")

            val objectPath = "apks/${user.uid}/$appId/${apkFile.name}"
            val encodedPath = URLEncoder.encode(objectPath, "UTF-8")
            val uploadUrl = "https://firebasestorage.googleapis.com/v0/b/$bucket/o?uploadType=media&name=$encodedPath"

            val request = Request.Builder()
                .url(uploadUrl)
                .addHeader("Authorization", "Bearer $idToken")
                .post(apkFile.asRequestBody("application/vnd.android.package-archive".toMediaType()))
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Storage upload failed (${response.code}): Check Firebase Storage bucket setup or enter an HTTPS APK release URL.")
                    )
                }
                val json = JSONObject(bodyStr)
                val token = json.optString("downloadTokens", "")
                val downloadUrl = if (token.isNotBlank()) {
                    "https://firebasestorage.googleapis.com/v0/b/$bucket/o/$encodedPath?alt=media&token=$token"
                } else {
                    "https://firebasestorage.googleapis.com/v0/b/$bucket/o/$encodedPath?alt=media"
                }
                Result.success(downloadUrl)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitOrUpdateApp(
        existingAppId: String?,
        developerName: String,
        title: String,
        packageName: String,
        shortDescription: String,
        description: String,
        categoryId: String,
        categoryName: String,
        apkUrl: String,
        sha256: String,
        signingCertSha256: String,
        versionName: String,
        versionCode: Long,
        fileSizeBytes: Long,
        minSdk: Long,
        permissions: List<String>,
        changelog: String,
        submitForReview: Boolean,
        isBetaRelease: Boolean = false
    ): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        // Verify Creator Approval Status & Assigned Tariff Plan Limits (unless Super Admin)
        val userEmail = auth.currentUser?.email.orEmpty()
        val isBootstrappedAdmin = userEmail.equals("itkoders@gmail.com", ignoreCase = true) && auth.currentUser?.isEmailVerified == true
        if (!isBootstrappedAdmin) {
            val devSnap = db.collection("developers").document(uid).get().await()
            val devProfile = devSnap.toObject(DeveloperProfile::class.java)
                ?: return Result.failure(IllegalStateException("Avval Dasturchi (Creator) akkountiga ariza topshiring."))
            if (!devProfile.isApprovedCreator) {
                return Result.failure(
                    IllegalStateException("Creator akkountingiz hali Super Admin (itkoders@gmail.com) tomonidan tasdiqlanmagan.")
                )
            }
            val planId = devProfile.assignedPlanId.ifBlank { "plan_starter" }
            val planSnap = db.collection("tariff_plans").document(planId).get().await()
            val plan = planSnap.toObject(com.example.domain.model.TariffPlan::class.java)
                ?: com.example.data.local.InitialCatalogData.tariffPlans.firstOrNull { it.id == planId }
                ?: com.example.data.local.InitialCatalogData.tariffPlans.first()
            val maxSizeBytes = plan.maxApkSizeMb * 1_048_576L
            if (fileSizeBytes > maxSizeBytes) {
                return Result.failure(
                    IllegalStateException("Tarif limitingiz (${plan.name}): maksimal APK hajmi ${plan.maxApkSizeMb} MB.")
                )
            }
            if (existingAppId.isNullOrBlank()) {
                val existingCount = db.collection("apps").whereEqualTo("developerId", uid).get().await().size()
                if (existingCount >= plan.maxAppsAllowed) {
                    return Result.failure(
                        IllegalStateException("Tarif limitingiz (${plan.name}): maksimal ${plan.maxAppsAllowed} ta ilova joylash mumkin.")
                    )
                }
            }
        }

        val moderationErrors = ApkVerifier.validateSubmissionMetadata(
            title = title,
            packageName = packageName,
            shortDescription = shortDescription,
            description = description,
            apkUrl = apkUrl,
            versionName = versionName,
            versionCode = versionCode,
            fileSizeBytes = fileSizeBytes
        )
        if (moderationErrors.isNotEmpty()) {
            return Result.failure(IllegalArgumentException(moderationErrors.joinToString("\n")))
        }

        val targetStatus = if (submitForReview) AppStatus.PENDING.name else AppStatus.DRAFT.name
        val docId = existingAppId?.takeIf { it.isNotBlank() } ?: packageName.trim()
        val path = "apps/$docId"

        return try {
            val docRef = db.collection("apps").document(docId)
            val snap = docRef.get().await()

            if (!snap.exists()) {
                val appModel = MarketplaceApp(
                    id = docId,
                    packageName = packageName.trim(),
                    title = title.trim(),
                    shortDescription = shortDescription.trim(),
                    description = description.trim(),
                    developerId = uid,
                    developerName = developerName.trim().ifBlank { "ITKODERS Developer" },
                    categoryId = categoryId,
                    categoryName = categoryName,
                    apkUrl = apkUrl.trim(),
                    sha256 = sha256.trim(),
                    signingCertSha256 = signingCertSha256.trim(),
                    versionName = versionName.trim(),
                    versionCode = versionCode,
                    fileSizeBytes = fileSizeBytes,
                    minAndroidVersion = "Android API $minSdk+",
                    minSdk = minSdk.coerceIn(21L, 36L),
                    permissions = permissions.take(40),
                    changelog = changelog.trim(),
                    status = targetStatus,
                    securityStatus = if (sha256.isNotBlank()) SecurityStatus.CHECKSUM_ONLY.name else SecurityStatus.PENDING_REVIEW.name,
                    hasBeta = isBetaRelease,
                    betaVersionName = if (isBetaRelease) versionName.trim() else "",
                    betaVersionCode = if (isBetaRelease) versionCode else 0L,
                    betaApkUrl = if (isBetaRelease) apkUrl.trim() else "",
                    betaSha256 = if (isBetaRelease) sha256.trim() else ""
                )
                docRef.set(appModel.toCreateMap(includeTimestamps = true)).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "title" to title.trim(),
                    "shortDescription" to shortDescription.trim(),
                    "description" to description.trim(),
                    "categoryId" to categoryId,
                    "categoryName" to categoryName,
                    "apkUrl" to apkUrl.trim(),
                    "sha256" to sha256.trim(),
                    "versionName" to versionName.trim(),
                    "versionCode" to versionCode,
                    "fileSizeBytes" to fileSizeBytes,
                    "minAndroidVersion" to "Android API $minSdk+",
                    "minSdk" to minSdk.coerceIn(21L, 36L),
                    "permissions" to permissions.take(40),
                    "changelog" to changelog.trim(),
                    "status" to targetStatus,
                    "hasBeta" to isBetaRelease,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (signingCertSha256.isNotBlank()) {
                    updates["signingCertSha256"] = signingCertSha256.trim()
                }
                if (isBetaRelease) {
                    updates["betaVersionName"] = versionName.trim()
                    updates["betaVersionCode"] = versionCode
                    updates["betaApkUrl"] = apkUrl.trim()
                    updates["betaSha256"] = sha256.trim()
                }
                docRef.update(updates).await()
            }

            // Record historical version entry
            db.collection("apps").document(docId)
                .collection("versions").document("v_$versionCode")
                .set(
                    mapOf(
                        "appId" to docId,
                        "developerId" to uid,
                        "appStatus" to targetStatus,
                        "versionName" to versionName.trim(),
                        "versionCode" to versionCode,
                        "apkUrl" to apkUrl.trim(),
                        "sha256" to sha256.trim(),
                        "signingCertSha256" to signingCertSha256.trim(),
                        "fileSizeBytes" to fileSizeBytes,
                        "changelog" to changelog.trim(),
                        "betaChannel" to isBetaRelease,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
