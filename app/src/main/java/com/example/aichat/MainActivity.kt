package com.example.aichat

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.aichat.data.settings.textScale
import com.example.aichat.ui.components.AppHaptics
import com.example.aichat.ui.components.LocalTapHaptic
import com.example.aichat.ui.components.screenEnter
import com.example.aichat.ui.components.screenExit
import com.example.aichat.ui.onboarding.OnboardingScreen
import com.example.aichat.ui.screens.AgentEditorScreen
import com.example.aichat.ui.screens.AgentsScreen
import com.example.aichat.ui.screens.ChatScreen
import com.example.aichat.ui.screens.SettingsScreen
import com.example.aichat.ui.theme.AiChatTheme
import com.example.aichat.ui.theme.LocalChatTextScale
import kotlinx.coroutines.launch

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
    // The system bars follow the APP theme (setting), not the system theme. A plain enableEdgeToEdge() picks the
    // status and navigation icons and the translucent dark scrim from the system theme, which drew a dark band
    // above the header and under the input when the app is light on a dark system. Transparent scrims here.
    val activity = context as? ComponentActivity
    DisposableEffect(darkTheme, activity) {
        activity?.enableEdgeToEdge(
            statusBarStyle = if (darkTheme) {
                SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            } else {
                SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            },
            navigationBarStyle = if (darkTheme) {
                SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            } else {
                SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            }
        )
        onDispose { }
    }
    var screen by rememberSaveable { mutableStateOf(Screen.Chat) }
    // Empty string = a new agent; otherwise the id of the agent being edited.
    var editingAgentId by rememberSaveable { mutableStateOf("") }

    // Onboarding: shown once, until the DataStore flag onboarding_done is true.
    // onboardingDone == null means the flag is still loading: nothing is drawn, so the chat never flashes.
    val prefs = remember(context) { (context.applicationContext as AiChatApplication).container.preferences }
    val onboardingDone by prefs.onboardingDone.collectAsState(initial = null)
    var onboardingDismissed by rememberSaveable { mutableStateOf(false) }
    val showOnboarding = onboardingDone == false && !onboardingDismissed
    // Set by «Добавить API» on the onboarding: Settings opens the add-API editor once.
    var addApiOnStart by rememberSaveable { mutableStateOf(false) }
    val appScope = rememberCoroutineScope()

    // Tap vibration for every springClickable; respects the «Вибрация при нажатиях» switch.
    val haptics = remember(context) { AppHaptics(context) }
    val tapHapticsOn = ui.tapHaptics
    val tapHaptic: () -> Unit = remember(haptics, tapHapticsOn) { { if (tapHapticsOn) haptics.tap() } }

    // System Back (hardware key, on-screen button and edge gesture share this path).
    // Priority, from the top:
    //  1. popups (model / provider menus), dialogs, bottom sheets and the history drawer
    //     handle Back themselves: they are composed later, so their handlers win;
    //  2. here: any screen other than the chat goes one level up (Editor → Agents → Settings → Chat);
    //  3. on the chat with nothing open this handler is disabled and Back leaves the app.
    // Switching screens does not restart the activity: the chat lives in the activity-scoped ViewModel,
    // so an answer that is streaming keeps going, and the saved state of each screen is restored.
    BackHandler(enabled = screen != Screen.Chat) {
        screen = when (screen) {
            Screen.AgentEditor -> Screen.Agents
            Screen.Agents -> Screen.Settings
            else -> Screen.Chat
        }
    }

    AiChatTheme(darkTheme = darkTheme) {
        CompositionLocalProvider(
            LocalChatTextScale provides ui.textScale(),
            LocalTapHaptic provides tapHaptic
        ) {
            if (onboardingDone == null) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
            } else if (showOnboarding) {
                OnboardingScreen(onFinish = { openAddApi ->
                    onboardingDismissed = true
                    appScope.launch { prefs.setOnboardingDone() }
                    if (openAddApi) {
                        addApiOnStart = true
                        screen = Screen.Settings
                    }
                })
            } else {
                val stateHolder = rememberSaveableStateHolder()
                AnimatedContent(
                    targetState = screen,
                    transitionSpec = {
                        val forward = targetState.ordinal > initialState.ordinal
                        screenEnter(forward) togetherWith screenExit(forward)
                    },
                    label = "screenTransition"
                ) { target ->
                    stateHolder.SaveableStateProvider(target.name) {
                        when (target) {
                            Screen.Chat -> ChatScreen(
                                onOpenSettings = { screen = Screen.Settings },
                                // «Добавить API» on the chat (no profile yet): same path as the onboarding button.
                                onAddApi = {
                                    addApiOnStart = true
                                    screen = Screen.Settings
                                }
                            )
                            Screen.Settings -> SettingsScreen(
                                onBack = { screen = Screen.Chat },
                                onOpenAgents = { screen = Screen.Agents },
                                autoOpenAddApi = addApiOnStart,
                                onAutoOpenAddApiHandled = { addApiOnStart = false }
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
        }
    }
}

/** Screens in order of depth: the order drives the slide direction. */
private enum class Screen { Chat, Settings, Agents, AgentEditor }
