package com.example.aichat.data.remote

import com.example.aichat.data.model.ModelInfo
import com.example.aichat.data.model.StreamEvent
import com.example.aichat.data.model.normalizeModelId
import com.example.aichat.data.remote.dto.ChatCompletionRequest
import com.example.aichat.data.remote.dto.ChatMessageDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

/** Per-request API key, attached to a Request via `tag(...)`. */
private class ApiKeyTag(val key: String)

/**
 * Adds `Authorization: Bearer <key>` only when the key is not empty
 * (local servers often need no key at all).
 */
private class BearerAuthInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val key = request.tag(ApiKeyTag::class.java)?.key?.trim()
        val authorized = if (key.isNullOrEmpty()) {
            request
        } else {
            request.newBuilder()
                .header("Authorization", "Bearer $key")
                .build()
        }
        return chain.proceed(authorized)
    }
}

/**
 * OpenAI-compatible client for any provider (Arena, Gemini, Qwen, Groq, OpenRouter, local).
 *
 * The HTTP body is read directly, not through OkHttp's EventSource: EventSource reports every
 * non-`text/event-stream` answer as a failure. Here the content type and the body shape
 * decide how it is read. Each SSE event is parsed on its own; a bad chunk is skipped and
 * never stops the stream. The only exception that ends a stream is an error object from the
 * server (ApiException). Cancellation is always passed on.
 *
 * All network work runs on Dispatchers.IO.
 */
class ChatApi {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .addInterceptor(BearerAuthInterceptor())
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                // Headers only (no body: chat content stays out of logcat),
                // and the API key is redacted from the logged Authorization header.
                level = HttpLoggingInterceptor.Level.HEADERS
                redactHeader("Authorization")
            }
        )
        .build()

    /** GET {baseUrl}/models. Returns normalized, de-duplicated IDs. */
    suspend fun getModels(baseUrl: String, apiKey: String): List<ModelInfo> = withContext(Dispatchers.IO) {
        val url = endpointOrThrow(baseUrl, "models")
        val request = Request.Builder()
            .url(url)
            .get()
            .header("Accept", "application/json")
            .tag(ApiKeyTag::class.java, ApiKeyTag(apiKey))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw ApiException(ChatParsing.httpErrorMessage(response.code, body), response.code)
                }
                ChatParsing.parseModelList(body).map { ModelInfo(it) }
            }
        } catch (e: IOException) {
            throw ApiException(networkMessage(e))
        }
    }

    /**
     * POST {baseUrl}/chat/completions with `"stream": true`.
     *
     * Emits [StreamEvent]s as they arrive. It accepts both answer shapes:
     *  - `text/event-stream` (or a body with `data:` lines): one event per SSE payload;
     *  - a plain JSON completion (the provider ignored `stream`): read once, emitted once.
     *
     * Cancelling the collector (Stop) also cancels the HTTP call, so the socket read ends at once.
     */
    fun streamChat(
        baseUrl: String,
        apiKey: String,
        model: String,
        messages: List<ChatMessageDto>,
        temperature: Float? = null
    ): Flow<StreamEvent> = channelFlow {
        val url = endpointOrThrow(baseUrl, "chat/completions")

        val payload = ChatParsing.json.encodeToString(
            ChatCompletionRequest.serializer(),
            ChatCompletionRequest(model = normalizeModelId(model), messages = messages, stream = true, temperature = temperature)
        )
        val request = Request.Builder()
            .url(url)
            .post(payload.toRequestBody("application/json".toMediaType()))
            .header("Accept", "text/event-stream, application/json")
            .header("Cache-Control", "no-cache")
            .tag(ApiKeyTag::class.java, ApiKeyTag(apiKey))
            .build()

        val call = client.newCall(request)
        val handle = currentCoroutineContext()[Job]?.invokeOnCompletion { call.cancel() }

        try {
            withContext(Dispatchers.IO) {
                call.execute().use { response ->
                    val body = response.body
                    if (!response.isSuccessful) {
                        val text = body?.string().orEmpty()
                        throw ApiException(ChatParsing.httpErrorMessage(response.code, text), response.code)
                    }
                    if (body == null) throw ApiException("Сервер вернул пустой ответ")

                    val contentType = response.header("Content-Type").orEmpty().lowercase()
                    if (contentType.contains("text/event-stream")) {
                        val reader = sseReader(body.byteStream())
                        readSse { reader.readLine() }
                    } else {
                        // Not declared as SSE: read the body, then decide by its shape.
                        val text = body.string()
                        if (text.lineSequence().any { it.startsWith("data:") }) {
                            val lines = text.lineSequence().iterator()
                            readSse { if (lines.hasNext()) lines.next() else null }
                        } else {
                            ChatParsing.parseCompletion(text).forEach { send(it) }
                        }
                    }
                }
            }
        } catch (e: IOException) {
            // A cancelled call surfaces as IOException: rethrow it as cancellation.
            currentCoroutineContext().ensureActive()
            throw ApiException(networkMessage(e))
        } finally {
            handle?.dispose()
        }
    }

    /** Reads SSE lines until the stream ends or `[DONE]` arrives. */
    private suspend fun ProducerScope<StreamEvent>.readSse(nextLine: () -> String?) {
        val accumulator = SseAccumulator()
        while (true) {
            val line = nextLine() ?: break
            if (!handlePayloads(accumulator.feed(line))) return
        }
        handlePayloads(accumulator.flush())
    }

    /**
     * Parses complete payloads and emits their events. Returns false on `[DONE]`.
     * A chunk that fails to parse is skipped. An error object or a cancellation is rethrown.
     */
    private suspend fun ProducerScope<StreamEvent>.handlePayloads(payloads: List<String>): Boolean {
        for (payload in payloads) {
            if (payload == SseAccumulator.DONE_MARKER) return false
            val events = try {
                ChatParsing.parseStreamPayload(payload)
            } catch (e: ApiException) {
                throw e
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                emptyList()   // one malformed chunk must not break the whole reply
            }
            events.forEach { send(it) }
        }
        return true
    }

    /** Human-readable text for a network failure. */
    private fun networkMessage(e: IOException): String = when (e) {
        is SocketTimeoutException -> "Превышено время ожидания ответа сервера"
        is UnknownHostException -> "Не удалось найти сервер. Проверьте Base URL и интернет"
        is ConnectException -> "Не удалось подключиться к серверу"
        else -> "Соединение прервано: ${e.message ?: e.javaClass.simpleName}"
    }

    private fun endpointOrThrow(baseUrl: String, path: String): HttpUrl =
        endpointUrl(baseUrl, path).toHttpUrlOrNull()
            ?: throw ApiException("Некорректный Base URL: $baseUrl")
}
