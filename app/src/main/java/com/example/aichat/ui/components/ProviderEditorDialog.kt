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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.aichat.data.settings.ApiProvider

/**
 * Add / edit dialog for an API profile. Opens with scale + fade, and validates
 * the name and the Base URL before saving. The key is optional.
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

    val trimmedUrl = baseUrl.trim()
    val nameError = name.isBlank()
    val urlError = !(trimmedUrl.startsWith("http://") || trimmedUrl.startsWith("https://"))
    val urlSupport: (@Composable () -> Unit)? = if (urlError) {
        { Text("Адрес должен начинаться с http:// или https://") }
    } else {
        null
    }

    val dark = LocalGlassDark.current
    val visible = remember { MutableTransitionState(false).apply { targetState = true } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        AnimatedVisibility(
            visibleState = visible,
            enter = fadeIn(tween(220)) + scaleIn(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                initialScale = 0.85f
            ),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.9f)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = if (dark) Color(0xFF1E1B3A) else Color(0xFFFAF9FF),
                tonalElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (isNew) "Новый API" else "Редактировать API",
                        style = MaterialTheme.typography.titleLarge
                    )

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Название") },
                        isError = nameError,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        label = { Text("Base URL") },
                        isError = urlError,
                        supportingText = urlSupport,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("API-ключ (необязательно)") },
                        singleLine = true,
                        visualTransformation = if (showKey) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = { showKey = !showKey }) {
                                Icon(
                                    imageVector = if (showKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showKey) "Скрыть ключ" else "Показать ключ"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = model,
                        onValueChange = { model = it },
                        label = { Text("Модель по умолчанию (необязательно)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onDismiss) { Text("Отмена") }
                        Button(
                            enabled = !nameError && !urlError,
                            onClick = {
                                onSave(
                                    initial.copy(
                                        name = name.trim(),
                                        baseUrl = trimmedUrl.trimEnd('/'),
                                        apiKey = apiKey.trim(),
                                        selectedModel = com.example.aichat.data.model.normalizeModelId(model)
                                    )
                                )
                            }
                        ) { Text("Сохранить") }
                    }
                }
            }
        }
    }
}
