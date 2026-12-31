package com.example.aichat.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.Dp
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
    // Same shadow as the user's bubble (Material elevation 4 dp, shape-based). The shadow is cast by an OPAQUE
    // layer (this colour) under the translucent glass, so it never shows through the fill. Used by the AI bubble.
    shadowCarrier: Color? = null,
    // Soft ring halo outside the shape (kept for other callers; the AI bubble uses shadowCarrier).
    halo: Boolean = false,
    haloRadii: List<Dp> = List(4) { 18.dp },
    // Outline (1 dp edge) of the panel. Off for the AI bubble.
    showEdge: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val dark = LocalGlassDark.current
    val surface = fill ?: if (dark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.55f)
    val highlight = Brush.verticalGradient(
        listOf(Color.White.copy(alpha = if (dark) 0.14f else 0.5f), Color.Transparent)
    )
    val carrier = shadowCarrier

    CompositionLocalProvider(LocalContentColor provides LocalGlassContent.current) {
        if (carrier != null) {
            Box(
                modifier = modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
                contentAlignment = contentAlignment
            ) {
                // Shadow caster: opaque, so the shadow is only visible outside the shape.
                Box(
                    Modifier
                        .matchParentSize()
                        .shadow(elevation = 4.dp, shape = shape)
                        .background(carrier, shape)
                )
                // Translucent glass on top of the caster.
                Box(
                    Modifier
                        .matchParentSize()
                        .clip(shape)
                        .background(surface)
                        .drawBehind { if (showHighlight) drawRect(highlight) }
                        .then(if (showEdge) Modifier.border(1.dp, edge ?: glassEdgeBrush(dark), shape) else Modifier)
                )
                content()
            }
        } else {
            Box(
                modifier = modifier
                    .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                    .then(if (halo) Modifier.drawBehind { drawSoftHalo(haloRadii.map { it.toPx() }, dark) } else Modifier)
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
                    .then(if (showEdge) Modifier.border(1.dp, edge ?: glassEdgeBrush(dark), shape) else Modifier),
                contentAlignment = contentAlignment,
                content = content
            )
        }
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

/**
 * Soft shadow drawn OUTSIDE the shape, all around: 24 thin rounded-rect strokes (no gap, no offset), each one
 * outside the shape, growing outwards. The corner radii follow the shape (topStart, topEnd, bottomEnd,
 * bottomStart), so the shadow hugs the rounded corners too. Alpha falls off with a cubic curve.
 * Light: teal shadow, peak alpha 0.16. Dark: black shadow, peak alpha 0.40.
 */
private fun DrawScope.drawSoftHalo(radii: List<Float>, dark: Boolean) {
    val base = if (dark) Color.Black else Color(0xFF115E59)
    val peak = if (dark) 0.40f else 0.16f
    val rings = 24
    val spread = 16.dp.toPx()
    val step = spread / rings
    for (i in 0 until rings) {
        val c = i * step + step / 2f
        val t = (i + 0.5f) / rings
        val a = peak * (1f - t) * (1f - t) * (1f - t)
        val rr = RoundRect(
            left = -c,
            top = -c,
            right = size.width + c,
            bottom = size.height + c,
            topLeftCornerRadius = CornerRadius(radii[0] + c),
            topRightCornerRadius = CornerRadius(radii[1] + c),
            bottomRightCornerRadius = CornerRadius(radii[2] + c),
            bottomLeftCornerRadius = CornerRadius(radii[3] + c)
        )
        val path = Path().apply { addRoundRect(rr) }
        drawPath(path, color = base.copy(alpha = a), style = Stroke(width = step))
    }
}
