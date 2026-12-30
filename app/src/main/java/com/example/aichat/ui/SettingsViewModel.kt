package com.example.aichat.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.aichat.AiChatApplication
import com.example.aichat.data.settings.ApiProvider
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Manages API profiles from the settings screen. Model loading lives in the chat picker. */
class SettingsViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = (app as AiChatApplication).container.preferences

    val providers: StateFlow<List<ApiProvider>> = prefs.providers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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
}
