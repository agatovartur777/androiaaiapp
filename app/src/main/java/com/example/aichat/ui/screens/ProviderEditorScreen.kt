package com.example.aichat.ui.screens

import com.example.aichat.ui.components.LiquidGlassBackground
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.aichat.data.model.normalizeModelId
import com.example.aichat.data.settings.ApiProvider
import com.example.aichat.ui.components.AvatarSheet
import com.example.aichat.ui.components.LocalGlassContent
import com.example.aichat.ui.components.LocalGlassDark
import com.example.aichat.ui.components.deleteAvatarFile
import com.example.aichat.ui.components.rememberAvatarBitmap
import com.example.aichat.ui.components.rememberAvatarPicker

/**
 * Full-screen editor for an API profile, in the same style as the agent editor: a top bar with «Назад»,
 * glass form sections, glass fields with labels above, and pinned «Отмена» / «Сохранить» at the bottom.
 * «Назад» (system or on-screen) returns to the settings list without saving.
 * Validation (name, Base URL) and saved fields are unchanged.
 */
@Composable
fun ProviderEditorScreen(
    initial: ApiProvider,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (ApiProvider) -> Unit
) {
    // Composed after the activity's handler, so this one wins while the editor is open.
    BackHandler(onBack = onDismiss)

    var name by remember { mutableStateOf(initial.name) }
    var baseUrl by remember { mutableStateOf(initial.baseUrl) }
    var apiKey by remember { mutableStateOf(initial.apiKey) }
    var model by remember { mutableStateOf(initial.selectedModel) }
    var showKey by remember { mutableStateOf(false) }
    var avatarPath by remember { mutableStateOf(initial.avatarPath) }
    var showAvatarSheet by remember { mutableStateOf(false) }
    val pickAvatar = rememberAvatarPicker(initial.id) { avatarPath = it }

    val trimmedUrl = baseUrl.trim()
    val nameError = name.isBlank()
    val urlError = !(trimmedUrl.startsWith("http://") || trimmedUrl.startsWith("https://"))
    val canSave = !nameError && !urlError

    val dark = LocalGlassDark.current
    val glass = LocalGlassContent.current
    val pill = RoundedCornerShape(50)

    // Same liquid-glass backdrop as the agent editor and the settings screen.
    LiquidGlassBackground {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = glass)
                }
                Text(
                    text = if (isNew) "Новый API" else "Редактировать API",
                    style = MaterialTheme.typography.titleLarge,
                    color = glass,
                    maxLines = 1
                )
            }

            // Scrollable form
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                FormSection(title = "Превью") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(glass.copy(alpha = 0.08f))
                                .border(1.dp, glass.copy(alpha = 0.16f), CircleShape)
                                .clickable { showAvatarSheet = true },
                            contentAlignment = Alignment.Center
                        ) {
                            val bitmap = rememberAvatarBitmap(avatarPath)
                            if (bitmap != null) {
                                androidx.compose.foundation.Image(
                                    bitmap = bitmap,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(64.dp).clip(CircleShape)
                                )
                            } else {
                                Icon(
                                    Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = Color(0xFF5EEAD4),
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                name.ifBlank { "Новый API" },
                                style = MaterialTheme.typography.titleMedium,
                                color = glass,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "Нажмите, чтобы изменить",
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.copy(alpha = 0.6f)
                            )
                        }
                    }
                }

                FormSection(title = "Основное") {
                    EditorGlassField(
                        label = "Название",
                        value = name,
                        onValueChange = { name = it },
                        isError = nameError
                    )
                    EditorGlassField(
                        label = "Base URL",
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        isError = urlError,
                        supporting = if (urlError) "Адрес должен начинаться с http:// или https://" else null
                    )
                }

                FormSection(title = "Ключ и модель") {
                    EditorGlassField(
                        label = "API-ключ (необязательно)",
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailing = {
                            IconButton(onClick = { showKey = !showKey }) {
                                Icon(
                                    imageVector = if (showKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showKey) "Скрыть ключ" else "Показать ключ",
                                    tint = glass.copy(alpha = 0.7f)
                                )
                            }
                        }
                    )
                    EditorGlassField(
                        label = "Модель по умолчанию (необязательно)",
                        value = model,
                        onValueChange = { model = it }
                    )
                }
                Spacer(Modifier.height(8.dp))
            }

            // Pinned actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(pill)
                        .background(glass.copy(alpha = 0.08f))
                        .border(1.dp, glass.copy(alpha = 0.16f), pill)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Отмена", style = MaterialTheme.typography.labelLarge, color = glass)
                }

                Box(
                    Modifier
                        .weight(1f)
                        .height(50.dp)
                        .alpha(if (canSave) 1f else 0.45f)
                        .clip(pill)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF14B8A6), Color(0xFF2563EB), Color(0xFF3B82F6))
                            )
                        )
                        .clickable(enabled = canSave) {
                            onSave(
                                initial.copy(
                                    name = name.trim(),
                                    baseUrl = trimmedUrl.trimEnd('/'),
                                    apiKey = apiKey.trim(),
                                    selectedModel = normalizeModelId(model),
                                    avatarPath = avatarPath
                                )
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Сохранить", style = MaterialTheme.typography.labelLarge, color = Color.White)
                }
            }
        }
    }

    if (showAvatarSheet) {
        AvatarSheet(
            hasAvatar = avatarPath != null,
            onPick = { showAvatarSheet = false; pickAvatar() },
            onRemove = { deleteAvatarFile(avatarPath); avatarPath = null; showAvatarSheet = false },
            onDismiss = { showAvatarSheet = false }
        )
    }
}

/** Glass card for a group of fields: 20dp corners, translucent fill, thin edge, title on top. */
@Composable
private fun FormSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    // Same glass section as the agent editor: translucent glass fill, 1 dp glass rim, 20 dp corners.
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
            title,
            style = MaterialTheme.typography.titleSmall,
            color = glass.copy(alpha = 0.85f)
        )
        content()
    }
}

/** Glass text field: label above, translucent fill, 16dp corners, thin edge (red on error). */
@Composable
private fun EditorGlassField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    isError: Boolean = false,
    supporting: String? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null
) {
    val glass = LocalGlassContent.current
    val shape = RoundedCornerShape(16.dp)
    val edge = if (isError) Color(0xFFF87171) else glass.copy(alpha = 0.14f)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = glass.copy(alpha = 0.7f)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(glass.copy(alpha = 0.06f))
                .border(1.dp, edge, shape)
                .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = glass),
                cursorBrush = SolidColor(Color(0xFF14B8A6)),
                visualTransformation = visualTransformation,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 10.dp)
            )
            if (trailing != null) trailing()
        }
        if (supporting != null) {
            Text(
                supporting,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) Color(0xFFF87171) else glass.copy(alpha = 0.6f)
            )
        }
    }
}
