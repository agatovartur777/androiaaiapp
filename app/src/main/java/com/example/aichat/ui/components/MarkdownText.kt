package com.example.aichat.ui.components

import android.content.Context
import android.util.TypedValue
import android.widget.TextView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.Markwon
import io.noties.markwon.core.MarkwonTheme
import io.noties.markwon.ext.tables.TablePlugin
import io.noties.markwon.linkify.LinkifyPlugin

/**
 * Final Markdown rendering (bold, italics, code, lists, headings, links, GFM tables) via Markwon.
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
    // Rebuilt only when the text colour changes (theme switch), so tables follow the theme.
    val markwon = remember(context, color) {
        runCatching {
            Markwon.builder(context)
                .usePlugin(LinkifyPlugin.create())
                .usePlugin(TablePlugin.create(tableThemeConfigure(context, color)))
                .usePlugin(object : AbstractMarkwonPlugin() {
                    // Code blocks and inline code keep their monospace text but no tinted plate:
                    // the bubble has one background.
                    override fun configureTheme(builder: MarkwonTheme.Builder) {
                        builder
                            .codeBackgroundColor(TRANSPARENT_COLOR)
                            .codeBlockBackgroundColor(TRANSPARENT_COLOR)
                    }
                })
                .build()
        }.getOrNull()
    }

    AndroidView(
        // fillMaxWidth: a TextView with wrap_content width cannot show Markwon tables.
        modifier = modifier.fillMaxWidth().padding(2.dp),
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
            // Render once per (text, colour): the view is not re-parsed on every recomposition.
            val key = text to color
            if (view.tag != key) {
                view.tag = key
                val rendered = markwon != null && runCatching { markwon.setMarkdown(view, text) }.isSuccess
                if (!rendered) view.text = text
            }
        }
    )
}

/**
 * Table style from the current text colour (so it reads in both light and dark themes):
 * 1 dp borders at ~20 % of the text colour, a header row tinted at ~12 %, a faint band on
 * every other row (~5 %), 10 dp cell padding. Cells wrap; columns are equal width (Markwon).
 * Header text is not made bold: this Markwon version has no theme option for it.
 */
private fun tableThemeConfigure(context: Context, textColor: Int): TablePlugin.ThemeConfigure =
    TablePlugin.ThemeConfigure { builder ->
        val density = context.resources.displayMetrics.density
        builder
            .tableBorderWidth((1f * density).toInt().coerceAtLeast(1))
            .tableBorderColor(withAlpha(textColor, 0.20f))
            .tableCellPadding((10f * density).toInt())
            // No row or header tint: the table sits on the bubble's own background.
            .tableHeaderRowBackgroundColor(TRANSPARENT_COLOR)
            .tableOddRowBackgroundColor(TRANSPARENT_COLOR)
            .tableEvenRowBackgroundColor(TRANSPARENT_COLOR)
    }

/** Fully transparent background for code and table cells. */
private const val TRANSPARENT_COLOR = android.graphics.Color.TRANSPARENT

/** Same RGB as [color] with the given alpha (0..1). */
private fun withAlpha(color: Int, alpha: Float): Int =
    (color and 0x00FFFFFF) or ((alpha * 255f).toInt().coerceIn(0, 255) shl 24)
