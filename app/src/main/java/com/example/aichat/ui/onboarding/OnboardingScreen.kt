package com.example.aichat.ui.onboarding

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.aichat.AiChatApplication
import com.example.aichat.R
import com.example.aichat.ui.components.GlassSurface
import com.example.aichat.ui.components.LiquidGlassBackground
import com.example.aichat.ui.components.LocalGlassContent
import com.example.aichat.ui.components.LocalGlassDark
import com.example.aichat.ui.components.springClickable
import com.example.aichat.ui.screens.ChoiceRow
import com.example.aichat.ui.screens.SettingLabel
import com.example.aichat.ui.screens.SwitchRow
import com.example.aichat.ui.theme.HackedFontFamily
import com.example.aichat.ui.theme.GlitchFontFamily
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * First-run onboarding: five slides in a HorizontalPager. Shown by AppRoot once (flag onboarding_done in DataStore),
 * instead of the chat. It is a separate screen: it reads no chat state and draws no blur.
 * [onFinish] gets true when the user chose «Добавить API» (the caller opens the existing editor), false for «Начать» / «Пропустить».
 */
@Composable
fun OnboardingScreen(onFinish: (openAddApi: Boolean) -> Unit) {
    LiquidGlassBackground {
        OnboardingContent(onFinish)
    }
}

private const val PAGE_COUNT = 5

private data class Service(val name: String, val short: String, val keysUrl: String, val baseUrl: String)

private val SERVICES = listOf(
    Service("Groq", "Groq", "https://console.groq.com/keys", "https://api.groq.com/openai/v1"),
    Service(
        "Google AI Studio (Gemini)", "Gemini", "https://aistudio.google.com/app/apikey",
        "https://generativelanguage.googleapis.com/v1beta/openai/"
    ),
    Service("OpenRouter", "OpenRouter", "https://openrouter.ai/keys", "https://openrouter.ai/api/v1"),
    Service("DeepSeek", "DeepSeek", "https://platform.deepseek.com/api_keys", "https://api.deepseek.com/v1"),
    Service("Mistral", "Mistral", "https://console.mistral.ai/api-keys", "https://api.mistral.ai/v1")
)

private val PrimaryBrush = Brush.linearGradient(listOf(Color(0xFF14B8A6), Color(0xFF2563EB)))

private val CardShape = RoundedCornerShape(20.dp)

/** One row of the service lists on slides 3 and 4, including its divider. Same for both slides. */
private val SERVICE_ROW_H = 76.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OnboardingContent(onFinish: (openAddApi: Boolean) -> Unit) {
    val glassContent = LocalGlassContent.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { PAGE_COUNT })
    val page = pagerState.currentPage
    val last = PAGE_COUNT - 1

    // System Back: one slide back. On the first slide it does nothing, so the app is not left by accident.
    BackHandler(enabled = true) {
        if (page > 0) scope.launch { pagerState.animateScrollToPage(page - 1) }
    }

    CompositionLocalProvider(LocalContentColor provides glassContent) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            // «Пропустить» is on every slide.
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    "Пропустить",
                    fontSize = 14.sp,
                    modifier = Modifier.springClickable { onFinish(false) }.padding(8.dp)
                )
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) { index ->
                when (index) {
                    0 -> PageHero(active = page == 0)
                    1 -> PageHow()
                    2 -> PageKeys()
                    3 -> PageBaseUrl()
                    else -> PageReady(onAddApi = { onFinish(true) })
                }
            }

            // Bottom bar (always visible, outside the pager): dots, then «Назад» (slides 2–5) and the main button.
            Column(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PageDots(current = page, count = PAGE_COUNT)
                BottomButtons(
                    page = page,
                    last = last,
                    onBack = { if (page > 0) scope.launch { pagerState.animateScrollToPage(page - 1) } },
                    onNext = { if (page < last) scope.launch { pagerState.animateScrollToPage(page + 1) } },
                    onStart = { onFinish(false) }
                )
            }
        }
    }
}

// ---------- Slides ----------

