package com.example.aichat.ui.components

import androidx.compose.animation.core.RepeatMode

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.runtime.saveable.rememberSaveable

/**
 * Compact model button for the chat: shows the active profile's model, trimmed with an ellipsis.
 * The arrow spins with a spring when the picker opens; the name cross-fades on change.
 */
@Composable
fun ModelChip(
    modelName: String,
    expanded: Boolean,
    onClick: () -> Unit,
    avatarPath: String? = null,
    dense: Boolean = false,
    modifier: Modifier = Modifier
) {
    val dark = LocalGlassDark.current
    val text = LocalGlassContent.current
    val arrow by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "chipArrow"
    )
    val shape = RoundedCornerShape(50)
    val fill = if (dense) denseGlassFill(dark) else if (dark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.6f)
    val edge = if (dark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.9f)

    Row(
        modifier = modifier
            .widthIn(max = 230.dp)
            .shadow(10.dp, shape, ambientColor = Color(0x59115E59), spotColor = Color(0x66042F2E))
            .clip(shape)
            .background(fill)
            .border(
                1.dp,
                if (dark) Brush.linearGradient(
                    listOf(Color(0xFF5EEAD4).copy(alpha = 0.75f), Color(0xFF2563EB).copy(alpha = 0.6f))
                ) else SolidColor(edge),
                shape
            )
            .springClickable(onClick = onClick)
            .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val avatar = rememberAvatarBitmap(avatarPath)
        if (avatar != null) {
            Image(
                bitmap = avatar,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(18.dp).clip(CircleShape)
            )
        } else {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = Color(0xFF5EEAD4),
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(Modifier.width(6.dp))
        Box(Modifier.weight(1f, fill = false)) {
            Crossfade(
                targetState = modelName.ifBlank { "Выбрать модель" },
                label = "chipText"
            ) { name ->
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = Icons.Filled.KeyboardArrowDown,
            contentDescription = "Выбрать модель",
            tint = text,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer { rotationZ = arrow }
        )
    }
}

/**
 * Compact glass popover with the models of the ACTIVE profile, anchored above the model chip.
 * Opens and closes with a 0.9 -> 1.0 scale, a fade and a light spring.
 * Selecting a model stores it in that profile. Profile management stays in Settings.
 */
@Composable
fun ModelPickerPopup(
    providerName: String,
    selectedModel: String,
    models: List<String>,
    isLoading: Boolean,
    error: String?,
    onSelect: (String) -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    val dark = LocalGlassDark.current
    val text = if (dark) Color.White else Color(0xFF102A3C)
    val density = LocalDensity.current
    val gapPx = with(density) { 8.dp.roundToPx() }
    val maxListHeight = (LocalConfiguration.current.screenHeightDp * 0.40f).dp
    val shape = RoundedCornerShape(20.dp)
    val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var heightPx by remember { mutableIntStateOf(0) }
    val spin by rememberInfiniteTransition(label = "refreshSpin").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
        label = "refreshAngle"
    )

    fun close(then: (() -> Unit)? = null) {
        pendingAction = then
        visibleState.targetState = false
    }

    // Exit animation finished: run the pending action (selection), then remove the popup.
    LaunchedEffect(visibleState.isIdle, visibleState.currentState) {
        if (visibleState.isIdle && !visibleState.currentState) {
            pendingAction?.invoke()
            onDismiss()
        }
    }

    Popup(
        alignment = Alignment.TopStart,
        offset = IntOffset(0, -(heightPx + gapPx)),
        onDismissRequest = { close() },
        properties = PopupProperties(focusable = true)
    ) {
        AnimatedVisibility(
            visibleState = visibleState,
            enter = fadeIn(tween(200)) + scaleIn(
                animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
                initialScale = 0.95f,
                transformOrigin = TransformOrigin(0f, 1f)
            ),
            exit = fadeOut(tween(160)) + scaleOut(
                targetScale = 0.95f,
                transformOrigin = TransformOrigin(0f, 1f)
            )
        ) {
            Column(
                Modifier
                    .onSizeChanged { heightPx = it.height }
                    .width(280.dp)
                    .shadow(16.dp, shape, ambientColor = Color(0x59115E59), spotColor = Color(0x99042F2E))
                    .clip(shape)
                    .background(
                        if (dark) Color(0xFF0C1B2E).copy(alpha = 0.88f)
                        else Color(0xFFF2F8FA).copy(alpha = 0.95f)
                    )
                    .border(1.dp, glassEdgeBrush(dark), shape)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Модель", style = MaterialTheme.typography.titleMedium, color = text)
                        Text(
                            text = providerName,
                            style = MaterialTheme.typography.bodySmall,
                            color = text.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val pulse by rememberInfiniteTransition(label = "refreshPulse").animateFloat(
                        initialValue = 1f,
                        targetValue = 0.45f,
                        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
                        label = "refreshPulseAlpha"
                    )
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(text.copy(alpha = 0.08f))
                            .border(
                                1.dp,
                                Brush.linearGradient(listOf(Color(0xFF5EEAD4), Color(0xFF2563EB))),
                                RoundedCornerShape(50)
                            )
                            .graphicsLayer { alpha = if (isLoading) pulse else 1f }
                            .springClickable(enabled = !isLoading, onClick = onRefresh)
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (isLoading) "Обновляю…" else "Обновить",
                            style = MaterialTheme.typography.labelMedium,
                            color = text
                        )
                    }
                }

                if (isLoading && models.isEmpty()) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }

                error?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (models.isEmpty() && !isLoading && error == null) {
                    Text(
                        text = "Список пуст. Нажмите обновить или задайте модель в настройках API.",
                        style = MaterialTheme.typography.bodySmall,
                        color = text.copy(alpha = 0.7f)
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxListHeight),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(models, key = { it }) { model ->
                        ModelRow(
                            model = model,
                            selected = model == selectedModel,
                            text = text,
                            onClick = { close { onSelect(model) } },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModelRow(
    model: String,
    selected: Boolean,
    text: Color,
    avatarPath: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val highlight by animateColorAsState(
        targetValue = if (selected) Color(0xFF14B8A6).copy(alpha = 0.18f) else Color.Transparent,
        animationSpec = tween(200),
        label = "rowHighlight"
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(highlight)
            .springClickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (avatarPath != null) {
            AvatarCircle(path = avatarPath, size = 24.dp)
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text = model,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        AnimatedVisibility(
            visible = selected,
            enter = scaleIn(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                initialScale = 0.4f
            ) + fadeIn(),
            exit = scaleOut(targetScale = 0.4f) + fadeOut()
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Выбрано",
                tint = Color(0xFF14B8A6)
            )
        }
    }
}

/** One row of the provider / agent picker. */
data class PickerRow(val id: String, val label: String, val selected: Boolean, val avatarPath: String? = null)

/**
 * Provider and agent menu of the chat top bar. Same glass plate, rows, highlight and tick
 * as [ModelPickerPopup], opened under the top chip (right edges aligned). No system DropdownMenu.
 */
@Composable
fun ProviderPickerPopup(
    providers: List<PickerRow>,
    agents: List<PickerRow>,
    onSelectProvider: (String) -> Unit,
    onSelectAgent: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val dark = LocalGlassDark.current
    val text = if (dark) Color.White else Color(0xFF102A3C)
    val density = LocalDensity.current
    val gapPx = with(density) { 8.dp.roundToPx() }
    val maxListHeight = (LocalConfiguration.current.screenHeightDp * 0.40f).dp
    val shape = RoundedCornerShape(20.dp)
    val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun close(then: (() -> Unit)? = null) {
        pendingAction = then
        visibleState.targetState = false
    }

    // Exit animation finished: run the pending selection, then remove the popup.
    LaunchedEffect(visibleState.isIdle, visibleState.currentState) {
        if (visibleState.isIdle && !visibleState.currentState) {
            pendingAction?.invoke()
            onDismiss()
        }
    }

    val position = remember(gapPx) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset {
                val maxX = (windowSize.width - popupContentSize.width).coerceAtLeast(0)
                val x = (anchorBounds.right - popupContentSize.width).coerceIn(0, maxX)
                return IntOffset(x, anchorBounds.bottom + gapPx)
            }
        }
    }

    Popup(
        popupPositionProvider = position,
        onDismissRequest = { close() },
        properties = PopupProperties(focusable = true)
    ) {
        AnimatedVisibility(
            visibleState = visibleState,
            enter = fadeIn(tween(200)) + scaleIn(
                animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
                initialScale = 0.95f,
                transformOrigin = TransformOrigin(1f, 0f)
            ),
            exit = fadeOut(tween(160)) + scaleOut(
                targetScale = 0.95f,
                transformOrigin = TransformOrigin(1f, 0f)
            )
        ) {
            Column(
                Modifier
                    .width(280.dp)
                    .shadow(16.dp, shape, ambientColor = Color(0x59115E59), spotColor = Color(0x99042F2E))
                    .clip(shape)
                    .background(
                        if (dark) Color(0xFF0C1B2E).copy(alpha = 0.88f)
                        else Color(0xFFF2F8FA).copy(alpha = 0.95f)
                    )
                    .border(1.dp, glassEdgeBrush(dark), shape)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Провайдер", style = MaterialTheme.typography.titleMedium, color = text)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxListHeight),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(providers, key = { "p:" + it.id }) { row ->
                        ModelRow(
                            model = row.label,
                            selected = row.selected,
                            avatarPath = row.avatarPath,
                            text = text,
                            onClick = { close { onSelectProvider(row.id) } }
                        )
                    }
                    if (agents.isNotEmpty()) {
                        item(key = "agents-header") {
                            Text(
                                "Агенты",
                                style = MaterialTheme.typography.labelMedium,
                                color = text.copy(alpha = 0.6f),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                            )
                        }
                        items(agents, key = { "a:" + it.id }) { row ->
                            ModelRow(
                                model = row.label,
                                selected = row.selected,
                                avatarPath = row.avatarPath,
                                text = text,
                                onClick = { close { onSelectAgent(row.id) } }
                            )
                        }
                    }
                }
            }
        }
    }
}
