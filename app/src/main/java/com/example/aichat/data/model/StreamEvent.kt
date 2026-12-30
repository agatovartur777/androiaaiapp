package com.example.aichat.data.model

/**
 * One piece of a streamed (or non-streamed) assistant reply.
 * Only the visible answer text (choices[0].delta.content / choices[0].message.content)
 * is represented. Reasoning and other provider metadata are never turned into events.
 */
sealed interface StreamEvent {
    data class Text(val text: String) : StreamEvent
}
