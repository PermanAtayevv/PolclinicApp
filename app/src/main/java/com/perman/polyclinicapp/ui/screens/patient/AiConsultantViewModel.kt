package com.perman.polyclinicapp.ui.screens.patient

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.perman.polyclinicapp.data.repository.AiConsultantRepository
import com.perman.polyclinicapp.domain.model.AiChatMessage
import com.perman.polyclinicapp.domain.util.AiResponseParser
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AiConsultantUiState(
    val messages: List<AiChatMessage> = listOf(
        AiChatMessage(
            id = "welcome",
            text = "Здравствуйте! Я дежурный ИИ-помощник поликлиники. Опишите, что вас беспокоит, и я подскажу, к какому профильному специалисту лучше записаться.",
            isFromUser = false
        )
    ),
    val isTyping: Boolean = false
)

class AiConsultantViewModel(
    private val aiRepository: AiConsultantRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiConsultantUiState())
    val uiState: StateFlow<AiConsultantUiState> = _uiState.asStateFlow()

    fun sendMessage(text: String, availableSpecialties: List<String>) {
        val cleanInput = text.trim()
        if (cleanInput.isEmpty() || _uiState.value.isTyping) return

        val userMsg = AiChatMessage(
            id = UUID.randomUUID().toString(),
            text = cleanInput,
            isFromUser = true
        )

        _uiState.update {
            it.copy(
                messages = it.messages + userMsg,
                isTyping = true
            )
        }

        viewModelScope.launch {
            aiRepository.askConsultant(cleanInput, availableSpecialties)
                .onSuccess { rawReply ->
                    val parsed = AiResponseParser.parse(rawReply, availableSpecialties)
                    val aiMsg = AiChatMessage(
                        id = UUID.randomUUID().toString(),
                        text = parsed.cleanText,
                        isFromUser = false,
                        recommendedSpecialty = parsed.recommendedSpecialty,
                        isUrgent = parsed.isUrgent
                    )
                    _uiState.update {
                        it.copy(messages = it.messages + aiMsg, isTyping = false)
                    }
                }
                .onFailure { err ->
                    val errorMsg = AiChatMessage(
                        id = UUID.randomUUID().toString(),
                        text = "Сервис ИИ-консультанта временно недоступен (${err.localizedMessage ?: "ошибка сети"}). Вы можете выбрать специалиста вручную во вкладке «Врачи».",
                        isFromUser = false
                    )
                    _uiState.update {
                        it.copy(messages = it.messages + errorMsg, isTyping = false)
                    }
                }
        }
    }
}