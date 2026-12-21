package com.yonatankarp.reroll.importer.yaml

/** How a scalar may be folded: a plain or single-quoted one, a block, or a double-quoted one, whose escapes stay whole. */
internal enum class Fold { Flow, Block, Quoted }

/**
 * How wide a folded scalar's lines may be: [lineWidth] (0 folds nothing), at least [minContentWidth] of each line its
 * text, the first line starting [indentAtStart] in where that is known, and [overflowed] told when a line could not
 * be broken short enough.
 */
internal class FoldWidths(
    val lineWidth: Int,
    val indentAtStart: Int?,
    val minContentWidth: Int = 20,
    val overflowed: () -> Unit = {},
)

/**
 * [text] broken into lines of at most the width given where it can be, each new line started with [indent]: at a
 * space between two other characters, never inside a more-indented line of a block, and, in a double-quoted scalar,
 * where no space serves, by an escaped break that keeps escapes whole.
 */
internal fun foldedLines(text: String, indent: String, mode: Fold, widths: FoldWidths): String {
    val lineWidth = widths.lineWidth
    if (lineWidth <= 0) return text
    val minContentWidth = if (lineWidth < widths.minContentWidth) 0 else widths.minContentWidth
    val endStep = maxOf(1 + minContentWidth, 1 + lineWidth - indent.length)
    if (text.length <= endStep) return text
    val folds = mutableListOf<Int>()
    val escapedFolds = mutableSetOf<Int>()
    var end = lineWidth - indent.length
    val indentAtStart = widths.indentAtStart
    if (indentAtStart != null) {
        if (indentAtStart > lineWidth - maxOf(2, minContentWidth)) folds.add(0) else end = lineWidth - indentAtStart
    }
    var split: Int? = null
    var prev: Char? = null
    var overflow = false
    var i = -1
    var escStart = -1
    var escEnd = -1
    if (mode == Fold.Block) {
        i = moreIndentedLinesEnd(text, i, indent.length)
        if (i != -1) end = i + endStep
    }
    while (true) {
        i += 1
        var ch: Char? = text.getOrNull(i) ?: break
        if (mode == Fold.Quoted && ch == '\\') {
            escStart = i
            i += when (text.getOrNull(i + 1)) {
                'x' -> 3
                'u' -> 5
                'U' -> 9
                else -> 1
            }
            escEnd = i
        }
        if (ch == '\n') {
            if (mode == Fold.Block) i = moreIndentedLinesEnd(text, i, indent.length)
            end = i + indent.length + endStep
            split = null
        } else {
            if (ch == ' ' && prev != null && prev != ' ' && prev != '\n' && prev != '\t') {
                val next = text.getOrNull(i + 1)
                if (next != null && next != ' ' && next != '\n' && next != '\t') split = i
            }
            if (i >= end) {
                val at = split
                if (at != null && at != 0) {
                    folds.add(at)
                    end = at + endStep
                    split = null
                } else if (mode == Fold.Quoted) {
                    while (prev == ' ' || prev == '\t') {
                        prev = ch
                        i += 1
                        ch = text.getOrNull(i)
                        overflow = true
                    }
                    val j = if (i > escEnd + 1) i - 2 else escStart - 1
                    if (j in escapedFolds) return text
                    folds.add(j)
                    escapedFolds.add(j)
                    end = j + endStep
                    split = null
                } else {
                    overflow = true
                }
            }
        }
        prev = ch
    }
    if (overflow) widths.overflowed()
    if (folds.isEmpty()) return text
    val result = StringBuilder(text.substring(0, folds[0]))
    folds.forEachIndexed { index, fold ->
        val until = folds.getOrNull(index + 1)?.takeIf { it != 0 } ?: text.length
        if (fold == 0) {
            result.setLength(0)
            result.append('\n').append(indent).append(text, 0, until)
        } else {
            if (mode == Fold.Quoted && fold in escapedFolds) result.append(text[fold]).append('\\')
            result.append('\n').append(indent).append(text, fold + 1, until)
        }
    }
    return result.toString()
}

/** Where the more-indented lines starting after [from] end: the last of their line breaks, or [from] if none is. */
private fun moreIndentedLinesEnd(text: String, from: Int, indent: Int): Int {
    var i = from
    var end = from
    var start = from + 1
    var ch = text.getOrNull(start)
    while (ch == ' ' || ch == '\t') {
        if (i < start + indent) {
            i += 1
            ch = text.getOrNull(i)
        } else {
            do {
                i += 1
                ch = text.getOrNull(i)
            } while (ch != null && ch != '\n')
            end = i
            start = i + 1
            ch = text.getOrNull(start)
        }
    }
    return end
}
