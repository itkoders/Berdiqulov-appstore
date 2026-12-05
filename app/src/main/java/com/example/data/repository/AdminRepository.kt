package com.example.data.repository

import com.example.data.local.InitialCatalogData
import com.example.data.remote.NeonApi
import com.example.domain.model.*
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date
import java.util.UUID

class AdminRepository(private val api:NeonApi,private val auth:FirebaseAuth){
    private fun admin(){val u=auth.currentUser?:error("Admin authentication required.");check(u.email.equals("itkoders@gmail.com",true)&&u.isEmailVerified){"Super Admin access required."}}
    private fun ts(j:JSONObject,k:String):Timestamp?=runCatching{val s=j.optString(k);if(s.isBlank())null else Timestamp(Date.from(java.time.Instant.parse(s)))}.getOrNull()
    private fun app(j:JSONObject)=MarketplaceApp(
        id=j.optString("id"),packageName=j.optString("package_name"),title=j.optString("name"),shortDescription=j.optString("short_description"),
        description=j.optString("description"),developerId=j.optString("developer_uid"),developerName=j.optString("developer_name"),
        categoryId=j.optString("category"),categoryName=j.optString("category"),iconUrl=j.optString("icon"),apkUrl=j.optString("apk_url"),
        sha256=j.optString("sha256"),signingCertSha256=j.optString("signing_cert_sha256"),versionName=j.optString("version"),
        versionCode=j.optLong("version_code",1),fileSizeBytes=j.optLong("file_size_bytes"),minSdk=j.optLong("min_sdk",24),
        permissions=arr(j.optJSONArray("permissions")),screenshotUrls=runCatching{arr(JSONArray(j.optString("screenshots","[]")))}.getOrDefault(emptyList()),
        changelog=j.optString("changelog"),status=j.optString("status","PENDING"),securityStatus=j.optString("security_status","PENDING_REVIEW"),
        adminFeedback=j.optString("admin_feedback"),downloadCount=j.optLong("downloads"),featured=j.optBoolean("featured"),
        hasBeta=j.optBoolean("has_beta"),betaVersionName=j.optString("beta_version_name"),betaVersionCode=j.optLong("beta_version_code"),
        betaApkUrl=j.optString("beta_apk_url"),betaSha256=j.optString("beta_sha256"),createdAt=ts(j,"created_at"),updatedAt=ts(j,"updated_at"))
    private fun arr(a:JSONArray?)=(0 until (a?.length()?:0)).map{a!!.optString(it)}
    private fun dev(j:JSONObject)=DeveloperProfile(
        id=j.optString("firebase_uid",j.optString("id")),userId=j.optString("firebase_uid",j.optString("id")),
        studioName=j.optString("studio_name",j.optString("studioName")),bio=j.optString("bio"),website=j.optString("website"),
        supportEmail=j.optString("support_email",j.optString("supportEmail")),logoUrl=j.optString("logo_url",j.optString("logoUrl")),
        approvalStatus=j.optString("approval_status",j.optString("approvalStatus","PENDING")),
        assignedPlanId=j.optString("assigned_plan_id",j.optString("assignedPlanId","plan_starter")),
        adminNote=j.optString("admin_note",j.optString("adminNote")),verified=j.optBoolean("verified"),suspended=j.optBoolean("suspended"),
        totalDownloads=j.optLong("total_downloads"),averageRating=j.optDouble("average_rating"),appCount=j.optLong("app_count"),
        createdAt=ts(j,"created_at"),updatedAt=ts(j,"updated_at"))
    private fun plan(j:JSONObject)=TariffPlan(id=j.optString("id"),name=j.optString("name"),description=j.optString("description"),
        priceLabel=j.optString("priceLabel","Bepul"),maxAppsAllowed=j.optLong("maxAppsAllowed",5),maxApkSizeMb=j.optLong("maxApkSizeMb",100),
        maxDailyUploads=j.optLong("maxDailyUploads",3),betaChannelEnabled=j.optBoolean("betaChannelEnabled",true),
        priorityModeration=j.optBoolean("priorityModeration"),analyticsAccess=j.optBoolean("analyticsAccess",true),
        active=j.optBoolean("active",true),sortOrder=j.optLong("sortOrder"),createdAt=ts(j,"createdAt"),updatedAt=ts(j,"updatedAt"))
    private fun user(j:JSONObject)=UserProfile(id=j.optString("id"),userId=j.optString("userId"),displayName=j.optString("displayName"),
        email=j.optString("email"),photoUrl=j.optString("photoUrl"),role=j.optString("role","USER"),language=j.optString("language","uz"),
        themeMode=j.optString("themeMode","DARK"),banned=j.optBoolean("banned"),notificationsEnabled=j.optBoolean("notificationsEnabled",true),
        createdAt=ts(j,"createdAt"),updatedAt=ts(j,"updatedAt"))
    private fun report(j:JSONObject)=MarketplaceReport(id=j.optString("id"),reporterId=j.optString("reporterId"),
        targetType=j.optString("targetType"),targetId=j.optString("targetId"),appId=j.optString("appId"),
        reason=j.optString("reason"),details=j.optString("details"),status=j.optString("status","OPEN"),
        resolutionNote=j.optString("resolutionNote"),createdAt=ts(j,"createdAt"),updatedAt=ts(j,"updatedAt"))
    private fun log(j:JSONObject)=AdminActionLog(id=j.optString("id"),adminId=j.optString("adminId"),adminEmail=j.optString("adminEmail"),
        action=j.optString("action"),targetType=j.optString("targetType"),targetId=j.optString("targetId"),
        details=j.optString("details"),createdAt=ts(j,"createdAt"))
    private suspend fun audit(action:String,type:String,id:String,details:String){
        val u=auth.currentUser?:error("Admin login required.")
        api.upsert("admin_actions",UUID.randomUUID().toString(),JSONObject().put("adminId",u.uid).put("adminEmail",u.email.orEmpty())
            .put("action",action).put("targetType",type).put("targetId",id).put("details",details.take(600)))
    }
    fun observeAllAppsAdmin(isAdmin:Boolean):Flow<List<MarketplaceApp  >> =flow{
        if(!isAdmin){emit(emptyList());return@flow};admin()
        val a=api.request("GET","/api/v1/admin/apps").optJSONArray("apps")?:JSONArray()
        emit((0 until a.length()).mapNotNull{a.optJSONObject(it)?.let(::app)})
    }
    fun observeAllUsersAdmin(isAdmin:Boolean):Flow<List<UserProfile  >> =flow{
        if(!isAdmin){emit(emptyList());return@flow};admin()
        val a=api.request("GET","/api/v1/admin/users").optJSONArray("users")?:JSONArray()
        emit((0 until a.length()).mapNotNull{a.optJSONObject(it)?.let(::user)})
    }
    fun observeAllDevelopersAdmin(isAdmin:Boolean):Flow<List<DeveloperProfile  >> =flow{
        if(!isAdmin){emit(emptyList());return@flow};admin()
        val a=api.request("GET","/api/v1/admin/developers").optJSONArray("developers")?:JSONArray()
        emit((0 until a.length()).mapNotNull{a.optJSONObject(it)?.let(::dev)})
    }
    fun observeAllReportsAdmin(isAdmin:Boolean):Flow<List<MarketplaceReport  >> =flow{
        if(!isAdmin){emit(emptyList());return@flow};admin()
        emit(api.adminRecords("reports").map(::report))
    }
    fun observeAuditLogsAdmin(isAdmin:Boolean):Flow<List<AdminActionLog  >> =flow{
        if(!isAdmin){emit(emptyList());return@flow};admin()
        emit(api.adminRecords("admin_actions").map(::log))
    }
    fun observeAllTariffPlansAdmin(isAdmin:Boolean):Flow<List<TariffPlan  >> =flow{
        if(!isAdmin){emit(emptyList());return@flow};admin()
        emit(api.adminRecords("tariff_plans").map(::plan).sortedBy{it.sortOrder}.ifEmpty{InitialCatalogData.tariffPlans})
    }
    suspend fun moderateApp(app:MarketplaceApp,newStatus:AppStatus,feedback:String,securityStatus:SecurityStatus=SecurityStatus.VERIFIED):Result<Unit> =runAdmin{
        api.request("POST","/api/v1/admin/moderate-app",JSONObject().put("appId",app.id).put("status",newStatus.name).put("feedback",feedback))
        if(app.developerId.isNotBlank()) api.request("POST","/api/v1/admin/users/"+enc(app.developerId)+"/notifications",
            JSONObject().put("type",if(newStatus==AppStatus.APPROVED)"APPROVAL" else "REJECTION")
                .put("title",app.title+": "+newStatus.name).put("body",feedback))
        audit("MODERATE_APP_"+newStatus.name,"APP",app.id,feedback)
    }
    suspend fun toggleAppSpotlight(appId:String,featured:Boolean,editorChoice:Boolean,appOfTheDay:Boolean):Result<Unit> =runAdmin{
        api.request("PATCH","/api/v1/admin/apps/"+enc(appId),JSONObject().put("featured",featured).put("editorChoice",editorChoice).put("appOfTheDay",appOfTheDay))
        audit("UPDATE_SPOTLIGHT","APP",appId,"featured="+featured+", editor="+editorChoice+", aotd="+appOfTheDay)
    }
    suspend fun deleteAppAdmin(appId:String):Result<Unit> =runAdmin{
        api.request("DELETE","/api/v1/admin/apps/"+enc(appId));audit("DELETE_APP","APP",appId,"Removed listing")
    }
    suspend fun updateDeveloperVerification(developerId:String,verified:Boolean,suspended:Boolean):Result<Unit> =runAdmin{
        api.request("PATCH","/api/v1/admin/developers/"+enc(developerId),JSONObject().put("verified",verified).put("suspended",suspended)
            .put("approvalStatus",if(verified)"APPROVED" else "PENDING"))
        audit("UPDATE_DEVELOPER","DEVELOPER",developerId,"verified="+verified+", suspended="+suspended)
    }
    suspend fun approveOrRejectCreator(developerId:String,approvalStatus:CreatorApprovalStatus,assignedPlanId:String,adminNote:String):Result<Unit> =runAdmin{
        api.request("PATCH","/api/v1/admin/developers/"+enc(developerId),JSONObject().put("approvalStatus",approvalStatus.name)
            .put("verified",approvalStatus==CreatorApprovalStatus.APPROVED).put("suspended",false)
            .put("assignedPlanId",assignedPlanId.ifBlank{"plan_starter"}).put("adminNote",adminNote.trim().take(500)))
        api.request("POST","/api/v1/admin/users/"+enc(developerId)+"/notifications",
            JSONObject().put("type",if(approvalStatus==CreatorApprovalStatus.APPROVED)"APPROVAL" else "REJECTION")
                .put("title",if(approvalStatus==CreatorApprovalStatus.APPROVED)"Creator tasdiqlandi" else "Creator arizasi rad etildi")
                .put("body",adminNote.ifBlank{if(approvalStatus==CreatorApprovalStatus.APPROVED)"Endi ilova joylashingiz mumkin." else "Ma'lumotlarni tekshirib qayta yuboring."}))
        audit("CREATOR_"+approvalStatus.name,"DEVELOPER",developerId,"plan="+assignedPlanId+", note="+adminNote)
    }
    suspend fun saveTariffPlan(plan:TariffPlan):Result<Unit> =runAdmin{
        val id=plan.id.ifBlank{"plan_"+System.currentTimeMillis()}
        api.upsert("tariff_plans",id,JSONObject().put("name",plan.name).put("description",plan.description).put("priceLabel",plan.priceLabel)
            .put("maxAppsAllowed",plan.maxAppsAllowed).put("maxApkSizeMb",plan.maxApkSizeMb).put("maxDailyUploads",plan.maxDailyUploads)
            .put("betaChannelEnabled",plan.betaChannelEnabled).put("priorityModeration",plan.priorityModeration)
            .put("analyticsAccess",plan.analyticsAccess).put("active",plan.active).put("sortOrder",plan.sortOrder))
        audit("UPSERT_TARIFF_PLAN","TARIFF_PLAN",id,plan.name)
    }
    suspend fun deleteTariffPlan(planId:String):Result<Unit> =runAdmin{api.delete("tariff_plans",planId);audit("DELETE_TARIFF_PLAN","TARIFF_PLAN",planId,"Deleted")}
    suspend fun publishAppVersionUpdate(app:MarketplaceApp,newVersionName:String,newVersionCode:Long,newApkUrl:String,changelog:String):Result<Unit> =runAdmin{
        val nextCode=newVersionCode.coerceAtLeast(app.versionCode+1)
        val cleanUrl=newApkUrl.ifBlank{app.apkUrl}
        api.request("PATCH","/api/v1/admin/apps/"+enc(app.id),JSONObject().put("versionName",newVersionName)
            .put("versionCode",nextCode).put("apkUrl",cleanUrl).put("changelog",changelog).put("status","APPROVED").put("enabled",true))
        api.upsert("app_versions",app.id+"_"+nextCode,JSONObject().put("appId",app.id).put("developerId",app.developerId)
            .put("appStatus","APPROVED").put("versionName",newVersionName).put("versionCode",nextCode).put("apkUrl",cleanUrl)
            .put("sha256",app.sha256).put("signingCertSha256",app.signingCertSha256).put("fileSizeBytes",app.fileSizeBytes)
            .put("changelog",changelog).put("betaChannel",false))
        audit("PUBLISH_APP_UPDATE","APP",app.id,"v"+newVersionName)
    }
    suspend fun publishStoreRelease(release:StoreReleaseInfo):Result<Unit> =runAdmin{
        api.upsert("store_releases","latest",JSONObject().put("versionName",release.versionName).put("versionCode",release.versionCode)
            .put("apkUrl",release.apkUrl).put("sha256",release.sha256).put("changelog",release.changelog)
            .put("fileSizeBytes",release.fileSizeBytes).put("mandatory",release.mandatory).put("active",release.active))
        audit("PUBLISH_STORE_RELEASE","STORE_RELEASE","latest",release.versionName)
    }
    suspend fun setUserBanStatus(userId:String,banned:Boolean):Result<Unit> =runAdmin{
        api.request("PATCH","/api/v1/admin/users/"+enc(userId),JSONObject().put("banned",banned))
        audit("SET_USER_BAN","USER",userId,"banned="+banned)
    }
    suspend fun resolveReport(reportId:String,status:ReportStatus,note:String):Result<Unit> =runAdmin{
        val current=api.adminRecords("reports").firstOrNull{it.optString("id")==reportId}?:error("Report not found")
        current.put("status",status.name).put("resolutionNote",note.take(500))
        api.upsert("reports",reportId,current);audit("RESOLVE_REPORT","REPORT",reportId,status.name+": "+note)
    }
    suspend fun saveCategory(category:MarketplaceCategory):Result<Unit> =runAdmin{
        val id=category.id.ifBlank{category.slug}
        api.upsert("categories",id,JSONObject().put("slug",category.slug).put("nameUz",category.nameUz).put("nameRu",category.nameRu)
            .put("nameEn",category.nameEn).put("nameTg",category.nameTg).put("iconName",category.iconName)
            .put("sortOrder",category.sortOrder).put("active",category.active))
        audit("UPSERT_CATEGORY","CATEGORY",id,category.nameUz)
    }
    suspend fun saveBanner(banner:MarketplaceBanner):Result<Unit> =runAdmin{
        val id=banner.id.ifBlank{"banner_"+System.currentTimeMillis()}
        api.upsert("banners",id,JSONObject().put("title",banner.title).put("subtitle",banner.subtitle).put("badge",banner.badge)
            .put("imageUrl",banner.imageUrl).put("targetAppId",banner.targetAppId).put("gradientStartHex",banner.gradientStartHex)
            .put("gradientEndHex",banner.gradientEndHex).put("sortOrder",banner.sortOrder).put("active",banner.active))
        audit("UPSERT_BANNER","BANNER",id,banner.title)
    }
    suspend fun publishAnnouncement(title:String,body:String,audience:String,severity:String):Result<Unit> =runAdmin{
        val id=UUID.randomUUID().toString()
        api.upsert("announcements",id,JSONObject().put("title",title.trim().take(120)).put("body",body.trim().take(600))
            .put("targetAudience",audience).put("severity",severity).put("active",true)
            .put("createdBy",auth.currentUser?.uid.orEmpty()))
        audit("PUBLISH_ANNOUNCEMENT","ANNOUNCEMENT",id,title)
    }
    suspend fun syncInitialCatalogToCloud():Result<Int> =runAdminValue{
        var count=0
        InitialCatalogData.categories.forEach{c->api.upsert("categories",c.id,JSONObject().put("slug",c.slug).put("nameUz",c.nameUz)
            .put("nameRu",c.nameRu).put("nameEn",c.nameEn).put("nameTg",c.nameTg).put("iconName",c.iconName)
            .put("sortOrder",c.sortOrder).put("active",true));count++}
        InitialCatalogData.banners.forEach{b->api.upsert("banners",b.id,JSONObject().put("title",b.title).put("subtitle",b.subtitle)
            .put("badge",b.badge).put("imageUrl",b.imageUrl).put("targetAppId",b.targetAppId).put("gradientStartHex",b.gradientStartHex)
            .put("gradientEndHex",b.gradientEndHex).put("sortOrder",b.sortOrder).put("active",true))}
        InitialCatalogData.collections.forEach{v->api.upsert("collections",v.id,JSONObject().put("titleUz",v.titleUz).put("titleRu",v.titleRu)
            .put("titleEn",v.titleEn).put("titleTg",v.titleTg).put("subtitle",v.subtitle).put("appIds",JSONArray(v.appIds)).put("active",true))}
        InitialCatalogData.tariffPlans.forEach{p->api.upsert("tariff_plans",p.id,JSONObject().put("name",p.name).put("description",p.description)
            .put("priceLabel",p.priceLabel).put("maxAppsAllowed",p.maxAppsAllowed).put("maxApkSizeMb",p.maxApkSizeMb)
            .put("maxDailyUploads",p.maxDailyUploads).put("betaChannelEnabled",p.betaChannelEnabled)
            .put("priorityModeration",p.priorityModeration).put("analyticsAccess",p.analyticsAccess).put("active",true).put("sortOrder",p.sortOrder));count++}
        audit("BOOTSTRAP_CATALOG","SYSTEM","catalog","Synced "+count+" catalog records")
        count
    }
    private fun enc(s:String)=java.net.URLEncoder.encode(s,"UTF-8")
    private suspend fun runAdmin(block:suspend()->Unit):Result<Unit> =try{admin();block();Result.success(Unit)}
        catch(e:CancellationException){throw e}catch(e:Exception){Result.failure(e)}
    private suspend fun <T> runAdminValue(block:suspend()->T):Result<T> =try{admin();Result.success(block())}
        catch(e:CancellationException){throw e}catch(e:Exception){Result.failure(e)}
}
