package com.example.aichat.data.model

/**
 * One row of the drawer search.
 * [snippet] is a piece of a message that matched (already cut around the match), or null when only the title matched.
 * [matchedInTitle] is true when the chat title contains the query.
 */
data class ChatSearchResult(
    val chat: Chat,
    val snippet: String?,
    val matchedInTitle: Boolean
)

/** The query the results belong to, and the results (null = no search, show the normal list). */
data class ChatSearchState(
    val query: String,
    val results: List<ChatSearchResult>?
)

/** Characters of context kept on each side of the match in a snippet (the UI trims it further to the row width). */
const val SNIPPET_CONTEXT = 40

/**
 * A short piece of [content] around the first case-insensitive match of [query]:
 * whitespace is flattened, and «…» marks a cut on either side. Pure function.
 */
fun buildSnippet(content: String, query: String, context: Int = SNIPPET_CONTEXT): String {
    val flat = content.replace(Regex("\\s+"), " ").trim()
    val q = query.trim()
    val index = if (q.isEmpty()) -1 else flat.indexOf(q, ignoreCase = true)
    if (index < 0) return if (flat.length > 2 * context) flat.take(2 * context) + "…" else flat
    val start = (index - context).coerceAtLeast(0)
    val end = (index + q.length + context).coerceAtMost(flat.length)
    val head = if (start > 0) "…" else ""
    val tail = if (end < flat.length) "…" else ""
    return head + flat.substring(start, end) + tail
}

/** The first [count] words of [text] (split by whitespace), joined by one space. Used for the title of a new chat. */
fun firstWords(text: String, count: Int = 3): String =
    text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(count).joinToString(" ")

/**
 * Title as shown in the drawer: a title of more than 3 words is shown as its first 3 words plus «…».
 * Shorter titles are shown as they are. The stored title is not changed, so search by title still sees all of it.
 */
fun displayTitle(title: String): String {
    val words = title.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return if (words.size <= 3) title else words.take(3).joinToString(" ") + "…"
}
