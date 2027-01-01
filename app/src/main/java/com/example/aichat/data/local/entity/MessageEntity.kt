package com.example.aichat.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "messages",
    indices = [Index(value = ["chatId"])]
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val chatId: String,
    val role: String,
    val content: String,
    val createdAt: Long,
    /** Time of the message in millis, set when it is finished. 0 = unknown (messages saved before version 2). */
    @ColumnInfo(defaultValue = "0") val timestamp: Long = 0L
)
