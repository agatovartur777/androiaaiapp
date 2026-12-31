package com.example.aichat.data.settings

import com.example.aichat.data.model.normalizeModelId
import kotlinx.serialization.Serializable
import java.util.UUID

const val DEFAULT_BASE_URL = "https://api.arena.ai/v1"
const val DEFAULT_PROVIDER_ID = "arena-default"
const val DEFAULT_PROVIDER_NAME = "Arena"

/**
 * One API profile: endpoint, optional key, and the model selected for it.
 * Stored as JSON inside DataStore.
 */
@Serializable
data class ApiProvider(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val baseUrl: String,
    val apiKey: String = "",
    val selectedModel: String = "",
    val isActive: Boolean = false,
    /** Absolute path of the 256x256 avatar in filesDir/avatars, or null (old records). */
    val avatarPath: String? = null
)

/**
 * The empty "Arena" profile that older builds created by themselves: name Arena, no key, default address.
 * The one-time migration removes it. A profile with a key, or renamed or edited by the user, is kept.
 */
fun ApiProvider.isPristineDefaultArena(): Boolean =
    name == DEFAULT_PROVIDER_NAME && apiKey.isBlank() && baseUrl == DEFAULT_BASE_URL

/**
 * Keeps the invariant the app relies on: exactly one profile is active (the first active one, or the first profile).
 * The list may be empty: a fresh install has no profiles, and nothing is created for the user.
 */
fun List<ApiProvider>.normalized(): List<ApiProvider> {
    val activeIndex = indexOfFirst { it.isActive }.let { if (it < 0) 0 else it }
    return mapIndexed { index, provider ->
        provider.copy(
            isActive = index == activeIndex,
            selectedModel = normalizeModelId(provider.selectedModel)
        )
    }
}
