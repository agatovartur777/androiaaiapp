package com.example.aichat

import com.example.aichat.data.settings.ApiProvider
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Same Json settings as the API profiles storage in UserPreferencesRepository. */
class ApiProviderSerializationTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun jsonWithoutAvatarPathDecodesWithNull() {
        val raw = """{"id":"p1","name":"Groq","baseUrl":"https://api.groq.com/openai/v1","apiKey":"","selectedModel":"llama-3"}"""
        val provider = json.decodeFromString<ApiProvider>(raw)
        assertNull(provider.avatarPath)
        assertEquals("Groq", provider.name)
        assertEquals("https://api.groq.com/openai/v1", provider.baseUrl)
        assertEquals("llama-3", provider.selectedModel)
    }

    @Test
    fun avatarPathAndFieldsSurviveRoundTrip() {
        val original = ApiProvider(
            id = "p2",
            name = "OpenRouter",
            baseUrl = "https://openrouter.ai/api/v1",
            apiKey = "",
            selectedModel = "mistral-large",
            isActive = true,
            avatarPath = "/path/x.jpg"
        )
        val back = json.decodeFromString<ApiProvider>(json.encodeToString(original))
        assertEquals("/path/x.jpg", back.avatarPath)
        assertEquals(original.name, back.name)
        assertEquals(original.baseUrl, back.baseUrl)
        assertEquals(original.selectedModel, back.selectedModel)
        assertEquals(original, back)
    }
}
