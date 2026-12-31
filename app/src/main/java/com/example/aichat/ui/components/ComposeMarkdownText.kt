package com.example.aichat.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Compose Markdown renderer for a FINISHED assistant reply (headings, paragraphs, bold/italic/strike,
 * inline code, fenced code, lists, quotes, GFM tables, links). Built from Compose Text only, so the
 * header blur layer captures it like any other Compose content.
 *
 * Streaming never goes through here: the bubble shows plain text until the reply is complete.
 * If parsing fails, the raw text is shown instead, so a Markdown problem never crashes the chat.
 */
@Composable
fun ComposeMarkdownText(text: String, modifier: Modifier = Modifier) {
    val style = chatBodyStyle()
    val color = LocalContentColor.current
    val blocks = remember(text) { runCatching { parseMarkdownBlocks(text) }.getOrNull() }
    if (blocks == null) {
        Text(text = text, modifier = modifier.fillMaxWidth(), style = style, color = color)
        return
    }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        blocks.forEach { block -> MarkdownBlockView(block, style, color) }
    }
}

/** One inline pattern per alternative. Group numbers are used in [AnnotatedString.Builder.appendInline]. */
private val INLINE = Regex(
    "`([^`]+)`" +                                   // 1 inline code
        "|\\*\\*(.+?)\\*\\*" +                      // 2 bold **
        "|__(.+?)__" +                              // 3 bold __
        "|~~(.+?)~~" +                              // 4 strikethrough
        "|\\*(?!\\s)([^*]+?)\\*" +                  // 5 italic *
        "|(?<!\\w)_(?!\\s)([^_]+?)_(?!\\w)" +       // 6 italic _
        "|\\[([^\\]]+)\\]\\((https?://[^\\s)]+)\\)" + // 7 label, 8 url
        "|(https?://[^\\s<>()\\[\\]]*[^\\s<>()\\[\\].,;:!?'\"])" // 9 bare URL
)

private const val MAX_INLINE_DEPTH = 3

private fun AnnotatedString.Builder.appendInline(src: String, linkColor: Color, codeBg: Color, depth: Int) {
    if (depth > MAX_INLINE_DEPTH) {
        append(src)
        return
    }
    var last = 0
    for (m in INLINE.findAll(src)) {
        if (m.range.first > last) append(src.substring(last, m.range.first))
        val g = m.groups
        val code = g[1]?.value
        val bold = g[2]?.value ?: g[3]?.value
        val strike = g[4]?.value
        val italic = g[5]?.value ?: g[6]?.value
        val label = g[7]?.value
        val linkUrl = g[8]?.value
        val bare = g[9]?.value
        when {
            code != null -> withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = codeBg)) {
                append(code)
            }
            bold != null -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                appendInline(bold, linkColor, codeBg, depth + 1)
            }
            strike != null -> withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                appendInline(strike, linkColor, codeBg, depth + 1)
            }
            italic != null -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                appendInline(italic, linkColor, codeBg, depth + 1)
            }
            label != null && linkUrl != null -> appendLink(label, linkUrl, linkColor)
            bare != null -> appendLink(bare, bare, linkColor)
            else -> append(m.value)
        }
        last = m.range.last + 1
    }
    if (last < src.length) append(src.substring(last))
}

/** Clickable link: opens through the system URI handler (LinkAnnotation.Url). */
private fun AnnotatedString.Builder.appendLink(label: String, url: String, linkColor: Color) {
    val start = length
    append(label)
    addLink(
        LinkAnnotation.Url(
            url,
            TextLinkStyles(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline))
        ),
        start,
        length
    )
}

private fun inlineText(src: String, linkColor: Color, codeBg: Color): AnnotatedString =
    buildAnnotatedString { appendInline(src, linkColor, codeBg, 0) }

