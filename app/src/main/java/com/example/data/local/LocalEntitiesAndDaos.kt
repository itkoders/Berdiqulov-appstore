package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.domain.model.AppStatus
import com.example.domain.model.MarketplaceApp
import com.example.domain.model.MarketplaceCategory
import com.example.domain.model.SecurityStatus
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "cached_apps")
data class CachedAppEntity(
    @PrimaryKey val id: String,
    val packageName: String,
    val title: String,
    val shortDescription: String,
    val description: String,
    val developerId: String,
    val developerName: String,
    val categoryId: String,
    val categoryName: String,
    val iconUrl: String,
    val apkUrl: String,
    val sha256: String,
    val signingCertSha256: String,
    val versionName: String,
    val versionCode: Long,
    val fileSizeBytes: Long,
    val minAndroidVersion: String,
    val minSdk: Long,
    val permissionsJoined: String,
    val screenshotsJoined: String,
    val changelog: String,
    val status: String,
    val securityStatus: String,
    val downloadCount: Long,
    val ratingAvg: Double,
    val ratingCount: Long,
    val featured: Boolean,
    val trendingScore: Double,
    val editorChoice: Boolean,
    val appOfTheDay: Boolean,
    val hasBeta: Boolean,
    val betaVersionName: String,
    val betaVersionCode: Long,
    val betaApkUrl: String,
    val betaSha256: String,
    val tagsJoined: String,
    val cachedAtMillis: Long
) {
    fun toDomain(): MarketplaceApp = MarketplaceApp(
        id = id,
        packageName = packageName,
        title = title,
        shortDescription = shortDescription,
        description = description,
        developerId = developerId,
        developerName = developerName,
        categoryId = categoryId,
        categoryName = categoryName,
        iconUrl = iconUrl,
        apkUrl = apkUrl,
        sha256 = sha256,
        signingCertSha256 = signingCertSha256,
        versionName = versionName,
        versionCode = versionCode,
        fileSizeBytes = fileSizeBytes,
        minAndroidVersion = minAndroidVersion,
        minSdk = minSdk,
        permissions = permissionsJoined.split("||").filter { it.isNotBlank() },
        screenshotUrls = screenshotsJoined.split("||").filter { it.isNotBlank() },
        changelog = changelog,
        status = status,
        securityStatus = securityStatus,
        downloadCount = downloadCount,
        ratingAvg = ratingAvg,
        ratingCount = ratingCount,
        featured = featured,
        trendingScore = trendingScore,
        editorChoice = editorChoice,
        appOfTheDay = appOfTheDay,
        hasBeta = hasBeta,
        betaVersionName = betaVersionName,
        betaVersionCode = betaVersionCode,
        betaApkUrl = betaApkUrl,
        betaSha256 = betaSha256,
        tags = tagsJoined.split("||").filter { it.isNotBlank() }
    )

    companion object {
        fun fromDomain(app: MarketplaceApp): CachedAppEntity = CachedAppEntity(
            id = app.id.ifBlank { app.packageName },
            packageName = app.packageName,
            title = app.title,
            shortDescription = app.shortDescription,
            description = app.description,
            developerId = app.developerId,
            developerName = app.developerName,
            categoryId = app.categoryId,
            categoryName = app.categoryName,
            iconUrl = app.iconUrl,
            apkUrl = app.apkUrl,
            sha256 = app.sha256,
            signingCertSha256 = app.signingCertSha256,
            versionName = app.versionName,
            versionCode = app.versionCode,
            fileSizeBytes = app.fileSizeBytes,
            minAndroidVersion = app.minAndroidVersion,
            minSdk = app.minSdk,
            permissionsJoined = app.permissions.joinToString("||"),
            screenshotsJoined = app.screenshotUrls.joinToString("||"),
            changelog = app.changelog,
            status = app.status.ifBlank { AppStatus.APPROVED.name },
            securityStatus = app.securityStatus.ifBlank { SecurityStatus.VERIFIED.name },
            downloadCount = app.downloadCount,
            ratingAvg = app.ratingAvg,
            ratingCount = app.ratingCount,
            featured = app.featured,
            trendingScore = app.trendingScore,
            editorChoice = app.editorChoice,
            appOfTheDay = app.appOfTheDay,
            hasBeta = app.hasBeta,
            betaVersionName = app.betaVersionName,
            betaVersionCode = app.betaVersionCode,
            betaApkUrl = app.betaApkUrl,
            betaSha256 = app.betaSha256,
            tagsJoined = app.tags.joinToString("||"),
            cachedAtMillis = System.currentTimeMillis()
        )
    }
}

