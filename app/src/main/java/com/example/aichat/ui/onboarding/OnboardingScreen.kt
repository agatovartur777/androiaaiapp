package com.example.aichat.ui.onboarding

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.aichat.R
import com.example.aichat.ui.components.GlassSurface
import com.example.aichat.ui.components.LiquidGlassBackground
import com.example.aichat.ui.components.LocalGlassContent
import com.example.aichat.ui.components.springClickable
import com.example.aichat.ui.theme.HackedFontFamily
import kotlinx.coroutines.launch

/**
 * First-run onboarding: five slides in a HorizontalPager. Shown by AppRoot once (flag onboarding_done in DataStore),
 * instead of the chat. It is a separate screen: it reads no chat state and draws no blur.
 * [onFinish] gets true when the user chose «Добавить API» (the caller opens the editor), false for «Начать» / «Пропустить».
 */
@Composable
fun OnboardingScreen(onFinish: (openAddApi: Boolean) -> Unit) {
    LiquidGlassBackground {
        OnboardingContent(onFinish)
    }
}

private const val PAGE_COUNT = 5

private data class Service(
    val name: String,
    val short: String,
    val keysUrl: String,
    val baseUrl: String,
    val badge: String,
    val badgeColor: Color
)

private val SERVICES = listOf(
    Service("Groq", "Groq", "https://console.groq.com/keys", "https://api.groq.com/openai/v1", "Gq", Color(0xFFF55036)),
    Service(
        "Google AI Studio (Gemini)", "Gemini", "https://aistudio.google.com/app/apikey",
        "https://generativelanguage.googleapis.com/v1beta/openai/", "Ge", Color(0xFF4285F4)
    ),
    Service("OpenRouter", "OpenRouter", "https://openrouter.ai/keys", "https://openrouter.ai/api/v1", "OR", Color(0xFF6366F1)),
    Service("DeepSeek", "DeepSeek", "https://platform.deepseek.com/api_keys", "https://api.deepseek.com/v1", "DS", Color(0xFF2563EB)),
    Service("Mistral", "Mistral", "https://console.mistral.ai/api-keys", "https://api.mistral.ai/v1", "Mi", Color(0xFFF97316)),
    Service("Cerebras", "Cerebras", "https://cloud.cerebras.ai", "https://api.cerebras.ai/v1", "Ce", Color(0xFFEF4444)),
    Service(
        "Hugging Face", "Hugging Face", "https://huggingface.co/settings/tokens",
        "https://router.huggingface.co/v1", "HF", Color(0xFFEAB308)
    )
)

private val PrimaryBrush = Brush.linearGradient(listOf(Color(0xFF14B8A6), Color(0xFF2563EB)))

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OnboardingContent(onFinish: (openAddApi: Boolean) -> Unit) {
    val glassContent = LocalGlassContent.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { PAGE_COUNT })
    val page = pagerState.currentPage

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
                    0 -> PageHero()
                    1 -> PageHow()
                    2 -> PageKeys()
                    3 -> PageBaseUrl()
                    else -> PageReady()
                }
            }

            // Bottom: dots, then «Далее» on slides 1–4, or «Добавить API» / «Начать» on the last slide.
            Column(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PageDots(current = page, count = PAGE_COUNT)
                if (page < PAGE_COUNT - 1) {
                    GradientButton("Далее", Modifier.fillMaxWidth()) {
                        scope.launch { pagerState.animateScrollToPage(page + 1) }
                    }
                } else {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        GlassButton("Добавить API", Modifier.weight(1f)) { onFinish(true) }
                        GradientButton("Начать", Modifier.weight(1f)) { onFinish(false) }
                    }
                }
            }
        }
    }
}

// ---------- Slides ----------

