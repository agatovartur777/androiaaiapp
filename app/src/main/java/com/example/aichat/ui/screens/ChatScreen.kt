package com.example.aichat.ui.screens

import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.draw.drawWithContent
import android.os.SystemClock
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import android.os.Build
import android.view.RoundedCorner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clipToBounds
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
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
import com.example.aichat.ui.components.drawLiquidBackdrop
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.geometry.Size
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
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
import androidx.compose.ui.layout.positionInRoot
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

    // Layers: the list and the whole chat are recorded; blurred copies are drawn ONLY under the header bar and
    // under the drawer panel (API 31+). Nothing else is blurred.
    val listLayer = rememberGraphicsLayer()
    val headerBlurLayer = rememberGraphicsLayer()
    val headerBlurThrottle = remember { BlurThrottle(60L) }
    val listBlurThrottle = remember { BlurThrottle(60L) }
    val headerBlurEffect = remember { BlurEffect(radiusX = BLUR_PX, radiusY = BLUR_PX) }
    val blurPathOn = HEADER_BLUR_ON && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val glassDark = LocalGlassDark.current
    val headerExtendDp = HEADER_BLUR_EXTEND_DP.dp
    // Size of the message area (the whole screen minus the bottom inset): the backdrop is painted into it.
    var listAreaPx by remember { mutableStateOf(IntSize.Zero) }
    // Input capsule blur: its own layer, its own 60 ms throttle; it copies the list (with the backdrop)
    // only under the capsule, plus a margin, and is drawn clipped to the capsule shape, BEFORE the plate.
    val inputBlurLayer = rememberGraphicsLayer()
    val inputBlurThrottle = remember { BlurThrottle(60L) }
    val inputBlurEffect = remember { BlurEffect(radiusX = INPUT_BLUR_PX, radiusY = INPUT_BLUR_PX) }
    var capsuleOriginRoot by remember { mutableStateOf(Offset.Zero) }
    var listOriginRoot by remember { mutableStateOf(Offset.Zero) }
    val inputBlurModifier = Modifier
        .onGloballyPositioned { capsuleOriginRoot = it.positionInRoot() }
        .drawBehind {
            if (INPUT_BLUR_ON && blurPathOn) {
                try {
                    if (inputBlurLayer.renderEffect !== inputBlurEffect) {
                        inputBlurLayer.renderEffect = inputBlurEffect
                    }
                    val m = INPUT_BLUR_MARGIN_PX
                    val w = size.width.roundToInt()
                    val h = size.height.roundToInt()
                    if (inputBlurThrottle.due(SystemClock.uptimeMillis())) {
                        val area = listAreaPx
                        val ox = capsuleOriginRoot.x - listOriginRoot.x - m
                        val oy = capsuleOriginRoot.y - listOriginRoot.y - m
                        inputBlurLayer.record(IntSize(w + 2 * m, h + 2 * m)) {
                            withTransform({ translate(left = -ox, top = -oy) }) {
                                drawLiquidBackdrop(Size(area.width.toFloat(), area.height.toFloat()), glassDark)
                                drawLayer(listLayer)
                            }
                        }
                    }
                    val path = Path().apply {
                        addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(size.height / 2f)))
                    }
                    clipPath(path) {
                        withTransform({ translate(left = -m.toFloat(), top = -m.toFloat()) }) {
                            drawLayer(inputBlurLayer)
                        }
                    }
                } catch (e: Exception) {
                    // Fallback: the plate alone (its alpha is raised in ChatInputBar when the blur is off).
                }
            }
        }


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

            Box(Modifier.fillMaxSize()) {
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                ) { padding ->
                    // Height of the input panel (set by the panel Column below), so the fade sits right above it.
                    var panelHeightPx by remember { mutableStateOf(0) }
                    val maskBase = backdropBase()
                    val panelDp = with(LocalDensity.current) { panelHeightPx.toDp() }
                    // Height of the header bar (measured), so the list starts under it at rest.
                    var headerHeightPx by remember { mutableStateOf(0) }
                    val headerDp = with(LocalDensity.current) { headerHeightPx.toDp() }
                    // Rest position of the list: above the input panel and the 40 dp mask zone.
                    val listBottomPad = if (panelHeightPx > 0) panelDp + 16.dp else 120.dp
                    // Layout: the message list fills the area; the input panel overlays its bottom edge.
                    // The panel is transparent: only the chip and the input plate draw (with shadows).
                    Box(
                        Modifier
                            .padding(bottom = padding.calculateBottomPadding())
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
                                    .onSizeChanged { listAreaPx = it }
                                    .onGloballyPositioned { listOriginRoot = it.positionInRoot() }
                                    .clipToBounds()
                                    .drawWithContent {
                                        // The list is copied into its layer at most every 60 ms, and only when the header blur needs it.
                                        if (blurPathOn && listBlurThrottle.due(SystemClock.uptimeMillis())) {
                                            listLayer.record(IntSize(size.width.roundToInt(), size.height.roundToInt())) {
                                                this@drawWithContent.drawContent()
                                            }
                                            drawLayer(listLayer)
                                        } else {
                                            drawContent()
                                        }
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
                                contentPadding = PaddingValues(top = headerDp + 12.dp, bottom = listBottomPad)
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

                            // Header: the list runs under this translucent bar. Blur (API 31+) is a copy of the
                            // list clipped to the header's own area and drawn UNDER the bar; the bar content is drawn last, sharp.
                            val headerPlate = backdropBase().copy(alpha = if (LocalGlassDark.current) 0.22f else 0.18f)
                            Box(
                                Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    // Full height of the blur zone (bar + headerExtendDp); the list starts below all of it.
                                    .onSizeChanged { headerHeightPx = it.height }
                                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                    .drawWithContent {
                                        val w = size.width.roundToInt()
                                        val h = size.height.roundToInt()
                                        val fadePx = minOf(HEADER_FADE_DP.dp.toPx(), size.height * 0.6f)
                                        if (blurPathOn) {
                                            try {
                                                if (headerBlurLayer.renderEffect !== headerBlurEffect) {
                                                    headerBlurLayer.renderEffect = headerBlurEffect
                                                }
                                                if (headerBlurThrottle.due(SystemClock.uptimeMillis())) {
                                                    // Recorded taller than the bar: the blur gets real pixels at the bottom edge, so it is not weaker there.
                                                    val area = listAreaPx
                                                    headerBlurLayer.record(IntSize(w, h + BLUR_EXTRA_PX)) {
                                                        // Backdrop first: the blurred copy is opaque everywhere, so sharp text
                                                        // under the header (user AND assistant replies) cannot show through it.
                                                        if (area.width > 0) {
                                                            drawLiquidBackdrop(Size(area.width.toFloat(), area.height.toFloat()), glassDark)
                                                        }
                                                        drawLayer(listLayer)
                                                    }
                                                }
                                                clipRect(0f, 0f, size.width, size.height) { drawLayer(headerBlurLayer) }
                                            } catch (e: Exception) {
                                                // Fallback: the translucent plate only.
                                            }
                                        }
                                        drawRect(headerPlate)
                                        // Soft edge: blur and plate fade to nothing over the bottom fadePx (the mask applies to what is drawn above only).
                                        drawRect(
                                            brush = Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.Black,
                                                    Color.Black.copy(alpha = 0.6f),
                                                    Color.Black.copy(alpha = 0.25f),
                                                    Color.Transparent
                                                ),
                                                startY = size.height - fadePx,
                                                endY = size.height
                                            ),
                                            blendMode = BlendMode.DstIn
                                        )
                                        // Bar content is drawn last, after the mask: sharp.
                                        drawContent()
                                    }
                                    // Last in the chain: the modifiers above (blur, plate, mask) cover this strip too.
                                    .padding(bottom = headerExtendDp)
                            ) {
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
                                },
                                blurModifier = inputBlurModifier
                            )
                        }
                    }
                }

                // Dim layer over the chat: neutral theme scrim (no accent), alpha follows the slide.
                // Dark 0.55, light 0.35. Taps/drags are handled only while the drawer is open.
                val openFraction = (slide / drawerWidth).coerceIn(0f, 1f)
                val dimAlpha = if (LocalGlassDark.current) 0.55f else 0.35f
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
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassContent.current
    val dark = LocalGlassDark.current
    var query by rememberSaveable { mutableStateOf("") }
    val groups = remember(chats, query) { groupChats(chats, query) }
    // Card: all four corners follow the screen corner radius. 10 dp inset from the left edge, 8 dp from top and
    // bottom, system bars outside the card, so the corners are never cut by the status or navigation bar.
    val corner = rememberScreenCornerRadius()
    val drawerShape = RoundedCornerShape(topStart = corner, topEnd = corner, bottomEnd = corner, bottomStart = corner)
    // Full height: the card starts under the status bar and ends above the navigation bar, with the same
    // 8 dp gap at the top and at the bottom. Its content is pushed clear of the system bars.
    val systemTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val systemBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Box(
        modifier
            .padding(start = 10.dp, top = 8.dp, bottom = 8.dp)
    ) {
    // Same glass component as the settings, API and agent cards (shadow, top highlight, edge brush, radius),
    // with a dense fill so the text under the panel does not show through.
    GlassSurface(
        modifier = Modifier.fillMaxSize(),
        shape = drawerShape,
        fill = denseGlassFill(dark)
    ) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = systemTop + 12.dp, bottom = systemBottom + 12.dp)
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
    onStop: () -> Unit,
    blurModifier: Modifier = Modifier
) {
    val glassContent = LocalGlassContent.current
    val blurOn = INPUT_BLUR_ON && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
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
            .then(blurModifier),
        shape = RoundedCornerShape(50),
        // With the blur behind it the plate is a little more transparent; without blur it stays dense.
        fill = denseGlassFill(LocalGlassDark.current).copy(alpha = if (blurOn) 0.75f else 0.92f)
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

private const val BLUR_PX = 16f
/** Height of the soft fade at the bottom edge of the header bar. */
private const val HEADER_FADE_DP = 40f
/** How much lower the blur zone reaches under the header bar (dp). The bar itself does not move. */
private const val HEADER_BLUR_EXTEND_DP = 32f
/** Extra rows recorded under the bar so the blur has real pixels at its bottom edge. */
private const val BLUR_EXTRA_PX = 48

/** Lets a blur layer be re-recorded at most once per [intervalMs]; in between the last recording is drawn. */
private class BlurThrottle(private val intervalMs: Long = 45L) {
    private var lastMs = 0L
    fun due(nowMs: Long): Boolean {
        if (lastMs != 0L && nowMs - lastMs < intervalMs) return false
        lastMs = nowMs
        return true
    }
}

/**
 * Corner radius of the physical screen (top-right), from the system on API 31+; 28 dp otherwise or when
 * the window insets are not attached yet. Clamped to 20–32 dp.
 */
@Composable
private fun rememberScreenCornerRadius(): Dp {
    val view = LocalView.current
    val density = LocalDensity.current.density
    return remember(view, density) {
        var dp = 28f
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val px = view.rootWindowInsets?.getRoundedCorner(RoundedCorner.POSITION_TOP_RIGHT)?.radius ?: 0
            if (px > 0) dp = px / density
        }
        dp.coerceIn(20f, 32f).dp
    }
}

private const val HEADER_BLUR_ON = true
/** Off-switch for the input capsule blur. Set false to keep only the header blur. */
private const val INPUT_BLUR_ON = true
private const val INPUT_BLUR_PX = 16f
/** Extra rows around the capsule copy so the blur has real pixels at its edges. */
private const val INPUT_BLUR_MARGIN_PX = 24

