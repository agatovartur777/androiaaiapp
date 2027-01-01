package com.example.aichat.data.model

import java.util.UUID

/**
 * Roles used when talking to an OpenAI-compatible chat API.
 */
enum class Role { System, User, Assistant }

/**
 * A single chat message in a conversation.
 */
data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val chatId: String,
    val role: Role,
    val content: String,
    val createdAt: Long = System.currentTimeMillis(),
    /** Time of the message (millis) shown in the bubble; 0 = unknown (old messages, streaming replies). */
    val timestamp: Long = 0L
)

/**
 * A conversation (chat thread).
 */
data class Chat(
    val id: String,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long
)

/**
 * A model returned by GET /v1/models.
 */
data class ModelInfo(val id: String)
