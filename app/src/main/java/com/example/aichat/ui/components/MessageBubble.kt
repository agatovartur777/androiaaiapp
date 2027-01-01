package com.example.aichat.ui.components

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.aichat.ui.model.UiMessage
import kotlin.math.roundToInt
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val UserBubbleShape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 4.dp, bottomStart = 18.dp)
private val AssistantBubbleShape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 4.dp)

/** Typing: NO_TYPING means the whole reply is shown. One step per frame, at most ~4 s per reply. */
private const val NO_TYPING = Int.MAX_VALUE
private const val TYPE_FRAME_MS = 16L
private const val TYPE_STEPS_MAX = 250

/** Fade-in of a finished reply (ms) and the haptic tick period along it. */
private const val FADE_MS = 300
private const val REVEAL_TICK_MS = 60L

/**
 * One chat message.
 *
 * [displayed] is passed only for the streaming assistant message: the text revealed by the
 * typewriter. It is read inside the leaf composables only, so each tick redraws that bubble's
 * text, not the list. While nothing is revealed yet, the bubble shows just the orb, no container.
 *
 * Tap on a finished message with text: the list owner toggles [menuOpen], and a «Копировать»
 * plate opens under the bubble. The plate is hidden while the message is still streaming.
 */
/**
 * «HH:mm» in the device's local time, cached: the formatter is rebuilt only when the locale changes.
 * Returns null for timestamp 0 (old messages), so no «00:00» is ever shown. Called from composition (main thread).
 */
private object MessageTime {
    private var cachedLocale: Locale? = null
    private var cachedFormat: SimpleDateFormat? = null

    fun label(timestamp: Long): String? {
        if (timestamp <= 0L) return null
        val locale = Locale.getDefault()
        val format = cachedFormat?.takeIf { cachedLocale == locale }
            ?: SimpleDateFormat("HH:mm", locale).also {
                cachedFormat = it
                cachedLocale = locale
            }
        return format.format(Date(timestamp))
    }
}

