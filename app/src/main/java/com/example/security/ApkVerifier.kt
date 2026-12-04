package com.example.security

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

data class ApkInspectionResult(
    val isValidApk: Boolean,
    val packageName: String = "",
    val versionName: String = "",
    val versionCode: Long = 0L,
    val minSdk: Int = 24,
    val fileSizeBytes: Long = 0L,
    val sha256: String = "",
    val signingCertSha256: String = "",
    val permissions: List<String> = emptyList(),
    val errorReason: String? = null
)

data class InstalledPackageState(
    val isInstalled: Boolean,
    val versionName: String = "",
    val versionCode: Long = 0L,
    val signingCertSha256: String = ""
)

data class ApkVerificationReport(
    val checksumMatched: Boolean,
    val validApkArchive: Boolean,
    val packageIdentityMatched: Boolean,
    val signingCertCompatible: Boolean,
    val computedSha256: String,
    val archiveCertSha256: String,
    val archivePackageName: String,
    val archiveVersionCode: Long,
    val failureReason: String? = null
) {
    val allPassed: Boolean
        get() = checksumMatched && validApkArchive && packageIdentityMatched && signingCertCompatible
}

object ApkVerifier {

    fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buffer = ByteArray(16 * 1024)
            var read = input.read(buffer)
            while (read > 0) {
                digest.update(buffer, 0, read)
                read = input.read(buffer)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun hasZipMagicBytes(file: File): Boolean {
        if (!file.exists() || file.length() < 4) return false
        return try {
            FileInputStream(file).use { input ->
                val header = ByteArray(4)
                val read = input.read(header)
                read == 4 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()
            }
        } catch (_: Exception) {
            false
        }
    }

    @Suppress("DEPRECATION")
    fun inspectApkFile(context: Context, file: File): ApkInspectionResult {
        if (!file.exists() || file.length() <= 0L) {
            return ApkInspectionResult(isValidApk = false, errorReason = "APK file not found or empty")
        }
        if (!hasZipMagicBytes(file)) {
            return ApkInspectionResult(isValidApk = false, errorReason = "Invalid APK container header (not a valid ZIP/APK)")
        }

        val sha256 = computeSha256(file)
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_PERMISSIONS
        } else {
            PackageManager.GET_SIGNATURES or PackageManager.GET_PERMISSIONS
        }

        val info: PackageInfo = pm.getPackageArchiveInfo(file.absolutePath, flags)
            ?: return ApkInspectionResult(
                isValidApk = false,
                fileSizeBytes = file.length(),
                sha256 = sha256,
                errorReason = "PackageManager could not parse AndroidManifest from APK"
            )

        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            info.versionCode.toLong()
        }

        val minSdk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            info.applicationInfo?.minSdkVersion ?: 24
        } else {
            24
        }

        val certSha = extractSigningCertSha256(info)
        val perms = info.requestedPermissions?.toList()?.take(40) ?: emptyList()

        return ApkInspectionResult(
            isValidApk = true,
            packageName = info.packageName.orEmpty(),
            versionName = info.versionName.orEmpty().ifBlank { "1.0" },
            versionCode = versionCode.coerceAtLeast(1L),
            minSdk = minSdk.coerceIn(21, 36),
            fileSizeBytes = file.length(),
            sha256 = sha256,
            signingCertSha256 = certSha,
            permissions = perms
        )
    }

    @Suppress("DEPRECATION")
    fun getInstalledState(context: Context, packageName: String): InstalledPackageState {
        if (packageName.isBlank()) return InstalledPackageState(isInstalled = false)
        return try {
            val pm = context.packageManager
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                PackageManager.GET_SIGNATURES
            }
            val info = pm.getPackageInfo(packageName, flags)
            val vCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                info.versionCode.toLong()
            }
            InstalledPackageState(
                isInstalled = true,
                versionName = info.versionName.orEmpty(),
                versionCode = vCode,
                signingCertSha256 = extractSigningCertSha256(info)
            )
        } catch (_: Exception) {
            InstalledPackageState(isInstalled = false)
        }
    }

    fun verifyDownloadedApk(
        context: Context,
        apkFile: File,
        expectedPackageName: String,
        expectedSha256: String,
        expectedCertSha256: String
    ): ApkVerificationReport {
        val inspection = inspectApkFile(context, apkFile)
        if (!inspection.isValidApk) {
            return ApkVerificationReport(
                checksumMatched = false,
                validApkArchive = false,
                packageIdentityMatched = false,
                signingCertCompatible = false,
                computedSha256 = inspection.sha256,
                archiveCertSha256 = "",
                archivePackageName = "",
                archiveVersionCode = 0L,
                failureReason = inspection.errorReason ?: "Invalid APK archive"
            )
        }

        val checksumOk = expectedSha256.isBlank() ||
            inspection.sha256.equals(expectedSha256.trim(), ignoreCase = true)
        val packageOk = expectedPackageName.isBlank() ||
            inspection.packageName == expectedPackageName

        val installedState = getInstalledState(context, inspection.packageName)
        val certOk = when {
            expectedCertSha256.isNotBlank() && inspection.signingCertSha256.isNotBlank() ->
                expectedCertSha256.equals(inspection.signingCertSha256, ignoreCase = true)
            installedState.isInstalled && installedState.signingCertSha256.isNotBlank() && inspection.signingCertSha256.isNotBlank() ->
                installedState.signingCertSha256.equals(inspection.signingCertSha256, ignoreCase = true)
            else -> true
        }

        val reason = when {
            !checksumOk -> "SHA-256 checksum mismatch"
            !packageOk -> "Package ID mismatch (${inspection.packageName} != $expectedPackageName)"
            !certOk -> "Signing certificate mismatch with installed or expected signature"
            else -> null
        }

        return ApkVerificationReport(
            checksumMatched = checksumOk,
            validApkArchive = true,
            packageIdentityMatched = packageOk,
            signingCertCompatible = certOk,
            computedSha256 = inspection.sha256,
            archiveCertSha256 = inspection.signingCertSha256,
            archivePackageName = inspection.packageName,
            archiveVersionCode = inspection.versionCode,
            failureReason = reason
        )
    }

    fun validateSubmissionMetadata(
        title: String,
        packageName: String,
        shortDescription: String,
        description: String,
        apkUrl: String,
        versionName: String,
        versionCode: Long,
        fileSizeBytes: Long
    ): List<String> {
        val errors = mutableListOf<String>()
        if (title.trim().length !in 2..60) errors += "Title must be 2-60 characters."
        if (!Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+$").matches(packageName.trim())) {
            errors += "Invalid Android package name (e.g. uz.itkoders.app)."
        }
        if (shortDescription.trim().length < 4) errors += "Short description is too short."
        if (description.trim().length < 10) errors += "Full description must be at least 10 characters."
        if (!apkUrl.startsWith("https://")) errors += "APK URL must use HTTPS."
        if (versionName.isBlank()) errors += "Version name is required."
        if (versionCode < 1) errors += "Version code must be >= 1."
        if (fileSizeBytes > 524_288_000L) errors += "APK exceeds 500 MB marketplace limit."
        return errors
    }

    @Suppress("DEPRECATION")
    private fun extractSigningCertSha256(info: PackageInfo): String {
        return try {
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.signingInfo?.apkContentsSigners
            } else {
                info.signatures
            }
            val firstSig = signatures?.firstOrNull() ?: return ""
            val digest = MessageDigest.getInstance("SHA-256").digest(firstSig.toByteArray())
            digest.joinToString(":") { "%02X".format(it) }
        } catch (_: Exception) {
            ""
        }
    }
}
