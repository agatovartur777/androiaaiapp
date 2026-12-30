package com.example.aichat.data.settings

import kotlinx.serialization.Serializable
import java.util.UUID

/** Longest system prompt an agent can store, in characters. */
const val AGENT_PROMPT_MAX = 4000

/**
 * A saved agent: a name, a short description, an API profile, a model from that profile,
 * a system prompt and a temperature (0.0–1.0). Stored as JSON in DataStore.
 */
@Serializable
data class Agent(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val providerId: String,
    val model: String,
    val systemPrompt: String = "",
    val temperature: Float = 0.7f,
    /** Absolute path of the 256x256 avatar in filesDir/avatars, or null (old records). */
    val avatarPath: String? = null
)
