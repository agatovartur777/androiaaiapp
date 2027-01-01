package com.example.aichat.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import com.example.aichat.ui.theme.NightMid

/**
 * Glass panel for bubbles, cards, the input bar and the model popover.
 *
 * Without a blur backdrop (no extra dependency): a translucent tint, a thin violet-to-cyan
 * edge, a faint top highlight (the "refraction" look) and a soft indigo shadow.
 * Content colour is propagated through LocalContentColor so text stays readable.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentAlignment: Alignment = Alignment.TopStart,
    shape: Shape = RoundedCornerShape(20.dp),
    fill: Color? = null,
    showHighlight: Boolean = true,
    edge: Brush? = null,
    shadowOn: Boolean = true,
    // Outline (1 dp edge) of the panel. Off for the AI bubble.
    showEdge: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val dark = LocalGlassDark.current
    val surface = fill ?: if (dark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.55f)
    // Brushes are created once per theme (same colours as before), not on every recomposition.
    val highlight: Brush = remember(dark) {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = if (dark) 0.14f else 0.5f), Color.Transparent)
        )
    }
    val defaultEdge: Brush = remember(dark) { glassEdgeBrush(dark) }

    CompositionLocalProvider(LocalContentColor provides LocalGlassContent.current) {
        Box(
            modifier = modifier
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .then(
                    if (shadowOn) Modifier.shadow(
                        elevation = 12.dp,
                        shape = shape,
                        ambientColor = Color(0x59115E59),
                        spotColor = Color(0x66042F2E)
                    ) else Modifier
                )
                .clip(shape)
                .background(surface)
                .drawBehind { if (showHighlight) drawRect(highlight) }
                .then(if (showEdge) Modifier.border(1.dp, edge ?: defaultEdge, shape) else Modifier),
            contentAlignment = contentAlignment,
            content = content
        )
    }
}

/** Thin edge for glass panels: violet -> cyan -> faint white on dark, plain white on light. */
fun glassEdgeBrush(dark: Boolean): Brush =
    if (dark) {
        Brush.linearGradient(
            listOf(
                Color(0xFF5EEAD4).copy(alpha = 0.60f),
                Color(0xFF2563EB).copy(alpha = 0.40f),
                Color.White.copy(alpha = 0.18f)
            )
        )
    } else {
        SolidColor(Color.White.copy(alpha = 0.9f))
    }

/**
 * Dense matte fill for the bottom plates (chip and input): opaque enough that message text
 * scrolled underneath does not show through. Theme-aware: dark uses the night backdrop tone,
 * light uses white.
 */
fun denseGlassFill(dark: Boolean): Color =
    if (dark) NightMid.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.92f)
