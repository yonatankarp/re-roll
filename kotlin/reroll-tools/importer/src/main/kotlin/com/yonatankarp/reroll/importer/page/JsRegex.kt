package com.yonatankarp.reroll.importer.page

import java.util.BitSet

/**
 * A pattern written in JavaScript's flavour, the one a book's parsers are written in, compiled to a [Regex] that
 * matches what it matches there. The two flavours read the same text differently in places a book's pages reach:
 *
 * - `\s` is every Unicode space (the no-break space among them) and the line and paragraph separators, never U+0085;
 * - `.` stops at `\n`, `\r`, U+2028 and U+2029 only, and at nothing under the `s` flag;
 * - `$` is the end of the text only, never before a last line break, and `^` and `$` under the `m` flag are the edges
 *   of lines broken by those four only;
 * - under the `i` flag two characters are the same when their upper cases are, but a character outside ASCII is never
 *   the same as one inside it (the long s is not an s, the Kelvin sign not a k);
 * - a `{` that starts no count, `[]` and `[^]` are allowed, and `\v` is the vertical tab;
 * - under the `u` flag a character outside the BMP is one character, not two, and `\p{…}` and `\P{…}` name a general
 *   category (`L`, `Lu`, `M`, …), in a class or out of one.
 *
 * Flags are `g`, `i`, `m`, `s` and `u`. The `g` flag is not the pattern's but [replace]'s: with it every match is
 * replaced, without it the first. What the flavour has and is not used here is refused rather than read another way:
 * the `y`, `d` and `v` flags, `i` with `u`, a back reference under `i` or past `\9`, an octal escape, a `\c` without a
 * letter, a `\p` naming anything but a general category, and a group name that is not ASCII letters and digits.
 */
class JsRegex(source: String, flags: String = "") {
    private val global = 'g' in flags

    private val translation = run {
        require(flags.all { it in "gimsu" } && flags.toSet().size == flags.length && !("i" in flags && "u" in flags)) {
            "Unsupported flags: $flags"
        }
        Translation(source, 'i' in flags, 'm' in flags, 's' in flags, 'u' in flags)
    }

    /** The compiled pattern, for finding and testing; [replace] for replacing, as its replacement text is read. */
    val regex = Regex(translation.pattern)

    /**
     * [text] with the first match, or under `g` every match, replaced by [replacement], in which `$$` is a dollar
     * sign, `$&` the match, `` $` `` and `$'` the text before and after it, `$1` to `$99` a group and `$<name>` a named
     * one, a group that took no part being nothing; a `$` that starts none of these is itself.
     */
    fun replace(text: String, replacement: String): String = replace(text) { match -> substitute(match, text, replacement) }

    /** [text] with the first match, or under `g` every match, replaced by what [transform] makes of it. */
    fun replace(text: String, transform: (MatchResult) -> String): String =
        if (global) {
            regex.replace(text, transform)
        } else {
            regex.find(text)?.let { text.replaceRange(it.range, transform(it)) } ?: text
        }

    private fun substitute(match: MatchResult, text: String, replacement: String): String = buildString {
        val groups = match.groups.size - 1
        var index = 0
        while (index < replacement.length) {
            val char = replacement[index]
            val next = replacement.getOrNull(index + 1)
            if (char != '$' || next == null) {
                append(char)
                index += 1
                continue
            }
            val twoDigits = replacement.substring(index + 1, minOf(index + 3, replacement.length))
                .takeIf { it.length == 2 && it.all(Char::isAsciiDigit) }?.toInt()?.takeIf { it in 1..groups }
            val oneDigit = next.takeIf(Char::isAsciiDigit)?.digitToInt()?.takeIf { it in 1..groups }
            val close = replacement.indexOf('>', index + 2)
            when {
                next == '$' -> append('$').also { index += 2 }
                next == '&' -> append(match.value).also { index += 2 }
                next == '`' -> append(text, 0, match.range.first).also { index += 2 }
                next == '\'' -> append(text, match.range.last + 1, text.length).also { index += 2 }
                twoDigits != null -> append(match.groups[twoDigits]?.value.orEmpty()).also { index += 3 }
                oneDigit != null -> append(match.groups[oneDigit]?.value.orEmpty()).also { index += 2 }
                next == '<' && translation.names.isNotEmpty() && close != -1 -> {
                    val name = replacement.substring(index + 2, close)
                    if (name in translation.names) append(match.groups[name]?.value.orEmpty())
                    index = close + 1
                }
                else -> append('$').also { index += 1 }
            }
        }
    }
}

private fun Char.isAsciiDigit(): Boolean = this in '0'..'9'

/** The spaces `\s` stands for, as ranges of a class. */
private val SPACES = listOf(
    0x09..0x0D, 0x20..0x20, 0xA0..0xA0, 0x1680..0x1680, 0x2000..0x200A, 0x2028..0x2029, 0x202F..0x202F,
    0x205F..0x205F, 0x3000..0x3000, 0xFEFF..0xFEFF,
)

private const val UNITS = 0x10000

