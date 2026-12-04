package com.example.di

import android.content.Context
import com.example.R
import com.example.data.local.ItkodersDatabase
import com.example.data.local.PreferencesManager
import com.example.data.repository.AdminRepository
import com.example.data.repository.AiAssistantRepository
import com.example.data.repository.AuthRepository
import com.example.data.repository.CatalogRepository
import com.example.data.repository.DeveloperRepository
import com.example.data.repository.UserDataRepository
import com.example.downloads.ApkDownloadEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.example.data.remote.NeonApi
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val firebaseAuth = Firebase.auth

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    val neonApi: NeonApi = NeonApi(firebaseAuth, okHttpClient)

    val localDb: ItkodersDatabase = ItkodersDatabase.getInstance(appContext)
    val preferencesManager: PreferencesManager = PreferencesManager(appContext)

    val authRepository: AuthRepository = AuthRepository(neonApi, firebaseAuth)
    val catalogRepository: CatalogRepository = CatalogRepository(
        api = neonApi,
        auth = firebaseAuth,
        cachedAppDao = localDb.cachedAppDao(),
        cachedCategoryDao = localDb.cachedCategoryDao(),
        recentlyViewedDao = localDb.recentlyViewedDao(),
        searchHistoryDao = localDb.localSearchHistoryDao()
    )
    val userDataRepository: UserDataRepository = UserDataRepository(neonApi, firebaseAuth)
    val developerRepository: DeveloperRepository = DeveloperRepository(
        context = appContext,
        auth = firebaseAuth,
        okHttpClient = okHttpClient
    )
    val adminRepository: AdminRepository = AdminRepository(neonApi, firebaseAuth)
    val aiAssistantRepository: AiAssistantRepository = AiAssistantRepository()
    val downloadEngine: ApkDownloadEngine = ApkDownloadEngine(
        context = appContext,
        okHttpClient = okHttpClient,
        downloadDao = localDb.downloadTaskDao(),
        catalogRepository = catalogRepository,
        userDataRepository = userDataRepository
    )
}
