package com.example.aichat.ui.screens

import androidx.compose.animation.AnimatedVisibility
import com.example.aichat.ui.components.screenEnter
import com.example.aichat.ui.components.screenExit
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import kotlin.math.roundToInt
import kotlin.math.floor
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.aichat.BuildConfig
import com.example.aichat.data.settings.ApiProvider
import com.example.aichat.ui.SettingsViewModel
import com.example.aichat.ui.components.LiquidGlassBackground
import com.example.aichat.ui.components.LocalGlassContent
import com.example.aichat.ui.components.glassContentForTheme
import com.example.aichat.ui.components.ProviderCard
import com.example.aichat.ui.components.springClickable
import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.platform.LocalContext
import com.example.aichat.CrashLog
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.sp
import com.example.aichat.AiChatApplication
import com.example.aichat.data.settings.UiSettings
import com.example.aichat.ui.ChatViewModel
import com.example.aichat.ui.theme.HackedFontFamily
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.aichat.data.backup.BackupFile
import com.example.aichat.ui.DataStats
import com.example.aichat.ui.backupErrorText
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** What the editor dialog is currently editing. */
private class EditorRequest(val provider: ApiProvider, val isNew: Boolean)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenAgents: () -> Unit,
    // Entry from the onboarding: opens the same «Добавить API» editor once, then reports back.
    autoOpenAddApi: Boolean = false,
    onAutoOpenAddApiHandled: () -> Unit = {},
    viewModel: SettingsViewModel = viewModel()
) {
    val providers by viewModel.providers.collectAsStateWithLifecycle()
    val glassContent = glassContentForTheme()
    var editor by remember { mutableStateOf<EditorRequest?>(null) }
    // Drives the open/close animation; `editor` keeps the content alive while it plays out.
    var editorVisible by remember { mutableStateOf(false) }
    LaunchedEffect(autoOpenAddApi) {
        if (autoOpenAddApi) {
            editor = EditorRequest(provider = ApiProvider(name = "Новый API", baseUrl = "https://"), isNew = true)
            editorVisible = true
            onAutoOpenAddApiHandled()
        }
    }
    val context = LocalContext.current
    var showLog by remember { mutableStateOf(false) }
    var crashReport by remember { mutableStateOf(CrashLog.read(context)) }
    val uiPrefs = remember(context) { (context.applicationContext as AiChatApplication).container.ui }
    val ui by uiPrefs.settings.collectAsStateWithLifecycle()
    // Same ChatViewModel instance as the chat screen (activity scope), so clearing history updates the chat too.
    val chatVm: ChatViewModel = viewModel()
    var confirmClear by remember { mutableStateOf(false) }
    val dataStats by viewModel.dataStats.collectAsStateWithLifecycle()
    val snackbarState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    // The backup file picked for import, waiting for the user's confirmation.
    var pendingImport by remember { mutableStateOf<BackupFile?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) scope.launch { snackbarState.showSnackbar(viewModel.exportTo(uri)) }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            viewModel.readBackup(uri)
                .onSuccess { pendingImport = it }
                .onFailure { snackbarState.showSnackbar(backupErrorText(it)) }
        }
    }

    LiquidGlassBackground {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            "НАСТРОЙКИ",
                            color = glassContent,
                            fontFamily = HackedFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    actions = {
                        ErrorLogButton(
                            hasError = crashReport != null,
                            onClick = { showLog = true }
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Назад",
                                tint = glassContent
                            )
                        }
                    }
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "apiSection") {
                    SectionCard {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "API-ПРОВАЙДЕРЫ",
                                    modifier = Modifier.fillMaxWidth(),
                                    fontFamily = HackedFontFamily,
                                    style = MaterialTheme.typography.titleLarge,
                                    textAlign = TextAlign.Center,
                                    color = glassContent
                                )
                                Text(
                                    "выберите провайдера нажатием на карточку",
                                    modifier = Modifier.fillMaxWidth(),
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center,
                                    color = glassContent.copy(alpha = 0.7f)
                                )
                                Text(
                                    "модель выбирается в чате снизу",
                                    modifier = Modifier.fillMaxWidth(),
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center,
                                    color = glassContent.copy(alpha = 0.7f)
                                )
                            }
                            AddApiButton(
                                onClick = {
                                    editor = EditorRequest(
                                        provider = ApiProvider(name = "Новый API", baseUrl = "https://"),
                                        isNew = true
                                    )
                                    editorVisible = true
                                }
                            )
                            AgentsEntryButton(onClick = onOpenAgents)
                            if (providers.isEmpty()) EmptyApiState()
                            providers.forEach { provider ->
                                ProviderCard(
                                    provider = provider,
                                    onActivate = { viewModel.setActive(provider.id) },
                                    onEdit = {
                                        editor = EditorRequest(provider = provider, isNew = false)
                                        editorVisible = true
                                    },
                                    onDelete = { viewModel.delete(provider.id) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                item(key = "prefs") {
                    PreferencesCard(
                        ui = ui,
                        onTheme = { uiPrefs.setThemeMode(it) },
                        onTextSize = { uiPrefs.setTextSize(it) },
                        onAutoScroll = { uiPrefs.setAutoScroll(it) },
                        onTapHaptics = { uiPrefs.setTapHaptics(it) },
                        onTypeHaptics = { uiPrefs.setTypeHaptics(it) }
                    )
                }

                item(key = "data") {
                    DataCard(
                        stats = dataStats,
                        onExport = { exportLauncher.launch(backupFileName()) },
                        onImport = { importLauncher.launch(arrayOf("application/json")) },
                        onClearHistory = { confirmClear = true }
                    )
                }

                item(key = "version") {
                    Spacer(Modifier.padding(4.dp))
                    Text(
                        text = "Версия ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        color = glassContent.copy(alpha = 0.5f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        if (confirmClear) {
            AlertDialog(
                onDismissRequest = { confirmClear = false },
                title = { Text("Очистить историю чатов?") },
                text = { Text("Все сохранённые чаты будут удалены. API-профили не затронутся.") },
                confirmButton = {
                    TextButton(onClick = {
                        chatVm.clearHistory()
                        confirmClear = false
                    }) { Text("Очистить") }
                },
                dismissButton = {
                    TextButton(onClick = { confirmClear = false }) { Text("Отмена") }
                }
            )
        }

        pendingImport?.let { file ->
            AlertDialog(
                onDismissRequest = { pendingImport = null },
                title = { Text("Импорт данных") },
                text = {
                    Text(
                        "Импорт заменит текущие чаты, агентов и настройки. " +
                            "API-ключи для совпадающих провайдеров сохранятся. Продолжить?"
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        pendingImport = null
                        scope.launch {
                            val message = if (chatVm.state.value.isStreaming) {
                                "Дождитесь окончания ответа ИИ и импортируйте снова"
                            } else {
                                viewModel.applyBackup(file).also { chatVm.startNewChat() }
                            }
                            snackbarState.showSnackbar(message)
                        }
                    }) { Text("Импортировать") }
                },
                dismissButton = {
                    TextButton(onClick = { pendingImport = null }) { Text("Отмена") }
                }
            )
        }

        if (showLog) {
            ErrorLogSheet(
                report = crashReport,
                onCopy = { text ->
                    context.getSystemService(ClipboardManager::class.java)
                        ?.setPrimaryClip(ClipData.newPlainText("Лог ошибок", text))
                },
                onClear = {
                    CrashLog.clear(context)
                    crashReport = null
                },
                onDismiss = { showLog = false }
            )
        }

        AnimatedVisibility(
            visible = editorVisible,
            modifier = Modifier.fillMaxSize(),
            enter = screenEnter(forward = true),
            exit = screenExit(forward = false)
        ) {
            editor?.let { request ->
                ProviderEditorScreen(
                    initial = request.provider,
                    isNew = request.isNew,
                    onDismiss = { editorVisible = false },
                    onSave = { saved ->
                        viewModel.save(saved, request.isNew)
                        editorVisible = false
                    }
                )
            }
        }
    }
}

/** Shown when no API profile has been added yet: a glass plate with a short hint (the add button is above). */
@Composable
private fun EmptyApiState() {
    val glass = LocalGlassContent.current
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(glass.copy(alpha = 0.06f))
            .border(1.dp, glass.copy(alpha = 0.12f), shape)
            .padding(horizontal = 16.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            "Пока нет API. Добавьте первый сервис",
            style = MaterialTheme.typography.bodyMedium,
            color = glass.copy(alpha = 0.85f),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AddApiButton(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF14B8A6), Color(0xFF2563EB), Color(0xFF3B82F6))
                )
            )
            .springClickable(onClick = onClick)
            .padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White)
        Spacer(Modifier.width(8.dp))
        Text(
            "Добавить API",
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.titleMedium
        )
    }
}

