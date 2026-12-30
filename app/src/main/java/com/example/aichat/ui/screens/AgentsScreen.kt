package com.example.aichat.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.aichat.data.model.normalizeModelId
import com.example.aichat.data.settings.AGENT_PROMPT_MAX
import com.example.aichat.data.settings.Agent
import com.example.aichat.data.settings.ApiProvider
import com.example.aichat.ui.AgentsViewModel
import com.example.aichat.ui.components.LiquidGlassBackground
import com.example.aichat.ui.components.LocalGlassContent
import com.example.aichat.ui.components.LocalGlassDark
import com.example.aichat.ui.components.glassContentForTheme
import com.example.aichat.ui.components.springClickable
import com.example.aichat.ui.theme.HackedFontFamily

/** Agents list: create, edit, delete, and tap a card to make it the active agent. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentsScreen(
    onBack: () -> Unit,
    onCreate: () -> Unit,
    onEdit: (String) -> Unit,
    viewModel: AgentsViewModel = viewModel()
) {
    val agents by viewModel.agents.collectAsStateWithLifecycle()
    val activeId by viewModel.activeAgentId.collectAsStateWithLifecycle()
    val providers by viewModel.providers.collectAsStateWithLifecycle()
    val glassContent = glassContentForTheme()
    var toDelete by remember { mutableStateOf<Agent?>(null) }
    BackHandler(onBack = onBack)

    LiquidGlassBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            "АГЕНТЫ",
                            color = glassContent,
                            fontFamily = HackedFontFamily,
                            letterSpacing = 2.sp
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        navigationIconContentColor = glassContent,
                        titleContentColor = glassContent
                    ),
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
                item(key = "create") {
                    CreateAgentButton(onClick = onCreate)
                }

                if (agents.isEmpty()) {
                    item(key = "empty") {
                        Text(
                            "Агентов пока нет. Агент — это свой API, модель, системный промпт и температура.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = glassContent.copy(alpha = 0.7f),
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }

                items(agents, key = { it.id }) { agent ->
                    AgentCard(
                        agent = agent,
                        providerName = providers.firstOrNull { it.id == agent.providerId }?.name ?: "API удалён",
                        active = agent.id == activeId,
                        onActivate = { viewModel.activate(agent.id) },
                        onEdit = { onEdit(agent.id) },
                        onDelete = { toDelete = agent }
                    )
                }
            }
        }

        toDelete?.let { agent ->
            AlertDialog(
                onDismissRequest = { toDelete = null },
                title = { Text("Удалить агента?") },
                text = { Text("«${agent.name}» будет удалён. API-профиль не затронется.") },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.delete(agent.id)
                        toDelete = null
                    }) { Text("Удалить") }
                },
                dismissButton = {
                    TextButton(onClick = { toDelete = null }) { Text("Отмена") }
                }
            )
        }
    }
}

/** Create or edit one agent. [agentId] is null for a new agent. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentEditorScreen(
    agentId: String?,
    onDone: () -> Unit,
    viewModel: AgentsViewModel = viewModel()
) {
    val agents by viewModel.agents.collectAsStateWithLifecycle()
    val providers by viewModel.providers.collectAsStateWithLifecycle()
    val glassContent = glassContentForTheme()
    BackHandler(onBack = onDone)

    val existing = agentId?.let { id -> agents.firstOrNull { it.id == id } }
    // While the list of agents loads, wait; if the agent is really gone, leave the editor.
    val waiting = agentId != null && existing == null
    LaunchedEffect(waiting, agents) {
        if (waiting && agents.isNotEmpty()) onDone()
    }

    LiquidGlassBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            if (existing == null) "НОВЫЙ АГЕНТ" else "АГЕНТ",
                            color = glassContent,
                            fontFamily = HackedFontFamily,
                            letterSpacing = 2.sp
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        navigationIconContentColor = glassContent,
                        titleContentColor = glassContent
                    ),
                    navigationIcon = {
                        IconButton(onClick = onDone) {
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
            if (waiting) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Загрузка…", color = glassContent.copy(alpha = 0.7f))
                }
            } else {
                AgentForm(
                    initial = existing,
                    providers = providers,
                    viewModel = viewModel,
                    onCancel = onDone,
                    onSave = { agent ->
                        viewModel.save(agent)
                        onDone()
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                )
            }
        }
    }
}

@Composable
private fun AgentForm(
    initial: Agent?,
    providers: List<ApiProvider>,
    viewModel: AgentsViewModel,
    onCancel: () -> Unit,
    onSave: (Agent) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassContent.current
    var name by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var description by remember(initial?.id) { mutableStateOf(initial?.description.orEmpty()) }
    var providerId by remember(initial?.id) { mutableStateOf(initial?.providerId.orEmpty()) }
    var model by remember(initial?.id) { mutableStateOf(initial?.model.orEmpty()) }
    var prompt by remember(initial?.id) { mutableStateOf(initial?.systemPrompt.orEmpty()) }
    var temperature by remember(initial?.id) { mutableStateOf(initial?.temperature ?: 0.7f) }

    val selectedProvider = providers.firstOrNull { it.id == providerId }
    val models by viewModel.models.collectAsStateWithLifecycle()
    val modelsForSelected = selectedProvider != null && models.providerId == selectedProvider.id

    // Load the model list of the chosen profile once per selection (also when an agent is opened).
    LaunchedEffect(selectedProvider?.id) {
        val provider = selectedProvider
        if (provider != null && viewModel.models.value.providerId != provider.id) {
            viewModel.loadModels(provider)
        }
    }

    val canSave = name.isNotBlank() && selectedProvider != null && model.isNotBlank()

    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Название") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Описание (необязательно)") },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        SectionTitle("API-профиль")
        if (providers.isEmpty()) {
            Text(
                "Сначала добавьте API-провайдер в настройках.",
                style = MaterialTheme.typography.bodySmall,
                color = glass.copy(alpha = 0.7f)
            )
        }
        providers.forEach { provider ->
            ChoiceCard(
                title = provider.name,
                subtitle = provider.baseUrl,
                selected = provider.id == providerId,
                onClick = {
                    if (provider.id != providerId) {
                        providerId = provider.id
                        model = ""
                    }
                }
            )
        }

        if (selectedProvider != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionTitle("Модель", modifier = Modifier.weight(1f))
                RefreshPill(
                    loading = modelsForSelected && models.loading,
                    onClick = { viewModel.loadModels(selectedProvider) }
                )
            }
            when {
                modelsForSelected && models.loading ->
                    Text("Загружаю список моделей…", style = MaterialTheme.typography.bodySmall, color = glass.copy(alpha = 0.7f))
                modelsForSelected && models.error != null ->
                    Text(models.error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = Color(0xFFF87171))
                modelsForSelected && models.models.isNotEmpty() -> {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        models.models.forEach { id ->
                            ChoiceCard(
                                title = id,
                                subtitle = null,
                                selected = id == model,
                                onClick = { model = id }
                            )
                        }
                    }
                    if (model.isNotBlank() && model !in models.models) {
                        Text(
                            "Сохранённая модель «$model» нет в списке. Выберите другую.",
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.copy(alpha = 0.7f)
                        )
                    }
                }
                else ->
                    Text(
                        if (model.isNotBlank()) "Выбрано: $model" else "Нажмите «Обновить», чтобы загрузить модели",
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.copy(alpha = 0.7f)
                    )
            }
        }

        SectionTitle("Температура: ${"%.1f".format(temperature)}")
        Slider(
            value = temperature,
            onValueChange = { temperature = Math.round(it * 10) / 10f },
            valueRange = 0f..1f
        )

        OutlinedTextField(
            value = prompt,
            onValueChange = { if (it.length <= AGENT_PROMPT_MAX) prompt = it },
            label = { Text("System Prompt") },
            supportingText = { Text("${prompt.length}/$AGENT_PROMPT_MAX") },
            minLines = 6,
            maxLines = 12,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.size(4.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TextButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                Text("Отмена")
            }
            Button(
                onClick = {
                    val base = initial ?: Agent(name = "", providerId = "", model = "")
                    onSave(
                        base.copy(
                            name = name.trim(),
                            description = description.trim(),
                            providerId = providerId,
                            model = normalizeModelId(model),
                            systemPrompt = prompt.trim(),
                            temperature = temperature
                        )
                    )
                },
                enabled = canSave,
                modifier = Modifier.weight(1f)
            ) {
                Text("Сохранить")
            }
        }
    }
}

/** Glass card for one agent. Tap the body to make it active. */
@Composable
private fun AgentCard(
    agent: Agent,
    providerName: String,
    active: Boolean,
    onActivate: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val text = LocalGlassContent.current
    val dark = LocalGlassDark.current
    val shape = RoundedCornerShape(20.dp)
    val edge = Brush.linearGradient(
        listOf(
            Color(0xFF8B5CF6).copy(alpha = if (active) 1f else 0.2f),
            Color(0xFF38BDF8).copy(alpha = if (active) 1f else 0.2f)
        )
    )
    val fill = if (dark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.65f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(fill)
            .border(1.5.dp, edge, shape),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .springClickable(onClick = onActivate)
                .padding(start = 16.dp, top = 14.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = agent.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (active) {
                    Spacer(Modifier.width(8.dp))
                    Text("Активен", style = MaterialTheme.typography.labelSmall, color = Color(0xFF34D399))
                }
            }
            if (agent.description.isNotBlank()) {
                Text(
                    agent.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = text.copy(alpha = 0.7f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                "API: $providerName · Модель: ${agent.model.ifBlank { "не выбрана" }}",
                style = MaterialTheme.typography.bodySmall,
                color = text.copy(alpha = 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "Температура: ${"%.1f".format(agent.temperature)}",
                style = MaterialTheme.typography.bodySmall,
                color = text.copy(alpha = 0.7f),
                maxLines = 1
            )
        }
        IconButton(onClick = onEdit) {
            Icon(Icons.Filled.Edit, contentDescription = "Редактировать", tint = text)
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Delete, contentDescription = "Удалить", tint = text)
        }
    }
}

@Composable
private fun CreateAgentButton(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF7C3AED), Color(0xFF2563EB), Color(0xFF06B6D4))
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
            "Создать агента",
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.titleMedium
        )
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = LocalGlassContent.current,
        modifier = modifier
    )
}

/** Selectable glass row used for API profiles and models. */
@Composable
private fun ChoiceCard(title: String, subtitle: String?, selected: Boolean, onClick: () -> Unit) {
    val glass = LocalGlassContent.current
    val shape = RoundedCornerShape(16.dp)
    val edge = if (selected) {
        Brush.linearGradient(listOf(Color(0xFF8B5CF6), Color(0xFF38BDF8)))
    } else {
        SolidColor(glass.copy(alpha = 0.14f))
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(glass.copy(alpha = if (selected) 0.16f else 0.06f))
            .border(1.dp, edge, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                color = glass,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.copy(alpha = 0.6f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (selected) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = Color(0xFF8B5CF6))
        }
    }
}

@Composable
private fun RefreshPill(loading: Boolean, onClick: () -> Unit) {
    val glass = LocalGlassContent.current
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(glass.copy(alpha = 0.08f))
            .border(
                1.dp,
                Brush.linearGradient(listOf(Color(0xFFA78BFA), Color(0xFF38BDF8))),
                RoundedCornerShape(50)
            )
            .springClickable(enabled = !loading, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(
            if (loading) "Обновляю…" else "Обновить",
            style = MaterialTheme.typography.labelMedium,
            color = glass
        )
    }
}
