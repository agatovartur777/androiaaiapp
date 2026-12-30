package com.example.aichat.data.remote

import com.example.aichat.data.model.StreamEvent
import com.example.aichat.data.model.normalizeModelId
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * Error with a message that is already safe to show to the user (code + message, no raw body).
 * [httpCode] is set for HTTP error statuses and drives the friendly text in the UI.
 */
class ApiException(message: String, val httpCode: Int? = null) : Exception(message)

/**
 * Tolerant parsing for any OpenAI-compatible server.
 *
 * Every field is read through [JsonObject] lookups with safe accessors: missing, extra or
 * differently-typed fields never throw. Only a payload that is unusable as a whole raises
 * an [ApiException]. Chunk-level problems are skipped by the caller.
 */
object ChatParsing {

    /** Unknown keys are ignored, nothing is required, nulls are not written. Strict JSON. */
    @OptIn(ExperimentalSerializationApi::class)
    val json: Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    /** True if [text] is one complete JSON value. Used to join split SSE payloads. */
    fun isCompleteJson(text: String): Boolean = parseOrNull(text) != null

    /* ---------- models: GET /models ---------- */

    /**
     * Accepts `{"data":[...]}`, `{"models":[...]}` and a bare array.
     * Items may be objects (`id` or `name`) or plain strings. IDs are normalized and de-duplicated.
     */
    fun parseModelList(body: String): List<String> {
        val root = parseOrNull(body)
            ?: throw ApiException("Сервер вернул не JSON. Проверьте Base URL.")
        if (root is JsonObject) throwIfError(root)

        val items: JsonArray = when (root) {
            is JsonArray -> root
            is JsonObject -> (root["data"] ?: root["models"]) as? JsonArray
                ?: throw ApiException("В ответе нет списка моделей (поле data или models)")
            // A bare scalar (e.g. an HTML page read as text) is not a model list.
            else -> throw ApiException("Сервер вернул не JSON. Проверьте Base URL.")
        }

        return items.mapNotNull { element ->
            when (element) {
                is JsonPrimitive -> if (element.isString) element.content else null
                is JsonObject -> element["id"].text() ?: element["name"].text()
                else -> null
            }
        }
            .map { normalizeModelId(it) }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }

    /* ---------- chat: non-streamed JSON reply (message.content) ---------- */

    /** Reads `choices[0].message` from a plain (non-SSE) completion response. */
    fun parseCompletion(body: String): List<StreamEvent> {
        if (body.isBlank()) throw ApiException("Сервер вернул пустой ответ")
        val root = parseOrNull(body) ?: throw ApiException("Сервер вернул не JSON")
        val obj = root as? JsonObject ?: throw ApiException("Неожиданный формат ответа сервера")
        throwIfError(obj)
        return buildList { collectChoice(obj, this, fromMessage = true) }
    }

    /* ---------- chat: one SSE data payload (delta.content) ---------- */

    /**
     * Parses one complete `data:` payload of a streamed reply, reading `choices[0].delta` only.
     * Returns an empty list for chunks without text (role-only, finish_reason, usage, ...).
     * Throws [ApiException] when the chunk carries an `error` object.
     */
    fun parseStreamPayload(payload: String): List<StreamEvent> {
        val root = parseOrNull(payload) as? JsonObject ?: return emptyList()
        throwIfError(root)
        return buildList { collectChoice(root, this, fromMessage = false) }
    }

    /* ---------- errors ---------- */

    /**
     * Short, user-facing message for an HTTP error response.
     * JSON errors show only code and message; the raw body is never dumped.
     */
    fun httpErrorMessage(httpCode: Int, body: String): String {
        val root = parseOrNull(body) as? JsonObject
        val error = root?.get("error")?.takeUnless { it is JsonNull }
        if (error != null) return describeApiError(error, httpCode)
        if (root != null && root["message"].text() != null) return describeApiError(root, httpCode)

        val plain = body.trim()
        val looksPlain = plain.isNotEmpty() &&
            !plain.startsWith("{") && !plain.startsWith("[") && !plain.startsWith("<") &&
            plain.length <= 300
        return if (looksPlain) "HTTP $httpCode: $plain"
        else "HTTP $httpCode: сервер вернул ошибку без описания"
    }

    /** Builds "HTTP 401 · code: message" from an `error` element of any common shape. */
    fun describeApiError(element: JsonElement, httpCode: Int? = null): String {
        val code: String?
        val message: String?
        when (element) {
            is JsonPrimitive -> {
                code = null
                message = element.contentOrNull?.takeIf { it.isNotBlank() }
            }
            is JsonObject -> {
                code = (element["code"] ?: element["type"]).text()
                message = (element["message"] ?: element["detail"]).text()
            }
            else -> {
                code = null
                message = null
            }
        }
        val prefix = listOfNotNull(httpCode?.let { "HTTP $it" }, code).joinToString(" · ")
        val text = message ?: "сервер не передал описание ошибки"
        return if (prefix.isEmpty()) text else "$prefix: $text"
    }

    /* ---------- helpers ---------- */

    /**
     * Reads the answer from one choice. Streams use `delta`, plain completions use `message`.
     * Only `content` is read. Reasoning fields (reasoning, reasoning_content, thought, analysis...)
     * are ignored in both places, so internal model thinking never reaches the chat or the history.
     */
    private fun collectChoice(root: JsonObject, out: MutableList<StreamEvent>, fromMessage: Boolean) {
        val choice = (root["choices"] as? JsonArray)?.getOrNull(0) as? JsonObject ?: return
        val part = (if (fromMessage) choice["message"] else choice["delta"]) as? JsonObject

        val text = extractText(part?.get("content"))
            ?: if (fromMessage) extractText(choice["text"]) else null
        if (!text.isNullOrEmpty()) out += StreamEvent.Text(text)
    }

    /**
     * `content` is a string for most providers, but some send an array of parts
     * (`[{"type":"text","text":"..."}]`). Only text parts are kept; other part types
     * (images, reasoning, tool data) are skipped.
     */
    fun extractText(element: JsonElement?): String? = when (element) {
        null, is JsonNull -> null
        is JsonPrimitive -> if (element.isString) element.content else null
        is JsonArray -> element.mapNotNull { part ->
            when (part) {
                is JsonPrimitive -> if (part.isString) part.content else null
                is JsonObject -> {
                    val type = part["type"].text()
                    val isTextPart = type == null || type == "text" || type == "output_text"
                    if (isTextPart) part["text"].textValue() else null
                }
                else -> null
            }
        }.joinToString("").takeIf { it.isNotEmpty() }
        is JsonObject -> element["text"].textValue()
    }

    private fun throwIfError(obj: JsonObject) {
        val error = obj["error"]?.takeUnless { it is JsonNull } ?: return
        throw ApiException(describeApiError(error))
    }

    private fun parseOrNull(text: String): JsonElement? =
        try {
            json.parseToJsonElement(text)
        } catch (_: Exception) {
            null
        }

    /** Non-empty trimmed primitive as text, or null. */
    private fun JsonElement?.text(): String? =
        (this as? JsonPrimitive)?.takeUnless { it is JsonNull }?.contentOrNull?.takeIf { it.isNotBlank() }

    /** String value only (no trimming: streamed fragments may be whitespace). */
    private fun JsonElement?.textValue(): String? =
        (this as? JsonPrimitive)?.takeIf { it.isString }?.content
}
