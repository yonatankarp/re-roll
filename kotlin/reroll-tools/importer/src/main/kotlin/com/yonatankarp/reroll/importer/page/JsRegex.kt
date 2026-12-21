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
 * letter, a `\p` naming anything but a general category, a group name that is not ASCII letters and digits, a
 * group that may repeat more than once with a capturing group inside it, and a part that can match nothing counted
 * other than exactly (the flavour refuses a repetition past the least count that matches nothing; Java takes it).
 */
class JsRegex(source: String, flags: String = "") {
    private val global = 'g' in flags
    private val unicode = 'u' in flags

    private val translation = run {
        require(flags.all { it in "gimsu" } && flags.toSet().size == flags.length && !("i" in flags && "u" in flags)) {
            "Unsupported flags: $flags"
        }
        Translation(source, 'i' in flags, 'm' in flags, 's' in flags, unicode)
    }

    /** The compiled pattern. Its groups are numbered as Java numbers them; [find] and [findAll] number them as written. */
    internal val regex = Regex(translation.pattern)

    /** Whether [text] holds a match. */
    fun test(text: String): Boolean = regex.containsMatchIn(text)

    /** The first match in [text] at [startIndex] or after it, or null. */
    fun find(text: String, startIndex: Int = 0): JsMatch? = regex.find(text, startIndex)?.let(::matchOf)

    /**
     * Every match in [text], from its start: each next one sought where the last ended, or past it where the last
     * matched nothing, an empty match at the very end of the text included.
     */
    fun findAll(text: String): Sequence<JsMatch> = sequence {
        var from = 0
        while (from <= text.length) {
            val match = regex.find(text, from) ?: break
            yield(matchOf(match))
            from = if (match.value.isEmpty()) after(text, match.range.first) else match.range.last + 1
        }
    }

    /**
     * [text] split at each match, with the text of each group of the match between the pieces (a group that took no
     * part as null); a match ending where the last piece began splits nothing. An empty text is one piece unless the
     * pattern matches it.
     */
    fun split(text: String): List<String?> {
        if (text.isEmpty()) return if (regex.matchAt(text, 0) != null) emptyList() else listOf(text)
        val pieces = mutableListOf<String?>()
        var piece = 0
        var at = 0
        while (at < text.length) {
            val match = regex.matchAt(text, at)
            val end = match?.let { it.range.last + 1 }
            if (match == null || end == piece) {
                at = after(text, at)
                continue
            }
            pieces += text.substring(piece, at)
            pieces += matchOf(match).groups.drop(1)
            piece = checkNotNull(end)
            at = piece
        }
        pieces += text.substring(piece)
        return pieces
    }

    // Where the next search starts after an empty match at [at]: the next unit, or under u the next code point.
    private fun after(text: String, at: Int): Int =
        if (unicode && at < text.length && text[at].isHighSurrogate() && text.getOrNull(at + 1)?.isLowSurrogate() == true) at + 2 else at + 1

    private fun matchOf(match: MatchResult): JsMatch =
        JsMatch(match.value, match.range, translation.javaGroups.map { match.groups[it]?.value }, translation.names.associateWith { match.groups[it]?.value })

    /**
     * [text] with the first match, or under `g` every match, replaced by [replacement], in which `$$` is a dollar
     * sign, `$&` the match, `` $` `` and `$'` the text before and after it, `$1` to `$99` a group and `$<name>` a named
     * one, a group that took no part being nothing; a `$` that starts none of these is itself.
     */
    fun replace(text: String, replacement: String): String = replace(text) { match -> substitute(match, text, replacement) }

    /** [text] with the first match, or under `g` every match, replaced by what [transform] makes of it. */
    fun replace(text: String, transform: (JsMatch) -> String): String {
        val matches = if (global) findAll(text).toList() else listOfNotNull(find(text))
        if (matches.isEmpty()) return text
        val out = StringBuilder()
        var from = 0
        for (match in matches) {
            out.append(text, from, match.range.first).append(transform(match))
            from = match.range.last + 1
        }
        return out.append(text, from, text.length).toString()
    }

