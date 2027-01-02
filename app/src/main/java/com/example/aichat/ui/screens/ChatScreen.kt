package com.example.aichat.ui.screens

import android.os.Build
import android.os.SystemClock
import android.view.RoundedCorner
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.OverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.aichat.AiChatApplication
import com.example.aichat.data.model.Chat
import com.example.aichat.data.model.ChatSearchResult
import com.example.aichat.data.model.ChatSearchState
import com.example.aichat.data.model.displayTitle
import com.example.aichat.ui.ChatViewModel
import com.example.aichat.ui.components.AppHaptics
import com.example.aichat.ui.components.AvatarCircle
import com.example.aichat.ui.components.GlassSurface
import com.example.aichat.ui.components.LiquidGlassBackground
import com.example.aichat.ui.components.LocalGlassContent
import com.example.aichat.ui.components.LocalGlassDark
import com.example.aichat.ui.components.MessageBubble
import com.example.aichat.ui.components.ModelChip
import androidx.compose.ui.text.font.FontWeight
import com.example.aichat.ui.components.ModelPickerPopup
import com.example.aichat.ui.components.PickerRow
import com.example.aichat.ui.components.ProviderPickerPopup
import com.example.aichat.ui.components.backdropBase
import com.example.aichat.ui.components.chatBodyStyle
import com.example.aichat.ui.components.denseGlassFill
import com.example.aichat.ui.components.drawLiquidBackdrop
import com.example.aichat.ui.components.glassContentForTheme
import com.example.aichat.ui.components.springClickable
import com.example.aichat.ui.model.UiMessage
import com.example.aichat.ui.theme.HackedFontFamily
import java.util.Calendar
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.launch

/**
 * Shown instead of the model chip while no API profile exists. A tap opens the add-API editor (Settings).
 * Same glass look as the model chip; the size is compact.
 */
