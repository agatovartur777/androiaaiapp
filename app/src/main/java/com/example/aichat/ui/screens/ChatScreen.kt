package com.example.aichat.ui.screens

import android.os.SystemClock
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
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
import com.example.aichat.ui.components.glassEdgeBrush
import com.example.aichat.ui.components.denseGlassFill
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
import com.example.aichat.ui.components.AppHaptics
import com.example.aichat.ui.components.ModelPickerPopup
import com.example.aichat.ui.components.PickerRow
import com.example.aichat.ui.components.ProviderPickerPopup
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.runtime.State
import com.example.aichat.ui.model.UiMessage
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.sample
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import com.example.aichat.ui.components.AvatarCircle
import androidx.compose.runtime.derivedStateOf
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.layout.onSizeChanged
import com.example.aichat.ui.components.springClickable
import androidx.compose.ui.platform.LocalDensity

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
    val appHaptics = remember(context) { AppHaptics(context) }
    val glassContent = glassContentForTheme()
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
        if (tapHapticsOn) appHaptics.tap()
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
            // Reversed list: index 0 is the newest message, drawn at the bottom.
            listState.scrollToItem(0)
        }
    }

    // Auto-scroll while typing: the list is reversed (newest at the bottom anchor), so a growing
    // reply keeps its end in view by itself. The setting is still respected: when it is off,
    // nothing follows the text, the user keeps the scroll position.

    // Light haptic tick while the answer is typed out. Stops when streaming ends or the screen leaves.
    LaunchedEffect(streaming, typeHapticsOn) {
        if (!streaming || !typeHapticsOn) return@LaunchedEffect
        snapshotFlow { viewModel.displayedText.value.length }
            .distinctUntilChanged()
            .sample(50L)
            .collect { appHaptics.typeTick() }
    }

    // Layers for the real blur: the list is recorded once per draw, then re-drawn blurred in the edge bands.
    val listLayer = rememberGraphicsLayer()
    val topBlurLayer = rememberGraphicsLayer()
    val bottomBlurLayer = rememberGraphicsLayer()
    val chatLayer = rememberGraphicsLayer()
    val drawerBlurLayer = rememberGraphicsLayer()
    val topBlurThrottle = remember { BlurThrottle() }
    val bottomBlurThrottle = remember { BlurThrottle() }
    var chatSize by remember { mutableStateOf(IntSize.Zero) }

    LiquidGlassBackground {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val drawerWidth = minOf(maxWidth * 0.85f, 320.dp)
            // The drawer slides in over its full width (slide).
            val slide by animateDpAsState(
                targetValue = if (drawerOpen) drawerWidth else 0.dp,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                label = "drawerSlide"
            )
            // The chat only shifts a light 64dp to the right (parallax), it never leaves the screen.
            val chatShift by animateDpAsState(
                targetValue = if (drawerOpen) 48.dp else 0.dp,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                label = "chatShift"
            )

            Box(
                Modifier
                    .fillMaxSize()
                    .onSizeChanged { chatSize = it }
                    .drawWithContent {
                        // Whole chat snapshot: the blurred backdrop of the drawer.
                        chatLayer.record(IntSize(size.width.roundToInt(), size.height.roundToInt())) {
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(chatLayer)
                    }
            ) {
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
                      val headerPlate = backdropBase().copy(alpha = if (LocalGlassDark.current) 0.22f else 0.18f)
                      Box(Modifier.background(headerPlate)) {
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
                                        avatarPath = if (agent == null) providers.firstOrNull { it.isActive }?.avatarPath else agent?.avatarPath,
                                        expanded = showProviders,
                                        onClick = {
                                            tap()
                                            showProviders = true
                                        }
                                    )
                                    if (showProviders) ProviderPickerPopup(
                                        providers = providers.map {
                                            PickerRow(id = it.id, label = it.name, selected = it.isActive && agent == null, avatarPath = it.avatarPath)
                                        },
                                        agents = agentList.map {
                                            PickerRow(id = it.id, label = it.name, selected = agent?.id == it.id, avatarPath = it.avatarPath)
                                        },
                                        onSelectProvider = { id ->
                                            viewModel.activateProvider(id)
                                            showProviders = false
                                        },
                                        onSelectAgent = { id ->
                                            viewModel.activateAgent(id)
                                            showProviders = false
                                        },
                                        onDismiss = { showProviders = false }
                                    )
                                }
                            }
                        )
                      }
                    }
                ) { padding ->
                    // Height of the input panel (set by the panel Column below), so the fade sits right above it.
                    var panelHeightPx by remember { mutableStateOf(0) }
                    // Top fade: shown only when older messages can still scroll up (reverseLayout: "up" = forward).
                    val canScrollUp by remember { derivedStateOf { listState.canScrollForward } }
                    val topFadeAlpha by animateFloatAsState(
                        targetValue = if (canScrollUp) 1f else 0f,
                        animationSpec = tween(250),
                        label = "topFade"
                    )
                    val maskBase = backdropBase()
                    // Bottom edge: shown only while older content can slide under the input plate.
                    // With reverseLayout, "scrolled up" means canScrollBackward (newer content is below).
                    val canScrollDown by remember { derivedStateOf { listState.canScrollBackward } }
                    val bottomFadeAlpha by animateFloatAsState(
                        targetValue = if (canScrollDown) 1f else 0f,
                        animationSpec = tween(250),
                        label = "bottomFade"
                    )
                    val panelDp = with(LocalDensity.current) { panelHeightPx.toDp() }
                    // Rest position of the list: above the input panel and the 40 dp mask zone.
                    val listBottomPad = if (panelHeightPx > 0) panelDp + 16.dp else 120.dp
                    // Layout: the message list fills the area; the input panel overlays its bottom edge.
                    // The panel is transparent: only the chip and the input plate draw (with shadows).
                    Box(
                        Modifier
                            .padding(padding)
                            .fillMaxSize()
                    ) {
                        Box(Modifier.fillMaxSize()) {
                            if (state.messages.isEmpty()) {
                                EmptyState(Modifier.align(Alignment.Center).padding(bottom = panelDp))
                            }

                            val listItems = remember(state.messages) { state.messages.asReversed() }
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .clipToBounds()
                                    .drawWithContent {
                                        listLayer.record(IntSize(size.width.roundToInt(), size.height.roundToInt())) {
                                            this@drawWithContent.drawContent()
                                        }
                                        drawLayer(listLayer)
                                    }
                            ) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .offset { IntOffset(chatShift.roundToPx(), 0) }
                                    .padding(horizontal = 12.dp)
                                    .pointerInput(Unit) { detectTapGestures { openMenuId = null } },
                                // reverseLayout: short lists sit at the bottom (above the input), long ones scroll up.
                                reverseLayout = true,
                                contentPadding = PaddingValues(top = 12.dp, bottom = listBottomPad)
                            ) {
                                items(listItems, key = { it.id }, contentType = { if (it.isUser) "user" else "assistant" }) { message ->
                                    MessageRow(
                                        message = message,
                                        displayed = if (message.isStreaming) viewModel.displayedText else null,
                                        showRetry = !state.isStreaming && message.id == state.messages.lastOrNull()?.id,
                                        onRetry = viewModel::retry,
                                        showContinue = !state.isStreaming && message.stopped && message.id == state.messages.lastOrNull()?.id,
                                        onContinue = viewModel::continueReply,
                                        menuOpen = openMenuId == message.id,
                                        onToggleMenu = { openMenuId = if (openMenuId == message.id) null else message.id },
                                        onCloseMenu = { if (openMenuId == message.id) openMenuId = null }
                                    )
                                }
                            }

                            }

                            // Real blur bands (RenderEffect BlurEffect 18 dp, API 31+). Below API 31 the effect is
                            // ignored and only the tints further down remain. Re-recorded at most every 100 ms.
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { alpha = topFadeAlpha }
                                    .drawWithContent {
                                        if (topFadeAlpha > 0f) {
                                            topBlurLayer.renderEffect = BlurEffect(radiusX = BLUR_PX, radiusY = BLUR_PX)
                                            if (topBlurThrottle.due(SystemClock.uptimeMillis())) {
                                                topBlurLayer.record(IntSize(size.width.roundToInt(), size.height.roundToInt())) {
                                                    drawLayer(listLayer)
                                                }
                                            }
                                            clipRect(0f, 0f, size.width, 48.dp.toPx()) { drawLayer(topBlurLayer) }
                                        }
                                    }
                            )
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { alpha = bottomFadeAlpha }
                                    .drawWithContent {
                                        if (bottomFadeAlpha > 0f) {
                                            bottomBlurLayer.renderEffect = BlurEffect(radiusX = BLUR_PX, radiusY = BLUR_PX)
                                            if (bottomBlurThrottle.due(SystemClock.uptimeMillis())) {
                                                bottomBlurLayer.record(IntSize(size.width.roundToInt(), size.height.roundToInt())) {
                                                    drawLayer(listLayer)
                                                }
                                            }
                                            val top = size.height - (panelDp + 56.dp).toPx()
                                            clipRect(0f, top, size.width, size.height) { drawLayer(bottomBlurLayer) }
                                        }
                                    }
                            )

                            // Top edge under the header: 48 dp, 4 eased stops, text dissolves upward.
                            // Hidden for short or empty chats (alpha follows canScrollForward).
                            Box(
                                Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .graphicsLayer { alpha = topFadeAlpha }
                                    .background(
                                        Brush.verticalGradient(
                                            colorStops = arrayOf(
                                                0f to maskBase.copy(alpha = 0.85f),
                                                0.35f to maskBase.copy(alpha = 0.5f),
                                                0.7f to maskBase.copy(alpha = 0.18f),
                                                1f to maskBase.copy(alpha = 0f)
                                            )
                                        )
                                    )
                            )

                            // Bottom edge: dissolves the text that runs under the input plate.
                            // Drawn BEFORE the input panel, so the plate itself (density, shape, dim) is untouched.
                            Box(
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(panelDp + 56.dp)
                                    .graphicsLayer { alpha = bottomFadeAlpha }
                                    .background(
                                        Brush.verticalGradient(
                                            colorStops = arrayOf(
                                                0f to maskBase.copy(alpha = 0f),
                                                0.4f to maskBase.copy(alpha = 0.35f),
                                                0.72f to maskBase.copy(alpha = 0.7f),
                                                1f to maskBase.copy(alpha = 0.9f)
                                            )
                                        )
                                    )
                            )

                            SnackbarHost(
                                hostState = snackbarHostState,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = panelDp + 8.dp)
                            )
                        }

                        Column(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .onSizeChanged { panelHeightPx = it.height }
                                .navigationBarsPadding()
                                .imePadding()
                                .padding(bottom = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 4.dp)
                            ) {
                                Box {
                                    ModelChip(
                                        dense = true,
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

                // Dim layer over the chat: neutral theme scrim (no accent), alpha follows the slide.
                // Dark 0.40, light 0.20. Taps/drags are handled only while the drawer is open.
                val openFraction = (slide / drawerWidth).coerceIn(0f, 1f)
                val dimAlpha = if (LocalGlassDark.current) 0.40f else 0.20f
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = dimAlpha * openFraction))
                        .then(
                            if (drawerOpen) Modifier
                                .pointerInput(Unit) {
                                    detectTapGestures { drawerOpen = false }
                                }
                                .pointerInput(Unit) {
                                    detectHorizontalDragGestures { _, dragAmount ->
                                        if (dragAmount < -6f) drawerOpen = false
                                    }
                                }
                            else Modifier
                        )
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
                backdrop = chatLayer,
                backdropBlur = drawerBlurLayer,
                backdropSize = chatSize,
                dragOffset = slide - drawerWidth,
                modifier = Modifier
                    .width(drawerWidth)
                    .fillMaxHeight()
                    .offset { IntOffset((slide - drawerWidth).roundToPx(), 0) }
            )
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
    backdrop: GraphicsLayer,
    backdropBlur: GraphicsLayer,
    backdropSize: IntSize,
    dragOffset: Dp,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassContent.current
    val dark = LocalGlassDark.current
    var query by rememberSaveable { mutableStateOf("") }
    val groups = remember(chats, query) { groupChats(chats, query) }
    // Flush to the left screen edge (0 dp), full height. Only the right corners are rounded (28 dp).
    val drawerShape = RoundedCornerShape(topStart = 0.dp, topEnd = 28.dp, bottomEnd = 28.dp, bottomStart = 0.dp)
    val fill = if (dark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.55f)
    val highlight = Brush.verticalGradient(listOf(Color.White.copy(alpha = if (dark) 0.14f else 0.5f), Color.Transparent))
    Box(
        modifier
            .clip(drawerShape)
            .drawWithContent {
                // Frosted backdrop: the blurred chat behind the drawer (API 31+). Skipped while fully closed.
                val offsetPx = dragOffset.toPx()
                if (offsetPx > -size.width + 0.5f) {
                    backdropBlur.renderEffect = BlurEffect(radiusX = 24f, radiusY = 24f)
                    backdropBlur.record(backdropSize) { drawLayer(backdrop) }
                    withTransform({ translate(left = -offsetPx) }) { drawLayer(backdropBlur) }
                }
                drawRect(fill)
                drawRect(highlight)
                drawContent()
            }
            .border(1.dp, glassEdgeBrush(dark), drawerShape)
    ) {
    Column(
        Modifier
            .fillMaxSize()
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

        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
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
                itemsIndexed(list, key = { _, chat -> chat.id }) { index, chat ->
                    Column(Modifier.animateItem()) {
                        if (index > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                thickness = 1.dp,
                                color = glass.copy(alpha = 0.10f)
                            )
                        }
                        ChatRow(
                            chat = chat,
                            active = chat.id == currentChatId,
                            onClick = { onSelect(chat) },
                            onDelete = { onDelete(chat) }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            NewChatButton(onClick = onNewChat)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "AI Room",
            fontFamily = HackedFontFamily,
            fontSize = 11.sp,
            color = glass.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
            textAlign = TextAlign.Center
        )
    }
    }
}