    private fun substitute(match: JsMatch, text: String, replacement: String): String = buildString {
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
                twoDigits != null -> append(match.groups[twoDigits].orEmpty()).also { index += 3 }
                oneDigit != null -> append(match.groups[oneDigit].orEmpty()).also { index += 2 }
                next == '<' && translation.names.isNotEmpty() && close != -1 -> {
                    append(match.named[replacement.substring(index + 2, close)].orEmpty())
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

/** The word characters a word boundary stands between: ASCII letters, digits and the underscore. */
private const val WORD = "[A-Za-z0-9_]"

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

    private val groups = Groups(source)

    /** The names of the pattern's named groups. */
    val names = mutableSetOf<String>()

    /** The Java group of each group as written, the whole match first. */
    val javaGroups: List<Int> = listOf(0) + groups.java

    // Each group open, by depth: whether a back reference names it, closed with its marker, whether it captures, and
    // whether a group inside it does.
    private class Open(val referenced: Boolean, val capturing: Boolean, val number: Int?, var holdsCapture: Boolean = false) {
        val captures = mutableListOf<Int>()
    }

    // The groups a quantifier repeats, and the groups back references name, checked once the whole pattern is read.
    private val repeated = mutableSetOf<Int>()
    private val referencedNumbers = mutableListOf<Int>()

    private val opened = ArrayDeque<Open>()
    private var written = 0

    // Whether what is read so far can match nothing: by depth, the alternative being read and whether an earlier
    // alternative can; the atom read last, until a count or the next atom settles it; and whether a count was the last
    // thing read, so that a "?" after it makes it lazy rather than counting again.
    private class Level(val lookaround: Boolean, val negative: Boolean = false, val behind: Boolean = false) {
        var alternative = true
        var earlierAlternative = false
    }

    private val levels = ArrayDeque<Level>().apply { addLast(Level(lookaround = false)) }
    private var pending: Boolean? = null
    private var counted = false

    private fun settle() {
        pending?.let { levels.last().alternative = levels.last().alternative && it }
        pending = null
        counted = false
    }

    private fun atom(matchesNothing: Boolean) {
        settle()
        pending = matchesNothing
    }

    // A count of [least] to [most] (null for no end) on the atom before it. The flavour refuses a repetition past the
    // least that matches nothing, where Java takes it, so an atom that can match nothing may only be counted exactly.
    private fun counting(least: Int, most: Int?) {
        val atom = pending
        if (atom != null) {
            require(!atom || (most == least && least <= 1)) { "A repeated part can match nothing, which the flavour refuses to repeat: $source" }
            pending = atom || least == 0
        }
        counted = true
        // The flavour matches a lookbehind of any length; Java's must have a bound, and reads some without one apart.
        require(most != null || levels.none { it.behind }) { "A lookbehind of no bound: $source" }
    }

    val pattern: String

    init {
        while (index < source.length) step()
        // The flavour clears a repeated group's capture at each repetition and reverts one it backtracks out of, where
        // Java keeps it, so a back reference to a repeated group reads apart.
        require(referencedNumbers.none { it in repeated }) { "A back reference to a repeated group: $source" }
        pattern = out.toString()
    }

    private fun close() {
        settle()
        val level = if (levels.size > 1) levels.removeLast() else null
        val group = opened.removeLastOrNull()
        out.append(if (group?.referenced == true) ")())" else ")")
        if (group == null) return
        // Each repetition clears the groups inside it in the flavour, which Java's matcher cannot do.
        require(!(group.holdsCapture && repeatsMoreThanOnce())) {
            "A group that may repeat holds a capture, cleared at each repetition only in the flavour: $source"
        }
        val inside = group.captures + listOfNotNull(group.number)
        if (isCounted()) repeated += inside
        opened.lastOrNull()?.let {
            it.holdsCapture = it.holdsCapture || group.capturing || group.holdsCapture
            it.captures += inside
        }
        if (level != null) pending = level.lookaround || level.alternative || level.earlierAlternative
    }

    // Whether a quantifier other than an exact count of one follows at the cursor.
    private fun isCounted(): Boolean = when (source.getOrNull(index)) {
        '*', '+', '?' -> true
        '{' -> Regex("""\{(\d+)(,\d*)?}""").matchAt(source, index)?.let { it.value != "{1}" } == true
        else -> false
    }

    // Whether the quantifier at the cursor lets the atom before it match more than once.
    private fun repeatsMoreThanOnce(): Boolean = when (source.getOrNull(index)) {
        '*', '+' -> true
        '{' -> Regex("""\{(\d+)(,(\d*))?}""").matchAt(source, index)?.let { count ->
            val (least, comma, most) = count.destructured
            when {
                comma.isEmpty() -> least.toInt() > 1
                most.isEmpty() -> true
                else -> most.toInt() > 1
            }
        } == true
        else -> false
    }

    // A back reference to the group written [number]th: its text, or nothing where the group took no part, told by
    // the marker after it.
    private fun backReference(number: Int) {
        require(!ignoreCase) { "A back reference under the i flag: $source" }
        require(opened.none { it.number == number }) { "A back reference from inside its own group: $source" }
        referencedNumbers += number
        val java = groups.java[number - 1]
        val marker = checkNotNull(groups.marker[number - 1]) { "A back reference with no marker: $source" }
        out.append("(?:\\").append(java).append("|(?!\\").append(marker).append("))")
    }

    private fun step() {
        when (val char = source[index++]) {
            '\\' -> escape()
            '[' -> {
                atom(matchesNothing = false)
                characterClass()
            }
            '.' -> {
                atom(matchesNothing = false)
                out.append(dot)
            }
            '^' -> {
                atom(matchesNothing = true)
                out.append(start)
            }
            '$' -> {
                atom(matchesNothing = true)
                out.append(end)
            }
            '(' -> {
                settle()
                group()
            }
            ')' -> close()
            '{' -> count()?.let { out.append(it) } ?: run {
                atom(matchesNothing = false)
                out.append("\\{")
            }
            '}', ']' -> {
                atom(matchesNothing = false)
                out.append('\\').append(char)
            }
            '*' -> {
                counting(0, null)
                out.append(char)
            }
            '+' -> {
                counting(1, null)
                out.append(char)
            }
            '?' -> {
                // After a count, it makes the count lazy.
                if (counted) counted = false else counting(0, 1)
                out.append(char)
            }
            '|' -> {
                settle()
                levels.last().earlierAlternative = levels.last().earlierAlternative || levels.last().alternative
                levels.last().alternative = true
                out.append(char)
            }
            else -> {
                atom(matchesNothing = false)
                literal(char.code)
            }
        }
    }

    private fun escape() {
        val char = source.getOrNull(index++) ?: throw IllegalArgumentException("A pattern ends in a backslash: $source")
        // A word boundary and a back reference can match nothing; any other escape matches one character.
        val reference = (char in '1'..'9' && char.digitToInt() <= groups.java.size) || char == 'k'
        atom(matchesNothing = char == 'b' || char == 'B' || reference)
        when (char) {
            'd', 'D', 'w', 'W' -> out.append('\\').append(char)
            'b' -> out.append("(?:(?<=$WORD)(?!$WORD)|(?<!$WORD)(?=$WORD))")
            'B' -> out.append("(?:(?<=$WORD)(?=$WORD)|(?<!$WORD)(?!$WORD))")
            's' -> out.append(set(spaces(), negated = false))
            'S' -> out.append(set(spaces(), negated = true))
            'p', 'P' -> if (unicode) out.append(category(char)) else literal(char.code)
            in '1'..'9' -> {
                require(source.getOrNull(index)?.isAsciiDigit() != true) { "A back reference past \\9: $source" }
                val number = char.digitToInt()
                when {
                    number <= groups.java.size -> backReference(number)
                    // With no such group, \8 and \9 are the digits themselves, and \1 to \7 octal escapes.
                    number >= 8 -> literal(char.code)
                    else -> throw IllegalArgumentException("An octal escape: $source")
                }
            }
            'k' -> {
                val close = source.indexOf('>', index)
                require(source.getOrNull(index) == '<' && close != -1) { "A named back reference: $source" }
                val name = groupName(source.substring(index, close + 1)).removePrefix("<").removeSuffix(">")
                val number = groups.named.indexOf(name) + 1
                require(number > 0) { "A back reference to no group: $source" }
                index = close + 1
                backReference(number)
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
        val capturing = source.getOrNull(index) != '?' || (source.startsWith("?<", index) && source.getOrNull(index + 2) !in listOf('=', '!'))
        val referenced = capturing && groups.marker[written] != null
        if (capturing) written += 1
        // A capture from a failed attempt leaks out of a negative lookaround in Java, and the flavour reads a
        // lookbehind right to left, greedily, where Java tries the shortest first.
        require(!capturing || levels.none { it.negative || it.behind }) { "A capture inside a negative lookaround or a lookbehind: $source" }
        opened.addLast(Open(referenced, capturing, if (capturing) written else null))
        val lookaround = listOf("?=", "?!", "?<=", "?<!").firstOrNull { source.startsWith(it, index) }
        levels.addLast(Level(lookaround != null, lookaround == "?!" || lookaround == "?<!", lookaround?.startsWith("?<") == true))
        if (referenced) out.append("(?:")
        if (source.startsWith("?<", index) && source.getOrNull(index + 2) !in listOf('=', '!')) {
            val close = source.indexOf('>', index)
            require(close != -1) { "A group's name is not closed: $source" }
            val bracketed = groupName(source.substring(index + 1, close + 1))
            names += bracketed.removePrefix("<").removeSuffix(">")
            out.append("(?").append(bracketed)
            index = close + 1
        } else {
            // A group's kind is read here, so that its question mark is not read as a count.
            val kind = lookaround ?: "?:".takeIf { source.startsWith(it, index) }.orEmpty()
            out.append('(').append(kind)
            index += kind.length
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
        val least = body.substringBefore(',').toInt()
        counting(least, if (',' in body) body.substringAfter(',').toIntOrNull() else least)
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

/**
 * The capturing groups of a pattern, read before it is written: the Java group of each (numbered by where its
 * bracket opens, with a marker group written after each one a back reference names, so a reference can tell a group
 * that took no part from one that matched nothing), the marker's Java group where there is one, and each group's name
 * or null.
 */
private class Groups(source: String) {
    val java = mutableListOf<Int>()
    val marker = mutableListOf<Int?>()
    val named = mutableListOf<String?>()

    init {
        // Where each capturing group opens and closes, and the groups back references name, by number or by name.
        val opens = mutableListOf<Int>()
        val closes = mutableListOf<Int>()
        val referencedNumbers = mutableSetOf<Int>()
        val referencedNames = mutableSetOf<String>()
        val stack = ArrayDeque<Int?>()
        var index = 0
        var inClass = false
        while (index < source.length) {
            val char = source[index]
            when {
                char == '\\' -> {
                    val next = source.getOrNull(index + 1)
                    if (!inClass && next != null && next in '1'..'9') referencedNumbers += next.digitToInt()
                    if (!inClass && next == 'k' && source.getOrNull(index + 2) == '<') {
                        referencedNames += source.substring(index + 3, source.indexOf('>', index).takeIf { it != -1 } ?: source.length)
                    }
                    index += 1
                }
                inClass -> if (char == ']') inClass = false
                char == '[' -> inClass = true
                char == '(' -> {
                    val named = source.startsWith("?<", index + 1) && source.getOrNull(index + 3) !in listOf('=', '!')
                    if (source.getOrNull(index + 1) != '?' || named) {
                        stack.addLast(opens.size)
                        opens += index
                        closes += -1
                        this.named += if (named) source.substring(index + 3, source.indexOf('>', index)) else null
                    } else {
                        stack.addLast(null)
                    }
                }
                char == ')' -> stack.removeLastOrNull()?.let { closes[it] = index }
            }
            index += 1
        }
        val referenced = opens.indices.map { it + 1 in referencedNumbers || named[it] in referencedNames }
        // Java numbers groups by where their brackets open; a marker opens where its group closes.
        val events = opens.indices.map { opens[it] to it } + opens.indices.filter { referenced[it] }.map { closes[it] to -1 - it }
        val numbers = events.sortedBy { it.first }.mapIndexed { at, (_, group) -> group to at + 1 }.toMap()
        opens.indices.forEach { group ->
            java += numbers.getValue(group)
            marker += if (referenced[group]) numbers.getValue(-1 - group) else null
        }
    }
}
