package com.example.aichat

import android.content.Context
import com.example.aichat.data.local.AppDatabase
import com.example.aichat.data.remote.ChatApi
import com.example.aichat.data.repository.ChatRepository
import com.example.aichat.data.settings.UserPreferencesRepository
import com.example.aichat.data.settings.UiPreferences

/**
 * Manual dependency container (avoids Hilt for a leaner build).
 */
data class AppContainer(
    val database: AppDatabase,
    val api: ChatApi,
    val repository: ChatRepository,
    val preferences: UserPreferencesRepository,
    val ui: UiPreferences
) {
    companion object {
        fun create(context: Context): AppContainer {
            val database = AppDatabase.getDatabase(context)
            val api = ChatApi()
            val repository = ChatRepository(database, api)
            val preferences = UserPreferencesRepository(context)
            return AppContainer(database, api, repository, preferences, UiPreferences(context))
        }
    }
}
