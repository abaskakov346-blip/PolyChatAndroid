package com.polychat.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CharacterDao {
    @Query("SELECT * FROM characters ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CharacterEntity>>

    @Query("SELECT * FROM characters WHERE id = :id")
    fun observeById(id: Long): Flow<CharacterEntity?>

    @Query("SELECT * FROM characters WHERE id = :id")
    suspend fun getById(id: Long): CharacterEntity?

    @Query("SELECT * FROM characters WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): CharacterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(character: CharacterEntity): Long

    @Update
    suspend fun update(character: CharacterEntity)

    @Delete
    suspend fun delete(character: CharacterEntity)

    @Query("SELECT COUNT(*) FROM characters")
    suspend fun count(): Int

    @Query("SELECT name FROM characters")
    suspend fun getAllNames(): List<String>

    @Query("UPDATE characters SET isFollowing = :following WHERE id = :id")
    suspend fun setFollowing(id: Long, following: Boolean)

    @Query("UPDATE characters SET chatCount = chatCount + 1 WHERE id = :id")
    suspend fun incrementChatCount(id: Long)
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE characterId = :characterId ORDER BY timestamp ASC")
    fun observeForCharacter(characterId: Long): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE characterId = :characterId ORDER BY timestamp ASC")
    suspend fun listForCharacter(characterId: Long): List<MessageEntity>

    @Insert
    suspend fun insert(message: MessageEntity): Long

    @Query("DELETE FROM messages WHERE characterId = :characterId")
    suspend fun deleteForCharacter(characterId: Long)

    @Query("SELECT * FROM messages WHERE characterId = :characterId ORDER BY timestamp DESC LIMIT 1")
    suspend fun lastForCharacter(characterId: Long): MessageEntity?

    @Query("DELETE FROM messages WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE messages SET content = :content WHERE id = :id")
    suspend fun updateContent(id: Long, content: String)

    @Query("SELECT characterId FROM messages GROUP BY characterId ORDER BY MAX(timestamp) DESC")
    fun observeCharacterIdsWithMessages(): Flow<List<Long>>
}
