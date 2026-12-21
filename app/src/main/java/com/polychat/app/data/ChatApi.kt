package com.polychat.app.data

import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import java.io.IOException
import java.util.concurrent.TimeUnit

data class ChatMessageDto(
    val role: String,
    val content: String
)

data class ChatCompletionRequest(
    val model: String,
    val messages: List<ChatMessageDto>,
    val temperature: Double = 0.9,
    @SerializedName("max_tokens") val maxTokens: Int = 700
)

data class ChatCompletionResponse(
    val choices: List<Choice> = emptyList()
) {
    data class Choice(val message: ChatMessageDto?)
}

interface OpenAiApi {
    @POST("chat/completions")
    suspend fun chatCompletions(
        @Header("Authorization") authorization: String,
        @Body body: ChatCompletionRequest
    ): ChatCompletionResponse
}

class ChatApiClient {
    private val http = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
        .build()

    private var cachedBaseUrl: String? = null
    private var cachedApi: OpenAiApi? = null

    private fun apiFor(baseUrl: String): OpenAiApi {
        val normalized = normalizeBaseUrl(baseUrl)
        val existing = cachedApi
        if (existing != null && cachedBaseUrl == normalized) return existing
        val retrofit = Retrofit.Builder()
            .baseUrl(normalized)
            .client(http)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        return retrofit.create(OpenAiApi::class.java).also {
            cachedApi = it
            cachedBaseUrl = normalized
        }
    }

    suspend fun complete(settings: ApiSettings, messages: List<ChatMessageDto>): String {
        val key = settings.apiKey.trim()
        require(key.isNotEmpty()) { "Не указан API-ключ. Открой «Профиль → Настройки API» и добавь ключ." }
        val response = try {
            apiFor(settings.baseUrl).chatCompletions(
                authorization = "Bearer $key",
                body = ChatCompletionRequest(
                    model = settings.model.ifBlank { "gpt-4o-mini" },
                    messages = messages
                )
            )
        } catch (e: retrofit2.HttpException) {
            val body = runCatching { e.response()?.errorBody()?.string()?.take(300) }.getOrNull()
            val hint = when (e.code()) {
                401, 403 -> "Проверь API-ключ и доступ к модели."
                404 -> "Проверь Base URL и название модели."
                429 -> "Провайдер ограничил частоту запросов или закончилась квота."
                else -> "Ошибка запроса к API."
            }
            throw IOException("HTTP ${e.code()}: $hint${if (!body.isNullOrBlank()) " $body" else ""}", e)
        } catch (e: Exception) {
            throw IOException(e.message ?: "Ошибка сети или API", e)
        }
        return response.choices.firstOrNull()?.message?.content?.trim().orEmpty()
            .ifEmpty { "(пустой ответ от модели)" }
    }

    private fun normalizeBaseUrl(url: String): String {
        var u = url.trim().ifEmpty { "https://api.openai.com/v1/" }
        if (!u.endsWith("/")) u += "/"
        // If user pasted full endpoint, strip it to base
        if (u.endsWith("chat/completions/")) {
            u = u.removeSuffix("chat/completions/")
        }
        return u
    }
}
