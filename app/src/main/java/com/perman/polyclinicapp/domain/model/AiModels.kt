package com.perman.polyclinicapp.domain.model

data class AiChatMessage(
    val id: String,
    val text: String,
    val isFromUser: Boolean,
    val recommendedSpecialty: String? = null,
    val isUrgent: Boolean = false
)

data class ParsedAiResponse(
    val cleanText: String,
    val recommendedSpecialty: String? = null,
    val isUrgent: Boolean = false
)