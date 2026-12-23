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

    val characterIdsWithMessages: StateFlow<List<Long>> =
        repo.observeCharacterIdsWithMessages().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    var sending by mutableStateOf(false)
        private set
    var sendError by mutableStateOf<String?>(null)
        private set

    private val messagesCache = mutableMapOf<Long, StateFlow<List<MessageEntity>>>()
    private val characterCache = mutableMapOf<Long, StateFlow<CharacterEntity?>>()

    fun messagesFlow(characterId: Long): StateFlow<List<MessageEntity>> =
        messagesCache.getOrPut(characterId) {
            repo.observeMessages(characterId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        }

    fun characterFlow(characterId: Long): StateFlow<CharacterEntity?> =
        characterCache.getOrPut(characterId) {
            repo.observeCharacter(characterId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
        }

    fun seedIfNeeded() {
        viewModelScope.launch { repo.ensureSeed() }
    }

    fun saveSettings(
        baseUrl: String,
        apiKey: String,
        model: String,
        useLocalAi: Boolean,
        chatStyle: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            settingsStore.save(baseUrl, apiKey, model, useLocalAi, chatStyle)
            onDone()
        }
    }

    fun createCharacter(
        name: String,
        tagline: String,
        description: String,
        personality: String,
        greeting: String,
        systemPrompt: String,
        tags: String,
        avatarColor: Long,
        avatarUri: String,
        avatarEmoji: String,
        onSaved: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val id = repo.upsertCharacter(
                CharacterEntity(
                    name = name.trim(),
                    tagline = tagline.trim(),
                    description = description.trim(),
                    personality = personality.trim(),
                    greeting = greeting.trim(),
                    systemPrompt = systemPrompt.trim(),
                    tags = tags.trim(),
                    avatarColor = avatarColor,
                    avatarUri = avatarUri,
                    avatarEmoji = avatarEmoji,
                    creatorName = "Вы",
                    isUserCreated = true,
                    chatCount = 0,
                    isFollowing = true
                )
            )
            if (greeting.isNotBlank()) {
                repo.addAssistantMessage(id, greeting.trim())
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

    fun toggleFollow(character: CharacterEntity) {
        viewModelScope.launch {
            repo.setFollowing(character.id, !character.isFollowing)
        }
    }

    fun addGreetingIfEmpty(characterId: Long) {
        viewModelScope.launch {
            val c = repo.getCharacter(characterId) ?: return@launch
            if (c.greeting.isNotBlank()) repo.addAssistantMessage(characterId, c.greeting)
        }
    }

    fun sendMessage(characterId: Long, text: String) {
        if (sending) return
        viewModelScope.launch {
            sending = true
            sendError = null
            val result = repo.sendMessage(characterId, text)
            if (result.isFailure) {
                sendError = result.exceptionOrNull()?.message ?: "Не удалось отправить сообщение"
            }
            sending = false
        }
    }

    fun regenerateLast(characterId: Long) {
        if (sending) return
        viewModelScope.launch {
            sending = true
            sendError = null
            val result = repo.regenerateLast(characterId)
            if (result.isFailure) {
                sendError = result.exceptionOrNull()?.message ?: "Не удалось перегенерировать"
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
