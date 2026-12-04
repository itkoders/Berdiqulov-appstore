package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.DeveloperRepository
import com.example.domain.model.DeveloperProfile
import com.example.domain.model.MarketplaceApp
import com.example.security.ApkInspectionResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class DeveloperUiState(
    val isSubmitting: Boolean = false,
    val inspectedApkFile: File? = null,
    val inspectedApkResult: ApkInspectionResult? = null,
    val uploadedApkUrl: String = "",
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

class DeveloperViewModel(
    private val developerRepository: DeveloperRepository,
    private val currentUserId: String
) : ViewModel() {

    val developerProfile: StateFlow<DeveloperProfile?> =
        developerRepository.observeMyDeveloperProfile(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val myApps: StateFlow<List<MarketplaceApp>> =
        developerRepository.observeMySubmittedApps(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _uiState = MutableStateFlow(DeveloperUiState())
    val uiState: StateFlow<DeveloperUiState> = _uiState.asStateFlow()

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(statusMessage = null, errorMessage = null)
    }

    fun registerDeveloper(studioName: String, bio: String, supportEmail: String, website: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSubmitting = true, errorMessage = null)
            developerRepository.registerDeveloper(studioName, bio, supportEmail, website)
                .onSuccess {
                    _uiState.value = _uiState.value.copy(
                        isSubmitting = false,
                        statusMessage = "Dasturchi profili ro'yxatdan o'tkazildi!"
                    )
                }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(
                        isSubmitting = false,
                        errorMessage = err.localizedMessage ?: "Ro'yxatdan o'tishda xatolik"
                    )
                }
        }
    }

    fun inspectPickedApk(uri: Uri) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSubmitting = true, errorMessage = null)
            developerRepository.inspectSelectedApkUri(uri)
                .onSuccess { (file, inspection) ->
                    _uiState.value = _uiState.value.copy(
                        isSubmitting = false,
                        inspectedApkFile = file,
                        inspectedApkResult = inspection,
                        statusMessage = "APK tekshirildi: ${inspection.packageName} v${inspection.versionName}"
                    )
                }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(
                        isSubmitting = false,
                        errorMessage = err.localizedMessage ?: "APK tahlil qilib bo'lmadi"
                    )
                }
        }
    }

    fun uploadStagedApkToStorage(appIdHint: String) {
        val file = _uiState.value.inspectedApkFile ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSubmitting = true, errorMessage = null)
            developerRepository.uploadApkToFirebaseStorage(file, appIdHint.ifBlank { "pkg_${System.currentTimeMillis()}" })
                .onSuccess { url ->
                    _uiState.value = _uiState.value.copy(
                        isSubmitting = false,
                        uploadedApkUrl = url,
                        statusMessage = "APK bulutli omborga muvaffaqiyatli yuklandi!"
                    )
                }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(
                        isSubmitting = false,
                        errorMessage = err.localizedMessage
                    )
                }
        }
    }

    fun submitApplication(
        existingAppId: String?,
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
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSubmitting = true, errorMessage = null)
            val studioName = developerProfile.value?.studioName ?: "ITKODERS Developer"
            developerRepository.submitOrUpdateApp(
                existingAppId = existingAppId,
                developerName = studioName,
                title = title,
                packageName = packageName,
                shortDescription = shortDescription,
                description = description,
                categoryId = categoryId,
                categoryName = categoryName,
                apkUrl = apkUrl,
                sha256 = sha256,
                signingCertSha256 = signingCertSha256,
                versionName = versionName,
                versionCode = versionCode,
                fileSizeBytes = fileSizeBytes,
                minSdk = minSdk,
                permissions = permissions,
                changelog = changelog,
                submitForReview = submitForReview,
                isBetaRelease = isBetaRelease
            ).onSuccess {
                _uiState.value = _uiState.value.copy(
                    isSubmitting = false,
                    statusMessage = if (submitForReview) "Ilova Super Admin tekshiruviga yuborildi (PENDING)" else "Qoralama saqlandi (DRAFT)"
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isSubmitting = false,
                    errorMessage = err.localizedMessage ?: "Ilovani yuborishda xatolik"
                )
            }
        }
    }
}
