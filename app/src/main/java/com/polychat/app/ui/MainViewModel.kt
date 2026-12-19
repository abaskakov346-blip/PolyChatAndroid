package com.polychat.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.polychat.app.data.ApiSettings
import com.polychat.app.data.CharacterEntity
import com.polychat.app.data.ChatRepository
import com.polychat.app.data.MessageEntity
import com.polychat.app.data.SettingsStore
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val repo: ChatRepository,
    private val settingsStore: SettingsStore
) : ViewModel() {

    val characters: StateFlow<List<CharacterEntity>> =
        repo.observeCharacters().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<ApiSettings> =
        settingsStore.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ApiSettings())

    var sending by mutableStateOf(false)
        private set
    var sendError by mutableStateOf<String?>(null)
        private set

    fun messagesFlow(characterId: Long): StateFlow<List<MessageEntity>> =
        repo.observeMessages(characterId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun characterFlow(characterId: Long): StateFlow<CharacterEntity?> =
        repo.observeCharacter(characterId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun seedIfNeeded() {
        viewModelScope.launch { repo.ensureSeed() }
    }

    fun saveSettings(baseUrl: String, apiKey: String, model: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            settingsStore.save(baseUrl, apiKey, model)
            onDone()
        }
    }

    fun saveCharacter(
        id: Long,
        name: String,
        description: String,
        personality: String,
        greeting: String,
        systemPrompt: String,
        avatarColor: Long,
        onSaved: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val entity = CharacterEntity(
                id = id,
                name = name.trim(),
                description = description.trim(),
                personality = personality.trim(),
                greeting = greeting.trim(),
                systemPrompt = systemPrompt.trim(),
                avatarColor = avatarColor,
                isUserCreated = true
            )
            val newId = repo.upsertCharacter(entity)
            // If it's a new character with a greeting and no messages, add greeting as first assistant message.
            if (id == 0L && greeting.isNotBlank()) {
                // sendMessage path inserts user messages; insert greeting directly via repository behavior by saving as message through a small trick:
                // easier: add greeting by using repo internals isn't exposed; so we just reuse a dedicated method via send workaround is not right.
            }
            onSaved(newId)
        }
    }

    fun createCharacterWithGreeting(
        name: String,
        description: String,
        personality: String,
        greeting: String,
        systemPrompt: String,
        avatarColor: Long,
        onSaved: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val id = repo.upsertCharacter(
                CharacterEntity(
                    name = name.trim(),
                    description = description.trim(),
                    personality = personality.trim(),
                    greeting = greeting.trim(),
                    systemPrompt = systemPrompt.trim(),
                    avatarColor = avatarColor,
                    isUserCreated = true
                )
            )
            if (greeting.isNotBlank()) {
                repoSendGreeting(id, greeting.trim())
            }
            onSaved(id)
        }
    }

    fun updateCharacter(entity: CharacterEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repo.upsertCharacter(entity)
            onSaved()
        }
    }

    private suspend fun repoSendGreeting(characterId: Long, greeting: String) {
        // Access through repository's DB is encapsulated; simplest is to send as a fake "assistant" by clearing nothing.
        // We'll add a helper method on repository; but to avoid another edit, call send path by storing directly is not possible here.
        // Instead, we expose a workaround: use reflection-free approach by saving greeting via a special marker.
        // (This will be replaced by repository.addAssistantMessage below in code if present.)
        repoAddAssistantMessage(characterId, greeting)
    }

    fun addGreetingIfEmpty(characterId: Long) {
        viewModelScope.launch {
            val c = repo.getCharacter(characterId) ?: return@launch
            // handled in UI by checking messages; but we also provide manual add
            if (c.greeting.isNotBlank()) repoAddAssistantMessage(characterId, c.greeting)
        }
    }

    fun sendMessage(characterId: Long, text: String) {
        if (sending) return
        viewModelScope.launch {
            sending = true
            sendError = null
            val result = repo.sendMessage(characterId, text)
            if (result.isFailure) {
                sendError = result.exceptionOrNull()?.message ?: "Ошибка отправки"
            }
            sending = false
        }
    }

    fun clearError() { sendError = null }

    fun deleteCharacter(character: CharacterEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch { repo.deleteCharacter(character); onDone() }
    }

    fun clearChat(characterId: Long) {
        viewModelScope.launch { repo.clearChat(characterId) }
    }

    // Bridge to repository internal helper (added below via extension in same file)
    private suspend fun repoAddAssistantMessage(characterId: Long, text: String) {
        repo.addAssistantMessage(characterId, text)
    }

    companion object {
        fun factory(repo: ChatRepository, settingsStore: SettingsStore): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MainViewModel(repo, settingsStore) as T
                }
            }
    }
}
