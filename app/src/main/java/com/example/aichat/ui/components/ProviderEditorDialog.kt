package com.example.aichat.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.aichat.data.model.normalizeModelId
import com.example.aichat.data.settings.ApiProvider

/**
 * Add / edit dialog for an API profile, in the app's glass style: a glass card (20dp corners),
 * glass fields with labels above, a mint-to-blue «Сохранить» and a glass «Отмена» pinned at the bottom.
 * Validation (name, Base URL) and the saved fields are unchanged. Back and «Отмена» close it.
 */
@Composable
fun ProviderEditorDialog(
    initial: ApiProvider,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (ApiProvider) -> Unit
) {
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
    val base = backdropBase()
    val visible = remember { MutableTransitionState(false).apply { targetState = true } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        if (showAvatarSheet) {
            AvatarSheet(
                hasAvatar = avatarPath != null,
                onPick = { showAvatarSheet = false; pickAvatar() },
                onRemove = { deleteAvatarFile(avatarPath); avatarPath = null; showAvatarSheet = false },
                onDismiss = { showAvatarSheet = false }
            )
        }

        AnimatedVisibility(
            visibleState = visible,
            enter = fadeIn(tween(220)) + scaleIn(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                initialScale = 0.9f
            ),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.95f)
        ) {
            val cardShape = RoundedCornerShape(20.dp)
            Box(
                Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            16.dp,
                            cardShape,
                            ambientColor = Color(0x59115E59),
                            spotColor = Color(0x66042F2E)
                        )
                        .clip(cardShape)
                        .background(base.copy(alpha = if (dark) 0.94f else 0.97f))
                        .border(1.dp, glassEdgeBrush(dark), cardShape)
                        .padding(20.dp)
                ) {
                    Text(
                        text = if (isNew) "Новый API" else "Редактировать API",
                        style = MaterialTheme.typography.titleLarge,
                        color = glass
                    )

                    // Scrollable form; the buttons below stay pinned.
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Spacer(Modifier.height(4.dp))

                        // Avatar preview: tap to choose, change or remove the photo.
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
                                    Image(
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
                                Text("Аватар", style = MaterialTheme.typography.bodyLarge, color = glass)
                                Text(
                                    "Нажмите, чтобы изменить",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.copy(alpha = 0.6f)
                                )
                            }
                        }

                        ProviderGlassField(
                            label = "Название",
                            value = name,
                            onValueChange = { name = it },
                            isError = nameError
                        )

                        ProviderGlassField(
                            label = "Base URL",
                            value = baseUrl,
                            onValueChange = { baseUrl = it },
                            isError = urlError,
                            supporting = if (urlError) "Адрес должен начинаться с http:// или https://" else null
                        )

                        ProviderGlassField(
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

                        ProviderGlassField(
                            label = "Модель по умолчанию (необязательно)",
                            value = model,
                            onValueChange = { model = it }
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    // Pinned actions: glass «Отмена», mint-to-blue «Сохранить».
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val pill = RoundedCornerShape(50)
                        Box(
                            Modifier
                                .weight(1f)
                                .height(48.dp)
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
                                .height(48.dp)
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
        }
    }
}

/** Glass text field: label above, translucent fill, 16dp corners, thin edge (red on error). */
@Composable
private fun ProviderGlassField(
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
