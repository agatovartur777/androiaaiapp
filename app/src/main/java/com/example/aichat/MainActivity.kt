package com.example.aichat

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.aichat.data.settings.textScale
import com.example.aichat.ui.components.AppHaptics
import com.example.aichat.ui.components.LocalTapHaptic
import com.example.aichat.ui.screens.AgentEditorScreen
import com.example.aichat.ui.screens.AgentsScreen
import com.example.aichat.ui.screens.ChatScreen
import com.example.aichat.ui.screens.SettingsScreen
import com.example.aichat.ui.theme.AiChatTheme
import com.example.aichat.ui.theme.LocalChatTextScale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppRoot()
        }
    }
}

/**
 * Simple navigation: Chat, Settings, Agents list, Agent editor (state switch, no NavHost).
 * The theme (system / dark / light) and the chat text size come from the user settings.
 */
@Composable
private fun AppRoot() {
    val context = LocalContext.current
    val uiPrefs = remember(context) { (context.applicationContext as AiChatApplication).container.ui }
    val ui by uiPrefs.settings.collectAsState()
    val darkTheme = when (ui.themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    var screen by rememberSaveable { mutableStateOf(Screen.Chat) }
    // Empty string = a new agent; otherwise the id of the agent being edited.
    var editingAgentId by rememberSaveable { mutableStateOf("") }

    // Tap vibration for every springClickable; respects the «Вибрация при нажатиях» switch.
    val haptics = remember(context) { AppHaptics(context) }
    val tapHapticsOn = ui.tapHaptics
    val tapHaptic: () -> Unit = remember(haptics, tapHapticsOn) { { if (tapHapticsOn) haptics.tap() } }

    AiChatTheme(darkTheme = darkTheme) {
        CompositionLocalProvider(
            LocalChatTextScale provides ui.textScale(),
            LocalTapHaptic provides tapHaptic
        ) {
            when (screen) {
                Screen.Chat -> ChatScreen(onOpenSettings = { screen = Screen.Settings })
                Screen.Settings -> SettingsScreen(
                    onBack = { screen = Screen.Chat },
                    onOpenAgents = { screen = Screen.Agents }
                )
                Screen.Agents -> AgentsScreen(
                    onBack = { screen = Screen.Settings },
                    onCreate = {
                        editingAgentId = ""
                        screen = Screen.AgentEditor
                    },
                    onEdit = { id ->
                        editingAgentId = id
                        screen = Screen.AgentEditor
                    }
                )
                Screen.AgentEditor -> AgentEditorScreen(
                    agentId = editingAgentId.takeIf { it.isNotEmpty() },
                    onDone = { screen = Screen.Agents }
                )
            }
        }
    }
}

private enum class Screen { Chat, Settings, Agents, AgentEditor }
