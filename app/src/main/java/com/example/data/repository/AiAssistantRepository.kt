package com.example.data.repository

import android.util.Log
import com.example.domain.model.MarketplaceApp
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "AiAssistantRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

class AiAssistantRepository {

    private fun buildSystemInstruction(): Content = content {
        text(
            """
            You are ITKODERS AI Assistant, the official discovery, security, and comparison guide inside ITKODERS APP STORE — a 100% free Android marketplace.
            Rules:
            - Respond in the same language the user asks in (default Uzbek Latin if unclear, also fluent in Russian, English, and Tajik).
            - Help users discover free Android apps, compare two apps objectively (version, size, permissions, security, ratings), explain categories, and verify safety concepts.
            - Never invent fake download links or claim paid features exist; all apps in ITKODERS APP STORE are free.
            - Keep answers crisp, helpful, and structured with clear bullet points.
            """.trimIndent()
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = buildSystemInstruction()
        )

    private val primaryModel: GenerativeModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackModel: GenerativeModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private fun isPermissionDenied(e: Exception): Boolean {
        val message = e.message.orEmpty().lowercase()
        return "permission denied" in message ||
            "permission_denied" in message ||
            Regex("\\b403\\b").containsMatchIn(message)
    }

    private fun permissionHelpMessage(): String =
        "ITKODERS AI xizmatiga Firebase tomonidan ruxsat berilmadi. Firebase Console'da AI Logic xizmatini yoqing va App Check bo'limida ushbu test APK uchun Debug tokenni ro'yxatdan o'tkazing. So'ng ilovani qayta oching."

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary AI model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isPermissionDenied(e)) {
                Log.e(TAG, "Firebase AI permission denied. Check AI Logic API and App Check configuration.", e)
                throw IllegalStateException(permissionHelpMessage(), e)
            }
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary AI model transient failure; failing over", e)
        }
        try {
            return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
        } catch (e: Exception) {
            if (isPermissionDenied(e)) {
                Log.e(TAG, "Firebase AI fallback permission denied. Check AI Logic API and App Check configuration.", e)
                throw IllegalStateException(permissionHelpMessage(), e)
            }
            throw e
        }
    }

    fun streamAssistantReply(
        userPrompt: String,
        history: List<AiChatMessage>,
        catalogApps: List<MarketplaceApp>,
        languageCode: String
    ): Flow<String> = flow {
        val catalogContext = catalogApps.take(15).joinToString("\n") { app ->
            "- ${app.title} (${app.packageName}) | Category: ${app.categoryName} | v${app.versionName} | ${(app.fileSizeBytes / 1048576.0).let { "%.1f".format(it) }} MB | Rating: ${app.ratingAvg} (${app.downloadCount} downloads) | Security: ${app.securityStatus} | ${app.shortDescription}"
        }
        val enrichedPrompt = """
            [User preferred language code: $languageCode]
            [Available ITKODERS APP STORE catalog summary]:
            $catalogContext

            User question: $userPrompt
        """.trimIndent()

        val sdkHistory = history.takeLast(8).map { msg ->
            content(if (msg.isUser) "user" else "model") {
                text(msg.text)
            }
        }

        val fullText = runWithFallback { model ->
            val chat = model.startChat(history = sdkHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (fullText.isBlank()) {
            throw IllegalStateException("AI model returned an empty response.")
        }
    }
}