private const val SPHERE_COUNT = 6
private val SPHERE_LABELS = listOf("GRK", "GPT", "LLA", "GRQ", "DSK", "ANT")
private val SPHERE_D = 40.dp
private val SPHERE_RING_R = 88.dp
private const val STEP_MS = 600
private const val PAUSE_MS = 1100L
private const val HERO_SAMPLES = 24
private const val HERO_BENDS = 2.5f
private const val HERO_LAG_PEAK = 0.6f
private val TAU = (2.0 * PI).toFloat()

/** True when system animations are off (animator duration scale 0): the hero then stays still. */
private fun reducedMotion(context: Context): Boolean = try {
    android.provider.Settings.Global.getFloat(
        context.contentResolver,
        android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
        1f
    ) == 0f
} catch (e: Exception) {
    false
}

/**
 * Slide 1: neuro-hub icon with six spheres on a ring; one sphere is active at a time (larger, with its monogram).
 * The animation runs only while this slide is shown, and not at all with reduced motion.
 */
@Composable
private fun PageHero(active: Boolean) {
    val context = LocalContext.current
    val reduced = remember { reducedMotion(context) }
    PageColumn {
        Spacer(Modifier.height(24.dp))
        // Keyed by `active`: when the slide leaves, the carousel leaves composition and its coroutines stop.
        if (active && !reduced) HeroCarousel() else HeroStatic()
        Spacer(Modifier.height(8.dp))
        Text("AI ROOM", fontFamily = GlitchFontFamily, fontSize = 36.sp, textAlign = TextAlign.Center)
        Text(
            "Все ИИ в одном месте: чат, агенты, история",
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
            lineHeight = 22.sp
        )
    }
}

/** Carousel: every 1.7 s the group turns by 60° (600 ms), then the next sphere is active and pauses (1.1 s). */
@Composable
private fun HeroCarousel() {
    val group = remember { Animatable(0f) }
    val level = remember { List(SPHERE_COUNT) { Animatable(if (it == 0) 1f else 0f) } }
    val labelAlpha = remember { List(SPHERE_COUNT) { Animatable(if (it == 0) 1f else 0f) } }
    // Lag of the wave: pushed forward while the group turns, then springs back to rest (the lines «trail» the motion).
    val lag = remember { Animatable(0f) }
    val transition = rememberInfiniteTransition(label = "hero")
    // Slow travel of the wave along the lines: one full phase every 6 s.
    val shimmer = transition.animateFloat(
        initialValue = 0f,
        targetValue = TAU,
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing)),
        label = "heroWave"
    )
    // Hub breathing: 0 → 1 → 0 in 3 s (1.5 s each way), in step with the carousel cycle.
    val breath = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "heroBreath"
    )
    LaunchedEffect(Unit) {
        delay(400)
        var current = 0
        while (true) {
            val next = (current + 1) % SPHERE_COUNT
            coroutineScope {
                // The group turns so that sphere `next` reaches the top; the group angle is -60 * step.
                launch { group.animateTo(-60f * (current + 1), tween(STEP_MS, easing = FastOutSlowInEasing)) }
                launch {
                    lag.animateTo(HERO_LAG_PEAK, tween(STEP_MS, easing = FastOutSlowInEasing))
                    lag.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = 200f))
                }
                launch { level[current].animateTo(0f, tween(300)) }
                launch { labelAlpha[current].animateTo(0f, tween(200)) }
                launch { level[next].animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 300f)) }
                launch { labelAlpha[next].animateTo(1f, tween(180)) }
            }
            // A full turn (-360°) looks the same as 0°, so the angle is reset to avoid growing without limit.
            if (next == 0) group.snapTo(0f)
            current = next
            delay(PAUSE_MS)
        }
    }
    HeroScene(group, level, labelAlpha, wave = { shimmer.value + lag.value }, breath = { breath.value })
}

/** Reduced motion or slide not active: the same picture, first sphere active, nothing moves. */
@Composable
private fun HeroStatic() {
    val group = remember { Animatable(0f) }
    val level = remember { List(SPHERE_COUNT) { Animatable(if (it == 0) 1f else 0f) } }
    val labelAlpha = remember { List(SPHERE_COUNT) { Animatable(if (it == 0) 1f else 0f) } }
    // Fixed wave phase and the middle of the breathing range (hub scale 1.00): no movement at all.
    HeroScene(group, level, labelAlpha, wave = { 0.6f }, breath = { 0.5f })
}

