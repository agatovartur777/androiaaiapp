package com.example.aichat.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.aichat.AiChatApplication
import com.example.aichat.data.settings.Agent
import com.example.aichat.data.settings.ApiProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Model list of one API profile, as loaded for the agent editor. */
data class AgentModelsState(
    val providerId: String = "",
    val models: List<String> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null
)

/** Agents list and editor. Uses the same stored profiles and model loading as the chat. */
class AgentsViewModel(app: Application) : AndroidViewModel(app) {

    private val container = (app as AiChatApplication).container
    private val prefs = container.preferences
    private val repo = container.repository

    val agents: StateFlow<List<Agent>> = prefs.agents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val providers: StateFlow<List<ApiProvider>> = prefs.providers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeAgentId: StateFlow<String?> = prefs.activeAgentId
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _models = MutableStateFlow(AgentModelsState())
    val models: StateFlow<AgentModelsState> = _models.asStateFlow()

    /** Loads GET /models of the given API profile into [models]. */
    fun loadModels(provider: ApiProvider) {
        viewModelScope.launch {
            _models.value = AgentModelsState(providerId = provider.id, loading = true)
            val result = try {
                val list = repo.getModels(provider.baseUrl, provider.apiKey).map { it.id }
                AgentModelsState(
                    providerId = provider.id,
                    models = list,
                    loading = false,
                    error = if (list.isEmpty()) "Сервер вернул пустой список моделей" else null
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AgentModelsState(
                    providerId = provider.id,
                    loading = false,
                    error = "Ошибка загрузки моделей: ${e.message ?: e.javaClass.simpleName}"
                )
            }
            // A late answer for a profile the user has already left is ignored.
            if (_models.value.providerId == provider.id) _models.value = result
        }
    }

    fun save(agent: Agent) {
        viewModelScope.launch { prefs.saveAgent(agent) }
    }

    fun delete(id: String) {
        viewModelScope.launch { prefs.deleteAgent(id) }
    }

    fun activate(id: String) {
        viewModelScope.launch { prefs.setActiveAgent(id) }
    }
}