@Composable
private fun ChatRow(chat: Chat, active: Boolean, onClick: () -> Unit, onDelete: () -> Unit) {
    val glass = LocalGlassContent.current
    val activeBrush: Brush = Brush.horizontalGradient(
        listOf(Color(0x4414B8A6), Color(0x223B82F6))
    )
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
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
        IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
            Icon(
                Icons.Filled.Delete,
                contentDescription = "Удалить",
                tint = glass.copy(alpha = 0.5f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/** Round «+» button, 56 dp, accent gradient. Spring press feedback and tap haptics via springClickable. */
@Composable
private fun NewChatButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(0xFF14B8A6), Color(0xFF2563EB))))
            .springClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Filled.Add,
            contentDescription = "Новый чат",
            tint = Color.White,
            modifier = Modifier.size(26.dp)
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
            .padding(horizontal = 12.dp, vertical = 4.dp),
        shape = RoundedCornerShape(50),
        fill = denseGlassFill(LocalGlassDark.current)
    ) {
        Row(
            // Field is 56dp tall (Material3 min), button 44dp centred: top/bottom gap 2+6=8dp, right gap 8dp.
            modifier = Modifier.padding(start = 18.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val interaction = remember { MutableInteractionSource() }
            TextField(
                value = text,
                onValueChange = onTextChange,
                modifier = Modifier
                    .weight(1f),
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
                    .background(Brush.linearGradient(listOf(Color(0xFF14B8A6), Color(0xFF2563EB))))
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
    showContinue: Boolean = false,
    onContinue: () -> Unit = {},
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
                showContinue = showContinue,
                onContinue = onContinue,
                menuOpen = menuOpen,
                onToggleMenu = onToggleMenu,
                onCloseMenu = onCloseMenu
            )
        }
    }
}

private const val BLUR_PX = 18f

/** Lets a blur layer be re-recorded at most once per [intervalMs]; in between the last recording is drawn. */
private class BlurThrottle(private val intervalMs: Long = 100L) {
    private var lastMs = 0L
    fun due(nowMs: Long): Boolean {
        if (lastMs != 0L && nowMs - lastMs < intervalMs) return false
        lastMs = nowMs
        return true
    }
}