/**
 * Hero picture: soft glow, the wavy lines and six spheres on one rotating group, and the breathing hub on top.
 * Everything is read in draw (graphicsLayer / Canvas), so nothing recomposes per frame.
 */
@Composable
private fun HeroScene(
    group: Animatable<Float, AnimationVector1D>,
    level: List<Animatable<Float, AnimationVector1D>>,
    labelAlpha: List<Animatable<Float, AnimationVector1D>>,
    wave: () -> Float,
    breath: () -> Float
) {
    val glowBrush = remember { Brush.radialGradient(listOf(Color(0x5514B8A6), Color.Transparent)) }
    val haloBrush = remember { Brush.radialGradient(listOf(Color(0x9914B8A6), Color.Transparent)) }
    val sphereBrush = remember { Brush.linearGradient(listOf(Color(0xFF14B8A6), Color(0xFF2563EB))) }
    val geom = rememberHeroGeom()
    val hub = rememberHubStyle()
    // Reused paths: rebuilt in place each frame, never re-allocated.
    val linePath = remember { List(SPHERE_COUNT) { Path() } }
    val glowPath = remember { List(SPHERE_COUNT) { Path() } }
    Box(Modifier.size(240.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(240.dp).background(glowBrush, CircleShape))
        // Lines and spheres share one rotating group, so they always turn together.
        Box(
            Modifier.size(240.dp).graphicsLayer { rotationZ = group.value },
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.size(240.dp)) {
                val phase = wave()
                // The active line breathes a little with the hub (85% → 100% of its highlight).
                val pulse = 0.85f + 0.15f * breath()
                for (i in 0 until SPHERE_COUNT) {
                    // a: how much the sphere is active (0..1, follows its growth). lit: the highlight amount of the line.
                    val a = level[i].value.coerceIn(0f, 1f)
                    val lit = a * pulse
                    // Active line straightens a little (amplitude 1 → 0.6).
                    val amp = geom.amp * (1f - 0.4f * a)
                    // Active line is 25% thicker and its halo is wider; inactive lines keep the base width.
                    val widthScale = 1f + 0.25f * lit
                    buildWaveBand(glowPath[i], geom, i, amp, phase, widthScale, geom.glowExtra + geom.haloExtra * lit)
                    buildWaveBand(linePath[i], geom, i, amp, phase, widthScale, 0f)
                    // Halo (alpha 0.22 → 0.42), colour band (0.58 → 0.98), then a near-white core on the active line.
                    drawPath(glowPath[i], brush = geom.brushes[i], alpha = 0.22f + 0.20f * lit)
                    drawPath(linePath[i], brush = geom.brushes[i], alpha = 0.58f + 0.40f * lit)
                    if (lit > 0.01f) drawPath(linePath[i], color = Color.White, alpha = 0.55f * lit)
                }
            }
            for (i in 0 until SPHERE_COUNT) {
                // Sphere i starts at -90° + 60°·i (i = 0 at the top, then clockwise).
                val angle = Math.toRadians(-90.0 + 60.0 * i)
                val cx = (SPHERE_RING_R.value * cos(angle)).dp
                val cy = (SPHERE_RING_R.value * sin(angle)).dp
                HeroSphere(SPHERE_LABELS[i], cx, cy, level[i], labelAlpha[i], group, haloBrush, sphereBrush)
            }
        }
        // Hub on top: the lines start from under it. It breathes (scale 0.94–1.06, alpha 0.85–1.0) and is not rotated.
        Box(
            Modifier
                .size(180.dp)
                .graphicsLayer {
                    val t = breath()
                    val sc = 0.94f + 0.12f * t
                    scaleX = sc
                    scaleY = sc
                    alpha = 0.85f + 0.15f * t
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(hub.glowOuter, hub.outer)
                drawCircle(hub.glowMid, hub.mid)
                drawCircle(hub.glowInner, hub.inner)
                drawCircle(hub.core, hub.coreR + hub.edge)
                // Small 4-ray «spark» in the middle: static, a faint teal-indigo on the white core.
                drawPath(hub.spark, color = Color(0xFF0F766E), alpha = 0.42f)
            }
        }
    }
}

