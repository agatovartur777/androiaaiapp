package com.example.aichat.ui.model

import com.example.aichat.data.remote.ApiException

/**
 * Text shown in the assistant bubble for a failed reply.
 * Known statuses get a plain-language explanation; the server's code and message follow.
 */
fun friendlyError(error: Throwable): String {
    if (error is ApiException) {
        val detail = error.message.orEmpty().ifBlank { "Ошибка генерации" }
        return when (error.httpCode) {
            503, 429 -> "Сервер перегружен, попробуйте позже или выберите другую модель.\n$detail"
            404 -> "Модель не найдена. Выберите другую модель.\n$detail"
            else -> detail
        }
    }
    return "Ошибка генерации: ${error.message ?: error.javaClass.simpleName}"
}
