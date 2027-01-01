package com.example.aichat.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.aichat.AiChatApplication
import com.example.aichat.data.backup.BACKUP_FORMAT_VERSION
import com.example.aichat.data.backup.BackupException
import com.example.aichat.data.backup.BackupFile
import com.example.aichat.data.backup.BackupUiSettings
import com.example.aichat.data.backup.decodeBackup
import com.example.aichat.data.backup.encodeBackup
import com.example.aichat.data.settings.ApiProvider
import java.io.FileNotFoundException
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException

/** Counts shown under «ДАННЫЕ». */
data class DataStats(val chats: Int, val messages: Int, val agents: Int)

/** A message the user can read for a failed backup operation. */
fun backupErrorText(e: Throwable): String = when (e) {
    is BackupException -> e.message ?: "Файл не подходит"
    is FileNotFoundException -> "Файл не найден"
    is IOException -> "Не удалось прочитать или записать файл"
    is SerializationException, is IllegalArgumentException -> "Файл повреждён или не является резервной копией AI Room"
    else -> "Не удалось выполнить операцию"
}

/** Manages API profiles and the data backup from the settings screen. Model loading lives in the chat picker. */
class SettingsViewModel(app: Application) : AndroidViewModel(app) {

    private val container = (app as AiChatApplication).container
    private val prefs = container.preferences

    val providers: StateFlow<List<ApiProvider>> = prefs.providers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Counts for the «ДАННЫЕ» subtitle; null until the first value arrives. */
    val dataStats: StateFlow<DataStats?> = combine(container.repository.observeCounts(), prefs.agents) { counts, agents ->
        DataStats(chats = counts.first, messages = counts.second, agents = agents.size)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun setActive(id: String) {
        viewModelScope.launch { prefs.setActiveProvider(id) }
    }

    fun save(provider: ApiProvider, isNew: Boolean) {
        viewModelScope.launch {
            if (isNew) prefs.addProvider(provider) else prefs.updateProvider(provider)
        }
    }

    fun delete(id: String) {
        viewModelScope.launch { prefs.deleteProvider(id) }
    }

    /** Writes the backup to [uri] (chosen with SAF). Returns the message for the user; never throws. */
    suspend fun exportTo(uri: Uri): String = withContext(Dispatchers.IO) {
        try {
            val chats = container.repository.exportChats()
            val (profiles, agents) = prefs.snapshotForBackup()
            val ui = container.ui.settings.value
            val file = BackupFile(
                formatVersion = BACKUP_FORMAT_VERSION,
                exportedAt = System.currentTimeMillis(),
                chats = chats,
                // Avatar files and API keys stay on the device.
                agents = agents.map { it.copy(avatarPath = null) },
                providers = profiles.map { it.copy(apiKey = "", avatarPath = null) },
                uiSettings = BackupUiSettings(
                    themeMode = ui.themeMode,
                    textSize = ui.textSize,
                    autoScroll = ui.autoScroll,
                    tapHaptics = ui.tapHaptics,
                    typeHaptics = ui.typeHaptics
                )
            )
            val text = encodeBackup(file)
            val out = getApplication<Application>().contentResolver.openOutputStream(uri, "wt")
                ?: throw IOException("no output stream")
            out.use { it.write(text.toByteArray(Charsets.UTF_8)) }
            "Экспортировано"
        } catch (e: Exception) {
            backupErrorText(e)
        }
    }

    /** Reads and checks a backup file. Nothing is changed here. */
    suspend fun readBackup(uri: Uri): Result<BackupFile> = withContext(Dispatchers.IO) {
        runCatching {
            val input = getApplication<Application>().contentResolver.openInputStream(uri)
                ?: throw FileNotFoundException("no input stream")
            val text = input.use { it.readBytes().toString(Charsets.UTF_8) }
            decodeBackup(text)
        }
    }

    /**
     * Replaces chats, agents, API profiles and interface settings with the backup.
     * Returns the message for the user. The chats and the profiles are saved in two steps, not in one transaction.
     */
    suspend fun applyBackup(file: BackupFile): String = withContext(Dispatchers.IO) {
        try {
            container.repository.replaceChats(file.chats)
            val agentCount = prefs.replaceProvidersAndAgents(file.providers, file.agents)
            file.uiSettings?.let { s ->
                container.ui.setThemeMode(s.themeMode.takeIf { it in setOf("system", "dark", "light") } ?: "system")
                container.ui.setTextSize(s.textSize.takeIf { it in setOf("small", "normal", "large") } ?: "normal")
                container.ui.setAutoScroll(s.autoScroll)
                container.ui.setTapHaptics(s.tapHaptics)
                container.ui.setTypeHaptics(s.typeHaptics)
            }
            "Импортировано: ${file.chats.size} чатов, $agentCount агентов"
        } catch (e: Exception) {
            backupErrorText(e)
        }
    }
}