/**
 * Small glass-style badge in the top bar. Red when there is a logged error, dimmed otherwise.
 * Tapping it opens [ErrorLogSheet] content; it is never a large button.
 */
@Composable
private fun ErrorLogButton(hasError: Boolean, onClick: () -> Unit) {
    val glass = LocalGlassContent.current
    Box(
        Modifier
            .padding(end = 8.dp)
            .size(30.dp)
            .clip(CircleShape)
            .background(
                if (hasError) Color(0xFFEF4444).copy(alpha = 0.85f) else glass.copy(alpha = 0.10f)
            )
            .border(1.dp, glass.copy(alpha = if (hasError) 0.35f else 0.18f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.BugReport,
            contentDescription = "Лог ошибок",
            tint = if (hasError) Color.White else glass.copy(alpha = 0.45f),
            modifier = Modifier.size(16.dp)
        )
    }
}

/** Bottom sheet with the last error/crash log: copy and clear. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ErrorLogSheet(
    report: String?,
    onCopy: (String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("ДИАГНОСТИКА", fontFamily = HackedFontFamily, style = MaterialTheme.typography.titleMedium)
            if (report == null) {
                Text(
                    "Ошибок не зафиксировано",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(
                    Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    SelectionContainer {
                        Text(report, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { onCopy(report) }) { Text("Скопировать") }
                    TextButton(onClick = onClear) { Text("Очистить") }
                }
            }
        }
    }
}

/** Interface settings: theme, text size, auto-scroll, haptics, clear history. Applied at once. */
@Composable
private fun PreferencesCard(
    ui: UiSettings,
    onTheme: (String) -> Unit,
    onTextSize: (String) -> Unit,
    onAutoScroll: (Boolean) -> Unit,
    onTapHaptics: (Boolean) -> Unit,
    onTypeHaptics: (Boolean) -> Unit
) {
    val glass = LocalGlassContent.current
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(glass.copy(alpha = 0.08f))
            .border(1.dp, glass.copy(alpha = 0.14f), shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "НАСТРОЙКИ ЧАТА",
            fontFamily = HackedFontFamily,
            style = MaterialTheme.typography.titleMedium,
            color = glass
        )
        SettingLabel("Тема")
        ChoiceRow(
            options = listOf("system" to "Системная", "dark" to "Тёмная", "light" to "Светлая"),
            selected = ui.themeMode,
            onSelect = onTheme
        )
        SettingLabel("Размер текста в чате")
        ChoiceRow(
            options = listOf("small" to "Мелкий", "normal" to "Стандартный", "large" to "Крупный"),
            selected = ui.textSize,
            onSelect = onTextSize
        )
        SwitchRow("Автоскролл при генерации", ui.autoScroll, onAutoScroll)
        SwitchRow("Вибрация при нажатиях", ui.tapHaptics, onTapHaptics)
        SwitchRow("Вибрация во время ответа ИИ", ui.typeHaptics, onTypeHaptics)
    }
}

