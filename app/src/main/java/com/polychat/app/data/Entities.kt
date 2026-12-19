package com.polychat.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "characters")
data class CharacterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    val personality: String,
    val greeting: String,
    val avatarColor: Long,
    val systemPrompt: String,
    val isUserCreated: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val characterId: Long,
    val role: String, // "user" | "assistant" | "system"
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class CharacterWithLastMessage(
    val character: CharacterEntity,
    val lastMessage: String?,
    val lastTimestamp: Long?
)
