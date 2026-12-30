package com.example.aichat.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.aichat.ui.theme.LightMid
import com.example.aichat.ui.theme.LocalIsDarkTheme
import com.example.aichat.ui.theme.NightMid

/** Text/icon colour for glass surfaces: white on dark, deep indigo on light. */
val LocalGlassContent = compositionLocalOf { Color.White }

/** True when the glass UI is rendered on the dark palette. */
val LocalGlassDark = compositionLocalOf { true }

/**
 * App backdrop: a smooth gradient from deep indigo (bottom-left) to violet-blue (top-right)
 * with a soft radial glow at the top centre. Dark and light palettes follow the system theme.
 *
 * Everything is painted in the draw phase (drawBehind) and reads no chat state, so streaming
 * and typing never redraw or re-layout the background.
 */
@Composable
fun LiquidGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val dark = LocalIsDarkTheme.current
    val contentColor = if (dark) Color.White else Color(0xFF102A3C)

    CompositionLocalProvider(
        LocalGlassDark provides dark,
        LocalGlassContent provides contentColor
    ) {
        Box(
            modifier
                .fillMaxSize()
                .drawBehind {
                    if (dark) {
                        // Neon night: #06040F -> #0E0824 -> #161036 with violet/magenta top-right, cyan bottom-left.
                        drawRect(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF050A14), Color(0xFF07111F), Color(0xFF0C1B2E)),
                                start = Offset(0f, size.height),
                                end = Offset(size.width, 0f)
                            )
                        )
                        drawRect(
                            Brush.radialGradient(
                                colors = listOf(Color(0x5514B8A6), Color(0x0014B8A6)),
                                center = Offset(size.width * 0.85f, size.height * 0.05f),
                                radius = size.maxDimension * 0.6f
                            )
                        )
                        drawRect(
                            Brush.radialGradient(
                                colors = listOf(Color(0x403B82F6), Color(0x003B82F6)),
                                center = Offset(size.width * 0.95f, size.height * 0.25f),
                                radius = size.maxDimension * 0.4f
                            )
                        )
                        drawRect(
                            Brush.radialGradient(
                                colors = listOf(Color(0x3814B8A6), Color(0x0014B8A6)),
                                center = Offset(0f, size.height),
                                radius = size.maxDimension * 0.55f
                            )
                        )
                    } else {
                        // Light: #F6F4FF -> #EAE8FF with a soft white glow at the top.
                        drawRect(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFFF2F8FA), Color(0xFFE1EEF5)),
                                start = Offset(0f, size.height),
                                end = Offset(size.width, 0f)
                            )
                        )
                        drawRect(
                            Brush.radialGradient(
                                colors = listOf(Color(0x66FFFFFF), Color(0x00FFFFFF)),
                                center = Offset(size.width * 0.5f, 0f),
                                radius = size.maxDimension * 0.6f
                            )
                        )
                    }
                }
        ) {
            content()
        }
    }
}

/**
 * Glass text colour for the CURRENT theme. Use it in screen bodies, which are read outside
 * [LiquidGlassBackground] (its CompositionLocals are not visible there).
 */
@Composable
fun glassContentForTheme(): Color =
    if (LocalIsDarkTheme.current) Color.White else Color(0xFF102A3C)

/**
 * Backdrop colour of the CURRENT theme: the fade under the input panel and the history drawer.
 * Dark uses the night palette, light uses the lavender-ice palette.
 */
@Composable
fun backdropBase(): Color =
    if (LocalIsDarkTheme.current) NightMid else LightMid
