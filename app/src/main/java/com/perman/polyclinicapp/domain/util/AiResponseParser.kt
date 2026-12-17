package com.perman.polyclinicapp.domain.util

import com.perman.polyclinicapp.domain.model.ParsedAiResponse

object AiResponseParser {
    private val specialtyRegex = Regex("""\[\[SPECIALTY:([^\]]+)]]""", RegexOption.IGNORE_CASE)
    private val urgentRegex = Regex("""\[\[URGENT]]""", RegexOption.IGNORE_CASE)

    fun parse(rawResponse: String, availableSpecialties: List<String>): ParsedAiResponse {
        val isUrgent = urgentRegex.containsMatchIn(rawResponse)
        val rawSpecialty = specialtyRegex.find(rawResponse)?.groupValues?.getOrNull(1)?.trim()

        // Сопоставляем извлеченную специальность с реальным каталогом врачей клиники
        val matchedSpecialty = rawSpecialty?.let { candidate ->
            availableSpecialties.firstOrNull { it.equals(candidate, ignoreCase = true) }
                ?: availableSpecialties.firstOrNull {
                    it.contains(candidate, ignoreCase = true) || candidate.contains(it, ignoreCase = true)
                }
        }

        val cleanText = rawResponse
            .replace(specialtyRegex, "")
            .replace(urgentRegex, "")
            .trim()

        return ParsedAiResponse(
            cleanText = cleanText,
            recommendedSpecialty = matchedSpecialty,
            isUrgent = isUrgent
        )
    }
}