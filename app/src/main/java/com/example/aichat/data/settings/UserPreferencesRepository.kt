package com.example.aichat.data.settings

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

private val Context.dataStore by preferencesDataStore(name = "settings")

/**
 * Stores the list of API profiles (JSON in DataStore) and the active one.
 *
 * Migration: if no profile list exists yet, the old single-profile values
 * (api_key / base_url / model) become the first profile named "Arena".
 */
class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val PROVIDERS = stringPreferencesKey("api_providers_v2")
        val AGENTS = stringPreferencesKey("agents_v1")
        val ACTIVE_AGENT = stringPreferencesKey("active_agent_id")

        // v1 single-profile keys, read only for migration
        val LEGACY_API_KEY = stringPreferencesKey("api_key")
        val LEGACY_BASE_URL = stringPreferencesKey("base_url")
        val LEGACY_MODEL = stringPreferencesKey("model")

        // Onboarding: true once the first-run screens were passed (Start, Skip or Add API).
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
    }

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val listSerializer = ListSerializer(ApiProvider.serializer())

    private fun readProviders(prefs: Preferences): List<ApiProvider> {
        val stored = prefs[Keys.PROVIDERS]
        if (!stored.isNullOrBlank()) {
            val parsed = runCatching { json.decodeFromString(listSerializer, stored) }.getOrNull()
            if (parsed != null) return parsed.normalized()
        }

        // Migration from the single-profile settings.
        val legacyUrl = prefs[Keys.LEGACY_BASE_URL]?.takeIf { it.isNotBlank() } ?: DEFAULT_BASE_URL
        return listOf(
            ApiProvider(
                id = DEFAULT_PROVIDER_ID,
                name = DEFAULT_PROVIDER_NAME,
                baseUrl = legacyUrl,
                apiKey = prefs[Keys.LEGACY_API_KEY].orEmpty(),
                selectedModel = prefs[Keys.LEGACY_MODEL].orEmpty(),
                isActive = true
            )
        )
    }

    /** All profiles, always non-empty with exactly one active. */
    val providers: Flow<List<ApiProvider>> = context.dataStore.data.map { readProviders(it) }

    /** False until the onboarding is finished once. Null is never emitted here; the UI waits for the first value. */
    val onboardingDone: Flow<Boolean?> = context.dataStore.data.map { it[Keys.ONBOARDING_DONE] ?: false }

    suspend fun setOnboardingDone() {
        withContext(Dispatchers.IO) {
            context.dataStore.edit { prefs -> prefs[Keys.ONBOARDING_DONE] = true }
        }
    }

    /** The currently active profile. */
    val activeProvider: Flow<ApiProvider> = providers.map { list -> list.first { it.isActive } }

    /** Atomic read-modify-write of the whole list, off the main thread. */
    private suspend fun updateProviders(transform: (List<ApiProvider>) -> List<ApiProvider>) {
        withContext(Dispatchers.IO) {
            context.dataStore.edit { prefs ->
                val next = transform(readProviders(prefs)).normalized()
                prefs[Keys.PROVIDERS] = json.encodeToString(listSerializer, next)
            }
        }
    }

    suspend fun setActiveProvider(id: String) {
        updateProviders { list -> list.map { provider -> provider.copy(isActive = provider.id == id) } }
        // Choosing a plain API profile leaves the agent mode.
        clearActiveAgent()
    }

    suspend fun addProvider(provider: ApiProvider) {
        updateProviders { list -> list + provider.copy(isActive = false) }
    }

    suspend fun updateProvider(provider: ApiProvider) {
        updateProviders { list ->
            list.map { existing ->
                if (existing.id == provider.id) provider.copy(isActive = existing.isActive) else existing
            }
        }
    }

    suspend fun deleteProvider(id: String) {
        // If the active profile is removed, normalized() activates the first remaining one.
        updateProviders { list -> list.filterNot { it.id == id } }
        dropAgentsOfProvider(id)
    }

    suspend fun setSelectedModel(providerId: String, model: String) {
        updateProviders { list ->
            list.map { existing ->
                if (existing.id == providerId) existing.copy(selectedModel = com.example.aichat.data.model.normalizeModelId(model)) else existing
            }
        }
    }

    // ---- Agents: stored as JSON in DataStore, next to the API profiles ----

    private val agentListSerializer = ListSerializer(Agent.serializer())

    private fun readAgents(prefs: Preferences): List<Agent> {
        val stored = prefs[Keys.AGENTS]
        if (stored.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString(agentListSerializer, stored) }.getOrDefault(emptyList())
    }

    /** All saved agents. */
    val agents: Flow<List<Agent>> = context.dataStore.data.map { readAgents(it) }

    /** Id of the active agent, or null when a plain API profile is used. */
    val activeAgentId: Flow<String?> = context.dataStore.data.map {
        it[Keys.ACTIVE_AGENT]?.takeIf { id -> id.isNotBlank() }
    }

    /** Inserts a new agent or replaces the one with the same id. */
    suspend fun saveAgent(agent: Agent) {
        withContext(Dispatchers.IO) {
            context.dataStore.edit { prefs ->
                val list = readAgents(prefs)
                val next = if (list.any { it.id == agent.id }) {
                    list.map { if (it.id == agent.id) agent else it }
                } else {
                    list + agent
                }
                prefs[Keys.AGENTS] = json.encodeToString(agentListSerializer, next)
            }
        }
    }

    /** Removes an agent. If it was active, the agent mode is switched off. */
    suspend fun deleteAgent(id: String) {
        withContext(Dispatchers.IO) {
            context.dataStore.edit { prefs ->
                val next = readAgents(prefs).filterNot { it.id == id }
                prefs[Keys.AGENTS] = json.encodeToString(agentListSerializer, next)
                if (prefs[Keys.ACTIVE_AGENT] == id) prefs.remove(Keys.ACTIVE_AGENT)
            }
        }
    }

    /** Makes an agent the active one. Unknown ids are ignored. */
    suspend fun setActiveAgent(id: String) {
        withContext(Dispatchers.IO) {
            context.dataStore.edit { prefs ->
                if (readAgents(prefs).any { it.id == id }) prefs[Keys.ACTIVE_AGENT] = id
            }
        }
    }

    /** Clears the active agent, so the plain API profile is used again. */
    private suspend fun clearActiveAgent() {
        withContext(Dispatchers.IO) {
            context.dataStore.edit { prefs -> prefs.remove(Keys.ACTIVE_AGENT) }
        }
    }

    /** Drops the agents that use a deleted API profile. */
    private suspend fun dropAgentsOfProvider(providerId: String) {
        withContext(Dispatchers.IO) {
            context.dataStore.edit { prefs ->
                val list = readAgents(prefs)
                val kept = list.filterNot { it.providerId == providerId }
                if (kept.size != list.size) {
                    prefs[Keys.AGENTS] = json.encodeToString(agentListSerializer, kept)
                }
                val active = prefs[Keys.ACTIVE_AGENT]
                if (active != null && kept.none { it.id == active }) prefs.remove(Keys.ACTIVE_AGENT)
            }
        }
    }
}
