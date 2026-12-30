package com.example.aichat.ui.components

import android.util.TypedValue
import android.widget.TextView
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import io.noties.markwon.Markwon
import io.noties.markwon.ext.tables.TablePlugin
import io.noties.markwon.linkify.LinkifyPlugin

/**
 * Final Markdown rendering (bold, italics, code, lists, headings, links) via Markwon.
 *
 * Used ONLY for a finished message, never while a reply is streaming or typing.
 * If Markwon cannot build or render the text, the plain text is shown instead,
 * so a Markdown problem never crashes the chat.
 */
@Composable
fun MarkdownText(text: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val color = LocalContentColor.current.toArgb()
    val textStyle = chatBodyStyle()
    val markwon = remember(context) {
        runCatching {
            Markwon.builder(context)
                .usePlugin(LinkifyPlugin.create())
                // GFM tables: header row, separator hidden, equal-width columns that wrap inside the text.
                .usePlugin(TablePlugin.create(context))
                .build()
        }.getOrNull()
    }

    AndroidView(
        modifier = modifier.padding(2.dp),
        factory = { ctx ->
            TextView(ctx).apply {
                setTextColor(color)
                // Same metrics as Compose Text: no font padding, 15sp text, ~22sp line height.
                includeFontPadding = false
                textSize = textStyle.fontSize.value
                setLineSpacing(
                    TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_SP, 2.25f, ctx.resources.displayMetrics
                    ),
                    1f
                )
                textAlignment = TextView.TEXT_ALIGNMENT_VIEW_START
            }
        },
        update = { view ->
            view.setTextColor(color)
            // Render once per text: the view is not re-parsed on every recomposition.
            if (view.tag != text) {
                view.tag = text
                val rendered = markwon != null && runCatching { markwon.setMarkdown(view, text) }.isSuccess
                if (!rendered) view.text = text
            }
        }
    )
}
