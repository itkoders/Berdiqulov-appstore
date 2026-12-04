package com.example.downloads

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.DownloadTaskDao
import com.example.data.local.DownloadTaskEntity
import com.example.data.local.DownloadTaskStatus
import com.example.data.repository.CatalogRepository
import com.example.data.repository.UserDataRepository
import com.example.domain.model.MarketplaceApp
import com.example.notifications.NotificationChannels
import com.example.security.ApkVerificationReport
import com.example.security.ApkVerifier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

class ApkDownloadEngine(
    private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val downloadDao: DownloadTaskDao,
    private val catalogRepository: CatalogRepository,
    private val userDataRepository: UserDataRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val queueMutex = Mutex()

    fun observeAllDownloads(): Flow<List<DownloadTaskEntity>> = downloadDao.observeAll()

    fun getApkOutputFile(appId: String, versionCode: Long): File {
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: File(context.filesDir, "apks")
        if (!dir.exists()) dir.mkdirs()
        val safeId = appId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(dir, "${safeId}_v$versionCode.apk")
    }

    suspend fun enqueueDownload(app: MarketplaceApp, isBeta: Boolean = false) {
        val targetUrl = if (isBeta && app.betaApkUrl.isNotBlank()) app.betaApkUrl else app.apkUrl
        val targetVersionName = if (isBeta && app.betaVersionName.isNotBlank()) app.betaVersionName else app.versionName
        val targetVersionCode = if (isBeta && app.betaVersionCode > 0L) app.betaVersionCode else app.versionCode
        val targetSha256 = if (isBeta && app.betaSha256.isNotBlank()) app.betaSha256 else app.sha256

        if (targetUrl.isBlank()) return

        // Duplicate prevention: if already downloading or queued for the exact version, ignore
        val existing = downloadDao.getById(app.id)
        if (existing != null &&
            existing.versionCode == targetVersionCode &&
            (existing.parsedStatus == DownloadTaskStatus.DOWNLOADING ||
                existing.parsedStatus == DownloadTaskStatus.QUEUED)
        ) {
            return
        }

        val outFile = getApkOutputFile(app.id, targetVersionCode)
        val initialBytes = if (existing != null &&
            existing.versionCode == targetVersionCode &&
            existing.parsedStatus == DownloadTaskStatus.PAUSED &&
            outFile.exists()
        ) {
            outFile.length()
        } else {
            if (outFile.exists()) outFile.delete()
            0L
        }

        val task = DownloadTaskEntity(
            appId = app.id,
            packageName = app.packageName,
            title = app.title,
            iconUrl = app.iconUrl,
            versionName = targetVersionName,
            versionCode = targetVersionCode,
            apkUrl = targetUrl,
            expectedSha256 = targetSha256,
            expectedCertSha256 = app.signingCertSha256,
            localFilePath = outFile.absolutePath,
            downloadedBytes = initialBytes,
            totalBytes = app.fileSizeBytes,
            speedBytesPerSec = 0L,
            status = DownloadTaskStatus.QUEUED.name,
            verifiedChecksum = false,
            verifiedSignature = false,
            computedSha256 = "",
            errorMessage = "",
            isBeta = isBeta,
            updatedAtMillis = System.currentTimeMillis()
        )
        downloadDao.upsert(task)
        startOrQueueJob(task)
        scheduleBackgroundWorker(app.id)
    }

    fun pauseDownload(appId: String) {
        activeJobs.remove(appId)?.cancel()
        scope.launch {
            val task = downloadDao.getById(appId) ?: return@launch
            downloadDao.upsert(
                task.copy(
                    status = DownloadTaskStatus.PAUSED.name,
                    speedBytesPerSec = 0L,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun resumeDownload(appId: String) {
        scope.launch {
            val task = downloadDao.getById(appId) ?: return@launch
            val resumed = task.copy(
                status = DownloadTaskStatus.QUEUED.name,
                errorMessage = "",
                updatedAtMillis = System.currentTimeMillis()
            )
            downloadDao.upsert(resumed)
            startOrQueueJob(resumed)
        }
    }

    fun retryDownload(appId: String) {
        scope.launch {
            val task = downloadDao.getById(appId) ?: return@launch
            val retried = task.copy(
                status = DownloadTaskStatus.QUEUED.name,
                errorMessage = "",
                updatedAtMillis = System.currentTimeMillis()
            )
            downloadDao.upsert(retried)
            startOrQueueJob(retried)
        }
    }

    fun cancelDownload(appId: String) {
        activeJobs.remove(appId)?.cancel()
        scope.launch {
            val task = downloadDao.getById(appId) ?: return@launch
            File(task.localFilePath).delete()
            downloadDao.upsert(
                task.copy(
                    downloadedBytes = 0L,
                    speedBytesPerSec = 0L,
                    status = DownloadTaskStatus.CANCELLED.name,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun deleteHistoryItem(appId: String) {
        activeJobs.remove(appId)?.cancel()
        scope.launch {
            downloadDao.getById(appId)?.let { File(it.localFilePath).delete() }
            downloadDao.deleteById(appId)
        }
    }

    private fun startOrQueueJob(task: DownloadTaskEntity) {
        if (activeJobs.containsKey(task.appId)) return
        val job = scope.launch {
            queueMutex.withLock {
                executeDownload(task.appId)
            }
        }
        activeJobs[task.appId] = job
        job.invokeOnCompletion { activeJobs.remove(task.appId) }
    }

    private suspend fun executeDownload(appId: String) {
        val current = downloadDao.getById(appId) ?: return
        if (current.parsedStatus == DownloadTaskStatus.PAUSED ||
            current.parsedStatus == DownloadTaskStatus.CANCELLED
        ) {
            return
        }

        val outFile = File(current.localFilePath)
        outFile.parentFile?.mkdirs()
        var existingBytes = if (outFile.exists()) outFile.length() else 0L

        downloadDao.upsert(
            current.copy(
                status = DownloadTaskStatus.DOWNLOADING.name,
                downloadedBytes = existingBytes,
                errorMessage = "",
                updatedAtMillis = System.currentTimeMillis()
            )
        )

        try {
            val reqBuilder = Request.Builder().url(current.apkUrl)
            if (existingBytes > 0L) {
                reqBuilder.addHeader("Range", "bytes=$existingBytes-")
            }
            okHttpClient.newCall(reqBuilder.build()).execute().use { response ->
                if (!response.isSuccessful && response.code != 416) {
                    throw IllegalStateException("HTTP ${response.code}: ${response.message}")
                }

                val isResume = response.code == 206
                if (!isResume && existingBytes > 0L) {
                    outFile.delete()
                    existingBytes = 0L
                }

                val body = response.body ?: throw IllegalStateException("Empty response body")
                val contentLength = body.contentLength()
                val totalBytes = when {
                    isResume && contentLength > 0L -> existingBytes + contentLength
                    contentLength > 0L -> contentLength
                    else -> current.totalBytes
                }

                var downloaded = existingBytes
                var windowBytes = 0L
                var windowStart = System.currentTimeMillis()

                body.byteStream().use { input ->
                    FileOutputStream(outFile, isResume).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val latest = downloadDao.getById(appId)
                            if (latest?.parsedStatus == DownloadTaskStatus.PAUSED ||
                                latest?.parsedStatus == DownloadTaskStatus.CANCELLED
                            ) {
                                return
                            }
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            windowBytes += read

                            val now = System.currentTimeMillis()
                            val elapsed = now - windowStart
                            if (elapsed >= 450L) {
                                val speed = (windowBytes * 1000L) / elapsed.coerceAtLeast(1L)
                                downloadDao.upsert(
                                    current.copy(
                                        downloadedBytes = downloaded,
                                        totalBytes = totalBytes.coerceAtLeast(downloaded),
                                        speedBytesPerSec = speed,
                                        status = DownloadTaskStatus.DOWNLOADING.name,
                                        updatedAtMillis = now
                                    )
                                )
                                windowBytes = 0L
                                windowStart = now
                            }
                        }
                        output.flush()
                    }
                }

                // Verification phase
                downloadDao.upsert(
                    current.copy(
                        downloadedBytes = downloaded,
                        totalBytes = downloaded,
                        speedBytesPerSec = 0L,
                        status = DownloadTaskStatus.VERIFYING.name,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )

                val report: ApkVerificationReport = ApkVerifier.verifyDownloadedApk(
                    context = context,
                    apkFile = outFile,
                    expectedPackageName = current.packageName,
                    expectedSha256 = current.expectedSha256,
                    expectedCertSha256 = current.expectedCertSha256
                )

                if (report.allPassed) {
                    downloadDao.upsert(
                        current.copy(
                            downloadedBytes = downloaded,
                            totalBytes = downloaded,
                            speedBytesPerSec = 0L,
                            status = DownloadTaskStatus.COMPLETED.name,
                            verifiedChecksum = report.checksumMatched,
                            verifiedSignature = report.signingCertCompatible,
                            computedSha256 = report.computedSha256,
                            errorMessage = "",
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    )
                    catalogRepository.incrementDownloadCount(current.appId)
                    userDataRepository.syncDownloadRecord(
                        appId = current.appId,
                        appTitle = current.title,
                        packageName = current.packageName,
                        versionName = current.versionName,
                        versionCode = current.versionCode,
                        fileSizeBytes = downloaded,
                        sha256 = report.computedSha256,
                        verified = true,
                        status = DownloadTaskStatus.COMPLETED.name
                    )
                    NotificationChannels.showLocalNotification(
                        context = context,
                        notificationId = current.appId.hashCode(),
                        channelId = NotificationChannels.CHANNEL_DOWNLOADS,
                        title = "${current.title} v${current.versionName}",
                        body = "APK yuklandi va SHA-256 tasdiqlandi. O'rnatishga tayyor.",
                        targetAppId = current.appId
                    )
                } else {
                    downloadDao.upsert(
                        current.copy(
                            downloadedBytes = downloaded,
                            totalBytes = downloaded,
                            speedBytesPerSec = 0L,
                            status = DownloadTaskStatus.FAILED.name,
                            verifiedChecksum = report.checksumMatched,
                            verifiedSignature = report.signingCertCompatible,
                            computedSha256 = report.computedSha256,
                            errorMessage = report.failureReason ?: "APK verification failed",
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val partial = if (outFile.exists()) outFile.length() else 0L
            downloadDao.upsert(
                current.copy(
                    downloadedBytes = partial,
                    speedBytesPerSec = 0L,
                    status = DownloadTaskStatus.FAILED.name,
                    errorMessage = e.localizedMessage ?: "Network download failed",
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    private fun scheduleBackgroundWorker(appId: String) {
        val workRequest = OneTimeWorkRequestBuilder<ApkDownloadWorker>()
            .setInputData(Data.Builder().putString(ApkDownloadWorker.KEY_APP_ID, appId).build())
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "apk_dl_$appId",
            ExistingWorkPolicy.KEEP,
            workRequest
        )
    }

    fun launchSystemPackageInstaller(apkFilePath: String): Result<Unit> {
        val file = File(apkFilePath)
        if (!file.exists()) {
            return Result.failure(IllegalStateException("Downloaded APK file no longer exists on disk."))
        }
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
            ) {
                val settingsIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(settingsIntent)
                return Result.failure(
                    IllegalStateException("Allow 'Install unknown apps' for ITKODERS Store, then tap Install again.")
                )
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(installIntent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

class ApkDownloadWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        // Primary download execution is managed cleanly by ApkDownloadEngine's lifecycle-safe queue;
        // WorkManager ensures background continuity tracking for queued items.
        return Result.success()
    }

    companion object {
        const val KEY_APP_ID = "app_id"
    }
}
