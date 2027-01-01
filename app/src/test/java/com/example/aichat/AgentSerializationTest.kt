package com.example.aichat

import com.example.aichat.data.settings.Agent
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Same Json settings as the agents storage in UserPreferencesRepository. */
class AgentSerializationTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun jsonWithoutAvatarPathDecodesWithNull() {
        val raw = """{"id":"a1","name":"Писатель","providerId":"p1","model":"m1"}"""
        val agent = json.decodeFromString<Agent>(raw)
        assertNull(agent.avatarPath)
        assertEquals("Писатель", agent.name)
        assertEquals("p1", agent.providerId)
        assertEquals("m1", agent.model)
    }

    @Test
    fun avatarPathAndOtherFieldsSurviveRoundTrip() {
        val original = Agent(
            id = "a2",
            name = "Переводчик",
            description = "Переводит тексты",
            providerId = "p2",
            model = "gemini-2.0-flash",
            systemPrompt = "Переводи точно",
            temperature = 0.3f,
            avatarPath = "/path/x.jpg"
        )
        val back = json.decodeFromString<Agent>(json.encodeToString(original))
        assertEquals("/path/x.jpg", back.avatarPath)
        assertEquals(original.name, back.name)
        assertEquals(original.description, back.description)
        assertEquals(original.providerId, back.providerId)
        assertEquals(original.model, back.model)
        assertEquals(original.systemPrompt, back.systemPrompt)
        assertEquals(original.temperature, back.temperature, 0f)
        assertEquals(original, back)
    }
}
