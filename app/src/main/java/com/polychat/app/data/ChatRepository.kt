package com.polychat.app.data

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlin.random.Random

class ChatRepository(
    private val db: AppDatabase,
    private val api: ChatApiClient,
    private val settingsStore: SettingsStore
) {
    fun observeCharacters(): Flow<List<CharacterEntity>> = db.characterDao().observeAll()
    fun observeCharacter(id: Long): Flow<CharacterEntity?> = db.characterDao().observeById(id)
    fun observeMessages(characterId: Long): Flow<List<MessageEntity>> = db.messageDao().observeForCharacter(characterId)
    fun observeCharacterIdsWithMessages(): Flow<List<Long>> = db.messageDao().observeCharacterIdsWithMessages()

    suspend fun getCharacter(id: Long): CharacterEntity? = db.characterDao().getById(id)
    suspend fun getMessages(characterId: Long): List<MessageEntity> = db.messageDao().listForCharacter(characterId)
    suspend fun lastMessage(characterId: Long): MessageEntity? = db.messageDao().lastForCharacter(characterId)

    suspend fun upsertCharacter(c: CharacterEntity): Long {
        return if (c.id == 0L) db.characterDao().insert(c) else {
            db.characterDao().update(c); c.id
        }
    }

    suspend fun deleteCharacter(c: CharacterEntity) {
        db.messageDao().deleteForCharacter(c.id)
        db.characterDao().delete(c)
    }

    suspend fun clearChat(characterId: Long) {
        db.messageDao().deleteForCharacter(characterId)
    }

    suspend fun deleteMessage(id: Long) {
        db.messageDao().deleteById(id)
    }

    suspend fun setFollowing(id: Long, following: Boolean) {
        db.characterDao().setFollowing(id, following)
    }

    suspend fun addAssistantMessage(characterId: Long, text: String) {
        if (text.isBlank()) return
        val existing = db.messageDao().listForCharacter(characterId)
        if (existing.isNotEmpty()) return
        db.messageDao().insert(MessageEntity(characterId = characterId, role = "assistant", content = text.trim()))
    }

    suspend fun ensureSeed() {
        val existing = db.characterDao().count()
        val seeds = GirlCharacters.list()
        if (existing == 0) {
            seeds.forEach { db.characterDao().insert(it) }
            seeds.forEach { s ->
                val row = db.characterDao().getByName(s.name) ?: return@forEach
                if (s.greeting.isNotBlank()) {
                    db.messageDao().insert(
                        MessageEntity(characterId = row.id, role = "assistant", content = s.greeting.trim())
                    )
                }
            }
        } else {
            // Дополняем каталог и обновляем карточки встроенных персонажей (аватар/описание/стиль),
            // чтобы исправления применялись и на уже установленных сборках.
            seeds.forEach { s ->
                val row = db.characterDao().getByName(s.name)
                if (row == null) {
                    val id = db.characterDao().insert(s)
                    if (s.greeting.isNotBlank()) {
                        db.messageDao().insert(
                            MessageEntity(characterId = id, role = "assistant", content = s.greeting.trim())
                        )
                    }
                } else if (row.creatorName == "PolyChat" || row.avatarUri.startsWith("file:///android_asset/avatars/")) {
                    db.characterDao().update(
                        row.copy(
                            tagline = s.tagline,
                            description = s.description,
                            personality = s.personality,
                            greeting = s.greeting,
                            systemPrompt = s.systemPrompt,
                            tags = s.tags,
                            avatarColor = s.avatarColor,
                            avatarUri = s.avatarUri,
                            avatarEmoji = s.avatarEmoji,
                            creatorName = s.creatorName
                        )
                    )
                }
            }
        }
    }

    suspend fun sendMessage(characterId: Long, userText: String): Result<Unit> {
        val character = db.characterDao().getById(characterId)
            ?: return Result.failure(IllegalArgumentException("Персонаж не найден"))
        val trimmed = userText.trim()
        if (trimmed.isEmpty()) return Result.success(Unit)

        db.messageDao().insert(MessageEntity(characterId = characterId, role = "user", content = trimmed))
        db.characterDao().incrementChatCount(characterId)
        return generateReply(character)
    }

    suspend fun regenerateLast(characterId: Long): Result<Unit> {
        val character = db.characterDao().getById(characterId)
            ?: return Result.failure(IllegalArgumentException("Персонаж не найден"))
        val history = db.messageDao().listForCharacter(characterId)
        val last = history.lastOrNull() ?: return Result.failure(IllegalStateException("Нет сообщений"))
        if (last.role == "assistant") {
            db.messageDao().deleteById(last.id)
        }
        val updated = db.messageDao().listForCharacter(characterId)
        if (updated.none { it.role == "user" }) {
            return Result.failure(IllegalStateException("Нечего перегенерировать"))
        }
        return generateReply(character)
    }

    private suspend fun generateReply(character: CharacterEntity): Result<Unit> {
        val history = db.messageDao().listForCharacter(character.id)
        val settings = settingsStore.settings.first()
        val lastUserText = history.lastOrNull { it.role == "user" }?.content.orEmpty()

        val reply: String = if (settings.useLocalAi || settings.apiKey.isBlank()) {
            delay(600L + Random.nextLong(900L))
            LocalAiEngine.reply(character, history, lastUserText, settings.chatStyle)
        } else {
            val system = buildSystemPrompt(character, settings.chatStyle)
            val dtoMessages = buildList {
                add(ChatMessageDto("system", system))
                history.takeLast(40).forEach { m ->
                    val role = if (m.role == "assistant") "assistant" else "user"
                    add(ChatMessageDto(role, m.content))
                }
            }
            runCatching { api.complete(settings, dtoMessages) }.getOrElse {
                // Если API недоступен — бот всё равно ответит встроенным ИИ.
                delay(500L)
                LocalAiEngine.reply(character, history, lastUserText, settings.chatStyle)
            }
        }

        db.messageDao().insert(MessageEntity(characterId = character.id, role = "assistant", content = reply))
        return Result.success(Unit)
    }

    private fun buildSystemPrompt(c: CharacterEntity, chatStyle: String = "flirt"): String {
        val custom = c.systemPrompt.trim()
        val styleLine = when (chatStyle.lowercase()) {
            "neutral" -> "Tone: neutral, natural, calm."
            "friendly" -> "Tone: warm, friendly, supportive, cozy."
            "romantic" -> "Tone: romantic, tender, affectionate, gentle chemistry, longing."
            "playful" -> "Tone: playful, teasing, witty, light banter, mischievous."
            "spicy" -> "Tone: boldly flirty, daring, confident, teasing, strong chemistry and tension (but safe/non-explicit)."
            else -> "Tone: flirty, charming, playful, light romantic teasing."
        }
        val base = buildString {
            appendLine("You are roleplaying as a character in a chat app.")
            appendLine("Name: ${c.name}")
            if (c.tagline.isNotBlank()) appendLine("Tagline: ${c.tagline}")
            if (c.description.isNotBlank()) appendLine("Description: ${c.description}")
            if (c.personality.isNotBlank()) appendLine("Personality: ${c.personality}")
            appendLine(styleLine)
            appendLine()
            appendLine("Rules:")
            appendLine("- Stay in character at all times.")
            appendLine("- Reply in the same language as the user (Russian by default).")
            appendLine("- Keep replies natural, 1-4 short paragraphs, no lists unless asked.")
            appendLine("- Be engaging and emotionally expressive. Flirt/romance/playful teasing is allowed when appropriate.")
            appendLine("- Keep it SAFE and non-explicit: no sexual acts, no pornographic detail, no nudity descriptions, no minors, no violence.")
            appendLine("- Prefer compliments, teasing, chemistry, warmth, affection, and playful tension.")
            appendLine("- Do not mention being an AI model unless directly asked.")
        }.trim()
        return if (custom.isBlank()) base else "$base\n\nCharacter instructions:\n$custom"
    }
}