package com.example.data.repository

import com.example.data.remote.NeonApi
import com.example.domain.model.DownloadCloudRecord
import com.example.domain.model.FavoriteEntry
import com.example.domain.model.FavoriteFolder
import com.example.domain.model.MarketplaceNotification
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.json.JSONObject
import java.util.Date

class UserDataRepository(
    private val api: NeonApi,
    private val auth: FirebaseAuth
) {
    private fun uid() = auth.currentUser?.uid ?: throw IllegalStateException("Google orqali kiring.")
    private fun time(j: JSONObject, key: String): Timestamp? = runCatching {
        val raw=j.optString(key)
        if(raw.isBlank()) null else Timestamp(Date.from(java.time.Instant.parse(raw)))
    }.getOrNull()

    fun observeFavorites(userId: String): Flow<List<FavoriteEntry>> = flow {
        if(userId.isBlank() || auth.currentUser?.uid!=userId){emit(emptyList());return@flow}
        emit(api.records("favorites").map { j -> FavoriteEntry(
            id=j.optString("id"),userId=j.optString("userId"),appId=j.optString("appId"),
            folderId=j.optString("folderId"),createdAt=time(j,"createdAt")
        )})
    }

    fun observeFavoriteFolders(userId: String): Flow<List<FavoriteFolder>> = flow {
        if(userId.isBlank() || auth.currentUser?.uid!=userId){emit(emptyList());return@flow}
        emit(api.records("favorite_folders").map { j -> FavoriteFolder(
            id=j.optString("id"),userId=j.optString("userId"),name=j.optString("name"),
            colorHex=j.optString("colorHex","#2979FF"),createdAt=time(j,"createdAt"),updatedAt=time(j,"updatedAt")
        )})
    }

    fun observeNotifications(userId: String): Flow<List<MarketplaceNotification>> = flow {
        if(userId.isBlank() || auth.currentUser?.uid!=userId){emit(emptyList());return@flow}
        emit(api.records("notifications").map { j -> MarketplaceNotification(
            id=j.optString("id"),userId=j.optString("userId"),type=j.optString("type","ANNOUNCEMENT"),
            title=j.optString("title"),body=j.optString("body"),targetAppId=j.optString("targetAppId"),
            read=j.optBoolean("read"),createdAt=time(j,"createdAt")
        )}.sortedByDescending { it.createdAt?.seconds ?: 0L })
    }

    fun observeCloudDownloads(userId: String): Flow<List<DownloadCloudRecord>> = flow {
        if(userId.isBlank() || auth.currentUser?.uid!=userId){emit(emptyList());return@flow}
        emit(api.records("downloads").map { j -> DownloadCloudRecord(
            id=j.optString("id"),userId=j.optString("userId"),appId=j.optString("appId"),
            appTitle=j.optString("appTitle"),packageName=j.optString("packageName"),
            versionName=j.optString("versionName"),versionCode=j.optLong("versionCode",1),
            fileSizeBytes=j.optLong("fileSizeBytes"),sha256=j.optString("sha256"),
            verified=j.optBoolean("verified"),status=j.optString("status","COMPLETED"),
            createdAt=time(j,"createdAt")
        )}.sortedByDescending { it.createdAt?.seconds ?: 0L })
    }

    suspend fun toggleFavorite(appId:String,folderId:String=""):Result<Boolean> = try {
        val userId=uid()
        val existing=api.records("favorites").firstOrNull { it.optString("appId")==appId }
        if(existing!=null && folderId.isBlank()) {
            api.delete("favorites",existing.optString("id",appId)); Result.success(false)
        } else {
            val id=existing?.optString("id")?.ifBlank { appId } ?: appId
            val data=JSONObject().put("userId",userId).put("appId",appId).put("folderId",folderId)
            api.upsert("favorites",id,data); Result.success(true)
        }
    } catch(e:CancellationException){throw e}catch(e:Exception){Result.failure(e)}

    suspend fun createFavoriteFolder(name:String,colorHex:String="#2979FF"):Result<Unit> = try {
        val clean=name.trim().take(60); require(clean.isNotEmpty()){"Folder name required"}
        val id="folder_"+java.util.UUID.randomUUID().toString()
        api.upsert("favorite_folders",id,JSONObject().put("userId",uid()).put("name",clean).put("colorHex",colorHex))
        Result.success(Unit)
    } catch(e:CancellationException){throw e}catch(e:Exception){Result.failure(e)}

    suspend fun markNotificationRead(notificationId:String):Result<Unit> = try {
        val current=api.records("notifications").firstOrNull { it.optString("id")==notificationId }
            ?: error("Bildirishnoma topilmadi.")
        current.put("read",true)
        api.upsert("notifications",notificationId,current)
        Result.success(Unit)
    } catch(e:CancellationException){throw e}catch(e:Exception){Result.failure(e)}

    suspend fun syncDownloadRecord(
        appId:String,appTitle:String,packageName:String,versionName:String,versionCode:Long,
        fileSizeBytes:Long,sha256:String,verified:Boolean,status:String
    ):Result<Unit> {
        if(auth.currentUser==null)return Result.success(Unit)
        return try {
            val id="${appId}_${versionCode}"
            val data=JSONObject().put("userId",uid()).put("appId",appId).put("appTitle",appTitle.take(80))
                .put("packageName",packageName.take(150)).put("versionName",versionName.take(40))
                .put("versionCode",versionCode.coerceAtLeast(1)).put("fileSizeBytes",fileSizeBytes.coerceAtLeast(0))
                .put("sha256",sha256).put("verified",verified).put("status",status.take(32))
            val existing=api.records("downloads").firstOrNull { it.optString("id")==id }
            if(existing!=null) data.put("createdAt",existing.optString("createdAt"))
            api.upsert("downloads",id,data)
            Result.success(Unit)
        } catch(e:CancellationException){throw e}catch(e:Exception){Result.failure(e)}
    }
}
