package com.example.aichat.data.local

import androidx.room.*
import com.example.aichat.data.local.entity.ChatEntity
import com.example.aichat.data.local.entity.MessageEntity
import kotlinx.coroutines.flow.Flow

/** One chat found by the drawer search. matchText is the newest message that matched, or null. */
data class ChatSearchRow(
    val id: String,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long,
    val matchText: String?
)

@Dao
interface ChatDao {

    @Query("SELECT * FROM chats ORDER BY updatedAt DESC")
    fun observeChats(): Flow<List<ChatEntity>>

    /**
     * Chats whose title or any message matches one of the patterns (LIKE, ESCAPE '\'), newest first.
     * The patterns are the query as typed and in lower / UPPER / Capitalized form, because SQLite's LIKE folds
     * case for ASCII letters only. Each chat gets the newest matching message as matchText.
     */
    @Query(
        """
        SELECT c.id AS id, c.title AS title, c.createdAt AS createdAt, c.updatedAt AS updatedAt,
            (SELECT m.content FROM messages m
                WHERE m.chatId = c.id
                  AND (m.content LIKE :p1 ESCAPE '\' OR m.content LIKE :p2 ESCAPE '\'
                       OR m.content LIKE :p3 ESCAPE '\' OR m.content LIKE :p4 ESCAPE '\')
                ORDER BY m.createdAt DESC LIMIT 1) AS matchText
        FROM chats c
        WHERE c.title LIKE :p1 ESCAPE '\' OR c.title LIKE :p2 ESCAPE '\'
           OR c.title LIKE :p3 ESCAPE '\' OR c.title LIKE :p4 ESCAPE '\'
           OR EXISTS (SELECT 1 FROM messages m
                WHERE m.chatId = c.id
                  AND (m.content LIKE :p1 ESCAPE '\' OR m.content LIKE :p2 ESCAPE '\'
                       OR m.content LIKE :p3 ESCAPE '\' OR m.content LIKE :p4 ESCAPE '\'))
        ORDER BY c.updatedAt DESC
        LIMIT 200
        """
    )
    suspend fun searchChats(p1: String, p2: String, p3: String, p4: String): List<ChatSearchRow>

    @Query("SELECT * FROM messages WHERE chatId = :chatId ORDER BY createdAt ASC")
    fun observeMessages(chatId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM chats WHERE id = :chatId")
    suspend fun getChat(chatId: String): ChatEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChat(chat: ChatEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity)

    @Update
    suspend fun updateChat(chat: ChatEntity)

    @Query("DELETE FROM chats WHERE id = :chatId")
    suspend fun deleteChat(chatId: String)

    @Query("DELETE FROM messages WHERE chatId = :chatId")
    suspend fun deleteMessages(chatId: String)

    @Query("DELETE FROM messages")
    suspend fun deleteAllMessages()

    @Query("DELETE FROM chats")
    suspend fun deleteAllChats()

    /** Every chat, for the backup export. */
    @Query("SELECT * FROM chats ORDER BY updatedAt DESC")
    suspend fun getAllChats(): List<ChatEntity>

    /** Every message, for the backup export. */
    @Query("SELECT * FROM messages ORDER BY createdAt ASC")
    suspend fun getAllMessages(): List<MessageEntity>

    @Query("SELECT COUNT(*) FROM chats")
    fun observeChatCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM messages")
    fun observeMessageCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChats(chats: List<ChatEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(messages: List<MessageEntity>)
}
