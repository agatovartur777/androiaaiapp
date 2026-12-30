package com.example.aichat.data.remote

/**
 * Cleans a user-entered Base URL so that `/models` and `/chat/completions` can be appended
 * safely for any OpenAI-compatible server:
 * - surrounding spaces and trailing slashes are removed;
 * - a pasted full endpoint (`.../chat/completions` or `.../models`) is cut back to the base;
 * - a doubled `/v1/v1` is collapsed to `/v1`.
 */
fun normalizeBaseUrl(raw: String): String {
    var base = raw.trim().trimEnd('/')
    for (suffix in listOf("/chat/completions", "/models")) {
        if (base.endsWith(suffix)) base = base.removeSuffix(suffix).trimEnd('/')
    }
    while (base.endsWith("/v1/v1")) base = base.removeSuffix("/v1")
    return base
}

/** `normalizeBaseUrl(base) + "/" + path`, e.g. `https://host/v1` + `models`. */
fun endpointUrl(baseUrl: String, path: String): String =
    normalizeBaseUrl(baseUrl) + "/" + path.trimStart('/')
