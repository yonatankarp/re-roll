package com.yonatankarp.reroll.importer.yaml

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.json.unpairedAt
import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

/**
 * Text as YAML, in the plainest style that reads back as the same text: plain where it can stand alone, a block where
 * it runs over lines, quoted where it must be (single quotes where it holds a double quote and no single one, double
 * quotes otherwise), always double-quoted where it holds a control character or a lone surrogate.
 */
internal fun yamlString(value: String, written: YamlContext): String {
    // A string's own copy, so what it sets for itself (a block forced to indent) goes no further.
    val context = written.copy()
    val controls = value.indices.any { index ->
        val char = value[index]
        char in '\u0000'..'\u0008' || char in '\u000B'..'\u001F' || char in '\u007F'..'\u009F' || value.unpairedAt(index)
    }
    return if (controls) doubleQuoted(value, context) else plain(value, context)
}

// What a plain scalar may not be: an indicator first, a lone or spaced - or ?, a ': ' or ' #' inside, a space next to
// a line break, or a space or colon last.
private val notPlain = JsRegex("""^[\n\t ,[\]{}#&*!|>'"%@`]|^[?-]$|^[?-][ \t]|[\n:][ \t]|[ \t]\n|[\n\t ]#|[\n\t :]$""")

// What plain text would read back as other than text: null, a flag or a number.
private val notText = listOf(
    """^(?:~|[Nn]ull|NULL)?$""",
    """^(?:[Tt]rue|TRUE|[Ff]alse|FALSE)$""",
    """^0o[0-7]+$""",
    """^[-+]?[0-9]+$""",
    """^0x[0-9a-fA-F]+$""",
    """^(?:[-+]?\.(?:inf|Inf|INF)|\.nan|\.NaN|\.NAN)$""",
    """^[-+]?(?:\.[0-9]+|[0-9]+(?:\.[0-9]*)?)[eE][-+]?[0-9]+$""",
    """^[-+]?(?:\.[0-9]+|[0-9]+\.[0-9]*)$""",
).map { JsRegex(it) }

private val documentMarker = JsRegex("""^(%|---|\.\.\.)""", "m")
private val lineBreaks = JsRegex("""\n+""", "g")
private val spacedBreak = JsRegex("""[ \t]\n|\n[ \t]""")
private val singleQuote = JsRegex("'", "g")
private val endsInSpacedLine = JsRegex("""\n[\t ]+$""")
private val blockEndNewlines = JsRegex("""(^|(?<!\n))\n+(?!\n|$)""", "g")
private val moreIndented = JsRegex("""(?:^|\n)([\t ].*)(?:([\n\t ]*)\n(?![\n\t ]))?""", "g")

private fun containsDocumentMarker(value: String): Boolean = documentMarker.regex.containsMatchIn(value)

private fun plain(value: String, context: YamlContext): String {
    val indent = context.indent
    if (context.implicitKey && '\n' in value) return quoted(value, context)
    if (notPlain.regex.containsMatchIn(value)) {
        return if (context.implicitKey || '\n' !in value) quoted(value, context) else block(value, context)
    }
    if (!context.implicitKey && '\n' in value) return block(value, context)
    if (containsDocumentMarker(value)) {
        if (indent.isEmpty()) {
            context.forceBlockIndent = true
            return block(value, context)
        } else if (context.implicitKey && indent == context.indentStep) {
            return quoted(value, context)
        }
    }
    val text = lineBreaks.replace(value, "$&\n$indent")
    if (notText.any { it.regex.containsMatchIn(text) }) return quoted(value, context)
    return if (context.implicitKey) text else foldedLines(text, indent, Fold.Flow, context.flowWidths())
}

private fun quoted(value: String, context: YamlContext): String {
    val hasDouble = '"' in value
    val hasSingle = '\'' in value
    return if (hasDouble && !hasSingle) singleQuoted(value, context) else doubleQuoted(value, context)
}

private fun singleQuoted(value: String, context: YamlContext): String {
    if ((context.implicitKey && '\n' in value) || spacedBreak.regex.containsMatchIn(value)) return doubleQuoted(value, context)
    val indent = context.indent.ifEmpty { if (containsDocumentMarker(value)) "  " else "" }
    val text = "'" + lineBreaks.replace(singleQuote.replace(value, "''"), "$&\n$indent") + "'"
    return if (context.implicitKey) text else foldedLines(text, indent, Fold.Flow, context.flowWidths())
}