@Composable
private fun MarkdownBlockView(block: MdBlock, style: TextStyle, color: Color) {
    val dark = LocalGlassDark.current
    val linkColor = if (dark) Color(0xFF5EEAD4) else Color(0xFF0F766E)
    // No inner fills in either theme: inline code, code blocks and tables sit on the bubble's own background.
    val codeBg = Color.Transparent
    when (block) {
        is MdBlock.Heading -> {
            val factor = when (block.level) {
                1 -> 1.4f
                2 -> 1.25f
                3 -> 1.12f
                else -> 1.0f
            }
            Text(
                text = inlineText(block.text, linkColor, codeBg),
                style = style.copy(
                    fontSize = style.fontSize * factor,
                    lineHeight = style.lineHeight * factor,
                    fontWeight = FontWeight.Bold
                ),
                color = color
            )
        }

        is MdBlock.Paragraph -> Text(
            text = inlineText(block.text, linkColor, codeBg),
            style = style,
            color = color
        )

        is MdBlock.Code -> CodeWindow(block.code, style, color, dark)

        is MdBlock.Table -> {
            val border = color.copy(alpha = 0.20f)
            // Taps on the table (cells, scrolling) are consumed here and never open the copy-whole-message menu.
            val tableSource = remember { MutableInteractionSource() }
            // Wide tables scroll sideways inside the bubble (the bubble clips them). Columns keep their width.
            Column(
                Modifier
                    .clip(WindowShape)
                    .background(windowFill(dark))
                    .clickable(interactionSource = tableSource, indication = null) {}
                    .horizontalScroll(rememberScrollState())
                    .border(1.dp, border, WindowShape)
            ) {
                TableRowView(block.header, true, style, color, linkColor, codeBg, border)
                block.rows.forEach { row ->
                    TableRowView(row, false, style, color, linkColor, codeBg, border)
                }
            }
        }

        is MdBlock.ListBlock -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            block.items.forEach { item ->
                Row(Modifier.fillMaxWidth().padding(start = (item.depth * 16).dp)) {
                    Text(
                        text = if (item.ordered) "${item.number}." else "\u2022",
                        modifier = Modifier.width(28.dp),
                        style = style,
                        color = color
                    )
                    Text(
                        text = inlineText(item.text, linkColor, codeBg),
                        modifier = Modifier.weight(1f),
                        style = style,
                        color = color
                    )
                }
            }
        }

        is MdBlock.Quote -> Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Box(Modifier.width(3.dp).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(color.copy(alpha = 0.35f)))
            Spacer(Modifier.width(10.dp))
            Text(
                text = inlineText(block.text, linkColor, codeBg),
                modifier = Modifier.weight(1f),
                style = style,
                color = color.copy(alpha = 0.85f)
            )
        }

        MdBlock.Rule -> Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(color.copy(alpha = 0.20f))
        )
    }
}

/** Code and table windows: the same 18 dp radius as the message plate, a slightly stronger tint than the bubble. */
private val WindowShape = RoundedCornerShape(18.dp)

private fun windowFill(dark: Boolean): Color =
    if (dark) Color.Black.copy(alpha = 0.22f) else Color(0xFF102A3C).copy(alpha = 0.06f)

/**
 * Code window: monospace, scrolls sideways (no wrapping). A small copy button sits in the top-right corner,
 * icon only; it copies THIS block's code and shows a check mark for about 1.5 s. The button consumes its tap,
 * so the bubble's copy-whole-message gesture does not fire.
 */
@Composable
private fun CodeWindow(code: String, style: TextStyle, color: Color, dark: Boolean) {
    val clipboard = LocalClipboardManager.current
    // The whole window consumes taps (no ripple): a tap on the code never opens the copy-whole-message menu.
    val bodySource = remember { MutableInteractionSource() }
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1500)
            copied = false
        }
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(WindowShape)
            .background(windowFill(dark))
            .clickable(interactionSource = bodySource, indication = null) {}
            .padding(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable {
                        clipboard.setText(AnnotatedString(code))
                        copied = true
                    },
                contentAlignment = Alignment.Center
            ) {
                Crossfade(targetState = copied, label = "copyIcon") { done ->
                    Icon(
                        imageVector = if (done) Icons.Filled.Check else Icons.Filled.ContentCopy,
                        contentDescription = if (done) "Скопировано" else "Копировать код",
                        tint = color.copy(alpha = 0.75f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        // Code keeps its lines and scrolls sideways instead of wrapping.
        Text(
            text = code,
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            style = style.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = style.fontSize * 0.9f,
                lineHeight = TextUnit.Unspecified
            ),
            color = color
        )
    }
}

/** Fixed width of every table cell: columns keep their width and the table scrolls instead of shrinking. */
private val TABLE_CELL_WIDTH = 150.dp

/**
 * One table row: equal-width cells that wrap, 10 dp padding, 1 dp grid lines drawn by each cell
 * on its right and bottom edge (the table's outer border comes from the parent Column).
 */
@Composable
private fun TableRowView(
    cells: List<String>,
    isHeader: Boolean,
    style: TextStyle,
    color: Color,
    linkColor: Color,
    codeBg: Color,
    border: Color
) {
    Row(Modifier.height(IntrinsicSize.Min)) {
        cells.forEach { cell ->
            Box(
                Modifier
                    .width(TABLE_CELL_WIDTH)
                    .fillMaxHeight()
                    .drawBehind {
                        val line = 1.dp.toPx()
                        drawLine(border, Offset(size.width, 0f), Offset(size.width, size.height), strokeWidth = line)
                        drawLine(border, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = line)
                    }
                    .padding(10.dp)
            ) {
                Text(
                    text = inlineText(cell, linkColor, codeBg),
                    style = if (isHeader) style.copy(fontWeight = FontWeight.Bold) else style,
                    color = color
                )
            }
        }
    }
}
