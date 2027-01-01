package com.example.aichat.ui

import android.app.Application
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.aichat.AiChatApplication
import com.example.aichat.data.model.Chat
import com.example.aichat.data.model.ChatMessage
import com.example.aichat.data.model.ChatSearchState
import com.example.aichat.data.model.firstWords
import com.example.aichat.data.model.Role
import com.example.aichat.data.model.StreamEvent
import com.example.aichat.data.model.normalizeModelId
import com.example.aichat.data.settings.ApiProvider
import com.example.aichat.data.settings.Agent
import com.example.aichat.ui.model.ChatUiState
import com.example.aichat.ui.model.UiMessage
import com.example.aichat.ui.model.friendlyError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID


/** What the quick model picker in the chat needs. All values belong to the active profile. */
data class ModelPickerState(
    val providerId: String = "",
    val providerName: String = "",
    val selectedModel: String = "",
    val models: List<String> = emptyList(),
    val hasLoaded: Boolean = false,
    val isLoadingModels: Boolean = false,
    val modelsError: String? = null
)

/** Where a reply goes: the active agent (its profile, model, prompt, temperature) or the plain API profile. */
private class ReplyTarget(
    val provider: ApiProvider,
    val model: String,
    val systemPrompt: String?,
    val temperature: Float?
)

/** Shown when the server finished without any text (and without an error). */
const val EMPTY_REPLY_MESSAGE = "Модель вернула пустой ответ. Попробуйте другую модель или повторите запрос."

/**
 * Chat state holder.
 *
 * Threading rules:
 * - every change of [state] happens on Main (viewModelScope), through a new immutable list;
 * - the revealed text of a streaming reply lives in [displayedText] only, read by its bubble;
 * - Room is written when a reply finishes; the streaming message is never read back from Room.
 */
class ChatViewModel(app: Application) : AndroidViewModel(app) {

    private val container = (app as AiChatApplication).container
    private val repo = container.repository
    private val prefs = container.preferences

    private val _state = mutableStateOf(ChatUiState())
    val state: State<ChatUiState> = _state

    /**
     * Text the typewriter has revealed for the reply that is streaming now.
     * Only the streaming bubble reads it; Room and the message list are not touched per tick.
     */
    private val _displayedText = mutableStateOf("")
    val displayedText: State<String> = _displayedText

    /**
     * Ids of messages added during this session. Only these get the entrance animation,
     * so scrolling back never replays it. Main thread only.
     */
    val freshIds: MutableSet<String> = mutableSetOf()

