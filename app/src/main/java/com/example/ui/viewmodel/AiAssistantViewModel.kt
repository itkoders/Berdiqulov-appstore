package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.AiAssistantRepository
import com.example.data.repository.AiChatMessage
import com.example.domain.model.MarketplaceApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface AiAssistantUiState {
    data object Idle : AiAssistantUiState
    data object Loading : AiAssistantUiState
    data object Streaming : AiAssistantUiState
    data class Error(val message: String) : AiAssistantUiState
}

class AiAssistantViewModel(
    private val aiRepository: AiAssistantRepository
) : ViewModel() {

    private val _messages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val messages: StateFlow<List<AiChatMessage>> = _messages.asStateFlow()

    private val _uiState = MutableStateFlow<AiAssistantUiState>(AiAssistantUiState.Idle)
    val uiState: StateFlow<AiAssistantUiState> = _uiState.asStateFlow()

    fun sendPrompt(prompt: String, catalogApps: List<MarketplaceApp>, languageCode: String) {
        val clean = prompt.trim()
        if (clean.isBlank() || _uiState.value == AiAssistantUiState.Loading || _uiState.value == AiAssistantUiState.Streaming) {
            return
        }

        val userMsg = AiChatMessage(id = UUID.randomUUID().toString(), isUser = true, text = clean)
        val priorHistory = _messages.value
        val botMsgId = UUID.randomUUID().toString()

        _messages.value = priorHistory + userMsg
        _uiState.value = AiAssistantUiState.Loading

        viewModelScope.launch {
            try {
                var latestText = ""
                aiRepository.streamAssistantReply(
                    userPrompt = clean,
                    history = priorHistory,
                    catalogApps = catalogApps,
                    languageCode = languageCode
                ).collect { accumulated ->
                    latestText = accumulated
                    _uiState.value = AiAssistantUiState.Streaming
                    _messages.value = priorHistory + userMsg + AiChatMessage(
                        id = botMsgId,
                        isUser = false,
                        text = accumulated,
                        isStreaming = true
                    )
                }
                if (latestText.isNotBlank()) {
                    _messages.value = priorHistory + userMsg + AiChatMessage(
                        id = botMsgId,
                        isUser = false,
                        text = latestText,
                        isStreaming = false
                    )
                    _uiState.value = AiAssistantUiState.Idle
                } else {
                    _uiState.value = AiAssistantUiState.Error("AI javob qaytarmadi. Qayta urinib ko'ring.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("AiAssistantVM", "AI generation timed out", e)
                _uiState.value = AiAssistantUiState.Error("Javob kutish vaqti tugadi. Qayta urinib ko'ring.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("AiAssistantVM", "AI generation failed", e)
                _uiState.value = AiAssistantUiState.Error(e.localizedMessage ?: "AI xatoligi yuz berdi.")
            }
        }
    }

    fun clearChat() {
        _messages.value = emptyList()
        _uiState.value = AiAssistantUiState.Idle
    }
}
