package com.example.aichat.data.remote

/**
 * Turns raw Server-Sent Events lines into complete JSON payloads.
 *
 * - `data:` lines are collected. A payload is emitted as soon as the collected text is a
 *   complete JSON value, so a JSON object split over several packets or lines is joined
 *   back together. If a blank line ends the event first, the leftover is emitted if it is
 *   complete and dropped otherwise.
 * - `[DONE]` is emitted as [DONE_MARKER].
 * - Comments (`: keep-alive`), `event:`, `id:`, `retry:` and blank lines are skipped.
 * - A bare JSON line without a `data:` prefix (NDJSON) is emitted directly.
 *
 * Pure logic, no I/O: it is unit-tested on its own.
 */
class SseAccumulator {

    private val buffer = StringBuilder()

    /** Feeds one line (without the line terminator). Returns payloads that are now complete. */
    fun feed(rawLine: String): List<String> {
        val line = rawLine.trimEnd('\r')
        if (line.isEmpty()) return flush()
        if (line.startsWith(":")) return emptyList()

        if (line.startsWith("data:")) {
            var value = line.removePrefix("data:")
            if (value.startsWith(" ")) value = value.substring(1)
            if (buffer.isNotEmpty()) buffer.append('\n')
            buffer.append(value)
            val text = buffer.toString().trim()
            if (text == DONE_MARKER) {
                buffer.clear()
                return listOf(DONE_MARKER)
            }
            if (ChatParsing.isCompleteJson(text)) {
                buffer.clear()
                return listOf(text)
            }
            return emptyList()   // JSON is still incomplete: wait for more data
        }

        // NDJSON fallback: a whole JSON object on one line, without `data:`.
        if (buffer.isEmpty()) {
            val trimmed = line.trim()
            if (trimmed.startsWith("{") && ChatParsing.isCompleteJson(trimmed)) return listOf(trimmed)
        }
        return emptyList()
    }

    /** Called at the end of an event (blank line) or at end of stream. */
    fun flush(): List<String> {
        if (buffer.isEmpty()) return emptyList()
        val text = buffer.toString().trim()
        buffer.clear()
        return when {
            text == DONE_MARKER -> listOf(DONE_MARKER)
            ChatParsing.isCompleteJson(text) -> listOf(text)
            else -> emptyList()   // not JSON or truncated: dropped, the stream goes on
        }
    }

    companion object {
        const val DONE_MARKER = "[DONE]"
    }
}
