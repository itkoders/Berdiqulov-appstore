package com.example.data.repository

import com.example.data.local.*
import com.example.data.remote.NeonApi
import com.example.domain.model.*
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date
import java.net.URLEncoder

class CatalogRepository(
    private val api: NeonApi,
    private val auth: FirebaseAuth,
    private val cachedAppDao: CachedAppDao,
    private val cachedCategoryDao: CachedCategoryDao,
    private val recentlyViewedDao: RecentlyViewedDao,
    private val searchHistoryDao: LocalSearchHistoryDao
) {
    private val repoScope=CoroutineScope(SupervisorJob()+Dispatchers.IO)
    private fun ts(j:JSONObject,k:String):Timestamp?=runCatching { val s=j.optString(k); if(s.isBlank()) null else Timestamp(Date.from(java.time.Instant.parse(s))) }.getOrNull()
    private fun arr(a:JSONArray?)=(0 until (a?.length()?:0)).map { a!!.optString(it) }
    private fun app(j:JSONObject)=MarketplaceApp(
        id=j.optString("id"),packageName=j.optString("package_name"),title=j.optString("name"),
        shortDescription=j.optString("short_description"),description=j.optString("description"),
        developerId=j.optString("developer_uid"),developerName=j.optString("developer_name"),
        categoryId=j.optString("category"),categoryName=j.optString("category"),iconUrl=j.optString("icon"),
        apkUrl=j.optString("apk_url"),sha256=j.optString("sha256"),signingCertSha256=j.optString("signing_cert_sha256"),
        versionName=j.optString("version","1.0"),versionCode=j.optLong("version_code",1),fileSizeBytes=j.optLong("file_size_bytes"),
        minSdk=j.optLong("min_sdk",24),permissions=arr(j.optJSONArray("permissions")),
        screenshotUrls=runCatching { arr(JSONArray(j.optString("screenshots","[]"))) }.getOrDefault(emptyList()),
        changelog=j.optString("changelog"),status=j.optString("status","APPROVED"),
        securityStatus=j.optString("security_status","PENDING_REVIEW"),adminFeedback=j.optString("admin_feedback"),
        downloadCount=j.optLong("downloads"),ratingAvg=j.optDouble("average_rating"),featured=j.optBoolean("featured"),
        hasBeta=j.optBoolean("has_beta"),betaVersionName=j.optString("beta_version_name"),
        betaVersionCode=j.optLong("beta_version_code"),betaApkUrl=j.optString("beta_apk_url"),
        betaSha256=j.optString("beta_sha256"),createdAt=ts(j,"created_at"),updatedAt=ts(j,"updated_at")
    )
    suspend fun ensureLocalCacheWarm(){
        if(cachedAppDao.count()==0)cachedAppDao.upsertAll(InitialCatalogData.apps.map{CachedAppEntity.fromDomain(it)})
        if(cachedCategoryDao.count()==0)cachedCategoryDao.upsertAll(InitialCatalogData.categories.map{CachedCategoryEntity.fromDomain(it)})
    }
    fun observeApprovedApps():Flow<List<MarketplaceApp  >> =flow{
        val a=api.publicRequest("/api/v1/apps").optJSONArray("apps")?:JSONArray()
        val list=(0 until a.length()).mapNotNull{a.optJSONObject(it)?.let(::app)}
        if(list.isNotEmpty())repoScope.launch{cachedAppDao.upsertAll(list.map{CachedAppEntity.fromDomain(it)})}
        emit(list)
    }.catch{emit(emptyList())}
    fun observeCachedApps():Flow<List<MarketplaceApp  >> =cachedAppDao.observeAll().onStart{ensureLocalCacheWarm()}.map{it.map{r->r.toDomain()}}
    fun observeCategories():Flow<List<MarketplaceCategory  >> =flow{
        val list=api.publicRecords("categories").map{j->MarketplaceCategory(
            id=j.optString("id"),slug=j.optString("slug"),nameUz=j.optString("nameUz"),nameRu=j.optString("nameRu"),
            nameEn=j.optString("nameEn"),nameTg=j.optString("nameTg"),iconName=j.optString("iconName","Apps"),
            sortOrder=j.optLong("sortOrder"),active=j.optBoolean("active",true),createdAt=ts(j,"createdAt"),updatedAt=ts(j,"updatedAt")
        )}.filter{it.active}.sortedBy{it.sortOrder}
        if(list.isNotEmpty())repoScope.launch{cachedCategoryDao.upsertAll(list.map{CachedCategoryEntity.fromDomain(it)})}
        emit(list.ifEmpty{InitialCatalogData.categories})
    }.catch{emit(InitialCatalogData.categories)}
    fun observeCachedCategories():Flow<List<MarketplaceCategory  >> =cachedCategoryDao.observeAll().onStart{ensureLocalCacheWarm()}.map{it.map{r->r.toDomain()}}
    fun observeBanners():Flow<List<MarketplaceBanner  >> =flow{emit(api.publicRecords("banners").map{j->MarketplaceBanner(
        id=j.optString("id"),title=j.optString("title"),subtitle=j.optString("subtitle"),badge=j.optString("badge"),
        imageUrl=j.optString("imageUrl"),targetAppId=j.optString("targetAppId"),gradientStartHex=j.optString("gradientStartHex","#1565FF"),
        gradientEndHex=j.optString("gradientEndHex","#7C4DFF"),sortOrder=j.optLong("sortOrder"),active=j.optBoolean("active",true),
        createdAt=ts(j,"createdAt"),updatedAt=ts(j,"updatedAt")
    )}.filter{it.active}.sortedBy{it.sortOrder}.ifEmpty{InitialCatalogData.banners})}.catch{emit(InitialCatalogData.banners)}
    fun observeCollections():Flow<List<AppCollection  >> =flow{emit(api.publicRecords("collections").map{j->AppCollection(
        id=j.optString("id"),titleUz=j.optString("titleUz"),titleRu=j.optString("titleRu"),titleEn=j.optString("titleEn"),
        titleTg=j.optString("titleTg"),subtitle=j.optString("subtitle"),appIds=arr(j.optJSONArray("appIds")),
        active=j.optBoolean("active",true),createdAt=ts(j,"createdAt"),updatedAt=ts(j,"updatedAt")
    )}.filter{it.active}.ifEmpty{InitialCatalogData.collections})}.catch{emit(InitialCatalogData.collections)}
    fun observeAnnouncements():Flow<List<AnnouncementItem  >> =flow{emit(api.publicRecords("announcements").map{j->AnnouncementItem(
        id=j.optString("id"),title=j.optString("title"),body=j.optString("body"),targetAudience=j.optString("targetAudience","ALL"),
        severity=j.optString("severity","INFO"),active=j.optBoolean("active",true),createdBy=j.optString("createdBy"),createdAt=ts(j,"createdAt")
    )}.filter{it.active})}.catch{emit(emptyList())}
    fun observeVerifiedDevelopers():Flow<List<DeveloperProfile  >> =flow{
        val a=api.publicRequest("/api/v1/public/developers").optJSONArray("developers")?:JSONArray()
        emit((0 until a.length()).mapNotNull{a.optJSONObject(it)?.let{j->DeveloperProfile(
            id=j.optString("user_id"),userId=j.optString("user_id"),studioName=j.optString("studio_name"),bio=j.optString("bio"),
            website=j.optString("website"),supportEmail=j.optString("support_email"),logoUrl=j.optString("logo_url"),
            approvalStatus=j.optString("approval_status"),assignedPlanId=j.optString("assigned_plan_id"),
            verified=j.optBoolean("verified"),suspended=j.optBoolean("suspended"),totalDownloads=j.optLong("total_downloads"),
            averageRating=j.optDouble("average_rating"),appCount=j.optLong("app_count"),createdAt=ts(j,"created_at"),updatedAt=ts(j,"updated_at")
        )}})
    }.catch{emit(emptyList())}
    fun observeTariffPlans():Flow<List<TariffPlan  >> =flow{emit(api.publicRecords("tariff_plans").map{j->TariffPlan(
        id=j.optString("id"),name=j.optString("name"),description=j.optString("description"),priceLabel=j.optString("priceLabel","Bepul"),
        maxAppsAllowed=j.optLong("maxAppsAllowed",5),maxApkSizeMb=j.optLong("maxApkSizeMb",100),maxDailyUploads=j.optLong("maxDailyUploads",3),
        betaChannelEnabled=j.optBoolean("betaChannelEnabled",true),priorityModeration=j.optBoolean("priorityModeration"),
        analyticsAccess=j.optBoolean("analyticsAccess",true),active=j.optBoolean("active",true),sortOrder=j.optLong("sortOrder"),
        createdAt=ts(j,"createdAt"),updatedAt=ts(j,"updatedAt")
    )}.filter{it.active}.sortedBy{it.sortOrder}.ifEmpty{InitialCatalogData.tariffPlans})}.catch{emit(InitialCatalogData.tariffPlans)}
    fun observeLatestStoreRelease(): Flow<StoreReleaseInfo?> = flow {
        val j=api.publicRecords("store_releases").firstOrNull()
        emit(j?.let{StoreReleaseInfo(id=it.optString("id","latest"),versionName=it.optString("versionName"),versionCode=it.optLong("versionCode"),
            apkUrl=it.optString("apkUrl"),sha256=it.optString("sha256"),changelog=it.optString("changelog"),fileSizeBytes=it.optLong("fileSizeBytes"),
            mandatory=it.optBoolean("mandatory"),active=it.optBoolean("active",true),updatedAt=ts(it,"updatedAt"))})
    }.catch{emit(null)}
    fun observeAppReviews(appId:String):Flow<List<AppReview  >> =flow{
        val a=api.publicRequest("/api/v1/apps/"+URLEncoder.encode(appId,"UTF-8")+"/reviews").optJSONArray("reviews")?:JSONArray()
        emit((0 until a.length()).mapNotNull{a.optJSONObject(it)?.let{j->AppReview(
            id=j.optString("id"),appId=j.optString("appId"),userId=j.optString("userId"),userName=j.optString("userName"),
            rating=j.optLong("rating",5),comment=j.optString("comment"),reportedCount=j.optLong("reportedCount"),
            moderatedHidden=j.optBoolean("moderatedHidden"),createdAt=ts(j,"createdAt"),updatedAt=ts(j,"updatedAt")
        )}})
    }.catch{emit(emptyList())}
    fun observeAppVersions(appId:String):Flow<List<AppVersionRecord  >> =flow{emit(emptyList())}
    fun observeRecentlyViewedIds():Flow<List<String  >> =recentlyViewedDao.observeRecentIds()
    suspend fun recordRecentlyViewed(appId:String){if(appId.isNotBlank())recentlyViewedDao.upsert(RecentlyViewedEntity(appId,System.currentTimeMillis()))}
    fun observeLocalSearchHistory():Flow<List<String  >> =searchHistoryDao.observeHistory().map{it.map{r->r.query}}
    suspend fun saveSearchQuery(query:String){val q=query.trim().take(120);if(q.isNotBlank())searchHistoryDao.upsert(LocalSearchHistoryEntity(q,System.currentTimeMillis()))}
    suspend fun deleteSearchQuery(query:String)=searchHistoryDao.deleteQuery(query)
    suspend fun clearSearchHistory()=searchHistoryDao.clearAll()
    suspend fun submitReview(appId:String,rating:Int,comment:String):Result<Unit> =try{
        api.request("POST","/api/v1/apps/"+URLEncoder.encode(appId,"UTF-8")+"/reviews",JSONObject().put("rating",rating.coerceIn(1,5)).put("comment",comment.trim().take(1000)))
        Result.success(Unit)
    }catch(e:CancellationException){throw e}catch(e:Exception){Result.failure(e)}
    suspend fun reportReview(appId:String,reviewId:String):Result<Unit> =try{
        api.request("POST","/api/v1/reports",JSONObject().put("targetType","REVIEW").put("targetId",reviewId).put("appId",appId).put("reason","REVIEW_REPORT"))
        Result.success(Unit)
    }catch(e:CancellationException){throw e}catch(e:Exception){Result.failure(e)}
    suspend fun submitReport(targetType:String,targetId:String,appId:String,reason:String,details:String):Result<Unit> =try{
        api.request("POST","/api/v1/reports",JSONObject().put("targetType",targetType).put("targetId",targetId).put("appId",appId)
            .put("reason",reason.trim().take(120)).put("details",details.trim().take(1000)))
        Result.success(Unit)
    }catch(e:CancellationException){throw e}catch(e:Exception){Result.failure(e)}
    suspend fun incrementDownloadCount(appId:String){if(auth.currentUser!=null)runCatching{api.request("POST","/api/v1/apps/"+URLEncoder.encode(appId,"UTF-8")+"/download")}}
}
