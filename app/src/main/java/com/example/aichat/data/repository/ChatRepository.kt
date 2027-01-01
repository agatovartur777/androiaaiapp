package com.example.aichat.data.repository

import com.example.aichat.data.local.AppDatabase
import com.example.aichat.data.local.toDomain
import com.example.aichat.data.local.toEntity
import com.example.aichat.data.model.Chat
import com.example.aichat.data.model.ChatMessage
import com.example.aichat.data.model.ChatSearchResult
import com.example.aichat.data.model.buildSnippet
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
import kotlinx.coroutines.withContext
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

    /**
     * Drawer search: chats whose title or any message contains [query], ignoring case.
     * Runs on Dispatchers.IO. An empty query gives an empty list (the caller shows the normal list).
     * The LIKE specials (% _ \\) are escaped, the match is checked again in Kotlin for the snippet and the title flag.
     */
    suspend fun searchChats(query: String): List<ChatSearchResult> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.isEmpty()) return@withContext emptyList()
        val forms = listOf(q, q.lowercase(), q.uppercase(), q.replaceFirstChar { it.uppercase() })
            .distinct()
            .map { likePattern(it) }
        val p = forms + List(4 - forms.size) { forms.last() }
        dao.searchChats(p[0], p[1], p[2], p[3]).map { row ->
            ChatSearchResult(
                chat = Chat(row.id, row.title, row.createdAt, row.updatedAt),
                snippet = row.matchText?.let { buildSnippet(it, q) },
                matchedInTitle = row.title.contains(q, ignoreCase = true)
            )
        }
    }

    /** A LIKE pattern for [text]: the text with % _ and the escape character itself escaped, wrapped in %. */
    private fun likePattern(text: String): String =
        "%" + text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%"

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
