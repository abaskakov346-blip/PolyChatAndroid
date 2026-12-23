package com.polychat.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

data class ApiSettings(
    val baseUrl: String = "https://api.openai.com/v1/",
    val apiKey: String = "",
    val model: String = "gpt-4o-mini",
    val useLocalAi: Boolean = true,
    val chatStyle: String = "flirt" // neutral | friendly | flirt | romantic | playful
)

class SettingsStore(private val context: Context) {
    private object Keys {
        val BASE_URL = stringPreferencesKey("base_url")
        val API_KEY = stringPreferencesKey("api_key")
        val MODEL = stringPreferencesKey("model")
        val USE_LOCAL_AI = booleanPreferencesKey("use_local_ai")
        val CHAT_STYLE = stringPreferencesKey("chat_style")
    }

    val settings: Flow<ApiSettings> = context.dataStore.data.map { p ->
        ApiSettings(
            baseUrl = p[Keys.BASE_URL] ?: "https://api.openai.com/v1/",
            apiKey = p[Keys.API_KEY] ?: "",
            model = p[Keys.MODEL] ?: "gpt-4o-mini",
            useLocalAi = p[Keys.USE_LOCAL_AI] ?: true,
            chatStyle = p[Keys.CHAT_STYLE] ?: "flirt"
        )
    }

    suspend fun save(baseUrl: String, apiKey: String, model: String, useLocalAi: Boolean = true, chatStyle: String = "flirt") {
        context.dataStore.edit { p ->
            p[Keys.BASE_URL] = baseUrl.trim().ifEmpty { "https://api.openai.com/v1/" }
            p[Keys.API_KEY] = apiKey.trim()
            p[Keys.MODEL] = model.trim().ifEmpty { "gpt-4o-mini" }
            p[Keys.USE_LOCAL_AI] = useLocalAi
            p[Keys.CHAT_STYLE] = chatStyle.trim().ifEmpty { "flirt" }
        }
    }
}
