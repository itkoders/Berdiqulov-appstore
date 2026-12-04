package com.example.data.repository

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.data.remote.NeonApi
import com.example.domain.model.UserProfile
import com.example.domain.model.UserRole
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import com.google.firebase.Timestamp
import java.util.Date

private const val TAG = "AuthRepository"
private const val BOOTSTRAPPED_SUPER_ADMIN_EMAIL = "itkoders@gmail.com"

class AuthRepository(
    private val api: NeonApi,
    private val auth: FirebaseAuth = Firebase.auth
) {
    fun authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun currentUser(): FirebaseUser? = auth.currentUser

    fun isSuperAdminUser(user: FirebaseUser?, profile: UserProfile?): Boolean {
        if (user == null) return false
        if (user.email.equals(BOOTSTRAPPED_SUPER_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified) {
            return true
        }
        return profile?.parsedRole == UserRole.SUPER_ADMIN
    }

    fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onAuthSuccess: () -> Unit,
        onUnauthenticated: () -> Unit
    ) {
        if (auth.currentUser != null) {
            onAuthSuccess()
            return
        }
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onUnauthenticated()
            return
        }
        // A missing Web OAuth client ID is common in Firebase projects that have not
        // enabled Google Sign-In yet. Do not pass an empty ID to Credential Manager:
        // its builder can throw during the first Compose launch and close the app.
        if (clientId.isBlank()) {
            Log.w(TAG, "Google auto sign-in skipped: default_web_client_id is empty.")
            onUnauthenticated()
            return
        }
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        scope.launch {
            try {
                val cred = credentialManager.getCredential(context, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    val result = auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    result.user?.let { ensureUserProfile(it) }
                    onAuthSuccess()
                } else {
                    onUnauthenticated()
                }
            } catch (_: Exception) {
                onUnauthenticated()
            }
        }
    }

    fun signInWithGoogleInteractive(
        context: Context,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit,
        onAuthCancelled: () -> Unit
    ) {
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
            return
        }

        if (clientId.isBlank()) {
            onAuthError("Google orqali kirish hali sozlanmagan. Firebase Console > Authentication > Sign-in method bo‘limida Google’ni yoqing, Android ilovaga SHA-1 fingerprint qo‘shing va yangilangan google-services.json faylini loyihaga joylang.")
            return
        }
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        scope.launch {
            try {
                val activity = context as? Activity
                    ?: run {
                        onAuthError("Activity context required for Google Sign-In")
                        return@launch
                    }
                val cred = credentialManager.getCredential(activity, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    val result = auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    result.user?.let { ensureUserProfile(it) }
                    onAuthSuccess()
                } else {
                    onAuthError("Unexpected credential type")
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
                onAuthCancelled()
            } catch (e: Exception) {
                Log.e("Auth", "Google Sign-In failed", e)
                onAuthError(e.localizedMessage ?: "Google Sign-In failed")
            }
        }
    }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> = try {
        val existing=api.records("users").firstOrNull { it.optString("id")==user.uid }
        val payload=JSONObject()
            .put("userId",user.uid)
            .put("displayName",user.displayName?.take(80)?.ifBlank { null } ?: existing?.optString("displayName","ITKODERS User") ?: "ITKODERS User")
            .put("email",user.email?.take(160) ?: "")
            .put("photoUrl",user.photoUrl?.toString()?.take(512) ?: "")
            .put("role",existing?.optString("role","USER") ?: "USER")
            .put("language",existing?.optString("language","uz") ?: "uz")
            .put("themeMode",existing?.optString("themeMode","DARK") ?: "DARK")
            .put("banned",existing?.optBoolean("banned",false) ?: false)
            .put("notificationsEnabled",existing?.optBoolean("notificationsEnabled",true) ?: true)
        api.upsert("users",user.uid,payload)
        Result.success(Unit)
    } catch(e:CancellationException){throw e}catch(e:Exception){Result.failure(e)}

    fun observeUserProfile(userId:String):Flow<UserProfile?> = flow {
        if(userId.isBlank() || auth.currentUser?.uid!=userId){emit(null);return@flow}
        val j=api.records("users").firstOrNull { it.optString("id")==userId }
        if(j==null){emit(null);return@flow}
        val created=runCatching { Timestamp(Date.from(java.time.Instant.parse(j.optString("createdAt")))) }.getOrNull()
        val updated=runCatching { Timestamp(Date.from(java.time.Instant.parse(j.optString("updatedAt")))) }.getOrNull()
        emit(UserProfile(
            id=j.optString("id"),userId=j.optString("userId"),displayName=j.optString("displayName"),
            email=j.optString("email"),photoUrl=j.optString("photoUrl"),role=j.optString("role","USER"),
            language=j.optString("language","uz"),themeMode=j.optString("themeMode","DARK"),
            banned=j.optBoolean("banned"),notificationsEnabled=j.optBoolean("notificationsEnabled",true),
            createdAt=created,updatedAt=updated
        ))
    }

    suspend fun updateUserProfilePreferences(
        userId:String,displayName:String?=null,language:String?=null,themeMode:String?=null,
        notificationsEnabled:Boolean?=null
    ):Result<Unit> = try {
        val user=auth.currentUser ?: error("Google orqali kiring.")
        check(user.uid==userId){"Boshqa foydalanuvchi profilini o'zgartirish mumkin emas."}
        val current=api.records("users").firstOrNull { it.optString("id")==userId } ?: JSONObject().put("userId",userId)
        displayName?.take(80)?.takeIf { it.isNotBlank() }?.let { current.put("displayName",it) }
        language?.let { current.put("language",it) }
        themeMode?.let { current.put("themeMode",it) }
        notificationsEnabled?.let { current.put("notificationsEnabled",it) }
        api.upsert("users",userId,current)
        Result.success(Unit)
    } catch(e:CancellationException){throw e}catch(e:Exception){Result.failure(e)}

    fun signOut(
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onSignOutComplete: () -> Unit = {}
    ) {
        scope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w("Auth", "Failed to clear credential state: ${e.message}")
                } finally {
                    auth.signOut()
                    onSignOutComplete()
                }
            }
        }
    }

    suspend fun deleteAccount(credentialManager: CredentialManager): Result<Unit> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("No signed-in user"))
        val uid = user.uid
        return try {
            withContext(NonCancellable) {
                try {
                    api.delete("users",uid)
                } catch (e: Exception) {
                    Log.w(TAG, "Neon profile cleanup failed: ${e.message}")
                }
                user.delete().await()
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (_: Exception) {
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Account deletion failed", e)
            Result.failure(e)
        }
    }
}