/** Slide 1: app icon with a soft glow (no blur), glitch title. */
@Composable
private fun PageHero() {
    PageColumn {
        Spacer(Modifier.height(24.dp))
        Box(Modifier.size(240.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(240.dp)
                    .background(Brush.radialGradient(listOf(Color(0x5514B8A6), Color.Transparent)), CircleShape)
            )
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier.size(180.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "AI ROOM",
            fontFamily = HackedFontFamily,
            fontSize = 36.sp,
            textAlign = TextAlign.Center
        )
        Text(
            "Все ИИ в одном месте: чат, агенты, история",
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
            lineHeight = 22.sp
        )
    }
}

/** Slide 2: how it works, three steps. */
@Composable
private fun PageHow() {
    PageColumn {
        Spacer(Modifier.height(24.dp))
        SectionTitle("Как это работает")
        BodyText("Выберите сервис ИИ, вставьте свой API-ключ — и общайтесь. Ключ хранится только на этом устройстве")
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StepCard("Добавить API", Icons.Filled.Add, Modifier.weight(1f))
            Text("→", fontSize = 18.sp)
            StepCard("Выбрать модель", Icons.Filled.Tune, Modifier.weight(1f))
            Text("→", fontSize = 18.sp)
            StepCard("Чат", Icons.Filled.Chat, Modifier.weight(1f))
        }
    }
}

/** Slide 3: free key services, each with «Открыть». */
@Composable
private fun PageKeys() {
    val context = LocalContext.current
    PageColumn {
        Spacer(Modifier.height(24.dp))
        SectionTitle("Бесплатные ключи")
        BodyText("Скопируйте ключ и вставьте его в настройках AI Room")
        SERVICES.forEach { service ->
            GlassSurface(modifier = Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ServiceBadge(service)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(service.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            service.keysUrl.removePrefix("https://"),
                            fontSize = 12.sp,
                            color = LocalContentColor.current.copy(alpha = 0.7f)
                        )
                    }
                    PillButton("Открыть") { openUrl(context, service.keysUrl) }
                }
            }
        }
    }
}

/** Slide 4: what a Base URL is, with a scrollable list of addresses and copy buttons. */
@Composable
private fun PageBaseUrl() {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    PageColumn {
        Spacer(Modifier.height(24.dp))
        SectionTitle("Что такое Base URL?")
        BodyText(
            "Base URL — это адрес сервера выбранного ИИ-сервиса. У каждого сервиса он свой. " +
                "Вставляете адрес в поле Base URL, ключ — в поле API-ключ, и всё готово."
        )
        Spacer(Modifier.height(4.dp))
        GlassSurface(modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp)) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SERVICES.forEach { service ->
                    Column(Modifier.fillMaxWidth()) {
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

/** Slide 5: ready. The buttons are in the bottom bar; here is the collapsible free-keys block. */
@Composable
private fun PageReady() {
    val context = LocalContext.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    PageColumn {
        Spacer(Modifier.height(24.dp))
        SectionTitle("Готово")
        BodyText("Добавьте API-ключ и начните диалог. Все настройки можно изменить позже.")
        Spacer(Modifier.height(4.dp))
        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .springClickable { expanded = !expanded }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Где взять бесплатный ключ",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null
                    )
                }
                AnimatedVisibility(
                    visible = expanded,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SERVICES.forEach { service ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    service.name,
                                    fontSize = 14.sp,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                PillButton("Открыть") { openUrl(context, service.keysUrl) }
                            }
                        }
                    }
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
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        fontFamily = HackedFontFamily,
        fontSize = 24.sp,
        textAlign = TextAlign.Center
    )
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

@Composable
private fun StepCard(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier) {
    GlassSurface(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 18.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null)
            Text(label, fontSize = 13.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun ServiceBadge(service: Service) {
    Box(
        Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(service.badgeColor.copy(alpha = 0.9f)),
        contentAlignment = Alignment.Center
    ) {
        Text(service.badge, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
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

@Composable
private fun GradientButton(text: String, modifier: Modifier, onClick: () -> Unit) {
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

@Composable
private fun GlassButton(text: String, modifier: Modifier, onClick: () -> Unit) {
    GlassSurface(
        modifier = modifier.height(48.dp),
        onClick = onClick,
        shape = RoundedCornerShape(50),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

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