@Composable
private fun NoApiPlate(dense: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val dark = LocalGlassDark.current
    val text = LocalGlassContent.current
    val shape = RoundedCornerShape(50)
    val fill = if (dense) {
        denseGlassFill(dark)
    } else if (dark) {
        Color.White.copy(alpha = 0.12f)
    } else {
        Color.White.copy(alpha = 0.6f)
    }
    val edge = if (dark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.9f)
    Row(
        modifier = modifier
            .clip(shape)
            .background(fill)
            .border(1.dp, edge, shape)
            .springClickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = if (dense) 6.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Add, contentDescription = null, tint = text, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            "Добавить API",
            color = text,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    onOpenSettings: () -> Unit,
    onAddApi: () -> Unit = {},
    viewModel: ChatViewModel = viewModel()
) {
    val state by viewModel.state
    val chats by viewModel.chats.collectAsStateWithLifecycle()
    val chatSearch by viewModel.chatSearch.collectAsStateWithLifecycle()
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

    // Stable callbacks (remember): children get the same lambda instances across recompositions.
    val tapNow by rememberUpdatedState(tapHapticsOn)
    val tap: () -> Unit = remember(appHaptics) { { if (tapNow) appHaptics.tap() } }
    val onMenuIdChange: (String?) -> Unit = remember { { id: String? -> openMenuId = id } }
    // The haptic tap is fired by the caller (ChatTopBar), as before.
    val onOpenDrawer: () -> Unit = remember { { drawerOpen = true } }
    val onSelectChat: (Chat) -> Unit = remember(viewModel, tap) {
        { chat: Chat ->
            tap()
            viewModel.loadChat(chat.id)
            drawerOpen = false
        }
    }
    val onDeleteChat: (Chat) -> Unit = remember(viewModel) {
        { chat: Chat -> viewModel.deleteChat(chat.id) }
    }
    val onNewChat: () -> Unit = remember(viewModel, tap) {
        {
            tap()
            viewModel.startNewChat()
            drawerOpen = false
        }
    }
    val onOpenSettingsFromDrawer: () -> Unit = remember(onOpenSettings) {
        {
            drawerOpen = false
            onOpenSettings()
        }
    }
    // Derived reads: ChatScreen recomposes only when the value itself changes, never on a streamed token.
    val chatError by remember(viewModel) { derivedStateOf { viewModel.state.value.error } }
    val isEmpty by remember(viewModel) { derivedStateOf { viewModel.state.value.messages.isEmpty() } }
    val currentChatId by remember(viewModel) { derivedStateOf { viewModel.state.value.chatId } }

    BackHandler(enabled = drawerOpen) { drawerOpen = false }


    LaunchedEffect(chatError) {
        chatError?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.dismissError()
        }
    }

    // Auto-scroll while typing: the list is reversed (newest at the bottom anchor), so a growing
    // reply keeps its end in view by itself. The setting is still respected: when it is off,
    // nothing follows the text, the user keeps the scroll position.

    // Typing haptics now run in MessageBubble, on the finished reply only (not while «Размышляет»).

    // ONE blur for the whole screen: the list is recorded into listLayer; blurLayer = backdrop + list, blurred once
    // by a single BlurEffect, re-recorded at most every 90 ms (event-driven, see the blur trigger below). The header bar and the input
    // capsule both draw this SAME layer, each clipped to its own shape. Replies, tables and code are under it too.
    val listLayer = rememberGraphicsLayer()
    val blurLayer = rememberGraphicsLayer()
    val blurEffect = remember { BlurEffect(radiusX = BLUR_PX, radiusY = BLUR_PX) }
    val blurGate = remember { BlurGate() }
    // 0 = no blur drawn, 1 = full blur. Animated (fade out during the drawer / shift animation, fade in after it
    // and at start once the layer exists): the blur never switches on or off in one frame.
    val blurFade = remember { Animatable(0f) }
    // False from the moment the drawer opens or closes until its spring has settled (the chat ribbon is back at 0).
    // The blur comes back only after that, so the blurred copy always lines up with the sharp list.
    var drawerSettled by remember { mutableStateOf(true) }
    // Revision of the blur: bumped by the event flow below (scroll / stream / content change, at most every 90 ms,
    // never while a drawer or chat-shift animation runs). Header, capsule and list redraw when it changes.
    var blurTick by remember { mutableStateOf(0) }
    // Last recorded revision and size (-1 = never). Read/written only in the list draw.
    val lastBlurState = remember { IntArray(3) { -1 } }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START || event == Lifecycle.Event.ON_RESUME) {
                // Force a re-record at the next list draw (bypasses the revision check) and redraw the blur users.
                lastBlurState[0] = -1
                blurTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val blurPathOn = HEADER_BLUR_ON && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val glassDark = LocalGlassDark.current
    val headerExtendDp = HEADER_BLUR_EXTEND_DP.dp
    var capsuleOriginRoot by remember { mutableStateOf(Offset.Zero) }
    var listOriginRoot by remember { mutableStateOf(Offset.Zero) }
    val inputBlurModifier = Modifier
        .onGloballyPositioned { capsuleOriginRoot = it.positionInRoot() }
        .drawBehind {
            @Suppress("UNUSED_VARIABLE") val tick = blurTick
            if (INPUT_BLUR_ON && blurPathOn && blurFade.value > 0f) {
                try {
                    // Same layer as the header: the capsule shows the blurred list at its own place, clipped to its shape.
                    val path = Path().apply {
                        addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(size.height / 2f)))
                    }
                    val ox = capsuleOriginRoot.x - listOriginRoot.x
                    val oy = capsuleOriginRoot.y - listOriginRoot.y
                    clipPath(path) {
                        withTransform({ translate(left = -ox, top = -oy) }) {
                            blurLayer.alpha = blurFade.value
                            drawLayer(blurLayer)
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
            // Read in the draw phase by the blur draws only (header, capsule), never in composition.
            blurGate.moving = {
                slide != (if (drawerOpen) drawerWidth else 0.dp) || chatShift != (if (drawerOpen) 48.dp else 0.dp)
            }

            // Drawer open / close: the blur layer is re-recorded AT ONCE (no 90 ms throttle) at the open and at the settle.
            // Opening: blur fades out at once. Closing: the blur comes back only after the spring has settled (~480 ms),
            // so it never sits over a list that is still moving. No settle wait at start (drawerSettled starts true).
            LaunchedEffect(Unit) {
                snapshotFlow { drawerOpen }.collectLatest { open ->
                    blurTick++
                    if (open) {
                        drawerSettled = false
                    } else if (!drawerSettled) {
                        delay(480L)
                        drawerSettled = true
                        blurTick++
                    }
                }
            }

            // Blur fade: on = a layer exists (first revision) and no drawer / shift animation runs.
            // collectLatest restarts the fade if the state flips mid-way, so there is no hard switch.
            LaunchedEffect(blurPathOn) {
                if (!blurPathOn) return@LaunchedEffect
                // Target state, not the animated position: a spring overshoot used to flip the blur on and off.
                snapshotFlow { !drawerOpen && drawerSettled }
                    .distinctUntilChanged()
                    .collectLatest { on ->
                        blurFade.animateTo(
                            targetValue = if (on) 1f else 0f,
                            animationSpec = tween(
                                durationMillis = if (on) 280 else 120,
                                easing = FastOutSlowInEasing
                            )
                        )
                    }
            }

            // Blur update trigger. Only events feed it: scroll position, message count, streamed text length.
            // Animations (drawer slide, chat shift) are excluded: the blur is simply not re-recorded during them,
            // and the last sample after they end triggers one update. sample(90) is the throttle.
            LaunchedEffect(blurPathOn) {
                if (!blurPathOn) return@LaunchedEffect
                snapshotFlow {
                    val animating = slide != (if (drawerOpen) drawerWidth else 0.dp) ||
                        chatShift != (if (drawerOpen) 48.dp else 0.dp)
                    listOf<Any>(
                        animating,
                        listState.firstVisibleItemIndex,
                        listState.firstVisibleItemScrollOffset,
                        state.messages.size,
                        viewModel.displayedText.value.length
                    )
                }
                    .distinctUntilChanged()
                    .sample(90L)
                    .collect { key ->
                        if (key[0] == false) blurTick++
                    }
            }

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
                            if (isEmpty) {
                                EmptyState(Modifier.align(Alignment.Center).padding(bottom = panelDp))
                            }

                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .onGloballyPositioned { listOriginRoot = it.positionInRoot() }
                                    .clipToBounds()
                                    .drawWithContent {
                                        // The list is copied into listLayer and, in the same step, the shared blurred copy is re-recorded.
                                        // Both only when the blur revision or the size changed. The header and the capsule read blurLayer in their own draw.
                                        val w = size.width.roundToInt()
                                        val h = size.height.roundToInt()
                                        if (blurPathOn && (lastBlurState[0] != blurTick || lastBlurState[1] != w || lastBlurState[2] != h)) {
                                            lastBlurState[0] = blurTick
                                            lastBlurState[1] = w
                                            lastBlurState[2] = h
                                            try {
                                                listLayer.record(IntSize(size.width.roundToInt(), size.height.roundToInt())) {
                                                    this@drawWithContent.drawContent()
                                                }
                                                if (blurLayer.renderEffect !== blurEffect) {
                                                    blurLayer.renderEffect = blurEffect
                                                }
                                                blurLayer.record(IntSize(size.width.roundToInt(), size.height.roundToInt())) {
                                                    // Backdrop first: the blurred copy is opaque everywhere, so sharp text cannot show through it.
                                                    drawLiquidBackdrop(size, glassDark)
                                                    drawLayer(listLayer)
                                                }
                                            } catch (e: Exception) {
                                                // Fallback: no blur this frame; the list is still drawn below.
                                            }
                                            drawLayer(listLayer)
                                        } else {
                                            drawContent()
                                        }
                                    }
                            ) {
                            ChatMessagesList(
                                viewModel = viewModel,
                                listState = listState,
                                appHaptics = appHaptics,
                                typeHapticsOn = typeHapticsOn,
                                openMenuId = openMenuId,
                                onOpenMenuIdChange = onMenuIdChange,
                                chatShift = { chatShift },
                                headerDp = headerDp,
                                listBottomPad = listBottomPad
                            )

                            }

                            // Header: the list runs under this translucent bar. Blur (API 31+) is a copy of the
                            // list clipped to the header's own area and drawn UNDER the bar; the bar content is drawn last, sharp.
                            // API 31+: no tinted plate at all (the blurred copy already carries the backdrop; the plate
                            // showed as a blue flash before the blur). API < 31 keeps the plate as the only fallback.
                            // API 31+ dark: no plate, only the blurred copy (unchanged).
                            // API 31+ dark: no plate, only the blurred copy (unchanged).
                            // API 31+ light: a LIGHT veil from the theme background (LightBase, light), alpha 0.6, over the
                            // blurred copy inside the header zone and under the mask. The blurred user bubbles (primary, dark teal)
                            // and the dark reply text otherwise leave a dark tint. Nothing dark is drawn in the light theme.
                            // Note: 0.6 is above the 0.15-0.25 header range, needed to cover the dark bubbles.
                            // API < 31 (no blur): the translucent fallback plate.
                            val headerPlate = if (blurPathOn) {
                                if (LocalGlassDark.current) Color.Transparent else MaterialTheme.colorScheme.background.copy(alpha = 0.6f)
                            } else {
                                backdropBase().copy(alpha = if (LocalGlassDark.current) 0.22f else 0.18f)
                            }
                            Box(
                                Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    // Full height of the blur zone (bar + headerExtendDp); the list starts below all of it.
                                    .onSizeChanged { headerHeightPx = it.height }
                                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                    .drawWithContent {
                                        val fadePx = minOf(HEADER_FADE_DP.dp.toPx(), size.height * 0.6f)
                                        if (blurPathOn && blurFade.value > 0f) {
                                            try {
                                                @Suppress("UNUSED_VARIABLE") val tick = blurTick
                                                clipRect(0f, 0f, size.width, size.height) {
                                                    blurLayer.alpha = blurFade.value
                                                    drawLayer(blurLayer)
                                                }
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
                        ChatTopBar(
                            viewModel = viewModel,
                            glassContent = glassContent,
                            showProviders = showProviders,
                            onShowProvidersChange = { showProviders = it },
                            tap = tap,
                            onOpenDrawer = onOpenDrawer,
                            onAddApi = onAddApi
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
                            ChatModelRow(
                                viewModel = viewModel,
                                showModels = showModels,
                                onShowModelsChange = { showModels = it },
                                tap = tap,
                                onAddApi = onAddApi,
                                onAgentHint = {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Агент активен. Сменить можно в меню вверху справа.")
                                    }
                                }
                            )
                            ChatInputSlot(
                                viewModel = viewModel,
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
                val scrimColor = MaterialTheme.colorScheme.scrim
                val dimAlpha = if (LocalGlassDark.current) 0.55f else 0.35f
                Box(
                    Modifier
                        .fillMaxSize()
                        // Read only in the draw phase: the slide animation does not recompose the chat screen.
                        .drawBehind {
                            val f = (slide / drawerWidth).coerceIn(0f, 1f)
                            if (f > 0f) drawRect(scrimColor.copy(alpha = dimAlpha * f))
                        }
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
                search = chatSearch,
                onQueryChange = viewModel::onChatSearchQueryChange,
                currentChatId = currentChatId,
                onSelect = onSelectChat,
                onDelete = onDeleteChat,
                onNewChat = onNewChat,
                onOpenSettings = onOpenSettingsFromDrawer,
                modifier = Modifier
                    .width(drawerWidth)
                    .fillMaxHeight()
                    .offset { IntOffset((slide - drawerWidth).roundToPx(), 0) }
            )
            }
        }
    }
}

/**
 * The message list. Only this composable reads the messages and the streaming flag, so a streamed token
 * recomposes the list (and the row that changes), not the whole chat screen.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatMessagesList(
    viewModel: ChatViewModel,
    listState: LazyListState,
    appHaptics: AppHaptics,
    typeHapticsOn: Boolean,
    openMenuId: String?,
    onOpenMenuIdChange: (String?) -> Unit,
    chatShift: () -> Dp,
    headerDp: Dp,
    listBottomPad: Dp
) {
    val messages by remember(viewModel) { derivedStateOf { viewModel.state.value.messages } }
    val streamingNow by remember(viewModel) { derivedStateOf { viewModel.state.value.isStreaming } }
    val lastId by remember(viewModel) { derivedStateOf { viewModel.state.value.messages.lastOrNull()?.id } }
    // Reversed list: index 0 is the newest message, drawn at the bottom.
    val listItems = remember(messages) { messages.asReversed() }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.scrollToItem(0)
        }
    }

    // Glow overscroll instead of the platform stretch (Android 11 and lower only; Android 12+ keeps stretch).
    // The colour follows the theme: primary changes with light / dark, so the config is rebuilt then.
    val glowColor = MaterialTheme.colorScheme.primary
    val overscrollConfig = remember(glowColor) { OverscrollConfiguration(glowColor = glowColor) }
    CompositionLocalProvider(LocalOverscrollConfiguration provides overscrollConfig) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(chatShift().roundToPx(), 0) }
                .padding(horizontal = 12.dp)
                .pointerInput(Unit) { detectTapGestures { onOpenMenuIdChange(null) } },
            // reverseLayout: short lists sit at the bottom (above the input), long ones scroll up.
            reverseLayout = true,
            contentPadding = PaddingValues(top = headerDp + 12.dp, bottom = listBottomPad)
        ) {
            items(listItems, key = { it.id }, contentType = { if (it.isUser) "user" else "assistant" }) { message ->
                MessageRow(
                    message = message,
                    displayed = if (message.isStreaming) viewModel.displayedText else null,
                    typeHaptics = typeHapticsOn,
                    onTypeTick = appHaptics::typeTick,
                    showRetry = !streamingNow && message.id == lastId,
                    onRetry = viewModel::retry,
                    showContinue = !streamingNow && message.stopped && message.id == lastId,
                    onContinue = viewModel::continueReply,
                    menuOpen = openMenuId == message.id,
                    onToggleMenu = { onOpenMenuIdChange(if (openMenuId == message.id) null else message.id) },
                    onCloseMenu = { if (openMenuId == message.id) onOpenMenuIdChange(null) }
                )
            }
        }
    }
}

/** Header bar: reads only the model, provider and agent state it shows. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatTopBar(
    viewModel: ChatViewModel,
    glassContent: Color,
    showProviders: Boolean,
    onShowProvidersChange: (Boolean) -> Unit,
    tap: () -> Unit,
    onOpenDrawer: () -> Unit,
    onAddApi: () -> Unit
) {
    val picker by viewModel.picker.collectAsStateWithLifecycle()
    val providers by viewModel.providers.collectAsStateWithLifecycle()
    val agentList by viewModel.agents.collectAsStateWithLifecycle()
    val agent by viewModel.activeAgent.collectAsStateWithLifecycle()
        TopAppBar(
            title = {
                Text(
                    "AI ROOM",
                    color = glassContent,
                    fontFamily = HackedFontFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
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
                    onOpenDrawer()
                }) {
                    Icon(Icons.Filled.Menu, contentDescription = "История")
                }
            },
            actions = {
                if (agent == null && providers.isEmpty()) {
                    NoApiPlate(dense = false, modifier = Modifier.padding(end = 12.dp)) {
                        tap()
                        onAddApi()
                    }
                } else Box(Modifier.padding(end = 12.dp)) {
                    ModelChip(
                        modelName = agent?.name ?: picker.providerName,
                        avatarPath = if (agent == null) providers.firstOrNull { it.isActive }?.avatarPath else agent?.avatarPath,
                        expanded = showProviders,
                        onClick = {
                            tap()
                            onShowProvidersChange(true)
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
                            onShowProvidersChange(false)
                        },
                        onSelectAgent = { id ->
                            viewModel.activateAgent(id)
                            onShowProvidersChange(false)
                        },
                        onDismiss = { onShowProvidersChange(false) }
                    )
                }
            }
        )
}

/** Bottom row above the input: the model chip (or the add-API plate) and the model picker. */
@Composable
private fun ChatModelRow(
    viewModel: ChatViewModel,
    showModels: Boolean,
    onShowModelsChange: (Boolean) -> Unit,
    tap: () -> Unit,
    onAddApi: () -> Unit,
    onAgentHint: () -> Unit
) {
    val picker by viewModel.picker.collectAsStateWithLifecycle()
    val providers by viewModel.providers.collectAsStateWithLifecycle()
    val agent by viewModel.activeAgent.collectAsStateWithLifecycle()
    Row(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 4.dp)
    ) {
        if (agent == null && providers.isEmpty()) {
            NoApiPlate(dense = true) {
                tap()
                onAddApi()
            }
        } else Box {
            ModelChip(
                dense = true,
                modelName = if (agent != null) "Agent" else picker.selectedModel,
                expanded = showModels,
                onClick = {
                    tap()
                    if (agent != null) {
                        onAgentHint()
                    } else {
                        onShowModelsChange(true)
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
                    onDismiss = { onShowModelsChange(false) }
                )
            }
        }
    }
}

/** Input bar wrapper: reads only the input text and the streaming flag. */
@Composable
private fun ChatInputSlot(
    viewModel: ChatViewModel,
    onSend: () -> Unit,
    onStop: () -> Unit,
    blurModifier: Modifier
) {
    val text by remember(viewModel) { derivedStateOf { viewModel.state.value.inputText } }
    val isStreaming by remember(viewModel) { derivedStateOf { viewModel.state.value.isStreaming } }
    ChatInputBar(
        text = text,
        isStreaming = isStreaming,
        onTextChange = viewModel::onInputChange,
        onSend = onSend,
        onStop = onStop,
        blurModifier = blurModifier
    )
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
    search: ChatSearchState,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassContent.current
    val dark = LocalGlassDark.current
    var query by rememberSaveable { mutableStateOf("") }
    // The saved text goes back to the ViewModel once after a restore, so the results match the field.
    LaunchedEffect(Unit) { onQueryChange(query) }
    val trimmedQuery = query.trim()
    val searching = trimmedQuery.isNotEmpty()
    // Empty query: the normal list (no snippets). Otherwise the results of the ViewModel search, grouped by date.
    val groups = remember(chats, search, searching) {
        if (searching) groupResultsByDate(search.results.orEmpty())
        else groupResultsByDate(chats.map { ChatSearchResult(it, null, false) })
    }
    // The card is on the screen's LEFT. All four corners get the SAME radius (symmetric): the screen's own corner
    // radius, the larger of its top-left and bottom-left values (clamped to 20–32 dp by the helper). The inset stays 4 dp.
    val inset = 4.dp
    val topLeftR = rememberScreenCornerRadius(RoundedCorner.POSITION_TOP_LEFT)
    val bottomLeftR = rememberScreenCornerRadius(RoundedCorner.POSITION_BOTTOM_LEFT)
    val corner = maxOf(topLeftR, bottomLeftR)
    val drawerShape = RoundedCornerShape(corner)
    // Full height: the card starts under the status bar and ends above the navigation bar, with the same
    // 8 dp gap at the top and at the bottom. Its content is pushed clear of the system bars.
    val systemTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val systemBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Box(
        modifier
            .padding(start = inset, top = inset, bottom = inset)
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
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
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

        // Search: a capsule like the input bar and the chips (same glass, radius 50%), 56 dp high (same as the input field), full width.
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(50)
        ) {
            Row(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.Search,
                    contentDescription = null,
                    tint = glass.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            "Поиск по чатам...",
                            color = glass.copy(alpha = 0.6f),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it; onQueryChange(it) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = glass),
                        cursorBrush = SolidColor(glass),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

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
                itemsIndexed(list, key = { _, result -> result.chat.id }) { index, result ->
                    Column(Modifier.animateItem()) {
                        if (index > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                thickness = 1.dp,
                                color = glass.copy(alpha = 0.10f)
                            )
                        }
                        ChatRow(
                            chat = result.chat,
                            snippet = result.snippet,
                            matchedInTitle = result.matchedInTitle,
                            query = trimmedQuery,
                            active = result.chat.id == currentChatId,
                            onClick = { onSelect(result.chat) },
                            onDelete = { onDelete(result.chat) }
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
            "chat",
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
private fun ChatRow(
    chat: Chat,
    snippet: String?,
    matchedInTitle: Boolean,
    query: String,
    active: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val glass = LocalGlassContent.current
    val dark = LocalGlassDark.current
    val accent = if (dark) Color(0xFF5EEAD4) else Color(0xFF0D9488)
    val activeBrush: Brush = remember {
        Brush.horizontalGradient(listOf(Color(0x4414B8A6), Color(0x223B82F6)))
    }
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
        BoxWithConstraints(Modifier.weight(1f)) {
            val maxPx = with(LocalDensity.current) { maxWidth.toPx() }
            val measurer = rememberTextMeasurer()
            val snippetStyle = MaterialTheme.typography.bodySmall
            val title = displayTitle(chat.title)
            // The snippet is cut to the real row width around the match, so the matched word stays whole and visible.
            val shownSnippet = if (snippet == null) null else remember(snippet, query, maxPx, snippetStyle, accent) {
                fitSnippet(snippet, query) { candidate ->
                    measurer.measure(
                        highlightMatch(candidate, query, accent),
                        style = snippetStyle,
                        softWrap = false,
                        maxLines = 1
                    ).size.width <= maxPx
                }
            }
            Column(Modifier.fillMaxWidth()) {
                Text(
                    if (matchedInTitle) highlightMatch(title, query, accent) else AnnotatedString(title),
                    color = glass,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                // Shown only when a message matched: one line, the match highlighted.
                if (shownSnippet != null) {
                    Text(
                        highlightMatch(shownSnippet, query, accent),
                        color = glass.copy(alpha = 0.7f),
                        style = snippetStyle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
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

/**
 * Cuts [snippet] to the row width; [fits] measures a candidate string. The match is kept whole:
 * first the tail is shortened as far as it fits, then the head. «…» is put back where text was cut
 * (and kept where the data layer already cut it). Pure function apart from [fits].
 */
private fun fitSnippet(snippet: String, query: String, fits: (String) -> Boolean): String {
    if (fits(snippet)) return snippet
    val lead = snippet.startsWith("…")
    val trail = snippet.length > 1 && snippet.endsWith("…")
    val core = snippet.removePrefix("…").removeSuffix("…")
    val q = query.trim()
    val m = if (q.isEmpty()) -1 else core.indexOf(q, ignoreCase = true)
    val from = m.coerceAtLeast(0)
    val to = if (m < 0) 0 else m + q.length
    fun build(l: Int, r: Int): String =
        (if (l > 0 || lead) "…" else "") + core.substring(l, r) + (if (r < core.length || trail) "…" else "")
    // 1) the largest end (not before the match) that fits, with the start kept
    var lo = to
    var hi = core.length
    var bestR = -1
    while (lo <= hi) {
        val mid = (lo + hi) ushr 1
        if (fits(build(0, mid))) { bestR = mid; lo = mid + 1 } else hi = mid - 1
    }
    if (bestR >= 0) return build(0, bestR)
    // 2) the tail alone is not enough: the smallest start (not after the match) that fits
    var lo2 = 0
    var hi2 = from
    var bestL = -1
    while (lo2 <= hi2) {
        val mid = (lo2 + hi2) ushr 1
        if (fits(build(mid, to))) { bestL = mid; hi2 = mid - 1 } else lo2 = mid + 1
    }
    return build(if (bestL >= 0) bestL else from, to)
}

/** The query inside [text] in the accent colour and SemiBold, case-insensitive. Empty query: plain text. */
private fun highlightMatch(text: String, query: String, accent: Color): AnnotatedString {
    val q = query.trim()
    if (q.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        var from = 0
        while (from < text.length) {
            val i = text.indexOf(q, from, ignoreCase = true)
            if (i < 0) break
            addStyle(SpanStyle(color = accent, fontWeight = FontWeight.SemiBold), i, i + q.length)
            from = i + q.length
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
            .background(remember { Brush.linearGradient(listOf(Color(0xFF14B8A6), Color(0xFF2563EB))) })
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

/** Groups drawer rows by updatedAt: Сегодня / Вчера / 7 дней / Ранее. Keeps the order of [rows] inside a group. */
private fun groupResultsByDate(rows: List<ChatSearchResult>): List<Pair<String, List<ChatSearchResult>>> {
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
        "Сегодня" to mutableListOf<ChatSearchResult>(),
        "Вчера" to mutableListOf<ChatSearchResult>(),
        "7 дней" to mutableListOf<ChatSearchResult>(),
        "Ранее" to mutableListOf<ChatSearchResult>()
    )
    for (row in rows.sortedByDescending { it.chat.updatedAt }) {
        val key = when {
            row.chat.updatedAt >= todayStart -> "Сегодня"
            row.chat.updatedAt >= yesterdayStart -> "Вчера"
            row.chat.updatedAt >= weekStart -> "7 дней"
            else -> "Ранее"
        }
        buckets.getValue(key).add(row)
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
            // Height follows the text smoothly (1 to 2 lines, then the field scrolls inside).
            .animateContentSize()
            .then(blurModifier),
        shape = RoundedCornerShape(50),
        // With the blur behind it the plate is a little more transparent; without blur it stays dense.
        // API 31+: no tinted plate, the blur alone is the background (it fades in on its own; the plate used to show
        // first as a blue layer). API < 31 (no blur): dense fallback plate.
        // Light theme with the blur: a light veil (alpha 0.62, inside the 0.60-0.70 capsule range) so the blurred
        // text does not show as grey. Dark theme keeps alpha 0 with the blur.
        fill = (if (LocalGlassDark.current) denseGlassFill(true) else MaterialTheme.colorScheme.surface).copy(
            alpha = when {
                !blurOn -> 0.92f
                LocalGlassDark.current -> 0f
                else -> 0.62f
            }
        )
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
                minLines = 1,
                maxLines = 2
            )

            Spacer(Modifier.width(4.dp))

            IconButton(
                onClick = if (isStreaming) onStop else onSend,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(remember { Brush.linearGradient(listOf(Color(0xFF14B8A6), Color(0xFF2563EB))) })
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
    onCloseMenu: () -> Unit,
    typeHaptics: Boolean = false,
    onTypeTick: () -> Unit = {}
) {
    // No animateItem() and no slide: a new row only fades in in place, neighbours are never moved by an animation.
    Box(Modifier) {
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(animationSpec = tween(250)),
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
                onCloseMenu = onCloseMenu,
                typeHaptics = typeHaptics,
                onTypeTick = onTypeTick
            )
        }
    }
}

/** Lets the blur draws skip the heavy blur while the drawer or the chat shift animates (plate only meanwhile). */
private class BlurGate {
    var moving: () -> Boolean = { false }
}

private const val BLUR_PX = 12f
/** Height of the soft fade at the bottom edge of the header bar. */
private const val HEADER_FADE_DP = 40f
/** How much lower the blur zone reaches under the header bar (dp). The bar itself does not move. */
private const val HEADER_BLUR_EXTEND_DP = 32f
/**
 * Corner radius of the physical screen at [position], in dp (API 31+, RoundedCorner from the root window insets).
 * The insets are attached only after the first frame, so they are polled per frame until they exist (not read once).
 * Fallback 28 dp when the system reports no corner or on API < 31. No upper cap at 32 dp: the screen's own radius
 * is used, so the drawer never sits outside a real screen corner. Lower/upper sanity bounds: 20–72 dp.
 */
@Composable
private fun rememberScreenCornerRadius(position: Int): Dp {
    val view = LocalView.current
    val density = LocalDensity.current.density
    val radiusDp by produceState(initialValue = 28.dp, view, position, density) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return@produceState
        repeat(120) {
            val insets = view.rootWindowInsets
            if (insets != null) {
                val px = insets.getRoundedCorner(position)?.radius ?: 0
                value = if (px > 0) (px / density).dp else 28.dp
                return@produceState
            }
            withFrameNanos { }
        }
    }
    return radiusDp.coerceIn(20.dp, 72.dp)
}

private const val HEADER_BLUR_ON = true
/** Off-switch for the input capsule blur. Set false to keep only the header blur. */
private const val INPUT_BLUR_ON = true

