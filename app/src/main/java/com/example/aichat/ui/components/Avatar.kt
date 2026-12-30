package com.example.aichat.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.util.LruCache
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

/*
 * Avatars for API profiles and agents.
 *
 * Storage: a 256x256 JPEG at filesDir/avatars/<id>.jpg; the path is kept in `avatarPath`.
 * Loading: BitmapFactory (no extra dependency), decoded off the main thread and kept in a
 * small LRU cache keyed by path + last-modified time, so a re-picked photo shows up at once.
 */

/** Side of a stored avatar, in pixels. */
const val AVATAR_SIZE_PX = 256

private const val AVATAR_CACHE_ENTRIES = 40

private val avatarCache = LruCache<String, ImageBitmap>(AVATAR_CACHE_ENTRIES)

private fun avatarCacheKey(path: String): String = "$path#${File(path).lastModified()}"

/** Decodes an avatar file (cached). Returns null when the file is missing or unreadable. */
fun loadAvatarBitmap(path: String): ImageBitmap? {
    val key = avatarCacheKey(path)
    avatarCache.get(key)?.let { return it }
    val bitmap = BitmapFactory.decodeFile(path)?.asImageBitmap() ?: return null
    avatarCache.put(key, bitmap)
    return bitmap
}

/**
 * Current avatar bitmap for [path], or null while it is loading / when there is none.
 * Cached bitmaps are returned synchronously, so rows do not flash the fallback again.
 */
@Composable
fun rememberAvatarBitmap(path: String?): ImageBitmap? {
    val bitmap by produceState<ImageBitmap?>(
        initialValue = path?.let { avatarCache.get(avatarCacheKey(it)) },
        key1 = path
    ) {
        value = if (path == null) null else withContext(Dispatchers.IO) { loadAvatarBitmap(path) }
    }
    return bitmap
}

/**
 * Copies the picked image into filesDir/avatars/<id>.jpg: centre-cropped to a square,
 * scaled to 256x256, JPEG quality 90, on white (JPEG has no alpha). Returns the absolute path
 * or null when the picked file cannot be decoded. Call off the main thread.
 */
fun saveAvatar(context: Context, id: String, uri: Uri): String? {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    // Subsample large photos so the decoder never holds a full-resolution bitmap.
    val side = min(bounds.outWidth, bounds.outHeight)
    var sample = 1
    while (side / (sample * 2) >= AVATAR_SIZE_PX) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    val src = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        ?: return null

    try {
        val crop = min(src.width, src.height)
        val left = (src.width - crop) / 2
        val top = (src.height - crop) / 2
        val out = Bitmap.createBitmap(AVATAR_SIZE_PX, AVATAR_SIZE_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(android.graphics.Color.WHITE)
        canvas.drawBitmap(
            src,
            Rect(left, top, left + crop, top + crop),
            Rect(0, 0, AVATAR_SIZE_PX, AVATAR_SIZE_PX),
            Paint(Paint.FILTER_BITMAP_FLAG)
        )
        val dir = File(context.filesDir, "avatars").apply { mkdirs() }
        val file = File(dir, "$id.jpg")
        FileOutputStream(file).use { out.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        out.recycle()
        return file.absolutePath
    } finally {
        src.recycle()
    }
}

/** Removes an avatar file if it exists. */
fun deleteAvatarFile(path: String?) {
    if (path != null) runCatching { File(path).delete() }
}

/**
 * Returns a function that opens the system photo picker (PickVisualMedia, images only).
 * The picked photo is saved for [id] and reported through [onPicked] with the new path.
 */
@Composable
fun rememberAvatarPicker(id: String, onPicked: (String) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnPicked by rememberUpdatedState(onPicked)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val path = withContext(Dispatchers.IO) { saveAvatar(context, id, uri) }
                if (path != null) currentOnPicked(path)
            }
        }
    }
    return {
        launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
}

/** Round avatar. Draws nothing when there is no avatar, so callers keep their own fallback. */
@Composable
fun AvatarCircle(path: String?, size: Dp, modifier: Modifier = Modifier) {
    val bitmap = rememberAvatarBitmap(path) ?: return
    Image(
        bitmap = bitmap,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier.size(size).clip(CircleShape)
    )
}

/** Bottom sheet «Фото»: choose a photo, remove the current one, or cancel. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AvatarSheet(
    hasAvatar: Boolean,
    onPick: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    val dark = LocalGlassDark.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (dark) Color(0xFF0C1B2E) else Color(0xFFF2F8FA)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Аватар", style = MaterialTheme.typography.titleMedium)
            AvatarSheetAction("Выбрать фото", MaterialTheme.colorScheme.onSurface, onPick)
            if (hasAvatar) {
                AvatarSheetAction("Удалить фото", Color(0xFFF87171), onRemove)
            }
            AvatarSheetAction("Отмена", MaterialTheme.colorScheme.onSurface, onDismiss)
        }
    }
}

@Composable
private fun AvatarSheetAction(label: String, color: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = color)
    }
}
