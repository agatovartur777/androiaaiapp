package com.example.aichat.data.model

/**
 * Brings a model identifier to the clean form every OpenAI-compatible server expects.
 *
 * Some providers return names with a "models/" prefix (Gemini-style `models/gemini-2.0-flash`),
 * some return bare IDs, and some add a trailing slash. The request and the UI always use the
 * normalized value, so `models/x`, `x/` and ` x ` all map to `x`.
 */
fun normalizeModelId(raw: String): String =
    raw.trim()
        .removePrefix("models/")
        .removeSuffix("/")
        .trim()