    /** All API profiles for the header switcher. */
    val providers: StateFlow<List<com.example.aichat.data.settings.ApiProvider>> =
        prefs.providers.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Saved agents for the chat menu. */
    val agents: StateFlow<List<Agent>> = prefs.agents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** The active agent, or null when a plain API profile is used. */
    val activeAgent: StateFlow<Agent?> = combine(prefs.activeAgentId, prefs.agents) { id, list ->
        list.firstOrNull { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** Makes an agent the active one. Its provider, model and prompt are used from the next message. */
    fun activateAgent(id: String) {
        viewModelScope.launch { prefs.setActiveAgent(id) }
    }

    /** Switches the active profile. Chat and history stay as they are. */
    fun activateProvider(id: String) {
        viewModelScope.launch { prefs.setActiveProvider(id) }
    }

    /** Deletes every saved chat (not the API profiles) and starts a fresh chat. */
    fun clearHistory() {
        viewModelScope.launch {
            repo.clearHistory()
            startNewChat()
        }
    }

    /** Saved conversations for the history sheet. */
    val chats: StateFlow<List<Chat>> = repo.observeChats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val chatSearchQuery = MutableStateFlow("")

    /** Drawer search text. Every change restarts the debounce; an empty text means the normal list. */
    fun onChatSearchQueryChange(text: String) {
        chatSearchQuery.value = text
    }

    /**
     * Drawer search results. Debounced 250 ms; a newer query cancels the older search (mapLatest).
     * The repository runs the query on Dispatchers.IO, so nothing blocks the UI.
     */
    val chatSearch: StateFlow<ChatSearchState> = chatSearchQuery
        .debounce(250L)
        .distinctUntilChanged()
        .mapLatest { raw ->
            val q = raw.trim()
            ChatSearchState(q, if (q.isEmpty()) null else repo.searchChats(q))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ChatSearchState("", null))

    // Model lists are cached per profile id; errors are tied to the profile that failed.
    private val modelCache = MutableStateFlow<Map<String, List<String>>>(emptyMap())
    private val loadingProviderId = MutableStateFlow<String?>(null)
    private val modelsError = MutableStateFlow<Pair<String, String>?>(null)

    /** Picker state for the ACTIVE profile only. */
    val picker: StateFlow<ModelPickerState> = combine(
        prefs.activeProvider,
        modelCache,
        loadingProviderId,
        modelsError
    ) { provider, cache, loading, error ->
        if (provider == null) {
            // No API profile yet: the chat shows the «Добавить API» plate instead of a model.
            ModelPickerState()
        } else {
            ModelPickerState(
                providerId = provider.id,
                providerName = provider.name,
                selectedModel = normalizeModelId(provider.selectedModel),
                models = cache[provider.id].orEmpty(),
                hasLoaded = cache.containsKey(provider.id),
                isLoadingModels = loading == provider.id,
                modelsError = error?.takeIf { it.first == provider.id }?.second
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ModelPickerState())

    private var currentChatId: String? = null
    private var streamingJob: Job? = null

    /** Loads GET /models for the active profile if it is not cached yet. */
    fun ensureModels() {
        viewModelScope.launch {
            val provider = prefs.activeProvider.first() ?: return@launch
            if (!modelCache.value.containsKey(provider.id)) refreshModels()
        }
    }

    /** Forces GET /models for the active profile. The network call runs on Dispatchers.IO. */
    fun refreshModels() {
        viewModelScope.launch {
            val provider = prefs.activeProvider.first() ?: return@launch
            loadingProviderId.value = provider.id
            modelsError.value = null
            try {
                val list = repo.getModels(provider.baseUrl, provider.apiKey).map { it.id }
                modelCache.update { it + (provider.id to list) }
                if (list.isEmpty()) {
                    modelsError.value = provider.id to "Сервер вернул пустой список моделей"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                modelsError.value = provider.id to
                    "Ошибка загрузки моделей: ${e.message ?: e.javaClass.simpleName}"
            } finally {
                if (loadingProviderId.value == provider.id) loadingProviderId.value = null
            }
        }
    }

    /** Stores the chosen model in the given profile. The picker updates through the flow. */
    fun selectModel(providerId: String, model: String) {
        if (providerId.isBlank()) return
        viewModelScope.launch { prefs.setSelectedModel(providerId, normalizeModelId(model)) }
    }

    fun loadChat(chatId: String) {
        currentChatId = chatId
        streamingJob?.cancel()
        viewModelScope.launch {
            val messages = repo.observeMessages(chatId).first()
            _state.value = ChatUiState(
                chatId = chatId,
                messages = messages.map { UiMessage(it.id, it.role == Role.User, it.content, timestamp = it.timestamp) }
            )
        }
    }

    fun startNewChat() {
        streamingJob?.cancel()
        currentChatId = null
        _state.value = ChatUiState()
    }

    fun onInputChange(text: String) {
        _state.value = _state.value.copy(inputText = text)
    }

    fun dismissError() {
        _state.value = _state.value.copy(error = null)
    }

    /**
     * Picks the target for the next reply. With an active agent: its saved profile, model,
     * system prompt and temperature. Otherwise the active API profile, as before.
     * Sets an error and returns null when the target is not usable.
     */
    private suspend fun resolveTarget(): ReplyTarget? {
        val agentId = prefs.activeAgentId.first()
        if (agentId != null) {
            val agent = prefs.agents.first().firstOrNull { it.id == agentId }
            if (agent == null) {
                _state.value = _state.value.copy(error = "Агент не найден. Выберите агента заново.")
                return null
            }
            val provider = prefs.providers.first().firstOrNull { it.id == agent.providerId }
            if (provider == null) {
                _state.value = _state.value.copy(error = "У агента «${agent.name}» нет API-профиля. Отредактируйте агента.")
                return null
            }
            val model = normalizeModelId(agent.model)
            if (model.isEmpty()) {
                _state.value = _state.value.copy(error = "У агента «${agent.name}» не выбрана модель.")
                return null
            }
            return ReplyTarget(
                provider = provider,
                model = model,
                systemPrompt = agent.systemPrompt.trim().takeIf { it.isNotEmpty() },
                temperature = agent.temperature
            )
        }

        // No API yet: nothing is sent and no network call is made; the user is asked to add one first.
        val provider = prefs.activeProvider.first()
        if (provider == null) {
            _state.value = _state.value.copy(error = "Сначала добавьте API")
            return null
        }
        val model = normalizeModelId(provider.selectedModel)
        if (model.isEmpty()) {
            _state.value = _state.value.copy(error = "Выберите модель кнопкой над полем ввода")
            return null
        }
        return ReplyTarget(provider, model, null, null)
    }

    /** Sends the typed text as a new user message and streams the reply. */
    fun sendMessage() {
        val text = _state.value.inputText.trim()
        if (text.isEmpty() || _state.value.isStreaming) return

        streamingJob = viewModelScope.launch {
            val target = resolveTarget() ?: return@launch

            val chatId = currentChatId
                ?: repo.createChat(title = firstWords(text).take(60)).also { currentChatId = it }

            val userMsg = ChatMessage(
                id = UUID.randomUUID().toString(),
                chatId = chatId,
                role = Role.User,
                content = text,
                timestamp = System.currentTimeMillis()
            )
            repo.saveMessage(userMsg)
            freshIds += userMsg.id
            _state.value = _state.value.copy(
                chatId = chatId,
                inputText = "",
                messages = _state.value.messages + UiMessage(userMsg.id, true, text, timestamp = userMsg.timestamp)
            )

            runReply(target.provider, target.model, chatId, target.systemPrompt, target.temperature)
        }
    }

    /**
     * Repeats the last request after a failed reply. The failed bubble is removed if it has
     * no text; a partial answer stays visible with its error note.
     */
    fun retry() {
        if (_state.value.isStreaming) return
        val chatId = currentChatId ?: return
        val failed = _state.value.messages.lastOrNull() ?: return
        if (failed.isUser || failed.error == null) return

        streamingJob = viewModelScope.launch {
            val target = resolveTarget() ?: return@launch
            if (failed.content.isEmpty()) {
                _state.value = _state.value.copy(
                    messages = _state.value.messages.filterNot { it.id == failed.id }
                )
            }
            runReply(target.provider, target.model, chatId, target.systemPrompt, target.temperature)
        }
    }

    private val continuePrompt = "Продолжи с того места, где остановился."

    /** «Продолжить» after Stop: asks the model to carry on from the partial answer, which stays in the history. */
    fun continueReply() {
        if (_state.value.isStreaming) return
        val chatId = currentChatId ?: return
        val last = _state.value.messages.lastOrNull() ?: return
        if (last.isUser || !last.stopped) return

        streamingJob = viewModelScope.launch {
            val target = resolveTarget() ?: return@launch
            val userMsg = ChatMessage(
                id = UUID.randomUUID().toString(),
                chatId = chatId,
                role = Role.User,
                content = continuePrompt,
                timestamp = System.currentTimeMillis()
            )
            repo.saveMessage(userMsg)
            freshIds += userMsg.id
            _state.value = _state.value.copy(
                messages = _state.value.messages.map { if (it.id == last.id) it.copy(stopped = false) else it } +
                    UiMessage(userMsg.id, true, continuePrompt, timestamp = userMsg.timestamp)
            )
            runReply(target.provider, target.model, chatId, target.systemPrompt, target.temperature)
        }
    }

    /**
     * Streams one assistant reply for the current conversation.
     *
     * Only visible answer text is used (reasoning is ignored upstream). Two texts are kept apart:
     *  - `target`: everything received from the network so far;
     *  - `displayedText`: no longer typed here (kept empty while streaming). The bubble types the finished reply itself.
     *
     * Network chunks change only `target`. The reply is final as soon as the stream ends (no typing delay);
     * Room is written and the bubble types the finished text.
     */
    private suspend fun runReply(
        provider: ApiProvider,
        model: String,
        chatId: String,
        systemPrompt: String? = null,
        temperature: Float? = null
    ) {
        // History = finished messages without errors (a failed reply is not sent back).
        val history = _state.value.messages
            .filter { !it.isStreaming && it.error == null }
            .map {
                ChatMessage(
                    id = it.id,
                    chatId = chatId,
                    role = if (it.isUser) Role.User else Role.Assistant,
                    content = it.content
                )
            }

        val assistantId = UUID.randomUUID().toString()
        freshIds += assistantId
        _displayedText.value = ""
        _state.value = _state.value.copy(
            isStreaming = true,
            messages = _state.value.messages + UiMessage(assistantId, false, "", isStreaming = true)
        )

        val answer = StringBuilder()
        // Everything below `target` is touched on Main only (no locks needed).
        // No typing delay here: the reply is final when the stream ends; the bubble types the finished text.
        var target = ""
        var failure: String? = null
        var stopped = false

        try {
            repo.streamChat(provider.baseUrl, provider.apiKey, model, history, systemPrompt, temperature).collect { event ->
                when (event) {
                    is StreamEvent.Text -> {
                        answer.append(event.text)
                        target = answer.toString()
                    }
                }
            }
        } catch (e: CancellationException) {
            stopped = true   // user pressed Stop: keep what has been received
            throw e
        } catch (e: Exception) {
            // A cancelled socket read throws IOException: when the job is no longer active it was Stop, not an error.
            if (currentCoroutineContext().isActive) failure = friendlyError(e) else stopped = true
        } finally {
            val failureText = failure
            val wasStopped = stopped
            // NonCancellable: the state must be settled and the partial answer saved even after Stop.
            withContext(NonCancellable) {
                // Nothing to type in the ViewModel: the bubble types the finished reply (not after Stop or an error).
                _displayedText.value = ""

                val finalText = target
                val hasAnswer = finalText.isNotBlank()
                // The time is taken at completion: the label appears only once the reply is finished.
                val finishedAt = System.currentTimeMillis()
                if (hasAnswer) {
                    repo.saveMessage(
                        ChatMessage(
                            id = assistantId,
                            chatId = chatId,
                            role = Role.Assistant,
                            content = finalText,
                            timestamp = finishedAt
                        )
                    )
                }
                val problem: String? = when {
                    failureText != null -> failureText
                    !hasAnswer && !wasStopped -> EMPTY_REPLY_MESSAGE
                    else -> null
                }
                _state.value = _state.value.copy(
                    isStreaming = false,
                    messages = _state.value.messages.mapNotNull { m ->
                        if (m.id != assistantId) {
                            m
                        } else when {
                            hasAnswer -> m.copy(
                                content = finalText,
                                isStreaming = false,
                                error = problem,
                                stopped = wasStopped,
                                timestamp = finishedAt
                            )
                            problem != null -> m.copy(content = "", isStreaming = false, error = problem)
                            // Stopped before any text: drop the empty placeholder.
                            else -> null
                        }
                    }
                )
            }
        }
    }

    fun stopStreaming() {
        streamingJob?.cancel()
    }

    fun deleteChat(id: String) {
        viewModelScope.launch { repo.deleteChat(id) }
        if (currentChatId == id) startNewChat()
    }
}