/** Shared geometry of the connecting lines, built once per density. */
private class HeroGeom(
    val ux: FloatArray,
    val uy: FloatArray,
    val c: Float,
    val r: Float,
    val amp: Float,
    val wCenter: Float,
    val wEdge: Float,
    val glowExtra: Float,
    val haloExtra: Float,
    val brushes: List<Brush>
)

@Composable
private fun rememberHeroGeom(): HeroGeom {
    val density = LocalDensity.current
    return remember(density) {
        with(density) {
            val r = SPHERE_RING_R.toPx()
            val c = 120.dp.toPx()
            val ux = FloatArray(SPHERE_COUNT)
            val uy = FloatArray(SPHERE_COUNT)
            for (i in 0 until SPHERE_COUNT) {
                val a = Math.toRadians(-90.0 + 60.0 * i)
                ux[i] = cos(a).toFloat()
                uy[i] = sin(a).toFloat()
            }
            HeroGeom(
                ux = ux,
                uy = uy,
                c = c,
                r = r,
                amp = 9.dp.toPx(),
                wCenter = 6.dp.toPx(),
                wEdge = 3.8.dp.toPx(),
                glowExtra = 5.dp.toPx(),
                haloExtra = 6.dp.toPx(),
                brushes = buildHeroBrushes(r, c)
            )
        }
    }
}

/** One gradient per line: almost white at the centre (alpha 0.9), turning teal → blue at the sphere. */
private fun buildHeroBrushes(r: Float, c: Float): List<Brush> = List(SPHERE_COUNT) { i ->
    val a = Math.toRadians(-90.0 + 60.0 * i)
    Brush.linearGradient(
        colors = listOf(Color.White.copy(alpha = 0.9f), Color(0xFF2ED3B7).copy(alpha = 0.9f), Color(0xFF3B82F6).copy(alpha = 0.85f)),
        start = Offset(c, c),
        end = Offset(c + (r * cos(a)).toFloat(), c + (r * sin(a)).toFloat())
    )
}

/**
 * Wave offset from the straight centre→sphere line at position t (0 = centre, 1 = sphere).
 * Zero at both ends, so the curve starts under the hub and ends under the sphere; 2.5 bends in between.
 */
private fun heroWaveOffset(t: Float, amp: Float, phase: Float): Float =
    amp * sin(PI.toFloat() * t) * sin(TAU * HERO_BENDS * t + phase)

/**
 * Fills [path] with a band along the wavy line i: the width tapers from wCenter (at the hub) to wEdge (at the sphere).
 * Built from two edges (forward and back) into the same Path object; no allocations per frame.
 */
