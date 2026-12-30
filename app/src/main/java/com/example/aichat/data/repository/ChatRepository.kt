package com.example.aichat.data.repository

import com.example.aichat.data.local.AppDatabase
import com.example.aichat.data.local.toDomain
import com.example.aichat.data.local.toEntity
import com.example.aichat.data.model.Chat
import com.example.aichat.data.model.ChatMessage
import com.example.aichat.data.model.ModelInfo
import com.example.aichat.data.model.Role
import com.example.aichat.data.model.StreamEvent
import com.example.aichat.data.model.normalizeModelId
import com.example.aichat.data.remote.ChatApi
import com.example.aichat.data.remote.dto.ChatMessageDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.util.UUID
import com.example.aichat.data.model.trimHistory

/**
 * Single source of truth for chat data: local Room storage + remote OpenAI-compatible API.
 */
class ChatRepository(
    private val database: AppDatabase,
    private val api: ChatApi
) {
    private val dao = database.chatDao()

    fun observeChats(): Flow<List<Chat>> =
        dao.observeChats().map { it.map { entity -> entity.toDomain() } }

    fun observeMessages(chatId: String): Flow<List<ChatMessage>> =
        dao.observeMessages(chatId).map { it.map { entity -> entity.toDomain() } }

    suspend fun getChat(id: String): Chat? = dao.getChat(id)?.toDomain()

    suspend fun createChat(title: String = "Новый чат"): String {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        dao.insertChat(Chat(id, title, now, now).toEntity())
        return id
    }

    suspend fun saveMessage(message: ChatMessage) = dao.insertMessage(message.toEntity())

    /** Removes all saved chats and messages. API profiles live in DataStore and are not touched. */
    suspend fun clearHistory() {
        dao.deleteAllMessages()
        dao.deleteAllChats()
    }

    suspend fun deleteChat(id: String) {
        dao.deleteMessages(id)
        dao.deleteChat(id)
    }

    /** Load available models from the configured base URL. */
    suspend fun getModels(baseUrl: String, apiKey: String): List<ModelInfo> =
        api.getModels(baseUrl, apiKey)

    /** Stream assistant text for the given conversation history (trimmed to the context budget). */
    fun streamChat(
        baseUrl: String,
        apiKey: String,
        model: String,
        history: List<ChatMessage>,
        systemPrompt: String? = null,
        temperature: Float? = null
    ): Flow<StreamEvent> {
        val trimmed = trimHistory(history).map {
            ChatMessageDto(it.role.name.lowercase(), it.content)
        }
        // An agent's system prompt goes first; trimming old messages never removes it.
        val dtos = if (systemPrompt.isNullOrBlank()) trimmed
        else listOf(ChatMessageDto("system", systemPrompt)) + trimmed
        // The network call is made on Dispatchers.IO inside ChatApi; flowOn keeps setup off Main too.
        return api.streamChat(baseUrl, apiKey, normalizeModelId(model), dtos, temperature).flowOn(Dispatchers.IO)
    }
}
