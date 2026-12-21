package com.polychat.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "characters")
data class CharacterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val tagline: String = "",
    val description: String = "",
    val personality: String = "",
    val greeting: String = "",
    val avatarColor: Long = 0xFF7C6AE6,
    val avatarUri: String = "",
    val avatarEmoji: String = "",
    val systemPrompt: String = "",
    val tags: String = "", // comma-separated
    val creatorName: String = "You",
    val isUserCreated: Boolean = true,
    val chatCount: Long = 0,
    val isFollowing: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val characterId: Long,
    val role: String, // "user" | "assistant"
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)