private fun buildWaveBand(path: Path, g: HeroGeom, i: Int, amp: Float, phase: Float, widthScale: Float, extra: Float) {
    path.reset()
    val ux = g.ux[i]
    val uy = g.uy[i]
    val nx = -uy
    val ny = ux
    val e = 0.01f
    for (side in 0..1) {
        for (k in 0..HERO_SAMPLES) {
            val idx = if (side == 0) k else HERO_SAMPLES - k
            val t = idx.toFloat() / HERO_SAMPLES
            val off = heroWaveOffset(t, amp, phase)
            // Slope of the offset gives the local normal of the curve.
            val dOff = (heroWaveOffset(t + e, amp, phase) - heroWaveOffset(t - e, amp, phase)) / (2f * e)
            val tx = ux * g.r + nx * dOff
            val ty = uy * g.r + ny * dOff
            val len = sqrt(tx * tx + ty * ty).coerceAtLeast(1e-3f)
            val lnx = -ty / len
            val lny = tx / len
            val half = (g.wCenter + (g.wEdge - g.wCenter) * t) * widthScale / 2f + extra / 2f
            val sign = if (side == 0) 1f else -1f
            val px = g.c + ux * g.r * t + nx * off
            val py = g.c + uy * g.r * t + ny * off
            val x = px + lnx * half * sign
            val y = py + lny * half * sign
            if (side == 0 && k == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
    }
    path.close()
}

/** Hub style: soft glow layers, the white core (21.6 dp radius, +18% vs before) and the spark. Built once. */
private class HubStyle(
    val outer: Float,
    val mid: Float,
    val inner: Float,
    val coreR: Float,
    val edge: Float,
    val glowOuter: Brush,
    val glowMid: Brush,
    val glowInner: Brush,
    val core: Brush,
    val spark: Path
)

@Composable
private fun rememberHubStyle(): HubStyle {
    val density = LocalDensity.current
    return remember(density) {
        with(density) {
            val coreR = 21.6.dp.toPx()
            val edge = 1.5.dp.toPx()
            val outer = 62.dp.toPx()
            val mid = 44.dp.toPx()
            val inner = 32.dp.toPx()
            val center = 90.dp.toPx()
            // Solid white up to the core edge, then a soft fade over the last 1.5 dp (no hard rim).
            val stop = coreR / (coreR + edge)
            val sr = 6.dp.toPx()
            val k = sr * 0.18f
            val spark = Path().apply {
                moveTo(center, center - sr)
                quadraticBezierTo(center + k, center - k, center + sr, center)
                quadraticBezierTo(center + k, center + k, center, center + sr)
                quadraticBezierTo(center - k, center + k, center - sr, center)
                quadraticBezierTo(center - k, center - k, center, center - sr)
                close()
            }
            HubStyle(
                outer = outer,
                mid = mid,
                inner = inner,
                coreR = coreR,
                edge = edge,
                glowOuter = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.35f), Color.Transparent), radius = outer),
                glowMid = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.15f), Color.Transparent), radius = mid),
                glowInner = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.05f), Color.Transparent), radius = inner),
                core = Brush.radialGradient(
                    colorStops = *arrayOf<Pair<Float, Color>>(0f to Color.White, stop to Color.White, 1f to Color.Transparent),
                    radius = coreR + edge
                ),
                spark = spark
            )
        }
    }
}

@Composable
private fun HeroSphere(
    label: String,
    cx: Dp,
    cy: Dp,
    level: Animatable<Float, AnimationVector1D>,
    labelAlpha: Animatable<Float, AnimationVector1D>,
    group: Animatable<Float, AnimationVector1D>,
    haloBrush: Brush,
    sphereBrush: Brush
) {
    // Soft halo behind the active sphere (gradient only, no blur).
    Box(
        Modifier
            .offset(cx, cy)
            .size(SPHERE_D * 1.6f)
            .graphicsLayer { alpha = level.value.coerceIn(0f, 1f) }
            .background(haloBrush, CircleShape)
    )
    Box(
        Modifier
            .offset(cx, cy)
            .size(SPHERE_D)
            .graphicsLayer {
                // Inactive ≈ 0.62 (about 55% of the active size), active 1.12 (the spring may overshoot a little).
                val s = 0.62f + 0.50f * level.value
                scaleX = s
                scaleY = s
            }
            .clip(CircleShape)
            .background(sphereBrush)
            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            modifier = Modifier.graphicsLayer {
                alpha = labelAlpha.value.coerceIn(0f, 1f)
                rotationZ = -group.value
            },
            color = Color.White,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            letterSpacing = 0.6.sp,
            maxLines = 1,
            softWrap = false
        )
    }
}

/** Slide 2: how it works. Top: title and text. Centre (scrolls if needed): three steps, a small chat mock-up, caption. */
@Composable
private fun PageHow() {
    ZonedColumn(
        top = {
            SectionTitle("Как это работает")
            BodyText("Выберите сервис ИИ, вставьте свой API-ключ — и общайтесь. Ключ хранится только на этом устройстве")
        },
        center = {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StepCard("Добавить API", Icons.Filled.Add, Modifier.weight(1f))
                Text("→", fontSize = 18.sp, textAlign = TextAlign.Center, modifier = Modifier.width(14.dp))
                StepCard("Выбрать модель", Icons.Filled.Tune, Modifier.weight(1f))
                Text("→", fontSize = 18.sp, textAlign = TextAlign.Center, modifier = Modifier.width(14.dp))
                StepCard("Начать чат", Icons.Filled.Chat, Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ChatMockup()
                Text(
                    "Ключ не отправляется никуда, кроме выбранного сервиса",
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    color = LocalContentColor.current.copy(alpha = 0.65f)
                )
            }
        }
    )
}