@Composable
fun MessageBubble(
    message: UiMessage,
    displayed: State<String>?,
    showRetry: Boolean,
    onRetry: () -> Unit,
    showContinue: Boolean = false,
    onContinue: () -> Unit = {},
    menuOpen: Boolean = false,
    onToggleMenu: () -> Unit = {},
    onCloseMenu: () -> Unit = {},
    typeHaptics: Boolean = false,
    onTypeTick: () -> Unit = {}
) {
    val isUser = message.isUser
    val canCopy = !message.isStreaming && message.content.isNotBlank()
    val timeLabel = remember(message.timestamp) { MessageTime.label(message.timestamp) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
        ) {
            if (isUser) {
                Surface(
                    shape = UserBubbleShape,
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .widthIn(max = 320.dp)
                        .tapToActivate(canCopy, onToggleMenu, consume = true)
                ) {
                    // Text keeps its full width (no right reserve for the time). The time, if any, is a small
                    // right-aligned line right under the text. Column width = the wider of the two, so short
                    // messages keep their size.
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = message.content,
                            modifier = Modifier.padding(
                                start = 14.dp,
                                top = 8.dp,
                                end = 14.dp,
                                bottom = if (timeLabel != null) 0.dp else 8.dp
                            ),
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        if (timeLabel != null) {
                            Text(
                                text = timeLabel,
                                modifier = Modifier.padding(start = 14.dp, top = 2.dp, end = 14.dp, bottom = 6.dp),
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.6f),
                                fontSize = 10.sp,
                                lineHeight = 12.sp
                            )
                        }
                    }
                }
            } else {
                // One glass container for the whole reply.
                // Streaming (any length): a capsule with the orb and "Размышляет…", no reply text at all.
                // Finished, plain text: typed out character by character (adaptive speed, one haptic tick per step when the
                // setting is on). The bubble grows with the text: its size follows a spring, so it never jumps.
                // Finished, with tables or code: no per-character typing (it would break them); the rendered reply fades in
                // (no offscreen layer, no mask, so no black frame) with the same haptic ticks.
                // History, Stop and errors show at once.
                val streaming = message.isStreaming
                val revealable = !streaming && message.error == null && !message.stopped && message.content.isNotEmpty()
                val hasBlocks = remember(message.content) {
                    message.content.contains("```") || message.content.lines().any { it.trimStart().startsWith("|") }
                }
                val typeable = revealable && !hasBlocks
                val typedLen = remember { mutableIntStateOf(if (streaming) 0 else NO_TYPING) }
                val typing by remember(typeable) {
                    derivedStateOf { typeable && typedLen.intValue != NO_TYPING }
                }
                val typedSource = remember(message.content) {
                    derivedStateOf { message.content.take(typedLen.intValue) }
                }
                // Starts at 0 for a reply that streams in (so the first frame of the finished text is invisible).
                val fade = remember { Animatable(if (streaming) 0f else 1f) }
                // Reveal for replies with tables or code: the block grows from the top (layout clip, no offscreen, no mask).
                val revealMs = if (message.content.length > 1500) 700 else 1100
                val reveal = remember { Animatable(if (streaming) 0f else 1f) }
                LaunchedEffect(streaming) {
                    if (streaming) return@LaunchedEffect
                    if (!revealable) {
                        fade.snapTo(1f)
                        reveal.snapTo(1f)
                        typedLen.intValue = NO_TYPING
                        return@LaunchedEffect
                    }
                    // History is already shown: nothing to type or fade, no haptics on open.
                    if (typedLen.intValue == NO_TYPING && fade.value >= 1f && reveal.value >= 1f) return@LaunchedEffect
                    if (typeable) {
                        reveal.snapTo(1f)
                        val total = message.content.length
                        // About 16 ms per step, at most ~4 s per reply; long replies take bigger steps (a bit faster).
                        val step = maxOf(2, (total + TYPE_STEPS_MAX - 1) / TYPE_STEPS_MAX)
                        while (typedLen.intValue < total) {
                            delay(TYPE_FRAME_MS)
                            typedLen.intValue = minOf(total, typedLen.intValue + step)
                            if (typeHaptics) onTypeTick()
                        }
                        fade.snapTo(0f)
                        typedLen.intValue = NO_TYPING
                        fade.animateTo(1f, tween(FADE_MS, easing = FastOutSlowInEasing))
                    } else {
                        coroutineScope {
                            launch { fade.animateTo(1f, tween(FADE_MS, easing = FastOutSlowInEasing)) }
                            launch { reveal.animateTo(1f, tween(revealMs, easing = LinearEasing)) }
                            if (typeHaptics) {
                                repeat((revealMs / REVEAL_TICK_MS).toInt()) {
                                    delay(REVEAL_TICK_MS)
                                    onTypeTick()
                                }
                            }
                        }
                    }
                }
                // Tap on the plate toggles the copy-whole-message menu. Disabled while streaming or typing.
                // Code windows and tables are clickable children that consume their taps, so they never reach this.
                val menuTapSource = remember { MutableInteractionSource() }
                // Glass plate, no shadow, no highlight, no outline. Dark streaming capsule keeps its dense plate.
                GlassSurface(
                    modifier = Modifier
                        .then(
                            if (streaming) Modifier.wrapContentWidth(Alignment.Start)
                            else Modifier.fillMaxWidth(0.86f)
                        )
                        // A spring, not a tween: while the text is typed the target size changes every frame, and a spring
                        // follows it smoothly (a tween would restart on every change and stutter).
                        .animateContentSize(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium))
                        .clickable(
                            interactionSource = menuTapSource,
                            indication = null,
                            enabled = canCopy && !typing
                        ) { onToggleMenu() },
                    shape = if (streaming) RoundedCornerShape(50) else AssistantBubbleShape,
                    fill = if (streaming && LocalGlassDark.current) denseGlassFill(true).copy(alpha = 0.78f) else null,
                    showHighlight = false,
                    shadowOn = false,
                    showEdge = false
                ) {
                    Column {
                        when {
                            streaming -> ThinkingPill()
                            typing -> Box(Modifier.padding(12.dp)) {
                                PlainStreamingText(source = typedSource)
                            }
                            else -> Box(
                                Modifier
                                    .clipToBounds()
                                    .layout { measurable, constraints ->
                                        val placeable = measurable.measure(constraints)
                                        val h = (placeable.height * reveal.value).roundToInt()
                                        layout(placeable.width, h) { placeable.place(0, 0) }
                                    }
                                    .graphicsLayer { alpha = fade.value }
                            ) {
                                // With a time line under a plain reply, the body's 12 dp bottom padding is removed,
                                // so the gap to the time matches the user's bubble (the time line has its own top gap).
                                AssistantBody(
                                    message, displayed, showRetry, onRetry, showContinue, onContinue,
                                    bottomPad = if (timeLabel != null && message.error == null && !showContinue) 0.dp else 12.dp
                                )
                            }
                        }
                        // Time: only for a finished reply (not while streaming or typing), right-aligned under the text.
                        if (!streaming && !typing && timeLabel != null) {
                            Text(
                                text = timeLabel,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, top = 2.dp, end = 12.dp, bottom = 6.dp),
                                textAlign = TextAlign.End,
                                color = Color(0xFF9CA3AF).copy(alpha = 0.5f),
                                fontSize = 10.sp,
                                lineHeight = 12.sp
                            )
                        }
                    }
                }
            }
        }

        CopyPlateSlot(
            visible = menuOpen && canCopy,
            text = message.content,
            onDismiss = onCloseMenu
        )
    }
}

