package com.example.aichat.ui.model

/**
 * A message as rendered by the UI. Keeps a stable [id] (it never changes during a stream),
 * so LazyColumn keys and Compose state stay valid.
 *
 * [error] is set when the reply failed: the text received so far (if any) stays,
 * and the bubble shows the error with a «Повторить» button.
 */
data class UiMessage(
    val id: String,
    val isUser: Boolean,
    val content: String,
    val isStreaming: Boolean = false,
    val error: String? = null,
    /** True when the user pressed Stop: the partial answer stays and «Продолжить» is offered. */
    val stopped: Boolean = false,
    /** Time in millis for the «HH:mm» label; 0 = no label. */
    val timestamp: Long = 0L
)

data class ChatUiState(
    val chatId: String? = null,
    val messages: List<UiMessage> = emptyList(),
    val inputText: String = "",
    val isStreaming: Boolean = false,
    val error: String? = null
)
