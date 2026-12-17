package com.perman.polyclinicapp.data.repository

import com.perman.polyclinicapp.BuildConfig
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

interface AiConsultantRepository {
    suspend fun askConsultant(
        userMessage: String,
        availableSpecialties: List<String>
    ): Result<String>
}

class VertexAiConsultantRepository : AiConsultantRepository {

    override suspend fun askConsultant(
        userMessage: String,
        availableSpecialties: List<String>
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val apiKey = BuildConfig.GEMINI_API_KEY
            require(apiKey.isNotBlank()) {
                "Не указан API-ключ в файле local.properties"
            }

            val specialtiesList = availableSpecialties.ifEmpty {
                listOf("Терапевт", "Стоматолог", "Кардиолог", "Невролог", "Офтальмолог", "Хирург")
            }.joinToString(", ")

            val systemPrompt = """
                Ты — дежурный ИИ-консультант цифровой поликлиники «PolyclinicApp».
                Твоя задача — выслушать жалобы пациента, задать при необходимости 1–2 уточняющих вопроса 
                и помочь сориентироваться, к какому врачу лучше записаться.
                
                СТРОГИЕ ОГРАНИЧЕНИЯ:
                1. Никогда не ставь окончательный диагноз и не назначай рецептурные препараты или дозировки.
                2. Отвечай кратко, спокойно, структурированно и на русском языке.
                3. Доступные специальности в нашей поликлинике: $specialtiesList.
                4. Если по жалобам подходит врач из списка выше, в самом конце ответа добавь тег строго в формате:
                   [[SPECIALTY:Название_из_списка]]
                5. Если пациент описывает опасные острые симптомы (сильная боль за грудиной, удушье, 
                   потеря сознания, внезапная слабость половины тела, сильное кровотечение), 
                   рекомендуй немедленно вызвать скорую помощь (103) и добавь в конце тег:
                   [[URGENT]]
            """.trimIndent()

            val messages = JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "system")
                    put("content", systemPrompt)
                })
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", userMessage)
                })
            }

            val requestBody = JSONObject().apply {
                put("model", "openrouter/free")
                put("messages", messages)
            }

            val url = URL("https://openrouter.ai/api/v1/chat/completions")
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Authorization", "Bearer $apiKey")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("HTTP-Referer", "https://polyclinicapp.local")
                setRequestProperty("X-Title", "PolyclinicApp")
                connectTimeout = 20_000
                readTimeout = 30_000
                doOutput = true
            }

            connection.outputStream.use { os ->
                os.write(requestBody.toString().toByteArray(Charsets.UTF_8))
            }

            val responseCode = connection.responseCode
            val responseStream = if (responseCode in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }
            val rawJson = responseStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            connection.disconnect()

            if (responseCode !in 200..299) {
                val errorMsg = runCatching {
                    JSONObject(rawJson).getJSONObject("error").getString("message")
                }.getOrDefault("HTTP $responseCode")
                error(errorMsg)
            }

            val json = JSONObject(rawJson)
            val text = json
                .getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")

            text.takeIf { it.isNotBlank() }
                ?: "Не удалось сформировать ответ. Попробуйте переформулировать вопрос."
        }
    }
}