/** What ends a line for `.`, `^` and `$`. */
private const val LINE_BREAKS = """\n\r\x{2028}\x{2029}"""

/**
 * Each UTF-16 unit's case under the `i` flag: its upper case where that is one unit, and the unit itself where the
 * upper case is longer or would take a unit outside ASCII into it.
 */
private val caseOf: IntArray by lazy {
    IntArray(UNITS) { unit ->
        val upper = unit.toChar().toString().uppercase()
        val single = upper.singleOrNull()?.code
        if (single == null || (unit >= 0x80 && single < 0x80)) unit else single
    }
}

/** The units of each case under the `i` flag, by the case. */
private val sameCase: Map<Int, List<Int>> by lazy { (0 until UNITS).groupBy { caseOf[it] } }

/** One pattern read in the flavour and written in Java's, as [pattern]. */
private class Translation(
    private val source: String,
    private val ignoreCase: Boolean,
    multiline: Boolean,
    dotAll: Boolean,
    private val unicode: Boolean,
) {
    private var index = 0
    private val out = StringBuilder()
    private val dot = if (dotAll) "(?s:.)" else "[^$LINE_BREAKS]"
    private val start = if (multiline) "(?<![^$LINE_BREAKS])" else "^"
    private val end = if (multiline) "(?![^$LINE_BREAKS])" else "\\z"

    /** The names of the pattern's named groups. */
    val names = mutableSetOf<String>()

    val pattern: String

    init {
        while (index < source.length) step()
        pattern = out.toString()
    }

    private fun step() {
        when (val char = source[index++]) {
            '\\' -> escape()
            '[' -> characterClass()
            '.' -> out.append(dot)
            '^' -> out.append(start)
            '$' -> out.append(end)
            '(' -> group()
            '{' -> out.append(count() ?: "\\{")
            '}' -> out.append("\\}")
            ']' -> out.append("\\]")
            '*', '+', '?', '|', ')' -> out.append(char)
            else -> literal(char.code)
        }
    }

    private fun escape() {
        val char = source.getOrNull(index++) ?: throw IllegalArgumentException("A pattern ends in a backslash: $source")
        when (char) {
            'd', 'D', 'w', 'W', 'b', 'B' -> out.append('\\').append(char)
            's' -> out.append(set(spaces(), negated = false))
            'S' -> out.append(set(spaces(), negated = true))
            'p', 'P' -> if (unicode) out.append(category(char)) else literal(char.code)
            in '1'..'9' -> {
                require(!ignoreCase) { "A back reference under the i flag: $source" }
                require(source.getOrNull(index)?.isAsciiDigit() != true) { "A back reference past \\9: $source" }
                out.append('\\').append(char)
            }
            'k' -> {
                val close = source.indexOf('>', index)
                require(!ignoreCase && source.getOrNull(index) == '<' && close != -1) { "A named back reference: $source" }
                out.append("\\k").append(groupName(source.substring(index, close + 1)))
                index = close + 1
            }
            else -> literal(characterEscape(char))
        }
    }

    // A general category named after \p or \P under the u flag, as Java names it.
    private fun category(escape: Char): String {
        val close = source.indexOf('}', index)
        val name = if (source.getOrNull(index) == '{' && close != -1) source.substring(index + 1, close) else ""
        require(Regex("[A-Z][a-z]?").matches(name)) { "A \\p that names no general category: $source" }
        index = close + 1
        return "\\$escape{$name}"
    }

    // An escape that stands for one character, within a class or outside one.
    private fun characterEscape(char: Char): Int = when (char) {
        'n' -> '\n'.code
        'r' -> '\r'.code
        't' -> '\t'.code
        'f' -> 0x0C
        'v' -> 0x0B
        '0' -> {
            require(source.getOrNull(index)?.isAsciiDigit() != true) { "An octal escape: $source" }
            0
        }
        'x' -> hex(2)
        'u' -> hex(4)
        'c' -> {
            val letter = source.getOrNull(index++)
            require(letter != null && (letter in 'a'..'z' || letter in 'A'..'Z')) { "A \\c without a letter: $source" }
            letter.code % 32
        }
        in '1'..'9' -> throw IllegalArgumentException("An octal escape: $source")
        else -> char.code
    }

    private fun hex(digits: Int): Int {
        val text = source.substring(index, minOf(index + digits, source.length))
        val value = text.takeIf { it.length == digits }?.toIntOrNull(16)
        requireNotNull(value) { "A \\x or \\u without its digits: $source" }
        index += digits
        return value
    }

    private fun literal(unit: Int) {
        val units = if (ignoreCase) sameCase.getValue(caseOf[unit]) else listOf(unit)
        if (units.size > 1) {
            out.append(set(BitSet(UNITS).apply { units.forEach(::set) }, negated = false))
        } else if (unit.toChar() in "\\^$.|?*+()[]{}") {
            out.append('\\').append(unit.toChar())
        } else {
            out.append(unit.toChar())
        }
    }

    private fun group() {
        if (source.startsWith("?<", index) && source.getOrNull(index + 2) !in listOf('=', '!')) {
            val close = source.indexOf('>', index)
            require(close != -1) { "A group's name is not closed: $source" }
            val bracketed = groupName(source.substring(index + 1, close + 1))
            names += bracketed.removePrefix("<").removeSuffix(">")
            out.append("(?").append(bracketed)
            index = close + 1
        } else {
            out.append('(')
        }
    }

    private fun groupName(bracketed: String): String {
        val name = bracketed.removePrefix("<").removeSuffix(">")
        require(name.isNotEmpty() && name[0].isLetter() && name.all { it in 'a'..'z' || it in 'A'..'Z' || it.isAsciiDigit() }) {
            "A group name that is not ASCII letters and digits: $source"
        }
        return bracketed
    }

    // A count such as {2} or {1,3}; null where the brace starts none and is itself.
    private fun count(): String? {
        val close = source.indexOf('}', index)
        val body = if (close == -1) null else source.substring(index, close)
        if (body == null || !Regex("""\d+(,\d*)?""").matches(body)) return null
        index = close + 1
        return "{$body}"
    }

    private fun characterClass() {
        val negated = source.getOrNull(index) == '^'
        if (negated) index += 1
        val units = BitSet(UNITS)
        val categories = StringBuilder()
        while (true) {
            val char = source.getOrNull(index++) ?: throw IllegalArgumentException("A class is not closed: $source")
            if (char == ']') break
            if (char == '\\' && unicode && source.getOrNull(index) in listOf('p', 'P')) {
                index += 1
                categories.append(category(source[index - 1]))
                continue
            }
            val first = classAtom(char)
            val isRange = source.getOrNull(index) == '-' && source.getOrNull(index + 1).let { it != null && it != ']' }
            if (first is ClassAtom.Unit && isRange) {
                index += 1
                val last = classAtom(source[index++])
                if (last is ClassAtom.Unit) {
                    require(first.unit <= last.unit) { "A range out of order: $source" }
                    units.set(first.unit, last.unit + 1)
                } else {
                    units.set(first.unit)
                    units.set('-'.code)
                    last.addTo(units)
                }
            } else {
                first.addTo(units)
            }
        }
        val closed = if (ignoreCase) folded(units) else units
        out.append(set(closed, negated, categories.toString()))
    }

    private fun classAtom(char: Char): ClassAtom {
        if (char != '\\') return ClassAtom.Unit(char.code)
        val escaped = source.getOrNull(index++) ?: throw IllegalArgumentException("A class ends in a backslash: $source")
        return when (escaped) {
            'd' -> ClassAtom.Units(ranges(listOf('0'.code..'9'.code)), negated = false)
            'D' -> ClassAtom.Units(ranges(listOf('0'.code..'9'.code)), negated = true)
            'w' -> ClassAtom.Units(word(), negated = false)
            'W' -> ClassAtom.Units(word(), negated = true)
            's' -> ClassAtom.Units(spaces(), negated = false)
            'S' -> ClassAtom.Units(spaces(), negated = true)
            'b' -> ClassAtom.Unit(0x08)
            '-' -> ClassAtom.Unit('-'.code)
            else -> ClassAtom.Unit(characterEscape(escaped))
        }
    }

    // Every unit whose case is the case of one in [units].
    private fun folded(units: BitSet): BitSet = BitSet(UNITS).apply {
        units.stream().forEach { unit -> sameCase.getValue(caseOf[unit]).forEach(::set) }
    }
}