/**
 * The glass card for the service lists (slides 3 and 4). Its height is a whole number of rows (SERVICE_ROW_H)
 * that fit the free height, so no row is cut in half; longer lists scroll inside the card. Same on both slides.
 */
@Composable
private fun ColumnScope.ServiceListCard(rowContent: @Composable (Service) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
        val fitRows = floor(maxHeight / SERVICE_ROW_H).toInt().coerceIn(1, SERVICES.size)
        GlassSurface(modifier = Modifier.fillMaxWidth().height(SERVICE_ROW_H * fitRows + 16.dp)) {
            Column(
                Modifier
                    .fillMaxSize()
                    .clip(CardShape)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                SERVICES.forEachIndexed { index, service ->
                    Column(Modifier.fillMaxWidth().height(SERVICE_ROW_H)) {
                        if (index > 0) RowDivider()
                        Column(
                            Modifier.fillMaxWidth().weight(1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            rowContent(service)
                        }
                    }
                }
            }
        }
    }
}

/** Slide 3: free key services. Name on the left, «Открыть» pill on the right. */
@Composable
private fun PageKeys() {
    val context = LocalContext.current
    FillColumn {
        SectionTitle("Бесплатные ключи")
        BodyText(
            "Скопируйте ключ на сайте сервиса и вставьте его в настройках AI Room. " +
                "Ключ хранится только на устройстве — можно менять сервис в любой момент.",
            Modifier.heightIn(min = DESC_MIN_H)
        )
        ServiceListCard { service ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    service.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                PillButton("Открыть") { openUrl(context, service.keysUrl) }
            }
        }
    }
}

/** Minimum height of the description under the title on slides 3 and 4 (3 lines x 22 sp), so both cards match. */
private val DESC_MIN_H = 66.dp

/** Slide 4: what a Base URL is, and the address list. Name + «Скопировать» on one line, the full URL below it. */
@Composable
private fun PageBaseUrl() {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    FillColumn {
        SectionTitle("Что такое Base URL?")
        BodyText(
            "Base URL — это адрес сервера выбранного ИИ-сервиса. У каждого сервиса он свой. " +
                "Вставляете адрес в поле Base URL, ключ — в поле API-ключ, и всё готово.",
            Modifier.heightIn(min = DESC_MIN_H)
        )
        ServiceListCard { service ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    service.short,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                PillButton("Скопировать") {
                    clipboard.setText(AnnotatedString(service.baseUrl))
                    Toast.makeText(context, "Скопировано", Toast.LENGTH_SHORT).show()
                }
            }
            Text(
                service.baseUrl,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            )
        }
    }
}

/**
 * «Основные настройки»: the same three controls as in the Settings screen, bound to the same UiPreferences
 * values. A change applies at once across the app (AppRoot reads the same flow), no restart needed.
 */
@Composable
private fun BasicSettingsCard() {
    val context = LocalContext.current
    val uiPrefs = remember(context) { (context.applicationContext as AiChatApplication).container.ui }
    val ui by uiPrefs.settings.collectAsState()
    val glass = LocalGlassContent.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(glass.copy(alpha = 0.08f))
            .border(1.dp, glass.copy(alpha = 0.14f), CardShape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            "Основные настройки",
            fontFamily = GlitchFontFamily,
            style = MaterialTheme.typography.titleMedium,
            color = glass
        )
        Text(
            "Можно изменить позже в настройках",
            style = MaterialTheme.typography.bodySmall,
            color = glass.copy(alpha = 0.7f)
        )
        SettingLabel("Тема")
        ChoiceRow(
            options = listOf("system" to "Системная", "dark" to "Тёмная", "light" to "Светлая"),
            selected = ui.themeMode,
            onSelect = { uiPrefs.setThemeMode(it) }
        )
        SettingLabel("Размер текста в чате")
        ChoiceRow(
            // «Стандарт» (not «Стандартный») so the word fits the segment in the onboarding.
            options = listOf("small" to "Мелкий", "normal" to "Стандарт", "large" to "Крупный"),
            selected = ui.textSize,
            onSelect = { uiPrefs.setTextSize(it) }
        )
        SwitchRow("Вибрация при нажатиях", ui.tapHaptics) { uiPrefs.setTapHaptics(it) }
    }
}

