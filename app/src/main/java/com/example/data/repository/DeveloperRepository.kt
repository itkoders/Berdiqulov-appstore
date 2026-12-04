package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.domain.model.AppStatus
import com.example.domain.model.DeveloperProfile
import com.example.domain.model.MarketplaceApp
import com.example.domain.model.SecurityStatus
import com.example.security.ApkInspectionResult
import com.example.security.ApkVerifier
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.Timestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.Date
import org.json.JSONArray
import org.json.JSONObject

class DeveloperRepository(
    private val context: Context,
    private val auth: FirebaseAuth,
    private val okHttpClient: OkHttpClient
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Google Sign-In required for developer operations.")

    fun observeMyDeveloperProfile(userId: String): Flow<DeveloperProfile?> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) { emit(null); return@flow }
        val response = apiRequest("GET", "/api/v1/developer/profile")
        emit(response.optJSONObject("profile")?.let(::toDeveloperProfile))
    }

    fun observeMySubmittedApps(userId: String): Flow<List<MarketplaceApp>> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) { emit(emptyList()); return@flow }
        val response = apiRequest("GET", "/api/v1/developer/apps")
        val apps = response.optJSONArray("apps") ?: JSONArray()
        emit((0 until apps.length()).mapNotNull { i -> apps.optJSONObject(i)?.let(::toMarketplaceApp) })
    }

    suspend fun registerDeveloper(
        studioName: String, bio: String, supportEmail: String, website: String
    ): Result<Unit> = try {
        val payload = JSONObject().put("studioName", studioName.trim().take(80))
            .put("bio", bio.trim().take(600)).put("supportEmail", supportEmail.trim().take(160))
            .put("website", website.trim().take(256))
        apiRequest("PUT", "/api/v1/developer/profile", payload)
        Result.success(Unit)
    } catch (e: CancellationException) { throw e } catch (e: Exception) { Result.failure(e) }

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
        existingAppId: String?, developerName: String, title: String, packageName: String,
        shortDescription: String, description: String, categoryId: String, categoryName: String,
        apkUrl: String, sha256: String, signingCertSha256: String, versionName: String,
        versionCode: Long, fileSizeBytes: Long, minSdk: Long, permissions: List<String>,
        changelog: String, submitForReview: Boolean, isBetaRelease: Boolean = false
    ): Result<String> = try {
        val errors = ApkVerifier.validateSubmissionMetadata(
            title = title, packageName = packageName, shortDescription = shortDescription,
            description = description, apkUrl = apkUrl, versionName = versionName,
            versionCode = versionCode, fileSizeBytes = fileSizeBytes
        )
        if (errors.isNotEmpty()) return Result.failure(IllegalArgumentException(errors.joinToString("\n")))
        val payload = JSONObject().put("existingAppId", existingAppId ?: "")
            .put("developerName", developerName.trim().ifBlank { "ITKODERS Developer" })
            .put("title", title.trim()).put("packageName", packageName.trim())
            .put("shortDescription", shortDescription.trim()).put("description", description.trim())
            .put("categoryId", categoryId).put("categoryName", categoryName).put("apkUrl", apkUrl.trim())
            .put("sha256", sha256.trim()).put("signingCertSha256", signingCertSha256.trim())
            .put("versionName", versionName.trim()).put("versionCode", versionCode)
            .put("fileSizeBytes", fileSizeBytes).put("minSdk", minSdk.coerceIn(21L, 36L))
            .put("permissions", JSONArray(permissions.take(40))).put("changelog", changelog.trim())
            .put("submitForReview", submitForReview).put("isBetaRelease", isBetaRelease)
            .put("securityStatus", if (sha256.isNotBlank()) SecurityStatus.CHECKSUM_ONLY.name else SecurityStatus.PENDING_REVIEW.name)
        val response = apiRequest("POST", "/api/v1/developer/apps", payload)
        val app = response.optJSONObject("app") ?: error("Neon javobi noto'g'ri.")
        Result.success(app.optString("package_name", packageName.trim()))
    } catch (e: CancellationException) { throw e } catch (e: Exception) { Result.failure(e) }

    private suspend fun apiRequest(method: String, path: String, payload: JSONObject? = null): JSONObject =
        withContext(Dispatchers.IO) {
            val user = auth.currentUser ?: error("Avval Google orqali kiring.")
            val token = user.getIdToken(false).await().token ?: error("Firebase ID token olinmadi.")
            val body = payload?.toString()?.toRequestBody("application/json; charset=utf-8".toMediaType())
            val builder = Request.Builder().url("https://itkoders-app-store-api.onrender.com$path")
                .header("Authorization", "Bearer $token").header("Accept", "application/json")
            when (method.uppercase()) {
                "POST" -> builder.post(body ?: ByteArray(0).toRequestBody(null))
                "PUT" -> builder.put(body ?: ByteArray(0).toRequestBody(null))
                else -> builder.get()
            }
            okHttpClient.newCall(builder.build()).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                val json = if (raw.isBlank()) JSONObject() else JSONObject(raw)
                if (!response.isSuccessful) error(json.optString("error").ifBlank { "Server xatosi HTTP ${response.code}" })
                json
            }
        }

    private fun parseTimestamp(value: String): Timestamp? = try {
        if (value.isBlank()) null else Timestamp(Date.from(java.time.Instant.parse(value)))
    } catch (_: Exception) { null }

    private fun toDeveloperProfile(j: JSONObject) = DeveloperProfile(
        id = j.optString("firebase_uid"), userId = j.optString("firebase_uid"),
        studioName = j.optString("studio_name"), bio = j.optString("bio"),
        website = j.optString("website"), supportEmail = j.optString("support_email"),
        logoUrl = j.optString("logo_url"), approvalStatus = j.optString("approval_status", "PENDING"),
        assignedPlanId = j.optString("assigned_plan_id", "plan_starter"), adminNote = j.optString("admin_note"),
        verified = j.optBoolean("verified"), suspended = j.optBoolean("suspended"),
        totalDownloads = j.optLong("total_downloads"), averageRating = j.optDouble("average_rating"),
        appCount = j.optLong("app_count"), createdAt = parseTimestamp(j.optString("created_at")),
        updatedAt = parseTimestamp(j.optString("updated_at"))
    )

    private fun toMarketplaceApp(j: JSONObject): MarketplaceApp {
        val perms = j.optJSONArray("permissions") ?: JSONArray()
        val screenshots = runCatching { JSONArray(j.optString("screenshots", "[]")) }.getOrDefault(JSONArray())
        return MarketplaceApp(
            id = j.optString("package_name"), packageName = j.optString("package_name"),
            title = j.optString("name"), shortDescription = j.optString("short_description"),
            description = j.optString("description"), developerId = j.optString("developer_uid"),
            developerName = j.optString("developer_name"), categoryId = j.optString("category"),
            categoryName = j.optString("category"), iconUrl = j.optString("icon"), apkUrl = j.optString("apk_url"),
            sha256 = j.optString("sha256"), signingCertSha256 = j.optString("signing_cert_sha256"),
            versionName = j.optString("version"), versionCode = j.optLong("version_code", 1),
            fileSizeBytes = j.optLong("file_size_bytes"), minSdk = j.optLong("min_sdk", 24),
            permissions = (0 until perms.length()).map { perms.optString(it) },
            screenshotUrls = (0 until screenshots.length()).map { screenshots.optString(it) },
            changelog = j.optString("changelog"), status = j.optString("status", "PENDING"),
            securityStatus = j.optString("security_status", "PENDING_REVIEW"),
            adminFeedback = j.optString("admin_feedback"), downloadCount = j.optLong("downloads"),
            featured = j.optBoolean("featured"), hasBeta = j.optBoolean("has_beta"),
            betaVersionName = j.optString("beta_version_name"), betaVersionCode = j.optLong("beta_version_code"),
            betaApkUrl = j.optString("beta_apk_url"), betaSha256 = j.optString("beta_sha256"),
            createdAt = parseTimestamp(j.optString("created_at")), updatedAt = parseTimestamp(j.optString("updated_at"))
        )
    }

}