@Composable
internal fun SettingLabel(text: String) {
    val glass = LocalGlassContent.current
    Text(text, style = MaterialTheme.typography.bodySmall, color = glass.copy(alpha = 0.7f))
}

@Composable
internal fun ChoiceRow(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    val glass = LocalGlassContent.current
    val density = LocalDensity.current
    val padPx = with(density) { 4.dp.toPx() }
    val gapPx = with(density) { 4.dp.toPx() }
    val radiusPx = with(density) { 12.dp.toPx() }
    val scope = rememberCoroutineScope()
    val count = options.size
    val selectedIndex = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    // Measured width of the whole control (padding included). 0 until the first layout.
    var widthPx by remember { mutableStateOf(0) }
    val itemW = if (widthPx > 0) (widthPx - 2 * padPx - (count - 1) * gapPx) / count else 0f
    val step = itemW + gapPx
    fun xFor(index: Int): Float = padPx + index * step
    val minX = padPx
    val maxX = padPx + (count - 1) * step
    // The pill's left edge. At rest it sits exactly under the selected option; while dragging, dragX follows the finger.
    val pillX = remember { Animatable(0f) }
    var dragX by remember { mutableStateOf<Float?>(null) }
    var placed by remember { mutableStateOf(false) }

    // Selection changed from outside (or by a tap): glide to the option. The first placement is instant.
    LaunchedEffect(selectedIndex, widthPx) {
        if (widthPx <= 0) return@LaunchedEffect
        val target = xFor(selectedIndex)
        if (!placed) {
            pillX.snapTo(target)
            placed = true
        } else if (dragX == null) {
            pillX.animateTo(target, tween(durationMillis = 230, easing = FastOutSlowInEasing))
        }
    }

    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(glass.copy(alpha = 0.06f))
            .onSizeChanged { widthPx = it.width }
            .drawBehind {
                if (widthPx <= 0) return@drawBehind
                val x = dragX ?: pillX.value
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(Color(0xFF14B8A6), Color(0xFF2563EB)),
                        startX = x,
                        endX = x + itemW
                    ),
                    topLeft = Offset(x, padPx),
                    size = Size(itemW, size.height - 2 * padPx),
                    cornerRadius = CornerRadius(radiusPx)
                )
            }
            // Tap: the option under the finger is selected; the pill glides there through the effect above.
            .pointerInput(options, widthPx, selected) {
                detectTapGestures(onTap = { offset ->
                    if (step <= 0f) return@detectTapGestures
                    val index = floor((offset.x - padPx) / step).toInt().coerceIn(0, count - 1)
                    val key = options[index].first
                    if (key != selected) onSelect(key)
                })
            }
            // Drag: the pill follows the finger (no animation while dragging); on release it snaps to the nearest option.
            .pointerInput(options, widthPx, selected) {
                detectHorizontalDragGestures(
                    onDragStart = { dragX = pillX.value },
                    onHorizontalDrag = { change, amount ->
                        change.consume()
                        dragX = ((dragX ?: pillX.value) + amount).coerceIn(minX, maxX)
                    },
                    onDragEnd = {
                        val x = dragX ?: pillX.value
                        val index = if (step > 0f) ((x - padPx) / step).roundToInt().coerceIn(0, count - 1) else selectedIndex
                        scope.launch {
                            pillX.snapTo(x)          // hand over from the finger to the animation without a jump
                            dragX = null
                            pillX.animateTo(xFor(index), tween(durationMillis = 230, easing = FastOutSlowInEasing))
                        }
                        val key = options[index].first
                        if (key != selected) onSelect(key)
                    },
                    onDragCancel = {
                        scope.launch {
                            pillX.snapTo(dragX ?: pillX.value)
                            dragX = null
                            pillX.animateTo(xFor(selectedIndex), tween(durationMillis = 230, easing = FastOutSlowInEasing))
                        }
                    }
                )
            }
    ) {
        Row(
            Modifier.fillMaxWidth().padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { index, (key, label) ->
                val active = index == selectedIndex
                val textColor by animateColorAsState(
                    targetValue = if (active) Color.White else glass,
                    animationSpec = tween(durationMillis = 230, easing = FastOutSlowInEasing),
                    label = "choiceText"
                )
                Box(
                    Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelLarge,
                        color = textColor
                    )
                }
            }
        }
    }
}

