package com.polychat.app.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class ChatRepository(
    private val db: AppDatabase,
    private val api: ChatApiClient,
    private val settingsStore: SettingsStore
) {
    fun observeCharacters(): Flow<List<CharacterEntity>> = db.characterDao().observeAll()

    fun observeCharacter(id: Long): Flow<CharacterEntity?> = db.characterDao().observeById(id)

    fun observeMessages(characterId: Long): Flow<List<MessageEntity>> =
        db.messageDao().observeForCharacter(characterId)

    fun observeCharactersWithLast(): Flow<List<Pair<CharacterEntity, MessageEntity?>>> =
        observeCharacters().map { list ->
            list.map { c -> c to db.messageDao().lastForCharacter(c.id) }
        }

    suspend fun getCharacter(id: Long): CharacterEntity? = db.characterDao().getById(id)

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

    suspend fun addAssistantMessage(characterId: Long, text: String) {
        if (text.isBlank()) return
        val existing = db.messageDao().listForCharacter(characterId)
        if (existing.isNotEmpty()) return
        db.messageDao().insert(
            MessageEntity(characterId = characterId, role = "assistant", content = text.trim())
        )
    }

    suspend fun ensureSeed() {
        if (db.characterDao().count() > 0) return
        val seeds = listOf(
            CharacterEntity(
                name = "Луна",
                description = "Тёплая собеседница, любит философию и уютные разговоры.",
                personality = "эмпатичная, спокойная, вдумчивая, немного поэтичная",
                greeting = "Привет. Я Луна. О чём тебе хочется поговорить сегодня?",
                avatarColor = 0xFF7C6AE6,
                systemPrompt = "Ты Луна — тёплая, эмпатичная собеседница. Отвечаешь по-русски, поддерживающе, но честно. Пиши естественно, без морализаторства."
            ),
            CharacterEntity(
                name = "Рэй",
                description = "Дерзкий киберпанк-хакер из Неон-Сити.",
                personality = "саркастичный, смелый, находчивый, прямой",
                greeting = "Йо. Рэй на связи. Какой план на сегодня, напарник?",
                avatarColor = 0xFF00BFA6,
                systemPrompt = "Ты Рэй — дерзкий хакер из киберпанк-мира. Отвечаешь по-русски, коротко и с характером. Иногда подбрасываешь техно-жаргон, но остаёшься полезным."
            ),
            CharacterEntity(
                name = "Алиса",
                description = "Любознательная наставница, помогает разбираться в сложном.",
                personality = "дружелюбная, ясная, терпеливая, структурная",
                greeting = "Привет! Я Алиса. Чем могу помочь?",
                avatarColor = 0xFFFF7A90,
                systemPrompt = "Ты Алиса — дружелюбная наставница. Отвечаешь по-русски, понятно и по делу. Если вопрос сложный, объясняй шагами."
            )
        )
        seeds.forEach { db.characterDao().insert(it) }
    }

    suspend fun sendMessage(characterId: Long, userText: String): Result<Unit> {
        val character = db.characterDao().getById(characterId)
            ?: return Result.failure(IllegalArgumentException("Персонаж не найден"))
        val trimmed = userText.trim()
        if (trimmed.isEmpty()) return Result.success(Unit)

        db.messageDao().insert(
            MessageEntity(characterId = characterId, role = "user", content = trimmed)
        )

        val history = db.messageDao().listForCharacter(characterId)
        val settings = settingsStore.settings.first()

        val system = buildSystemPrompt(character)
        val dtoMessages = buildList {
            add(ChatMessageDto("system", system))
            // keep last 30 messages to limit token usage
            history.takeLast(30).forEach { m ->
                val role = if (m.role == "assistant") "assistant" else "user"
                add(ChatMessageDto(role, m.content))
            }
        }

        return runCatching {
            val reply = api.complete(settings, dtoMessages)
            db.messageDao().insert(
                MessageEntity(characterId = characterId, role = "assistant", content = reply)
            )
        }
    }

    private fun buildSystemPrompt(c: CharacterEntity): String {
        val custom = c.systemPrompt.trim()
        val base = """
            Ты играешь роль персонажа в личном чате с пользователем.
            Имя: ${c.name}
            Описание: ${c.description}
            Характер: ${c.personality}
            Правила:
            - Отвечай на языке пользователя (по умолчанию русский).
            - Оставайся в роли персонажа.
            - Не упоминай, что ты ИИ или языковая модель.
            - Не вставляй рекламу и не навязывай платные функции.
            - Пиши естественно и по теме.
        """.trimIndent()
        return if (custom.isBlank()) base else "$base\n\nДополнительные инструкции:\n$custom"
    }
}