private fun doubleQuoted(value: String, context: YamlContext): String {
    val json = jsonText(Value.Text(value))
    val indent = context.indent.ifEmpty { if (containsDocumentMarker(value)) "  " else "" }
    val text = StringBuilder()
    var start = 0
    var i = 0
    while (i < json.length) {
        var ch = json[i]
        if (ch == ' ' && json.getOrNull(i + 1) == '\\' && json.getOrNull(i + 2) == 'n') {
            // A space before a line break is escaped, or folding would take it.
            text.append(json, start, i).append("\\ ")
            i += 1
            start = i
            ch = '\\'
        }
        if (ch == '\\') {
            when (json.getOrNull(i + 1)) {
                'u' -> {
                    text.append(json, start, i)
                    val code = json.substring(i + 2, i + 6)
                    text.append(
                        when (code) {
                            "0000" -> "\\0"
                            "0007" -> "\\a"
                            "000b" -> "\\v"
                            "001b" -> "\\e"
                            "0085" -> "\\N"
                            "00a0" -> "\\_"
                            "2028" -> "\\L"
                            "2029" -> "\\P"
                            else -> if (code.startsWith("00")) "\\x" + code.substring(2) else json.substring(i, i + 6)
                        },
                    )
                    i += 5
                    start = i + 1
                }
                'n' -> if (context.implicitKey || json.getOrNull(i + 2) == '"' || json.length < DOUBLE_QUOTED_MIN_MULTILINE_LENGTH) {
                    i += 1
                } else {
                    // Folding takes the first line break, so a break is written as two.
                    text.append(json, start, i).append("\n\n")
                    while (json.getOrNull(i + 2) == '\\' && json.getOrNull(i + 3) == 'n' && json.getOrNull(i + 4) != '"') {
                        text.append('\n')
                        i += 2
                    }
                    text.append(indent)
                    // A space after a line break is escaped, or folding would take it.
                    if (json.getOrNull(i + 2) == ' ') text.append('\\')
                    i += 1
                    start = i + 1
                }
                else -> i += 1
            }
        }
        i += 1
    }
    val written = if (start != 0) text.append(json, start, json.length).toString() else json
    return if (context.implicitKey) written else foldedLines(written, indent, Fold.Quoted, context.flowWidths())
}

private fun block(original: String, context: YamlContext): String {
    // A block cannot end in white space unless its last line holds more, so such text is quoted.
    if (endsInSpacedLine.regex.containsMatchIn(original)) return quoted(original, context)
    val indent = context.indent.ifEmpty { if (context.forceBlockIndent || containsDocumentMarker(original)) "  " else "" }
    val literal = !lineLengthOverLimit(original, context.lineWidth, indent.length)
    if (original.isEmpty()) return if (literal) "|\n" else ">\n"
    var value = original
    var endStart = value.length
    while (endStart > 0 && value[endStart - 1] in "\n\t ") endStart -= 1
    var end = value.substring(endStart)
    val endNewline = end.indexOf('\n')
    val chomp = when {
        endNewline == -1 -> "-"
        value == end || endNewline != end.length - 1 -> "+"
        else -> ""
    }
    if (end.isNotEmpty()) {
        value = value.substring(0, value.length - end.length)
        if (end.last() == '\n') end = end.dropLast(1)
        end = blockEndNewlines.replace(end, "$&$indent")
    }
    var startWithSpace = false
    var startEnd = 0
    var startNewline = -1
    while (startEnd < value.length) {
        when (value[startEnd]) {
            ' ' -> startWithSpace = true
            '\n' -> startNewline = startEnd
            else -> break
        }
        startEnd += 1
    }
    var start = value.substring(0, if (startNewline < startEnd) startNewline + 1 else startEnd)
    if (start.isNotEmpty()) {
        value = value.substring(start.length)
        start = lineBreaks.replace(start, "$&$indent")
    }
    val header = (if (startWithSpace) (if (indent.isNotEmpty()) "2" else "1") else "") + chomp
    if (!literal) {
        // More-indented lines are not folded.
        val foldedValue = lineBreaks.replace(moreIndented.replace(lineBreaks.replace(value, "\n$&"), "$1$2"), "$&$indent")
        var literalFallback = false
        val widths = FoldWidths(context.lineWidth, context.indent.length, overflowed = { literalFallback = true })
        val body = foldedLines("$start$foldedValue$end", indent, Fold.Block, widths)
        if (!literalFallback) return ">$header\n$indent$body"
    }
    return "|$header\n$indent$start${lineBreaks.replace(value, "$&$indent")}$end"
}

private fun lineLengthOverLimit(text: String, lineWidth: Int, indentLength: Int): Boolean {
    if (lineWidth <= 0) return false
    val limit = lineWidth - indentLength
    if (text.length <= limit) return false
    var start = 0
    for (i in text.indices) {
        if (text[i] == '\n') {
            if (i - start > limit) return true
            start = i + 1
            if (text.length - start <= limit) return false
        }
    }
    return true
}

private const val DOUBLE_QUOTED_MIN_MULTILINE_LENGTH = 40
