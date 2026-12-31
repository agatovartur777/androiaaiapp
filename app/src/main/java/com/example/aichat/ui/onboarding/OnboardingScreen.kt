package com.example.aichat.ui.onboarding

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import kotlin.math.floor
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
    Service("Mistral", "Mistral", "https://console.mistral.ai/api-keys", "https://api.mistral.ai/v1"),
    Service("Cerebras", "Cerebras", "https://cloud.cerebras.ai", "https://api.cerebras.ai/v1"),
    Service("Hugging Face", "Hugging Face", "https://huggingface.co/settings/tokens", "https://router.huggingface.co/v1")
)

private val PrimaryBrush = Brush.linearGradient(listOf(Color(0xFF14B8A6), Color(0xFF2563EB)))

private val CardShape = RoundedCornerShape(20.dp)

/** One row of the Base URL list on slide 4, including its divider. */
private val BASE_URL_ROW_H = 60.dp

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
                Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PageDots(current = page, count = PAGE_COUNT)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (page > 0) {
                        SecondaryButton("Назад", Modifier.weight(0.35f)) {
                            scope.launch { pagerState.animateScrollToPage(page - 1) }
                        }
                    }
                    if (page < last) {
                        PrimaryButton("Далее", Modifier.weight(if (page > 0) 0.65f else 1f)) {
                            scope.launch { pagerState.animateScrollToPage(page + 1) }
                        }
                    } else {
                        PrimaryButton("Начать", Modifier.weight(0.65f)) { onFinish(false) }
                    }
                }
            }
        }
    }
}

// ---------- Slides ----------

/** Slide 1: app icon. Only the node ring rotates and stretches; the centre node stays. Runs only while this slide is active. */
@Composable
private fun PageHero(active: Boolean) {
    PageColumn {
        Spacer(Modifier.height(24.dp))
        // Keyed by `active`: when the slide leaves, the animated branch leaves composition and its transitions stop.
        if (active) HeroAnimated() else HeroLayers(scale = 1f, glowAlpha = 1f, orbitAngle = 0f, stretch = 1f)
        Spacer(Modifier.height(8.dp))
        Text("AI ROOM", fontFamily = HackedFontFamily, fontSize = 36.sp, textAlign = TextAlign.Center)
        Text(
            "Все ИИ в одном месте: чат, агенты, история",
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
            lineHeight = 22.sp
        )
    }
}

/**
 * Animated values: whole-icon pulse 0.96↔1.04 (3 s), glow breathing 0.85↔1.0 (3 s),
 * node ring rotation 360° in 16 s (even speed), node ring stretch 0.97↔1.03 (2.6 s).
 */
@Composable
private fun HeroAnimated() {
    val transition = rememberInfiniteTransition(label = "hero")
    val scale by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(3000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "heroScale"
    )
    val glowAlpha by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "heroGlow"
    )
    val orbit by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(16000, easing = LinearEasing)),
        label = "heroOrbit"
    )
    val stretch by transition.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "heroStretch"
    )
    HeroLayers(scale = scale, glowAlpha = glowAlpha, orbitAngle = orbit, stretch = stretch)
}

/**
 * Icon stack: soft radial glow (Compose gradient, no blur) → rotating node ring (`ic_hub_ring`) → static centre
 * node (`ic_hub_center`). Rotation, scale and alpha go through graphicsLayer, so no recomposition per frame.
 */
@Composable
private fun HeroLayers(scale: Float, glowAlpha: Float, orbitAngle: Float, stretch: Float) {
    val glowBrush = remember { Brush.radialGradient(listOf(Color(0x5514B8A6), Color.Transparent)) }
    Box(Modifier.size(240.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(240.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = glowAlpha
                }
                .background(glowBrush, CircleShape)
        )
        Image(
            painter = painterResource(R.drawable.ic_hub_ring),
            contentDescription = null,
            modifier = Modifier
                .size(180.dp)
                .graphicsLayer {
                    rotationZ = orbitAngle
                    scaleX = scale * stretch
                    scaleY = scale * stretch
                }
        )
        Image(
            painter = painterResource(R.drawable.ic_hub_center),
            contentDescription = null,
            modifier = Modifier
                .size(180.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
        )
    }
}

/** Slide 2: how it works. Top: title and text. Centre (scrolls if needed): three steps, a chat mock-up, feature chips. */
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
            ChatMockup()
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FeatureChip(Icons.Filled.Lock, "Ключ хранится только на устройстве", Modifier.weight(1f))
                    FeatureChip(Icons.Filled.Layers, "Несколько API-профилей", Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FeatureChip(Icons.Filled.SmartToy, "Агенты и системные промпты", Modifier.weight(1f))
                    FeatureChip(Icons.Filled.History, "История чатов и поиск", Modifier.weight(1f))
                }
            }
            Text(
                "Ключ не отправляется никуда, кроме выбранного сервиса",
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                color = LocalContentColor.current.copy(alpha = 0.65f)
            )
        }
    )
}

