package com.example.aichat.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.aichat.data.settings.ApiProvider

/** Masks a key for display: never shows more than the last 4 characters. */
fun maskApiKey(key: String): String = when {
    key.isBlank() -> "не задан"
    key.length <= 6 -> "••••"
    else -> "••••" + key.takeLast(4)
}

/**
 * Glass card for one API profile.
 * Tapping the body makes it active; the gradient border and the badge animate in with a spring.
 */
@Composable
fun ProviderCard(
    provider: ApiProvider,
    onActivate: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = LocalGlassDark.current
    val text = LocalGlassContent.current

    val glow by animateFloatAsState(
        targetValue = if (provider.isActive) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "activeGlow"
    )
    val shape = RoundedCornerShape(20.dp)
    val edge = Brush.linearGradient(
        listOf(
            Color(0xFF8B5CF6).copy(alpha = glow),
            Color(0xFF38BDF8).copy(alpha = glow)
        )
    )
    val fill = if (dark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.65f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(fill)
            .border(1.5.dp, edge, shape),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AvatarCircle(path = provider.avatarPath, size = 40.dp, modifier = Modifier.padding(start = 14.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .springClickable(onClick = onActivate)
                .padding(start = 16.dp, top = 14.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = provider.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                AnimatedVisibility(
                    visible = provider.isActive,
                    enter = fadeIn() + scaleIn(initialScale = 0.6f),
                    exit = fadeOut() + scaleOut(targetScale = 0.6f)
                ) {
                    ActiveBadge()
                }
            }
            Text(
                text = provider.baseUrl,
                style = MaterialTheme.typography.bodySmall,
                color = text.copy(alpha = 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Ключ: ${maskApiKey(provider.apiKey)}",
                style = MaterialTheme.typography.bodySmall,
                color = text.copy(alpha = 0.7f),
                maxLines = 1
            )
            Text(
                text = "Модель: ${provider.selectedModel.ifBlank { "не выбрана" }}",
                style = MaterialTheme.typography.bodySmall,
                color = text.copy(alpha = 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
private fun ActiveBadge() {
    val green = Color(0xFF34D399)
    Row(
        modifier = Modifier
            .padding(start = 8.dp)
            .clip(RoundedCornerShape(50))
            .background(green.copy(alpha = 0.15f))
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = green,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text("Активный", style = MaterialTheme.typography.labelSmall, color = green)
    }
}
