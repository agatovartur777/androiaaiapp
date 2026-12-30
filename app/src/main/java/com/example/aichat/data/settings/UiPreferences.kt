package com.example.aichat.data.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Interface settings. themeMode: system | dark | light. textSize: small | normal | large.
 * Plain SharedPreferences, so no extra dependency is needed.
 */
data class UiSettings(
    val themeMode: String = "system",
    val textSize: String = "normal",
    val autoScroll: Boolean = true,
    val tapHaptics: Boolean = true,
    val typeHaptics: Boolean = false
)

class UiPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("ui_settings", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<UiSettings> = _settings.asStateFlow()

    private fun read() = UiSettings(
        themeMode = prefs.getString("theme", "system") ?: "system",
        textSize = prefs.getString("text_size", "normal") ?: "normal",
        autoScroll = prefs.getBoolean("auto_scroll", true),
        tapHaptics = prefs.getBoolean("tap_haptics", true),
        typeHaptics = prefs.getBoolean("type_haptics", false)
    )

    private fun write(edit: android.content.SharedPreferences.Editor.() -> Unit) {
        prefs.edit().apply(edit).apply()
        _settings.value = read()
    }

    fun setThemeMode(v: String) = write { putString("theme", v) }
    fun setTextSize(v: String) = write { putString("text_size", v) }
    fun setAutoScroll(v: Boolean) = write { putBoolean("auto_scroll", v) }
    fun setTapHaptics(v: Boolean) = write { putBoolean("tap_haptics", v) }
    fun setTypeHaptics(v: Boolean) = write { putBoolean("type_haptics", v) }
}

/** Multiplier for chat text: small 0.9, normal 1.0, large 1.15. */
fun UiSettings.textScale(): Float = when (textSize) {
    "small" -> 0.9f
    "large" -> 1.15f
    else -> 1f
}