/** One member of a class: a single unit, which may start a range, or a set such as `\d`. */
private sealed interface ClassAtom {
    fun addTo(units: BitSet)

    class Unit(val unit: Int) : ClassAtom {
        override fun addTo(units: BitSet) = units.set(unit)
    }

    class Units(private val members: BitSet, private val negated: Boolean) : ClassAtom {
        override fun addTo(units: BitSet) {
            for (unit in 0 until UNITS) if (members[unit] != negated) units.set(unit)
        }
    }
}

private fun ranges(ranges: List<IntRange>): BitSet =
    BitSet(UNITS).apply { ranges.forEach { set(it.first, it.last + 1) } }

private fun spaces(): BitSet = ranges(SPACES)

private fun word(): BitSet = ranges(listOf('0'.code..'9'.code, 'A'.code..'Z'.code, '_'.code..'_'.code, 'a'.code..'z'.code))

/**
 * [units] and the general [categories] as a Java class: what is in it, or under [negated] what is not; a class of
 * nothing matches nothing.
 */
private fun set(units: BitSet, negated: Boolean, categories: String = ""): String {
    if (units.isEmpty && categories.isEmpty()) return if (negated) "(?s:.)" else "(?!)"
    val members = StringBuilder()
    var unit = units.nextSetBit(0)
    while (unit >= 0) {
        val last = units.nextClearBit(unit) - 1
        members.append("\\x{").append(unit.toString(16)).append('}')
        if (last > unit) members.append("-\\x{").append(last.toString(16)).append('}')
        unit = units.nextSetBit(last + 1)
    }
    return if (negated) "[^$members$categories]" else "[$members$categories]"
}
