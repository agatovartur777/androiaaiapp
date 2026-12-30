package com.example.aichat.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp
import com.example.aichat.AiChatApplication
import com.example.aichat.ui.components.chatBodyStyle
import com.example.aichat.ui.components.backdropBase
import com.example.aichat.ui.components.glassContentForTheme
import com.example.aichat.ui.theme.HackedFontFamily
import java.util.Calendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.aichat.data.model.Chat
import com.example.aichat.ui.ChatViewModel
import com.example.aichat.ui.components.GlassSurface
import com.example.aichat.ui.components.LiquidGlassBackground
import com.example.aichat.ui.components.LocalGlassContent
import com.example.aichat.ui.components.LocalGlassDark
import com.example.aichat.ui.components.MessageBubble
import com.example.aichat.ui.components.ModelChip
import com.example.aichat.ui.components.ModelPickerPopup
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.runtime.State
import com.example.aichat.ui.model.UiMessage
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.sample
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    onOpenSettings: () -> Unit,
    viewModel: ChatViewModel = viewModel()
) {
    val state by viewModel.state
    val chats by viewModel.chats.collectAsStateWithLifecycle()
    val picker by viewModel.picker.collectAsStateWithLifecycle()
    val providers by viewModel.providers.collectAsStateWithLifecycle()
    val agentList by viewModel.agents.collectAsStateWithLifecycle()
    val agent by viewModel.activeAgent.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val uiPrefs = remember(context) { (context.applicationContext as AiChatApplication).container.ui }
    val ui by uiPrefs.settings.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current
    val glassContent = glassContentForTheme()
    val scrimBase = backdropBase()
    var drawerOpen by remember { mutableStateOf(false) }
    var showModels by remember { mutableStateOf(false) }
    // Id of the message whose «Копировать» plate is open (at most one).
    var openMenuId by remember { mutableStateOf<String?>(null) }
    var showProviders by remember { mutableStateOf(false) }
    val autoScrollOn = rememberUpdatedState(ui.autoScroll)
    val tapHapticsOn = ui.tapHaptics
    val typeHapticsOn = ui.typeHaptics
    val streaming = state.isStreaming

    val tap: () -> Unit = {
        if (tapHapticsOn) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    BackHandler(enabled = drawerOpen) { drawerOpen = false }

    LaunchedEffect(state.error) {
        state.error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.dismissError()
        }
    }

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.scrollToItem(state.messages.lastIndex)
        }
    }

    // Follow the streaming text without recomposing this screen on every chunk.
    // Auto-scroll during typing: sampled (about 8 times a second), instant (no animation),
    // only while the list is already at its bottom, and only when the setting allows it.
    LaunchedEffect(Unit) {
        snapshotFlow { viewModel.displayedText.value.length }
            .sample(125L)
            .collect {
                if (!autoScrollOn.value) return@collect
                if (!viewModel.state.value.isStreaming) return@collect
                val info = listState.layoutInfo
                val lastVisible = info.visibleItemsInfo.lastOrNull() ?: return@collect
                if (lastVisible.index != info.totalItemsCount - 1) return@collect
                val bottom = info.viewportEndOffset - info.afterContentPadding
                val overflow = (lastVisible.offset + lastVisible.size) - bottom
                if (overflow > 0) listState.scrollBy(overflow.toFloat())
            }
    }

    // Light haptic tick while the answer is typed out. Stops when streaming ends or the screen leaves.
    LaunchedEffect(streaming, typeHapticsOn) {
        if (!streaming || !typeHapticsOn) return@LaunchedEffect
        snapshotFlow { viewModel.displayedText.value.length }
            .distinctUntilChanged()
            .sample(80L)
            .collect { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
    }

    LiquidGlassBackground {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val drawerWidth = maxWidth * 0.8f
            // Push drawer: the chat slides right by the drawer width, nothing is dimmed.
            val slide by animateDpAsState(
                targetValue = if (drawerOpen) drawerWidth else 0.dp,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                label = "drawerSlide"
            )

            HistoryDrawer(
                chats = chats,
                currentChatId = state.chatId,
                onSelect = { chat ->
                    tap()
                    viewModel.loadChat(chat.id)
                    drawerOpen = false
                },
                onDelete = { chat -> viewModel.deleteChat(chat.id) },
                onNewChat = {
                    tap()
                    viewModel.startNewChat()
                    drawerOpen = false
                },
                onOpenSettings = {
                    drawerOpen = false
                    onOpenSettings()
                },
                modifier = Modifier
                    .width(drawerWidth)
                    .fillMaxHeight()
                    .offset { IntOffset((slide - drawerWidth).roundToPx(), 0) }
            )

            Box(
                Modifier
                    .fillMaxSize()
                    .offset { IntOffset(slide.roundToPx(), 0) }
            ) {
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
                        TopAppBar(
                            title = {
                                Text(
                                    "AI ROOM",
                                    color = glassContent,
                                    fontFamily = HackedFontFamily,
                                    letterSpacing = 2.sp,
                                    maxLines = 1
                                )
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = Color.Transparent,
                                navigationIconContentColor = glassContent,
                                actionIconContentColor = glassContent,
                                titleContentColor = glassContent
                            ),
                            navigationIcon = {
                                IconButton(onClick = {
                                    tap()
                                    drawerOpen = true
                                }) {
                                    Icon(Icons.Filled.Menu, contentDescription = "История")
                                }
                            },
                            actions = {
                                Box(Modifier.padding(end = 12.dp)) {
                                    ModelChip(
                                        modelName = agent?.name ?: picker.providerName,
                                        expanded = showProviders,
                                        onClick = {
                                            tap()
                                            showProviders = true
                                        }
                                    )
                                    DropdownMenu(
                                        expanded = showProviders,
                                        onDismissRequest = { showProviders = false }
                                    ) {
                                        providers.forEach { provider ->
                                            DropdownMenuItem(
                                                text = {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Text(
                                                            provider.name,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f, fill = false)
                                                        )
                                                        if (provider.isActive && agent == null) {
                                                            Spacer(Modifier.width(8.dp))
                                                            Icon(
                                                                Icons.Filled.Check,
                                                                contentDescription = "Активный",
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                },
                                                onClick = {
                                                    tap()
                                                    viewModel.activateProvider(provider.id)
                                                    showProviders = false
                                                }
                                            )
                                        }
                                        if (agentList.isNotEmpty()) {
                                            HorizontalDivider()
                                            Text(
                                                "Агенты",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = glassContent.copy(alpha = 0.6f),
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                            )
                                            agentList.forEach { a ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Text(
                                                                a.name,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f, fill = false)
                                                            )
                                                            if (agent?.id == a.id) {
                                                                Spacer(Modifier.width(8.dp))
                                                                Icon(
                                                                    Icons.Filled.Check,
                                                                    contentDescription = "Активный агент",
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            }
                                                        }
                                                    },
                                                    onClick = {
                                                        tap()
                                                        viewModel.activateAgent(a.id)
                                                        showProviders = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        )
                    }
                ) { padding ->
                    // Layout: message list on top (weight), input panel at the bottom. They never overlap:
                    // the list ends where the panel starts, and the panel rises above the keyboard.
                    Column(
                        Modifier
                            .padding(padding)
                            .fillMaxSize()
                    ) {
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            if (state.messages.isEmpty()) {
                                EmptyState(Modifier.align(Alignment.Center))
                            }

                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp)
                                    .pointerInput(Unit) { detectTapGestures { openMenuId = null } },
                                contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp),
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                items(state.messages, key = { it.id }, contentType = { if (it.isUser) "user" else "assistant" }) { message ->
                                    MessageRow(
                                        message = message,
                                        displayed = if (message.isStreaming) viewModel.displayedText else null,
                                        showRetry = !state.isStreaming && message.id == state.messages.lastOrNull()?.id,
                                        onRetry = viewModel::retry,
                                        menuOpen = openMenuId == message.id,
                                        onToggleMenu = { openMenuId = if (openMenuId == message.id) null else message.id },
                                        onCloseMenu = { if (openMenuId == message.id) openMenuId = null }
                                    )
                                }
                            }

                            // Soft fade above the panel: text dissolves into the background, no hard edge.
                            Box(
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                scrimBase.copy(alpha = 0f),
                                                scrimBase.copy(alpha = 0.85f),
                                                scrimBase.copy(alpha = 0.98f)
                                            )
                                        )
                                    )
                            )

                            SnackbarHost(
                                hostState = snackbarHostState,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 8.dp)
                            )
                        }

                        Column(
                            Modifier
                                .fillMaxWidth()
                                .background(scrimBase.copy(alpha = 0.96f))
                                .navigationBarsPadding()
                                .imePadding()
                                .padding(bottom = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 4.dp)
                            ) {
                                Box {
                                    ModelChip(
                                        modelName = if (agent != null) "Agent" else picker.selectedModel,
                                        expanded = showModels,
                                        onClick = {
                                            tap()
                                            if (agent != null) {
                                                scope.launch {
                                                    snackbarHostState.showSnackbar("Агент активен. Сменить можно в меню вверху справа.")
                                                }
                                            } else {
                                                showModels = true
                                                viewModel.ensureModels()
                                            }
                                        }
                                    )
                                    if (showModels) {
                                        ModelPickerPopup(
                                            providerName = picker.providerName,
                                            selectedModel = picker.selectedModel,
                                            models = picker.models,
                                            isLoading = picker.isLoadingModels,
                                            error = picker.modelsError,
                                            onSelect = { model -> viewModel.selectModel(picker.providerId, model) },
                                            onRefresh = viewModel::refreshModels,
                                            onDismiss = { showModels = false }
                                        )
                                    }
                                }
                            }
                            ChatInputBar(
                                text = state.inputText,
                                isStreaming = state.isStreaming,
                                onTextChange = viewModel::onInputChange,
                                onSend = {
                                    tap()
                                    openMenuId = null
                                    viewModel.sendMessage()
                                },
                                onStop = {
                                    tap()
                                    viewModel.stopStreaming()
                                }
                            )
                        }
                    }
                }

                // While the drawer is open, a tap or a leftward drag on the chat closes it.
                if (drawerOpen) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTapGestures { drawerOpen = false }
                            }
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures { _, dragAmount ->
                                    if (dragAmount < -6f) drawerOpen = false
                                }
                            }
                    )
                }
            }
        }
    }
}

