package com.example.aichat.data.remote.dto

import kotlinx.serialization.Serializable

/**
 * Request body for POST {baseUrl}/chat/completions.
 * Responses are read as JSON trees in [com.example.aichat.data.remote.ChatParsing],
 * so no response DTOs are needed here: every provider's extra fields are simply ignored.
 */
@Serializable
data class ChatCompletionRequest(
    val model: String,
    val messages: List<ChatMessageDto>,
    val stream: Boolean = true,
    val temperature: Float? = null
)

@Serializable
data class ChatMessageDto(
    val role: String,
    val content: String
)