/** Slide 5: ready. Top: title and subtitles. Centre: a compact CTA card, then the basic settings (scrolls if needed). */
@Composable
private fun PageReady(onAddApi: () -> Unit) {
    ZonedColumn(
        top = {
            SectionTitle("Готово")
            BodyText("Последние правки в настройках — и можно начинать")
            BodyText("Все настройки можно изменить позже")
        },
        bottomGap = 24.dp,
        center = {
            GlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(
                    Modifier.fillMaxWidth().padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Добавьте первый API",
                        fontFamily = HackedFontFamily,
                        fontSize = 18.sp,
                        textAlign = TextAlign.Center
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = LocalContentColor.current.copy(alpha = 0.7f)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Конфиденциально",
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            color = LocalContentColor.current.copy(alpha = 0.7f)
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = LocalContentColor.current.copy(alpha = 0.7f)
                        )
                    }
                    PrimaryButton("Добавить", Modifier.fillMaxWidth(), onClick = onAddApi)
                }
            }
            BasicSettingsCard()
        }
    )
}

/**
 * Slide layout with three zones: a fixed top (title, subtitles), a centre that takes the free height and
 * scrolls inside when the content is longer, and the bottom button bar, which lives outside the pager.
 * The centre keeps a 16 dp gap at its end, so the last card can be scrolled fully above the bar.
 */
@Composable
private fun ZonedColumn(
    top: @Composable ColumnScope.() -> Unit,
    bottomGap: Dp = 16.dp,
    center: @Composable ColumnScope.() -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(start = 24.dp, end = 24.dp, top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        top()
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = bottomGap),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = center
        )
    }
}

/**
 * Small static mock-up of the chat: a mini header (menu, title, provider pill «GorqAI ▾») and two bubbles.
 * Colours follow the app palette in both themes.
 */
@Composable
private fun ChatMockup() {
    val glass = LocalGlassContent.current
    val dark = LocalGlassDark.current
    val accent = Color(0xFF2ED3B7)
    val bubbleFill = if (dark) Color(0xFF07111F).copy(alpha = 0.55f) else Color(0xFF102A3C).copy(alpha = 0.85f)
    val gradient = Brush.horizontalGradient(listOf(Color(0xFF14B8A6), Color(0xFF2563EB)))
    GlassSurface(modifier = Modifier.fillMaxWidth(), shape = CardShape) {
        Column(
            Modifier.fillMaxWidth().padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Mini header: menu, title, provider pill.
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Menu, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("AI ROOM", fontFamily = HackedFontFamily, fontSize = 12.sp, modifier = Modifier.weight(1f))
                GlassSurface(shape = RoundedCornerShape(50)) {
                    Row(
                        Modifier.padding(start = 3.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(16.dp).clip(CircleShape).background(gradient),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = Color.White, modifier = Modifier.size(10.dp))
                        }
                        Spacer(Modifier.width(5.dp))
                        Text("GorqAI", fontSize = 10.sp)
                        Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(14.dp))
                    }
                }
            }
            // User bubble, right: mint accent, dark text, small corner bottom-right.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Box(
                    Modifier
                        .widthIn(max = 200.dp)
                        .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 4.dp, bottomStart = 16.dp))
                        .background(accent)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("привет, что умеешь?", fontSize = 12.sp, color = Color(0xFF07111F))
                }
            }
            // Assistant bubble, left: dark translucent glass, small corner bottom-left.
            Row(Modifier.fillMaxWidth()) {
                val shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 4.dp)
                Box(
                    Modifier
                        .widthIn(max = 240.dp)
                        .clip(shape)
                        .background(bubbleFill)
                        .border(1.dp, glass.copy(alpha = 0.12f), shape)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        "Отвечаю, помогаю писать, учу, перевожу, генерирую идеи, анализирую, с чего начнём?",
                        fontSize = 12.sp,
                        color = if (dark) Color(0xFFE6F4F1) else Color(0xFFF2F8FA)
                    )
                }
            }
        }
    }
}

// ---------- Pieces ----------

@Composable
private fun PageColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content
    )
}

/**
 * Slide container that does not scroll: the glass card takes the height left between the text and the
 * button bar (weight), so it is never cut by the screen edge. The bottom gap keeps it above the bar.
 */
