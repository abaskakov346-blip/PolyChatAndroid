package com.polychat.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

data class ApiSettings(
    val baseUrl: String = "https://api.openai.com/v1/",
    val apiKey: String = "",
    val model: String = "gpt-4o-mini"
)

class SettingsStore(private val context: Context) {
    private object Keys {
        val BASE_URL = stringPreferencesKey("base_url")
        val API_KEY = stringPreferencesKey("api_key")
        val MODEL = stringPreferencesKey("model")
    }

    val settings: Flow<ApiSettings> = context.dataStore.data.map { p ->
        ApiSettings(
            baseUrl = p[Keys.BASE_URL] ?: "https://api.openai.com/v1/",
            apiKey = p[Keys.API_KEY] ?: "",
            model = p[Keys.MODEL] ?: "gpt-4o-mini"
        )
    }

    suspend fun save(baseUrl: String, apiKey: String, model: String) {
        context.dataStore.edit { p ->
            p[Keys.BASE_URL] = baseUrl.trim().ifEmpty { "https://api.openai.com/v1/" }
            p[Keys.API_KEY] = apiKey.trim()
            p[Keys.MODEL] = model.trim().ifEmpty { "gpt-4o-mini" }
        }
    }
}
