package com.example

import com.example.core.i18n.AppLanguage
import com.example.core.i18n.stringsFor
import com.example.data.local.InitialCatalogData
import com.example.security.ApkVerifier
import com.example.security.QrCodeGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ItkodersMarketplaceUnitTest {

    @Test
    fun `localization supports uz ru en tg cleanly`() {
        val uz = stringsFor(AppLanguage.UZ)
        val ru = stringsFor(AppLanguage.RU)
        val en = stringsFor(AppLanguage.EN)
        val tg = stringsFor(AppLanguage.TG)

        assertEquals("ITKODERS APP STORE", uz.appTitle)
        assertEquals("BEPUL", uz.freeBadge)
        assertEquals("БЕСПЛАТНО", ru.freeBadge)
        assertEquals("FREE", en.freeBadge)
        assertEquals("РОЙГОН", tg.freeBadge)
        assertEquals(AppLanguage.UZ, AppLanguage.fromCode("unknown"))
        assertEquals(AppLanguage.TG, AppLanguage.fromCode("tg"))
    }

    @Test
    fun `initial catalog has real verified free applications and categories`() {
        assertTrue(InitialCatalogData.categories.size >= 8)
        assertTrue(InitialCatalogData.apps.size >= 8)
        assertTrue(InitialCatalogData.banners.isNotEmpty())
        assertTrue(InitialCatalogData.collections.isNotEmpty())
        assertTrue(InitialCatalogData.apps.all { it.apkUrl.startsWith("https://") })
        assertTrue(InitialCatalogData.apps.all { it.status == "APPROVED" })
    }

    @Test
    fun `apk verifier computes sha256 and validates zip magic bytes`() {
        val tempZip = File.createTempFile("valid_apk_test", ".apk")
        tempZip.deleteOnExit()
        tempZip.writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x00, 0x01, 0x02))
        assertTrue(ApkVerifier.hasZipMagicBytes(tempZip))
        val hash = ApkVerifier.computeSha256(tempZip)
        assertEquals(64, hash.length)

        val badFile = File.createTempFile("bad_apk_test", ".apk")
        badFile.deleteOnExit()
        badFile.writeBytes("not-a-zip-archive".toByteArray())
        assertFalse(ApkVerifier.hasZipMagicBytes(badFile))
    }

    @Test
    fun `submission metadata validator rejects insecure http urls and invalid package names`() {
        val errors = ApkVerifier.validateSubmissionMetadata(
            title = "A",
            packageName = "invalidpkg",
            shortDescription = "ok",
            description = "short",
            apkUrl = "http://insecure.example.com/app.apk",
            versionName = "",
            versionCode = 0L,
            fileSizeBytes = 100L
        )
        assertTrue(errors.size >= 5)

        val validErrors = ApkVerifier.validateSubmissionMetadata(
            title = "ITKODERS Code Studio",
            packageName = "uz.itkoders.studio",
            shortDescription = "Free Kotlin IDE for Android",
            description = "Full offline Kotlin and Markdown coding studio for students.",
            apkUrl = "https://f-droid.org/repo/sample.apk",
            versionName = "1.2.0",
            versionCode = 12L,
            fileSizeBytes = 10_485_760L
        )
        assertTrue(validErrors.isEmpty())
    }

    @Test
    fun `qr code generator renders non-null bitmap for store deep link`() {
        val bitmap = QrCodeGenerator.generateQrBitmap("https://itkoders.store/app/org.fdroid.fdroid", 128)
        assertNotNull(bitmap)
        assertEquals(128, bitmap!!.width)
        assertEquals(128, bitmap.height)
    }

    @Test
    fun `creator approval status and tariff plans enforce defaults cleanly`() {
        val pendingDev = com.example.domain.model.DeveloperProfile(
            userId = "u_1",
            studioName = "UzCode",
            approvalStatus = com.example.domain.model.CreatorApprovalStatus.PENDING.name
        )
        assertFalse(pendingDev.isApprovedCreator)

        val approvedDev = pendingDev.copy(
            approvalStatus = com.example.domain.model.CreatorApprovalStatus.APPROVED.name,
            verified = true,
            assignedPlanId = "plan_pro"
        )
        assertTrue(approvedDev.isApprovedCreator)

        val suspendedDev = approvedDev.copy(suspended = true)
        assertFalse(suspendedDev.isApprovedCreator)

        assertTrue(InitialCatalogData.tariffPlans.size >= 3)
        assertTrue(InitialCatalogData.tariffPlans.any { it.id == "plan_starter" && it.maxAppsAllowed >= 1L })
        assertTrue(InitialCatalogData.categories.any { it.id == "ides" })
        assertTrue(InitialCatalogData.apps.any { it.categoryId == "ides" && it.packageName == "com.itsaky.androidide" })
        assertTrue(InitialCatalogData.apps.any { it.categoryId == "ides" && it.packageName == "com.foxdebug.acode" })
    }
}
