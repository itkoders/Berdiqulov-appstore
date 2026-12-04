package com.example.data.remote

import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

class NeonApi(
    private val auth: FirebaseAuth,
    private val client: OkHttpClient
) {
    private val baseUrl = "https://itkoders-app-store-api.onrender.com"

    suspend fun request(method: String, path: String, payload: JSONObject? = null): JSONObject =
        withContext(Dispatchers.IO) {
            val user = auth.currentUser ?: error("Avval Google orqali kiring.")
            val token = user.getIdToken(false).await().token ?: error("Firebase kirish tokeni olinmadi.")
            val body = payload?.toString()?.toRequestBody("application/json; charset=utf-8".toMediaType())
            val builder = Request.Builder().url(baseUrl + path)
                .header("Authorization", "Bearer $token").header("Accept", "application/json")
            when (method.uppercase()) {
                "POST" -> builder.post(body ?: ByteArray(0).toRequestBody(null))
                "PUT" -> builder.put(body ?: ByteArray(0).toRequestBody(null))
                "DELETE" -> builder.delete(body)
                "PATCH" -> builder.patch(body ?: ByteArray(0).toRequestBody(null))
                else -> builder.get()
            }
            client.newCall(builder.build()).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                val json = if (raw.isBlank()) JSONObject() else JSONObject(raw)
                if (!response.isSuccessful) error(json.optString("error").ifBlank { "Server xatosi: HTTP ${response.code}" })
                json
            }
        }


    suspend fun publicRequest(path: String): JSONObject = withContext(Dispatchers.IO) {
        client.newCall(Request.Builder().url(baseUrl + path).header("Accept","application/json").get().build()).execute().use { response ->
            val raw=response.body?.string().orEmpty()
            val json=if(raw.isBlank()) JSONObject() else JSONObject(raw)
            if(!response.isSuccessful) error(json.optString("error").ifBlank { "Server xatosi: HTTP ${response.code}" })
            json
        }
    }

    suspend fun publicRecords(collection:String):List<JSONObject>{
        val result=publicRequest("/api/v1/public/records/${enc(collection)}")
        val array=result.optJSONArray("records") ?: JSONArray()
        return (0 until array.length()).mapNotNull { array.optJSONObject(it) }
    }

    suspend fun records(collection: String): List<JSONObject> {
        val result = request("GET", "/api/v1/records/${enc(collection)}")
        val array = result.optJSONArray("records") ?: JSONArray()
        return (0 until array.length()).mapNotNull { array.optJSONObject(it) }
    }

    suspend fun upsert(collection: String, id: String, data: JSONObject): JSONObject =
        request("PUT", "/api/v1/records/${enc(collection)}/${enc(id)}", JSONObject().put("data", data))

    suspend fun delete(collection: String, id: String): Boolean =
        request("DELETE", "/api/v1/records/${enc(collection)}/${enc(id)}").optBoolean("deleted")

    suspend fun adminRecords(collection: String): List<JSONObject> {
        val result = request("GET", "/api/v1/admin/records/${enc(collection)}")
        val array = result.optJSONArray("records") ?: JSONArray()
        return (0 until array.length()).mapNotNull { array.optJSONObject(it) }
    }

    private fun enc(value: String) = java.net.URLEncoder.encode(value, "UTF-8")
}
