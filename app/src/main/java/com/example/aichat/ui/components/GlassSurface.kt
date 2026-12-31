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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
    // Soft shadow outside the shape only (rings, no fill underneath): nothing shows through a translucent fill.
    halo: Boolean = false,
    haloRadius: Dp = 18.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val dark = LocalGlassDark.current
    val surface = fill ?: if (dark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.55f)
    val highlight = Brush.verticalGradient(
        listOf(Color.White.copy(alpha = if (dark) 0.14f else 0.5f), Color.Transparent)
    )

    CompositionLocalProvider(LocalContentColor provides LocalGlassContent.current) {
        Box(
            modifier = modifier
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .then(if (halo) Modifier.drawBehind { drawSoftHalo(haloRadius.toPx(), dark) } else Modifier)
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
                .border(1.dp, edge ?: glassEdgeBrush(dark), shape),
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

/**
 * Soft shadow drawn OUTSIDE the shape: concentric rings that start beyond the edge (3 dp drop, no offset
 * inside the shape). Each ring is a stroke outside the bubble, so the translucent fill never shows a tint.
 * Light: teal shadow. Dark: black shadow, a little stronger.
 */
private fun DrawScope.drawSoftHalo(radius: Float, dark: Boolean) {
    val base = if (dark) Color.Black else Color(0xFF115E59)
    val peak = if (dark) 0.42f else 0.20f
    val step = 1.5.dp.toPx()
    val drop = 3.dp.toPx()
    val rings = 10
    for (i in 0 until rings) {
        val center = drop + step / 2f + i * step
        val t = i / rings.toFloat()
        val a = peak * (1f - t) * (1f - t)
        drawRoundRect(
            color = base.copy(alpha = a),
            topLeft = Offset(-center, drop - center),
            size = Size(size.width + 2f * center, size.height + 2f * center),
            cornerRadius = CornerRadius(radius + center),
            style = Stroke(width = step)
        )
    }
}
