package com.example.aichat.ui.components

/**
 * Block-level model of a finished assistant reply, produced by [parseMarkdownBlocks] and drawn by
 * [ComposeMarkdownText]. Pure Kotlin: no Android and no Compose types in this file.
 */
sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    /** Fenced code block (```), [lang] is the info string after the opening fence (may be empty). */
    data class Code(val lang: String, val code: String) : MdBlock
    /** GFM table: a header row, a separator row (dropped) and body rows, every row padded to the header width. */
    data class Table(val header: List<String>, val rows: List<List<String>>) : MdBlock
    data class ListBlock(val items: List<MdListItem>) : MdBlock
    data class Quote(val text: String) : MdBlock
    data object Rule : MdBlock
}

/** One list item. [depth] is the nesting level (two spaces or one tab per level), [number] is set for ordered items. */
data class MdListItem(val depth: Int, val ordered: Boolean, val number: Int, val text: String)

private val HEADING = Regex("^\\s{0,3}(#{1,6})\\s+(.+?)\\s*#*\\s*$")
private val RULE = Regex("^\\s{0,3}([-*_])(\\s*\\1){2,}\\s*$")
private val BULLET = Regex("^(\\s*)[-*+]\\s+(.*)$")
private val ORDERED = Regex("^(\\s*)(\\d+)[.)]\\s+(.*)$")
private val QUOTE = Regex("^\\s{0,3}>\\s?(.*)$")
private val SEPARATOR = Regex("^\\s*\\|?\\s*:?-{2,}:?\\s*(\\|\\s*:?-{2,}:?\\s*)*\\|?\\s*$")
private val UNESCAPED_PIPE = Regex("(?<!\\\\)\\|")

/** Maximum list nesting shown; deeper items are drawn at this depth. */
private const val MAX_LIST_DEPTH = 4

/**
 * Splits a finished Markdown reply into blocks. Never throws on odd input: an unclosed code fence
 * runs to the end of the text, and any line that matches no block rule becomes paragraph text.
 */
fun parseMarkdownBlocks(source: String): List<MdBlock> {
    val lines = source.replace("\r\n", "\n").replace('\r', '\n').split('\n')
    val out = ArrayList<MdBlock>()
    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()
        when {
            trimmed.isEmpty() -> i++

            trimmed.startsWith("```") -> {
                val lang = trimmed.removePrefix("```").trim()
                i++
                val code = ArrayList<String>()
                while (i < lines.size && !lines[i].trim().startsWith("```")) {
                    code.add(lines[i])
                    i++
                }
                i++ // closing fence (absent when the text ends inside the block)
                out.add(MdBlock.Code(lang, code.joinToString("\n")))
            }

            HEADING.matches(line) -> {
                val m = HEADING.find(line)!!
                out.add(MdBlock.Heading(m.groupValues[1].length, m.groupValues[2].trim()))
                i++
            }

            RULE.matches(line) -> {
                out.add(MdBlock.Rule)
                i++
            }

            isTableStart(lines, i) -> {
                val header = splitRow(line)
                val rows = ArrayList<List<String>>()
                i += 2
                while (i < lines.size && lines[i].isNotBlank() && lines[i].contains('|')) {
                    rows.add(normalizeRow(splitRow(lines[i]), header.size))
                    i++
                }
                out.add(MdBlock.Table(header, rows))
            }

            QUOTE.matches(line) -> {
                val text = ArrayList<String>()
                while (i < lines.size && QUOTE.matches(lines[i])) {
                    text.add(QUOTE.find(lines[i])!!.groupValues[1])
                    i++
                }
                out.add(MdBlock.Quote(text.joinToString("\n").trim()))
            }

            BULLET.matches(line) || ORDERED.matches(line) -> {
                val items = ArrayList<MdListItem>()
                while (i < lines.size) {
                    val l = lines[i]
                    val b = BULLET.find(l)
                    val o = ORDERED.find(l)
                    when {
                        b != null -> {
                            items.add(MdListItem(depthOf(b.groupValues[1]), false, 0, b.groupValues[2]))
                            i++
                        }
                        o != null -> {
                            items.add(
                                MdListItem(
                                    depthOf(o.groupValues[1]), true,
                                    o.groupValues[2].toIntOrNull() ?: 1, o.groupValues[3]
                                )
                            )
                            i++
                        }
                        // Indented continuation line of the previous item.
                        l.isNotBlank() && l.startsWith(" ") && items.isNotEmpty() -> {
                            val last = items.last()
                            items[items.lastIndex] = last.copy(text = last.text + "\n" + l.trim())
                            i++
                        }
                        // A blank line keeps the list going only when another item follows.
                        l.isBlank() && nextNonBlankIsItem(lines, i) -> i++
                        else -> break
                    }
                }
                out.add(MdBlock.ListBlock(items))
            }

            else -> {
                val text = ArrayList<String>()
                while (i < lines.size && lines[i].isNotBlank() && !startsOtherBlock(lines, i)) {
                    text.add(lines[i].trim())
                    i++
                }
                out.add(MdBlock.Paragraph(text.joinToString("\n")))
            }
        }
    }
    return out
}

private fun isTableStart(lines: List<String>, i: Int): Boolean {
    if (i + 1 >= lines.size) return false
    val header = lines[i]
    if (!header.contains('|') || !SEPARATOR.matches(lines[i + 1])) return false
    // GFM: the separator row must have as many cells as the header.
    return splitRow(header).size == splitRow(lines[i + 1]).size
}

private fun startsOtherBlock(lines: List<String>, i: Int): Boolean {
    val line = lines[i]
    val trimmed = line.trim()
    return trimmed.startsWith("```") || HEADING.matches(line) || RULE.matches(line) ||
        QUOTE.matches(line) || BULLET.matches(line) || ORDERED.matches(line) || isTableStart(lines, i)
}

private fun nextNonBlankIsItem(lines: List<String>, from: Int): Boolean {
    var j = from
    while (j < lines.size && lines[j].isBlank()) j++
    return j < lines.size && (BULLET.matches(lines[j]) || ORDERED.matches(lines[j]))
}

private fun depthOf(indent: String): Int {
    var width = 0
    for (c in indent) width += if (c == '\t') 4 else 1
    return (width / 2).coerceIn(0, MAX_LIST_DEPTH)
}

/** Cells of one table row. Leading and trailing pipes are optional; `\|` is a literal pipe. */
private fun splitRow(line: String): List<String> {
    var t = line.trim()
    if (t.startsWith("|")) t = t.substring(1)
    if (t.endsWith("|") && !t.endsWith("\\|")) t = t.dropLast(1)
    return t.split(UNESCAPED_PIPE).map { it.trim().replace("\\|", "|") }
}

private fun normalizeRow(cells: List<String>, width: Int): List<String> =
    if (cells.size >= width) cells.take(width) else cells + List(width - cells.size) { "" }
