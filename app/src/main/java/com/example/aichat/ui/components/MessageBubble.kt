package com.example.aichat.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size

import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent

import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.aichat.ui.model.UiMessage
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val UserBubbleShape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 4.dp, bottomStart = 18.dp)
private val AssistantBubbleShape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 4.dp)

/** Haptic tick period while a finished reply is revealed. */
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
                    Text(
                        text = message.content,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            } else {
                // One glass container for the whole reply.
                // Streaming (any length): a capsule with the orb and "Размышляет…", no reply text at all.
                // Finished: the rendered markdown (tables, code blocks) is revealed top to bottom in about 0.7-1.1 s,
                // with a haptic tick along the reveal when the setting is on. History, Stop and errors show at once.
                val streaming = message.isStreaming
                val revealable = !streaming && message.error == null && !message.stopped && message.content.isNotEmpty()
                val revealMs = if (message.content.length > 1500) 700 else 1100
                val reveal = remember { Animatable(if (streaming) 0f else 1f) }
                // True only while the reveal runs (the offscreen layer for the mask is needed only then).
                val revealing by remember(revealable) { derivedStateOf { revealable && reveal.value < 1f } }
                LaunchedEffect(streaming) {
                    if (streaming) return@LaunchedEffect
                    if (!revealable) {
                        reveal.snapTo(1f)
                        return@LaunchedEffect
                    }
                    // History is already at 1: nothing to reveal, no haptics on open.
                    if (reveal.value >= 1f) return@LaunchedEffect
                    coroutineScope {
                        launch { reveal.animateTo(1f, tween(revealMs, easing = LinearEasing)) }
                        if (typeHaptics) {
                            repeat((revealMs / REVEAL_TICK_MS).toInt()) {
                                delay(REVEAL_TICK_MS)
                                onTypeTick()
                            }
                        }
                    }
                }
                val sweep = if (revealing) {
                    Modifier
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            // The mask edge moves down with the reveal: the text appears top to bottom, rendered (no raw text).
                            val fade = 48.dp.toPx()
                            val edge = (size.height + fade) * reveal.value
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color.Black, Color.Transparent),
                                    startY = edge - fade,
                                    endY = edge
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        }
                } else {
                    Modifier
                }
                GlassSurface(
                    modifier = Modifier
                        .then(
                            if (streaming) Modifier.wrapContentWidth(Alignment.Start)
                            else Modifier.fillMaxWidth(0.86f)
                        )
                        .animateContentSize(tween(revealMs, easing = FastOutSlowInEasing))
                        .tapToActivate(canCopy, onToggleMenu),
                    shape = if (streaming) RoundedCornerShape(50) else AssistantBubbleShape,
                    // Capsule: dark theme keeps its dense plate; light theme uses the same fill as the bubble (no whitening).
                    fill = if (streaming && LocalGlassDark.current) denseGlassFill(true).copy(alpha = 0.78f) else null
                ) {
                    if (streaming) {
                        ThinkingPill()
                    } else {
                        Box(Modifier.clipToBounds().then(sweep)) {
                            AssistantBody(message, displayed, showRetry, onRetry, showContinue, onContinue)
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
    onContinue: () -> Unit = {}
) {
    Column(Modifier.padding(12.dp)) {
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