@Composable
private fun FillColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, fontFamily = GlitchFontFamily, fontSize = 24.sp, textAlign = TextAlign.Center)
}

@Composable
private fun BodyText(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        textAlign = TextAlign.Center,
        color = LocalContentColor.current.copy(alpha = 0.85f)
    )
}

/** Thin divider between rows of a list card. */
@Composable
private fun RowDivider() {
    HorizontalDivider(
        color = LocalContentColor.current.copy(alpha = 0.10f),
        thickness = 1.dp
    )
}

/** Slide 2 card: fixed size for all three (same width by weight, same height), content centred. */
@Composable
private fun StepCard(label: String, icon: ImageVector, modifier: Modifier) {
    GlassSurface(
        modifier = modifier.height(120.dp),
        shape = CardShape,
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.fillMaxSize().padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(imageVector = icon, contentDescription = null)
            Spacer(Modifier.height(8.dp))
            Text(label, fontSize = 13.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun PageDots(current: Int, count: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { i ->
            val active = i == current
            val dot = Modifier.height(8.dp).width(if (active) 24.dp else 8.dp).clip(CircleShape)
            Box(
                if (active) dot.background(PrimaryBrush)
                else dot.background(LocalContentColor.current.copy(alpha = 0.3f))
            )
        }
    }
}

/** Main action button: teal→blue gradient, 48 dp, pill. */
@Composable
private fun PrimaryButton(text: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .background(PrimaryBrush)
            .springClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Secondary «Назад»: neutral grey, no gradient. Same height and shape as the main button. */
@Composable
private fun SecondaryButton(text: String, modifier: Modifier, onClick: () -> Unit) {
    val dark = LocalGlassDark.current
    Box(
        modifier
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .background(Color(0xFF6B7280).copy(alpha = if (dark) 0.28f else 0.16f))
            .springClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (dark) Color(0xFFC7CDD6) else Color(0xFF4B5563)
        )
    }
}

private val BACK_W = 116.dp

/**
 * Bottom button row. «Назад» grows from 0 to BACK_W (spring) and fades in after 80 ms; the main button takes the
 * rest of the width (weight). The text «Далее» / «Начать» crossfades without changing the button's size or shape.
 */
@Composable
private fun BottomButtons(page: Int, last: Int, onBack: () -> Unit, onNext: () -> Unit, onStart: () -> Unit) {
    val showBack = page > 0
    val backSpring = spring<Dp>(dampingRatio = 0.8f, stiffness = 400f)
    val backWidth by animateDpAsState(if (showBack) BACK_W else 0.dp, animationSpec = backSpring, label = "backWidth")
    val backGap by animateDpAsState(if (showBack) 12.dp else 0.dp, animationSpec = backSpring, label = "backGap")
    val backAlpha by animateFloatAsState(
        targetValue = if (showBack) 1f else 0f,
        animationSpec = tween(200, delayMillis = if (showBack) 80 else 0),
        label = "backAlpha"
    )
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(backWidth).height(48.dp).clipToBounds()) {
            SecondaryButton("Назад", Modifier.width(BACK_W).graphicsLayer { alpha = backAlpha }, onBack)
        }
        Spacer(Modifier.width(backGap))
        Crossfade(
            targetState = page < last,
            modifier = Modifier.weight(1f),
            animationSpec = tween(180),
            label = "mainButton"
        ) { notLast ->
            if (notLast) {
                PrimaryButton("Далее", Modifier.fillMaxWidth(), onNext)
            } else {
                PrimaryButton("Начать", Modifier.fillMaxWidth(), onStart)
            }
        }
    }
}

/** Compact pill used for both «Открыть» (slide 3) and «Скопировать» (slide 4). */
@Composable
private fun PillButton(text: String, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .border(1.dp, LocalContentColor.current.copy(alpha = 0.3f), RoundedCornerShape(50))
            .springClickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(text, fontSize = 13.sp)
    }
}

/** Opens a link in the browser. A failed open shows a toast, never a crash. */
private fun openUrl(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (e: Exception) {
        Toast.makeText(context, "Не удалось открыть ссылку", Toast.LENGTH_SHORT).show()
    }
}