@Composable
internal fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val glass = LocalGlassContent.current
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            modifier = Modifier.weight(1f),
            color = glass,
            style = MaterialTheme.typography.bodyMedium
        )
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/**
 * «ДАННЫЕ»: a glass card after «НАСТРОЙКИ ЧАТА». Subtitle with the counts, JSON export and import,
 * and clearing the chat history (the confirmation dialog lives in the screen).
 */
@Composable
private fun DataCard(
    stats: DataStats?,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onClearHistory: () -> Unit
) {
    val glass = LocalGlassContent.current
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(glass.copy(alpha = 0.08f))
            .border(1.dp, glass.copy(alpha = 0.14f), shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "ДАННЫЕ",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                fontFamily = HackedFontFamily,
                style = MaterialTheme.typography.titleMedium,
                color = glass
            )
            Text(
                dataStatsLine(stats),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall,
                color = glass.copy(alpha = 0.65f)
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DataActionButton(
                label = "Экспорт",
                icon = Icons.Filled.FileUpload,
                onClick = onExport,
                modifier = Modifier.weight(1f)
            )
            DataActionButton(
                label = "Импорт",
                icon = Icons.Filled.FileDownload,
                onClick = onImport,
                modifier = Modifier.weight(1f)
            )
        }
        Text(
            "API-ключи не экспортируются",
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall,
            color = glass.copy(alpha = 0.6f)
        )
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                .clickable(onClick = onClearHistory)
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("Очистить историю чатов", color = Color(0xFFEF4444))
        }
    }
}

