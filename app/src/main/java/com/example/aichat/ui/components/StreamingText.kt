package com.example.aichat.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.TextStyle
import com.example.aichat.ui.theme.LocalChatTextScale
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

private val OrbPink = Color(0xFFF472B6)
private val OrbViolet = Color(0xFF8B5CF6)
private val OrbCyan = Color(0xFF38BDF8)

/**
 * Loader shown inside the assistant bubble until the first text arrives.
 *
 * A soft violet halo, three glowing nodes (pink, violet, cyan) orbiting a white core.
 * It breathes (scale 0.85–1.1, alpha 0.5–1). Only radial gradients, no blur.
 * Brushes are created once and drawn with translate(), so nothing is allocated per frame.
 * Animated values are read in the draw and layer phases, so the composition is not rerun.
 */
@Composable
fun AiOrbLoader(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "orb")
    val breathe by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathe"
    )
    val glow by transition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow"
    )
    val orbit by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "orbit"
    )

    val density = LocalDensity.current
    val haloR = with(density) { 18.dp.toPx() }
    val nodeR = with(density) { 6.dp.toPx() }
    val coreR = with(density) { 5.dp.toPx() }
    val orbitR = with(density) { 7.5.dp.toPx() }

    val halo = remember(haloR) {
        Brush.radialGradient(
            colors = listOf(OrbViolet.copy(alpha = 0.35f), Color.Transparent),
            center = Offset.Zero,
            radius = haloR
        )
    }
    val nodeColors = remember { listOf(OrbPink, OrbViolet, OrbCyan) }
    val nodeBrushes = remember(nodeR) {
        nodeColors.map { c ->
            Brush.radialGradient(
                colors = listOf(c.copy(alpha = 0.9f), c.copy(alpha = 0f)),
                center = Offset.Zero,
                radius = nodeR
            )
        }
    }
    val core = remember(coreR) {
        Brush.radialGradient(
            colors = listOf(Color.White, Color.White.copy(alpha = 0f)),
            center = Offset.Zero,
            radius = coreR
        )
    }

    Canvas(
        modifier = modifier
            .size(36.dp)
            .graphicsLayer {
                scaleX = breathe
                scaleY = breathe
                this.alpha = glow
            }
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f

        translate(cx, cy) {
            drawCircle(brush = halo, radius = haloR, center = Offset.Zero)
        }
        for (i in nodeBrushes.indices) {
            val angle = Math.toRadians((orbit + i * 120f).toDouble())
            val x = cx + (cos(angle) * orbitR).toFloat()
            val y = cy + (sin(angle) * orbitR).toFloat()
            translate(x, y) {
                drawCircle(brush = nodeBrushes[i], radius = nodeR, center = Offset.Zero)
            }
        }
        translate(cx, cy) {
            drawCircle(brush = core, radius = coreR, center = Offset.Zero)
        }
    }
}

private const val CARET_ID = "typing-caret"

/** One body style for streaming text and finished Markdown: 15sp / 22sp line height. */
@Composable
fun chatBodyStyle(): TextStyle {
    val scale = LocalChatTextScale.current
    return MaterialTheme.typography.bodyLarge.copy(
        fontSize = (15f * scale).sp,
        lineHeight = (22f * scale).sp
    )
}

/**
 * Text of a streaming reply: plain Compose Text with a glowing caret at the end.
 * No Markdown, no parsing: [displayed] is only the part the typewriter has revealed.
 * The text fades in once, when the first characters appear.
 */
@Composable
fun PlainStreamingText(displayed: String, modifier: Modifier = Modifier) {
    val typography = chatBodyStyle()
    val color = LocalContentColor.current
    val inlineContent: Map<String, InlineTextContent> = remember(typography.fontSize) {
        mapOf<String, InlineTextContent>(
            CARET_ID to InlineTextContent(
                // Zero-width placeholder: the caret is an overlay and never changes the text width.
                Placeholder(
                    width = 0.sp,
                    height = typography.fontSize,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
                )
            ) {
                Box(Modifier.requiredWidth(10.dp)) {
                    GlowCaret()
                }
            }
        )
    }
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val fade by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(300),
        label = "textFadeIn"
    )

    val annotated = buildAnnotatedString {
        append(displayed)
        appendInlineContent(CARET_ID, "|")
    }
    Text(
        text = annotated,
        modifier = modifier.graphicsLayer { alpha = fade },
        color = color,
        style = typography,
        inlineContent = inlineContent
    )
}

/** Soft pulsing caret with a radial glow. Shown only while the reply is streaming. */
@Composable
private fun GlowCaret() {
    val density = LocalDensity.current
    val glowR = with(density) { 8.dp.toPx() }
    val barW = with(density) { 2.5.dp.toPx() }
    val color = OrbCyan
    val glow = remember(glowR) {
        Brush.radialGradient(
            colors = listOf(color.copy(alpha = 0.55f), color.copy(alpha = 0f)),
            center = Offset.Zero,
            radius = glowR
        )
    }
    val transition = rememberInfiniteTransition(label = "caretPulse")
    val pulse by transition.animateFloat(
        initialValue = 0.12f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "caretPulseValue"
    )

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = pulse }
    ) {
        translate(size.width / 2f, size.height / 2f) {
            drawCircle(brush = glow, radius = glowR, center = Offset.Zero)
            drawRoundRect(
                color = color,
                topLeft = Offset(-barW / 2f, -size.height * 0.32f),
                size = Size(barW, size.height * 0.64f),
                cornerRadius = CornerRadius(barW / 2f)
            )
        }
    }
}