/**
 * Expands the «Копировать» plate under the bubble (pushes the messages below it down),
 * and collapses it again. Kept outside the bubble's Column scope on purpose.
 */
@Composable
private fun CopyPlateSlot(visible: Boolean, text: String, onDismiss: () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(
            animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
        ) + fadeIn(animationSpec = spring()),
        exit = shrinkVertically() + fadeOut()
    ) {
        CopyPlate(text = text, onDismiss = onDismiss)
    }
}

/** Small glass pill «Копировать». Copies the full text, shows «Скопировано» with a tick and a toast. */
@Composable
private fun CopyPlate(text: String, onDismiss: () -> Unit) {
    val glass = LocalGlassContent.current
    val dark = LocalGlassDark.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(900)
            onDismiss()
        }
    }

    val shape = RoundedCornerShape(50)
    val edge = if (dark) {
        Brush.linearGradient(listOf(Color(0xFF5EEAD4).copy(alpha = 0.75f), Color(0xFF2563EB).copy(alpha = 0.6f)))
    } else {
        SolidColor(Color.White.copy(alpha = 0.9f))
    }
    Row(
        modifier = Modifier
            .padding(top = 4.dp)
            .clip(shape)
            .background(if (dark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.6f))
            .border(1.dp, edge, shape)
            .springClickable(enabled = !copied) {
                clipboard.setText(AnnotatedString(text))
                Toast.makeText(context, "Скопировано", Toast.LENGTH_SHORT).show()
                copied = true
            }
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (copied) {
            Icon(
                Icons.Filled.Check,
                contentDescription = null,
                tint = Color(0xFF34D399),
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            if (copied) "Скопировано" else "Копировать",
            style = MaterialTheme.typography.labelLarge,
            color = glass
        )
    }
}

/** Capsule shown while the model streams: the existing WaitingOrb and the "Размышляет…" text. */
@Composable
private fun ThinkingPill() {
    Row(
        modifier = Modifier.padding(end = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WaitingOrb()
        Text(
            text = "Размышляет…",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** Soft glowing orb shown while the model is thinking. No box, no border, no square. */
@Composable
private fun WaitingOrb() {
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val scale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.7f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessLow),
        label = "orbAppear"
    )
    Box(
        Modifier
            .padding(start = 16.dp, top = 8.dp, bottom = 8.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = scale
            }
    ) {
        AiOrbLoader()
    }
}

@Composable
private fun AssistantBody(
    message: UiMessage,
    displayed: State<String>?,
    showRetry: Boolean,
    onRetry: () -> Unit,
    showContinue: Boolean = false,
    onContinue: () -> Unit = {},
    bottomPad: Dp = 12.dp
) {
    Column(Modifier.padding(start = 12.dp, top = 12.dp, end = 12.dp, bottom = bottomPad)) {
        // Streaming: plain Text, never Markdown. Finished: Compose Markdown, once. Instant switch, no Crossfade:
        // a crossfade keeps both layers in the layout, so the bubble grew and overlapped its neighbours.
        if (message.isStreaming) {
            PlainStreamingText(displayed)
        } else if (message.content.isNotEmpty()) {
            ComposeMarkdownText(message.content)
        }

        message.error?.let { error ->
            Text(
                text = error,
                modifier = Modifier.padding(top = 6.dp),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        if (showRetry && message.error != null) {
            TextButton(onClick = onRetry) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Повторить")
            }
        }

        if (showContinue) {
            GlassSurface(
                modifier = Modifier.padding(top = 8.dp),
                onClick = onContinue,
                shape = RoundedCornerShape(50)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Продолжить")
                }
            }
        }
    }
}

/**
 * Opens the copy plate on a tap or a long press anywhere on the bubble (text, code, tables).
 * Read in the Initial pass and never consumed, so links and the Markdown text view keep their own
 * touches; a drag beyond touch slop cancels it. Activates on release.
 */
internal fun Modifier.tapToActivate(enabled: Boolean, onActivate: () -> Unit, consume: Boolean = false): Modifier =
    if (!enabled) this else this.pointerInput(enabled, consume) {
        val slop = viewConfiguration.touchSlop
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var inside = true
            var released = false
            while (!released) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if ((change.position - down.position).getDistance() > slop) {
                    inside = false
                    break
                }
                released = !change.pressed
            }
            if (inside && released) {
                // Consuming the release stops the list's own tap handler (it closes open menus on any
                // unconsumed tap). Only for plain-text bubbles, so the AI bubble's text view keeps its touches.
                if (consume) currentEvent.changes.forEach { it.consume() }
                onActivate()
            }
        }
    }