/** One of the two equal buttons in «ДАННЫЕ»: same neutral gradient as «Агенты», 52 dp high, 20 dp radius. */
@Composable
private fun DataActionButton(label: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF3D5A6E), Color(0xFF2B3F52))
                )
            )
            .springClickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            label,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.titleMedium
        )
    }
}

/** «N чатов | M сообщений | K агентов», or «пока пусто» when there is nothing yet. */
private fun dataStatsLine(stats: DataStats?): String = when {
    stats == null -> ""
    stats.chats == 0 && stats.messages == 0 && stats.agents == 0 -> "пока пусто"
    else -> listOf(
        plural(stats.chats, "чат", "чата", "чатов"),
        plural(stats.messages, "сообщение", "сообщения", "сообщений"),
        plural(stats.agents, "агент", "агента", "агентов")
    ).joinToString(" | ")
}

/** Russian plural: 1 чат, 2 чата, 5 чатов, 11 чатов, 21 чат. */
private fun plural(n: Int, one: String, few: String, many: String): String {
    val mod10 = n % 10
    val mod100 = n % 100
    val word = when {
        mod10 == 1 && mod100 != 11 -> one
        mod10 in 2..4 && mod100 !in 12..14 -> few
        else -> many
    }
    return "$n $word"
}

/** Suggested file name for the export: airoom-backup-YYYY-MM-DD.json (local date). */
private fun backupFileName(): String =
    "airoom-backup-" + SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) + ".json"

/** Neutral (grey-indigo) entry to the agents screen, placed right below «+ Добавить API». */
@Composable
private fun AgentsEntryButton(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF3D5A6E), Color(0xFF2B3F52))
                )
            )
            .springClickable(onClick = onClick)
            .padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Person, contentDescription = null, tint = Color.White)
        Spacer(Modifier.width(8.dp))
        Text(
            "Агенты",
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.titleMedium
        )
    }
}

/** Same glass plate as [PreferencesCard]: groups the whole API-provider block into one card. */
@Composable
private fun SectionCard(content: @Composable () -> Unit) {
    val glass = LocalGlassContent.current
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(glass.copy(alpha = 0.08f))
            .border(1.dp, glass.copy(alpha = 0.14f), shape)
            .padding(16.dp)
    ) {
        content()
    }
}
