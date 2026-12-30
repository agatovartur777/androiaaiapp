package com.example.aichat.ui.components

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer

/**
 * One place for all motion constants. Everything is short (150–300 ms) and calm:
 * screens fade + slide, popups fade + scale, sheets and dialogs use their Material defaults.
 */
object MotionSpec {
    const val SCREEN_MS = 280
    const val SCREEN_EXIT_MS = 240
    const val POPUP_IN_MS = 200
    const val POPUP_OUT_MS = 160
    val Standard = FastOutSlowInEasing
}

/**
 * Enter transition of a screen. Going deeper (Chat → Settings → Agents → Editor) slides in from the right,
 * going back slides in from the left. Slide distance is 1/8 of the width (12.5%).
 */
fun screenEnter(forward: Boolean): EnterTransition {
    val dir = if (forward) 1 else -1
    return fadeIn(tween(MotionSpec.SCREEN_MS, easing = MotionSpec.Standard)) +
        slideInHorizontally(tween(MotionSpec.SCREEN_MS, easing = MotionSpec.Standard)) { it / 8 * dir }
}

/** Exit transition of a screen, mirrored to [screenEnter]. */
fun screenExit(forward: Boolean): ExitTransition {
    val dir = if (forward) -1 else 1
    return fadeOut(tween(MotionSpec.SCREEN_EXIT_MS, easing = MotionSpec.Standard)) +
        slideOutHorizontally(tween(MotionSpec.SCREEN_MS, easing = MotionSpec.Standard)) { it / 8 * dir }
}

/**
 * Clickable with a spring "press" animation: the element squeezes to 96% while pressed
 * and bounces back on release. Uses graphicsLayer, so no relayout and no recomposition.
 * Also plays the tap vibration through [LocalTapHaptic] (no-op when the setting is off).
 */
fun Modifier.springClickable(enabled: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val tapHaptic = LocalTapHaptic.current
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pressScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            enabled = enabled,
            interactionSource = source,
            indication = null,
            onClick = { tapHaptic(); onClick() }
        )
}
