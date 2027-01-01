package com.example.aichat.data.backup

import com.example.aichat.data.model.Role
import com.example.aichat.data.settings.Agent
import com.example.aichat.data.settings.ApiProvider
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Version of the backup file layout. Files with another version are refused. */
const val BACKUP_FORMAT_VERSION = 1

/**
 * The whole backup file (JSON). formatVersion, exportedAt, chats, agents and providers are required;
 * uiSettings is optional. API keys are never written: the providers keep apiKey = "".
 */
@Serializable
data class BackupFile(
    val formatVersion: Int,
    val exportedAt: Long,
    val chats: List<BackupChat>,
    val agents: List<Agent>,
    val providers: List<ApiProvider>,
    val uiSettings: BackupUiSettings? = null
)

@Serializable
data class BackupChat(
    val id: String,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long,
    val messages: List<BackupMessage> = emptyList()
)

@Serializable
data class BackupMessage(
    val id: String,
    val role: String,
    val content: String,
    val createdAt: Long,
    val timestamp: Long = 0L
)

@Serializable
data class BackupUiSettings(
    val themeMode: String = "system",
    val textSize: String = "normal",
    val autoScroll: Boolean = true,
    val tapHaptics: Boolean = true,
    val typeHaptics: Boolean = false
)

/** A problem with the backup file that is safe to show to the user. */
class BackupException(message: String) : Exception(message)

private val backupJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

fun encodeBackup(file: BackupFile): String =
    backupJson.encodeToString(BackupFile.serializer(), file)

/** Parses and checks a backup. Throws [BackupException] for anything invalid; nothing is changed here. */
fun decodeBackup(text: String): BackupFile {
    val file = try {
        backupJson.decodeFromString(BackupFile.serializer(), text)
    } catch (e: Exception) {
        throw BackupException("Файл повреждён или не является резервной копией AI Room")
    }
    if (file.formatVersion != BACKUP_FORMAT_VERSION) {
        throw BackupException("Неизвестная версия резервной копии: ${file.formatVersion}")
    }
    val roles = Role.values().map { it.name }.toSet()
    file.chats.forEach { chat ->
        chat.messages.forEach { message ->
            if (message.role !in roles) throw BackupException("В файле неизвестная роль сообщения")
        }
    }
    return file
}