/** Slide 3: free key services in one glass card that fills the free height; the list scrolls inside it. */
@Composable
private fun PageKeys() {
    val context = LocalContext.current
    FillColumn {
        SectionTitle("Бесплатные ключи")
        BodyText("Скопируйте ключ и вставьте его в настройках AI Room")
        GlassSurface(modifier = Modifier.fillMaxWidth().weight(1f)) {
            Column(
                Modifier
                    .fillMaxSize()
                    .clip(CardShape)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                SERVICES.forEachIndexed { index, service ->
                    if (index > 0) RowDivider()
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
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
    }
}

/** Slide 4: what a Base URL is, and one glass card with the address list. Rows are fixed-height. */
@Composable
private fun PageBaseUrl() {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    FillColumn {
        SectionTitle("Что такое Base URL?")
        BodyText(
            "Base URL — это адрес сервера выбранного ИИ-сервиса. У каждого сервиса он свой. " +
                "Вставляете адрес в поле Base URL, ключ — в поле API-ключ, и всё готово."
        )
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            // Whole rows only: the card height is the number of rows that fit (never a row cut in half).
            // Longer lists scroll inside the card.
            val fitRows = floor(maxHeight / BASE_URL_ROW_H).toInt().coerceIn(1, SERVICES.size)
            GlassSurface(modifier = Modifier.fillMaxWidth().height(BASE_URL_ROW_H * fitRows + 16.dp)) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .clip(CardShape)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    SERVICES.forEachIndexed { index, service ->
                        Column(Modifier.fillMaxWidth().height(BASE_URL_ROW_H)) {
                            if (index > 0) RowDivider()
                            Column(
                                Modifier.fillMaxWidth().weight(1f),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(service.short, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        service.baseUrl,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                                    )
                                    PillButton("Скопировать") {
                                        clipboard.setText(AnnotatedString(service.baseUrl))
                                        Toast.makeText(context, "Скопировано", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }
                    }
                }
            }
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
            fontFamily = HackedFontFamily,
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

/** Slide 5: ready. Top: title and subtitles. Centre: the CTA card, then the basic settings (scrolls if needed). */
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
                        "Добавьте ваш первый API ИИ",
                        fontFamily = HackedFontFamily,
                        fontSize = 20.sp,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        "Ключ хранится только на этом устройстве",
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        color = LocalContentColor.current.copy(alpha = 0.7f)
                    )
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
 * Static mock-up of the real chat screen, built from shapes and text (no image assets): header with menu, title and
 * model pill; a user bubble in the accent mint; an assistant bubble on dark glass; the model chip with a glowing
 * border; the input capsule with a gradient send button. Colours follow the app palette in both themes.
 */
@Composable
private fun ChatMockup() {
    val glass = LocalGlassContent.current
    val dark = LocalGlassDark.current
    val accent = Color(0xFF2ED3B7)
    val bubbleFill = if (dark) Color(0xFF07111F).copy(alpha = 0.55f) else Color(0xFF102A3C).copy(alpha = 0.85f)
    val glowEdge = Brush.horizontalGradient(listOf(Color(0xFF14B8A6), Color(0xFF2563EB)))
    GlassSurface(modifier = Modifier.fillMaxWidth(), shape = CardShape) {
        Column(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header: menu, title, model pill with avatar and arrow.
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Menu, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text("AI ROOM", fontFamily = HackedFontFamily, fontSize = 13.sp, modifier = Modifier.weight(1f))
                GlassSurface(shape = RoundedCornerShape(50)) {
                    Row(
                        Modifier.padding(start = 4.dp, end = 8.dp, top = 3.dp, bottom = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(glowEdge),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("GorqAI", fontSize = 11.sp)
                        Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
            // User bubble, right aligned, accent mint, dark text, small corner bottom-right.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Box(
                    Modifier
                        .widthIn(max = 220.dp)
                        .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 4.dp, bottomStart = 18.dp))
                        .background(accent)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("привет, что умеешь?", fontSize = 13.sp, color = Color(0xFF07111F))
                }
            }
            // Assistant bubble, left aligned, translucent glass, light text, small corner bottom-left.
            Row(Modifier.fillMaxWidth()) {
                Box(
                    Modifier
                        .widthIn(max = 260.dp)
                        .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 4.dp))
                        .background(bubbleFill)
                        .border(1.dp, glass.copy(alpha = 0.12f), RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 4.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        "Отвечаю, помогаю писать, учу, перевожу, генерирую идеи, анализирую, решаю задачи.",
                        fontSize = 13.sp,
                        color = if (dark) Color(0xFFE6F4F1) else Color(0xFFF2F8FA)
                    )
                }
            }
            // Model chip: dark pill with a thin teal→blue glowing edge, star on the left, arrow on the right.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF07111F).copy(alpha = 0.85f))
                        .border(1.dp, glowEdge, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = accent, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("openai/gpt-oss-120b", fontSize = 11.sp, color = Color(0xFFE6F4F1))
                    Spacer(Modifier.width(2.dp))
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = Color(0xFFE6F4F1), modifier = Modifier.size(14.dp))
                }
            }
            // Input capsule: translucent, glowing edge, gradient round send button on the right.
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF07111F).copy(alpha = if (dark) 0.35f else 0.10f))
                        .border(1.dp, glowEdge, RoundedCornerShape(50))
                        .padding(start = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text("Сообщение ИИ…", fontSize = 13.sp, color = glass.copy(alpha = 0.6f))
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(glowEdge),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

/** Small glass chip with an icon and a short text. Equal height for a neat 2×2 grid. */
@Composable
private fun FeatureChip(icon: ImageVector, text: String, modifier: Modifier) {
    GlassSurface(modifier = modifier.height(60.dp), shape = RoundedCornerShape(16.dp)) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(text, fontSize = 12.sp, lineHeight = 15.sp)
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
    Text(text, fontFamily = HackedFontFamily, fontSize = 24.sp, textAlign = TextAlign.Center)
}

@Composable
private fun BodyText(text: String) {
    Text(
        text,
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
