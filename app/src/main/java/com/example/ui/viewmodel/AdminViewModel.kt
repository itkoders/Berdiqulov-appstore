package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.AdminRepository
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AdminViewModel(
    private val adminRepository: AdminRepository,
    isAdmin: Boolean
) : ViewModel() {

    val allApps: StateFlow<List<MarketplaceApp>> =
        adminRepository.observeAllAppsAdmin(isAdmin)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allUsers: StateFlow<List<UserProfile>> =
        adminRepository.observeAllUsersAdmin(isAdmin)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allDevelopers: StateFlow<List<DeveloperProfile>> =
        adminRepository.observeAllDevelopersAdmin(isAdmin)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allReports: StateFlow<List<MarketplaceReport>> =
        adminRepository.observeAllReportsAdmin(isAdmin)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val auditLogs: StateFlow<List<AdminActionLog>> =
        adminRepository.observeAuditLogsAdmin(isAdmin)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val tariffPlans: StateFlow<List<TariffPlan>> =
        adminRepository.observeAllTariffPlansAdmin(isAdmin)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun clearStatus() {
        _statusMessage.value = null
    }

    fun moderateApp(app: MarketplaceApp, newStatus: AppStatus, feedback: String, securityStatus: SecurityStatus = SecurityStatus.VERIFIED) {
        viewModelScope.launch {
            _busy.value = true
            adminRepository.moderateApp(app, newStatus, feedback, securityStatus)
                .onSuccess { _statusMessage.value = "${app.title}: ${newStatus.name}" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Admin action failed" }
            _busy.value = false
        }
    }

    fun toggleSpotlight(appId: String, featured: Boolean, editorChoice: Boolean, appOfTheDay: Boolean) {
        viewModelScope.launch {
            adminRepository.toggleAppSpotlight(appId, featured, editorChoice, appOfTheDay)
                .onSuccess { _statusMessage.value = "Spotlight yangilandi" }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun deleteApp(appId: String) {
        viewModelScope.launch {
            adminRepository.deleteAppAdmin(appId)
                .onSuccess { _statusMessage.value = "Ilova o'chirildi" }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun updateDeveloper(devId: String, verified: Boolean, suspended: Boolean) {
        viewModelScope.launch {
            adminRepository.updateDeveloperVerification(devId, verified, suspended)
                .onSuccess { _statusMessage.value = "Dasturchi holati yangilandi" }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun approveOrRejectCreator(
        developerId: String,
        approvalStatus: CreatorApprovalStatus,
        assignedPlanId: String,
        adminNote: String
    ) {
        viewModelScope.launch {
            _busy.value = true
            adminRepository.approveOrRejectCreator(developerId, approvalStatus, assignedPlanId, adminNote)
                .onSuccess {
                    _statusMessage.value = when (approvalStatus) {
                        CreatorApprovalStatus.APPROVED -> "Creator tasdiqlandi ($assignedPlanId)"
                        CreatorApprovalStatus.REJECTED -> "Creator arizasi rad etildi"
                        CreatorApprovalStatus.PENDING -> "Creator kutilmoqda holatiga qaytarildi"
                    }
                }
                .onFailure { _statusMessage.value = it.localizedMessage }
            _busy.value = false
        }
    }

    fun saveTariffPlan(plan: TariffPlan) {
        viewModelScope.launch {
            _busy.value = true
            adminRepository.saveTariffPlan(plan)
                .onSuccess { _statusMessage.value = "Tarif rejasi saqlandi: ${plan.name}" }
                .onFailure { _statusMessage.value = it.localizedMessage }
            _busy.value = false
        }
    }

    fun deleteTariffPlan(planId: String) {
        viewModelScope.launch {
            adminRepository.deleteTariffPlan(planId)
                .onSuccess { _statusMessage.value = "Tarif rejasi o'chirildi" }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun publishAppVersionUpdate(
        app: MarketplaceApp,
        newVersionName: String,
        newVersionCode: Long,
        newApkUrl: String,
        changelog: String
    ) {
        viewModelScope.launch {
            _busy.value = true
            adminRepository.publishAppVersionUpdate(app, newVersionName, newVersionCode, newApkUrl, changelog)
                .onSuccess { _statusMessage.value = "${app.title} v$newVersionName yangilanishi chiqarildi!" }
                .onFailure { _statusMessage.value = it.localizedMessage }
            _busy.value = false
        }
    }

    fun publishStoreRelease(release: StoreReleaseInfo) {
        viewModelScope.launch {
            _busy.value = true
            adminRepository.publishStoreRelease(release)
                .onSuccess { _statusMessage.value = "ITKODERS Store v${release.versionName} relizi chiqarildi!" }
                .onFailure { _statusMessage.value = it.localizedMessage }
            _busy.value = false
        }
    }

    fun setUserBanned(userId: String, banned: Boolean) {
        viewModelScope.launch {
            adminRepository.setUserBanStatus(userId, banned)
                .onSuccess { _statusMessage.value = if (banned) "Foydalanuvchi bloklandi" else "Blokdan chiqarildi" }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun resolveReport(reportId: String, status: ReportStatus, note: String) {
        viewModelScope.launch {
            adminRepository.resolveReport(reportId, status, note)
                .onSuccess { _statusMessage.value = "Shikoyat yopildi: ${status.name}" }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun saveCategory(category: MarketplaceCategory) {
        viewModelScope.launch {
            adminRepository.saveCategory(category)
                .onSuccess { _statusMessage.value = "Kategoriya saqlandi" }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun saveBanner(banner: MarketplaceBanner) {
        viewModelScope.launch {
            adminRepository.saveBanner(banner)
                .onSuccess { _statusMessage.value = "Banner saqlandi" }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun publishAnnouncement(title: String, body: String, audience: String, severity: String) {
        viewModelScope.launch {
            adminRepository.publishAnnouncement(title, body, audience, severity)
                .onSuccess { _statusMessage.value = "E'lon nashr qilindi" }
                .onFailure { _statusMessage.value = it.localizedMessage }
        }
    }

    fun syncInitialCatalog() {
        viewModelScope.launch {
            _busy.value = true
            adminRepository.syncInitialCatalogToCloud()
                .onSuccess { count -> _statusMessage.value = "Firestore kataloqi sinxronlandi ($count ta yozuv)" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Sinxronlashda xatolik" }
            _busy.value = false
        }
    }
}
