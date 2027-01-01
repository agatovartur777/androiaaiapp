package com.example.aichat.data.local

import com.example.aichat.data.local.entity.ChatEntity
import com.example.aichat.data.local.entity.MessageEntity
import com.example.aichat.data.model.Chat
import com.example.aichat.data.model.ChatMessage
import com.example.aichat.data.model.Role

fun ChatEntity.toDomain() = Chat(id, title, createdAt, updatedAt)
fun Chat.toEntity() = ChatEntity(id, title, createdAt, updatedAt)

fun MessageEntity.toDomain() = ChatMessage(
    id = id,
    chatId = chatId,
    role = Role.valueOf(role),
    content = content,
    createdAt = createdAt,
    timestamp = timestamp
)

fun ChatMessage.toEntity() = MessageEntity(
    id = id,
    chatId = chatId,
    role = role.name,
    content = content,
    createdAt = createdAt,
    timestamp = timestamp
)
