package com.example.aichat.data.settings

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

private val Context.dataStore by preferencesDataStore(name = "settings")

/**
 * Stores the list of API profiles (JSON in DataStore) and the active one.
 *
 * Migration: if no profile list exists yet, the old single-profile values
 * (api_key / base_url / model) become the first profile named "Arena", but only when they hold something.
 * A fresh install starts with NO profiles. The old automatic empty "Arena" is removed once (see cleanupDefaultArenaOnce).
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

        // Set once the old automatic empty «Arena» profile was removed from the stored list.
        val ARENA_CLEANUP_DONE = booleanPreferencesKey("arena_default_cleanup_v1")

        // Set once every stored API key is encrypted (see encryptStoredKeysOnce).
        val KEYS_ENCRYPTED = booleanPreferencesKey("api_keys_encrypted_v1")
    }

    private val cipher = SecretCipher(context.applicationContext)

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val listSerializer = ListSerializer(ApiProvider.serializer())

    /** Profiles with their keys as stored (encrypted). Used for read-modify-write, so an unreadable key is never dropped. */
    private fun readProvidersRaw(prefs: Preferences): List<ApiProvider> {
        val stored = prefs[Keys.PROVIDERS]
        if (!stored.isNullOrBlank()) {
            val parsed = runCatching { json.decodeFromString(listSerializer, stored) }.getOrNull()
            if (parsed != null) return parsed.normalized()
        }

        // Migration from the single-profile settings: only when there is a key or a custom address to keep.
        val legacyKey = prefs[Keys.LEGACY_API_KEY].orEmpty()
        val legacyUrl = prefs[Keys.LEGACY_BASE_URL]?.takeIf { it.isNotBlank() } ?: DEFAULT_BASE_URL
        if (legacyKey.isBlank() && legacyUrl == DEFAULT_BASE_URL) return emptyList()
        return listOf(
            ApiProvider(
                id = DEFAULT_PROVIDER_ID,
                name = DEFAULT_PROVIDER_NAME,
                baseUrl = legacyUrl,
                apiKey = legacyKey,
                selectedModel = prefs[Keys.LEGACY_MODEL].orEmpty(),
                isActive = true
            )
        )
    }

    /** Profiles with the keys decrypted, as the rest of the app uses them. A key that cannot be opened becomes "". */
    private fun readProviders(prefs: Preferences): List<ApiProvider> =
        readProvidersRaw(prefs).map { it.copy(apiKey = cipher.decrypt(it.apiKey).orEmpty()) }

    /** Encrypts the plain keys of the list. Already encrypted keys and empty keys are written as they are. */
    private fun encryptedCopy(list: List<ApiProvider>): List<ApiProvider> =
        list.map { it.copy(apiKey = cipher.encrypt(it.apiKey)) }

    private fun encodeStored(list: List<ApiProvider>): String =
        json.encodeToString(listSerializer, encryptedCopy(list))

    /**
     * One-time migration: API keys still stored in plain text are encrypted and written back.
     * The flag is set only when every key is encrypted, so a failed attempt is repeated on the next start.
     */
    private suspend fun encryptStoredKeysOnce() {
        if (context.dataStore.data.first()[Keys.KEYS_ENCRYPTED] == true) return
        withContext(Dispatchers.IO) {
            context.dataStore.edit { prefs ->
                if (prefs[Keys.KEYS_ENCRYPTED] == true) return@edit
                val stored = prefs[Keys.PROVIDERS]
                if (stored.isNullOrBlank()) {
                    prefs[Keys.KEYS_ENCRYPTED] = true
                    return@edit
                }
                val list = runCatching { json.decodeFromString(listSerializer, stored) }.getOrNull() ?: return@edit
                val encrypted = encryptedCopy(list)
                prefs[Keys.PROVIDERS] = json.encodeToString(listSerializer, encrypted)
                if (encrypted.all { it.apiKey.isEmpty() || cipher.isEncrypted(it.apiKey) }) {
                    prefs[Keys.KEYS_ENCRYPTED] = true
                }
            }
        }
    }

    /**
     * One-time cleanup: removes the empty "Arena" profile that older builds created automatically
     * (name Arena, no key, default address). Anything with a key, or changed by the user, stays.
     * The flag in DataStore makes it run only once.
     */
    private suspend fun cleanupDefaultArenaOnce() {
        if (context.dataStore.data.first()[Keys.ARENA_CLEANUP_DONE] == true) return
        withContext(Dispatchers.IO) {
            context.dataStore.edit { prefs ->
                if (prefs[Keys.ARENA_CLEANUP_DONE] != true) {
                    val stored = prefs[Keys.PROVIDERS]
                    val list = if (stored.isNullOrBlank()) {
                        null
                    } else {
                        runCatching { json.decodeFromString(listSerializer, stored) }.getOrNull()
                    }
                    if (list != null) {
                        val kept = list.filterNot { it.isPristineDefaultArena() }
                        if (kept.size != list.size) {
                            prefs[Keys.PROVIDERS] = encodeStored(kept.normalized())
                        }
                    }
                    prefs[Keys.ARENA_CLEANUP_DONE] = true
                }
            }
        }
    }

    /** All profiles. The list may be empty (fresh install). The first collection runs the one-time cleanup first. */
    val providers: Flow<List<ApiProvider>> = flow {
        cleanupDefaultArenaOnce()
        encryptStoredKeysOnce()
        emitAll(context.dataStore.data.map { readProviders(it) })
    }

    /** False until the onboarding is finished once. Null is never emitted here; the UI waits for the first value. */
    val onboardingDone: Flow<Boolean?> = context.dataStore.data.map { it[Keys.ONBOARDING_DONE] ?: false }

    suspend fun setOnboardingDone() {
        withContext(Dispatchers.IO) {
            context.dataStore.edit { prefs -> prefs[Keys.ONBOARDING_DONE] = true }
        }
    }

    /** The currently active profile, or null when no profile has been added yet. */
    val activeProvider: Flow<ApiProvider?> = providers.map { list -> list.firstOrNull { it.isActive } }

    /** Atomic read-modify-write of the whole list, off the main thread. */
    private suspend fun updateProviders(transform: (List<ApiProvider>) -> List<ApiProvider>) {
        withContext(Dispatchers.IO) {
            context.dataStore.edit { prefs ->
                val next = transform(readProvidersRaw(prefs)).normalized()
                prefs[Keys.PROVIDERS] = encodeStored(next)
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

    /** Current API profiles and agents, for the backup export. The keys are read here but the export blanks them. */
    suspend fun snapshotForBackup(): Pair<List<ApiProvider>, List<Agent>> = withContext(Dispatchers.IO) {
        val prefs = context.dataStore.data.first()
        readProviders(prefs) to readAgents(prefs)
    }

    /**
     * Replaces the API profiles and agents with the imported ones, in one DataStore edit.
     * For each imported profile the API key of the current profile with the same id, or else with the same name
     * (ignoring case), is kept; otherwise the key is empty. Avatars are kept only for the same id.
     * Agents whose profile is not in the imported list are dropped. The active agent is cleared.
     * Returns the number of agents saved.
     */
    suspend fun replaceProvidersAndAgents(importedProviders: List<ApiProvider>, importedAgents: List<Agent>): Int =
        withContext(Dispatchers.IO) {
            var savedAgents = 0
            context.dataStore.edit { prefs ->
                val currentProviders = readProvidersRaw(prefs)
                val currentAgents = readAgents(prefs)
                val providers = importedProviders.map { imported ->
                    val sameId = currentProviders.firstOrNull { it.id == imported.id }
                    val old = sameId ?: currentProviders.firstOrNull { it.name.equals(imported.name, ignoreCase = true) }
                    imported.copy(apiKey = old?.apiKey.orEmpty(), avatarPath = sameId?.avatarPath)
                }
                val providerIds = providers.map { it.id }.toSet()
                val agents = importedAgents
                    .filter { it.providerId in providerIds }
                    .map { agent -> agent.copy(avatarPath = currentAgents.firstOrNull { it.id == agent.id }?.avatarPath) }
                prefs[Keys.PROVIDERS] = encodeStored(providers.normalized())
                prefs[Keys.AGENTS] = json.encodeToString(agentListSerializer, agents)
                prefs.remove(Keys.ACTIVE_AGENT)
                savedAgents = agents.size
            }
            savedAgents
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