@Entity(tableName = "cached_categories")
data class CachedCategoryEntity(
    @PrimaryKey val id: String,
    val slug: String,
    val nameUz: String,
    val nameRu: String,
    val nameEn: String,
    val nameTg: String,
    val iconName: String,
    val sortOrder: Long,
    val active: Boolean
) {
    fun toDomain(): MarketplaceCategory = MarketplaceCategory(
        id = id,
        slug = slug,
        nameUz = nameUz,
        nameRu = nameRu,
        nameEn = nameEn,
        nameTg = nameTg,
        iconName = iconName,
        sortOrder = sortOrder,
        active = active
    )

    companion object {
        fun fromDomain(c: MarketplaceCategory): CachedCategoryEntity = CachedCategoryEntity(
            id = c.id.ifBlank { c.slug },
            slug = c.slug,
            nameUz = c.nameUz,
            nameRu = c.nameRu,
            nameEn = c.nameEn,
            nameTg = c.nameTg,
            iconName = c.iconName,
            sortOrder = c.sortOrder,
            active = c.active
        )
    }
}

enum class DownloadTaskStatus {
    QUEUED, DOWNLOADING, PAUSED, VERIFYING, COMPLETED, FAILED, CANCELLED
}

@Entity(tableName = "download_tasks")
data class DownloadTaskEntity(
    @PrimaryKey val appId: String,
    val packageName: String,
    val title: String,
    val iconUrl: String,
    val versionName: String,
    val versionCode: Long,
    val apkUrl: String,
    val expectedSha256: String,
    val expectedCertSha256: String,
    val localFilePath: String,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val speedBytesPerSec: Long,
    val status: String,
    val verifiedChecksum: Boolean,
    val verifiedSignature: Boolean,
    val computedSha256: String,
    val errorMessage: String,
    val isBeta: Boolean,
    val updatedAtMillis: Long
) {
    val parsedStatus: DownloadTaskStatus
        get() = enumValues<DownloadTaskStatus>().firstOrNull { it.name == status }
            ?: DownloadTaskStatus.QUEUED

    val progressFraction: Float
        get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

@Entity(tableName = "recently_viewed")
data class RecentlyViewedEntity(
    @PrimaryKey val appId: String,
    val viewedAtMillis: Long
)

@Entity(tableName = "local_search_history")
data class LocalSearchHistoryEntity(
    @PrimaryKey val query: String,
    val timestampMillis: Long
)

@Dao
interface CachedAppDao {
    @Query("SELECT * FROM cached_apps ORDER BY trendingScore DESC, downloadCount DESC")
    fun observeAll(): Flow<List<CachedAppEntity>>

    @Query("SELECT COUNT(*) FROM cached_apps")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<CachedAppEntity>)

    @Query("DELETE FROM cached_apps")
    suspend fun clearAll()
}

@Dao
interface CachedCategoryDao {
    @Query("SELECT * FROM cached_categories WHERE active = 1 ORDER BY sortOrder ASC")
    fun observeAll(): Flow<List<CachedCategoryEntity>>

    @Query("SELECT COUNT(*) FROM cached_categories")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<CachedCategoryEntity>)
}

@Dao
interface DownloadTaskDao {
    @Query("SELECT * FROM download_tasks ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<DownloadTaskEntity>>

    @Query("SELECT * FROM download_tasks WHERE appId = :appId LIMIT 1")
    suspend fun getById(appId: String): DownloadTaskEntity?

    @Query("SELECT * FROM download_tasks WHERE status IN ('QUEUED', 'DOWNLOADING') ORDER BY updatedAtMillis ASC")
    suspend fun getActiveTasks(): List<DownloadTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: DownloadTaskEntity)

    @Query("DELETE FROM download_tasks WHERE appId = :appId")
    suspend fun deleteById(appId: String)
}

@Dao
interface RecentlyViewedDao {
    @Query("SELECT appId FROM recently_viewed ORDER BY viewedAtMillis DESC LIMIT 15")
    fun observeRecentIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: RecentlyViewedEntity)
}

@Dao
interface LocalSearchHistoryDao {
    @Query("SELECT * FROM local_search_history ORDER BY timestampMillis DESC LIMIT 12")
    fun observeHistory(): Flow<List<LocalSearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: LocalSearchHistoryEntity)

    @Query("DELETE FROM local_search_history WHERE `query` = :query")
    suspend fun deleteQuery(query: String)

    @Query("DELETE FROM local_search_history")
    suspend fun clearAll()
}

@Database(
    entities = [
        CachedAppEntity::class,
        CachedCategoryEntity::class,
        DownloadTaskEntity::class,
        RecentlyViewedEntity::class,
        LocalSearchHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ItkodersDatabase : RoomDatabase() {
    abstract fun cachedAppDao(): CachedAppDao
    abstract fun cachedCategoryDao(): CachedCategoryDao
    abstract fun downloadTaskDao(): DownloadTaskDao
    abstract fun recentlyViewedDao(): RecentlyViewedDao
    abstract fun localSearchHistoryDao(): LocalSearchHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: ItkodersDatabase? = null

        fun getInstance(context: Context): ItkodersDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ItkodersDatabase::class.java,
                    "itkoders_store.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { INSTANCE = it }
            }
    }
}