/** Left drawer: history with search, date groups, active highlight, delete and "new chat". */
@Composable
private fun HistoryDrawer(
    chats: List<Chat>,
    currentChatId: String?,
    onSelect: (Chat) -> Unit,
    onDelete: (Chat) -> Unit,
    onNewChat: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassContent.current
    val base = backdropBase()
    var query by rememberSaveable { mutableStateOf("") }
    val groups = remember(chats, query) { groupChats(chats, query) }

    Column(
        modifier
            .background(base.copy(alpha = 0.98f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "ИСТОРИЯ",
                fontFamily = HackedFontFamily,
                fontSize = 18.sp,
                color = glass,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            Row(
                Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(glass.copy(alpha = 0.10f))
                    .clickable(onClick = onOpenSettings)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Settings, contentDescription = null, tint = glass, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("НАСТРОЙКИ", fontFamily = HackedFontFamily, fontSize = 10.sp, color = glass, maxLines = 1)
            }
        }

        Spacer(Modifier.height(12.dp))

        TextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = { Text("Поиск по чатам...", color = glass.copy(alpha = 0.6f)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = glass.copy(alpha = 0.7f)) },
            shape = RoundedCornerShape(16.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = glass.copy(alpha = 0.08f),
                unfocusedContainerColor = glass.copy(alpha = 0.08f),
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                cursorColor = glass,
                focusedTextColor = glass,
                unfocusedTextColor = glass
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            if (groups.isEmpty()) {
                item(key = "empty") {
                    Text(
                        if (query.isBlank()) "Пока нет сохранённых чатов." else "Ничего не найдено.",
                        color = glass.copy(alpha = 0.6f),
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            }
            groups.forEach { (label, list) ->
                item(key = "group-$label") {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium,
                        color = glass.copy(alpha = 0.6f),
                        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
                    )
                }
                items(list, key = { it.id }) { chat ->
                    ChatRow(
                        chat = chat,
                        active = chat.id == currentChatId,
                        onClick = { onSelect(chat) },
                        onDelete = { onDelete(chat) }
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        NewChatButton(onClick = onNewChat, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        Text(
            "AI Room",
            fontFamily = HackedFontFamily,
            fontSize = 11.sp,
            color = glass.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ChatRow(chat: Chat, active: Boolean, onClick: () -> Unit, onDelete: () -> Unit) {
    val glass = LocalGlassContent.current
    val activeBrush: Brush = Brush.horizontalGradient(
        listOf(Color(0x448B5CF6), Color(0x2206B6D4))
    )
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) activeBrush else SolidColor(Color.Transparent))
            .clickable(onClick = onClick)
            .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            chat.title,
            color = glass,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
            Icon(
                Icons.Filled.Delete,
                contentDescription = "Удалить",
                tint = glass.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun NewChatButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF8B5CF6), Color(0xFF38BDF8))))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            "+ НОВЫЙ ЧАТ",
            fontFamily = HackedFontFamily,
            fontSize = 14.sp,
            color = Color.White
        )
    }
}

/** Filters by title and groups by updatedAt: Сегодня / Вчера / 7 дней / Ранее. Pure function. */
private fun groupChats(chats: List<Chat>, query: String): List<Pair<String, List<Chat>>> {
    val q = query.trim()
    val filtered = if (q.isEmpty()) chats else chats.filter { it.title.contains(q, ignoreCase = true) }
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val todayStart = cal.timeInMillis
    val dayMs = 24L * 60L * 60L * 1000L
    val yesterdayStart = todayStart - dayMs
    val weekStart = todayStart - 7L * dayMs
    val buckets = linkedMapOf(
        "Сегодня" to mutableListOf<Chat>(),
        "Вчера" to mutableListOf<Chat>(),
        "7 дней" to mutableListOf<Chat>(),
        "Ранее" to mutableListOf<Chat>()
    )
    for (chat in filtered.sortedByDescending { it.updatedAt }) {
        val key = when {
            chat.updatedAt >= todayStart -> "Сегодня"
            chat.updatedAt >= yesterdayStart -> "Вчера"
            chat.updatedAt >= weekStart -> "7 дней"
            else -> "Ранее"
        }
        buckets.getValue(key).add(chat)
    }
    return buckets.filterValues { it.isNotEmpty() }.map { it.key to it.value.toList() }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    val glassContent = LocalGlassContent.current
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Начните диалог",
            style = MaterialTheme.typography.titleLarge,
            fontFamily = HackedFontFamily,
            color = glassContent
        )
        Spacer(Modifier.size(8.dp))
        Text(
            "Выберите модель над полем ввода. Сообщения появляются по мере генерации.",
            style = MaterialTheme.typography.bodyMedium,
            color = glassContent.copy(alpha = 0.7f),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ChatInputBar(
    text: String,
    isStreaming: Boolean,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit
) {
    val glassContent = LocalGlassContent.current
    // Breathing caret: alpha 1.0 <-> 0.12 over 1.3 s. Only this input bar redraws.
    val cursorAlpha by rememberInfiniteTransition(label = "caret").animateFloat(
        initialValue = 1f,
        targetValue = 0.12f,
        animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "caretAlpha"
    )
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val interaction = remember { MutableInteractionSource() }
            val focused by interaction.collectIsFocusedAsState()
            val fieldShape = RoundedCornerShape(20.dp)
            TextField(
                value = text,
                onValueChange = onTextChange,
                modifier = Modifier
                    .weight(1f)
                    .border(
                        1.dp,
                        if (focused) Brush.linearGradient(listOf(Color(0xFFA78BFA), Color(0xFF38BDF8)))
                        else SolidColor(Color.Transparent),
                        fieldShape
                    ),
                interactionSource = interaction,
                textStyle = chatBodyStyle(),
                placeholder = { Text("Сообщение ИИ…", color = glassContent.copy(alpha = 0.6f)) },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = glassContent.copy(alpha = cursorAlpha),
                    focusedTextColor = glassContent,
                    unfocusedTextColor = glassContent
                ),
                maxLines = 6
            )

            Spacer(Modifier.width(4.dp))

            IconButton(
                onClick = if (isStreaming) onStop else onSend,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFF8B5CF6), Color(0xFF38BDF8))))
            ) {
                Icon(
                    imageVector = if (isStreaming) Icons.Filled.Stop else Icons.AutoMirrored.Filled.Send,
                    contentDescription = if (isStreaming) "Стоп" else "Отправить",
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

/**
 * One message row. Kept as its own LazyItemScope function, so AnimatedVisibility resolves to the
 * animation API and not to a ColumnScope overload from the enclosing Column.
 */
@Composable
private fun LazyItemScope.MessageRow(
    message: UiMessage,
    displayed: State<String>?,
    showRetry: Boolean,
    onRetry: () -> Unit,
    menuOpen: Boolean,
    onToggleMenu: () -> Unit,
    onCloseMenu: () -> Unit
) {
    Box(if (message.isStreaming) Modifier else Modifier.animateItem()) {
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(animationSpec = tween(250)) +
                slideInVertically(initialOffsetY = { it / 3 }),
            exit = fadeOut()
        ) {
            MessageBubble(
                message = message,
                displayed = displayed,
                showRetry = showRetry,
                onRetry = onRetry,
                menuOpen = menuOpen,
                onToggleMenu = onToggleMenu,
                onCloseMenu = onCloseMenu
            )
        }
    }
}
