package com.example.aichat.data.model

/**
 * Upper bound for the text of one request (all history messages together), in characters.
 * About 10k characters is roughly 2.5–3k tokens, which keeps free tiers (for example
 * Groq's TPM limits) from answering with HTTP 413.
 */
const val CONTEXT_CHAR_BUDGET = 10_000

/** Per-message overhead (role, JSON framing), counted on top of the content length. */
private const val MESSAGE_OVERHEAD = 16

/**
 * Keeps the newest messages that fit into [maxChars]; drops the oldest ones.
 *
 * The newest message is always kept, even if it alone is longer than the budget.
 * The result is a suffix of [messages] in the original order. The UI history is not changed,
 * only the request is built from the trimmed list.
 */
fun trimHistory(messages: List<ChatMessage>, maxChars: Int = CONTEXT_CHAR_BUDGET): List<ChatMessage> {
    if (messages.isEmpty()) return messages
    var total = 0
    var start = messages.size
    for (i in messages.indices.reversed()) {
        val size = messages[i].content.length + MESSAGE_OVERHEAD
        if (start < messages.size && total + size > maxChars) break
        total += size
        start = i
    }
    return messages.subList(start, messages.size)
}
