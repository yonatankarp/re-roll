package com.yonatankarp.reroll.importer.yaml

import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.value.numberText
import java.util.IdentityHashMap

/**
 * [value] as a YAML document, as the drafts and rules files are written: block style, two spaces a level, a sequence
 * indented under its name, an empty one `[]` or `{}`, text in the plainest style that reads back as it and folded at
 * [lineWidth] columns (0 folds nothing). A sequence or mapping placed more than once is written in full where it is
 * first met, under an anchor (`&a1`, numbered in the order the places after the first are met), and referred to after
 * (`*a1`).
 */
fun yamlText(value: Value, lineWidth: Int = DEFAULT_WIDTH): String = YamlWriter(value).document(lineWidth)

/**
 * [name] and its [value] as a mapping's pair whose name starts a line at [indent], the value's lines after the first
 * at the depth below it; null where the value holds a sequence or mapping placed twice, which an anchor would name.
 */
internal fun yamlPair(name: String, value: Value, indent: String): String? = YamlWriter(value).takeIf { it.unanchored }
    ?.pair(name, value, YamlContext(DEFAULT_WIDTH, indent, implicitKey = false, indentAtStart = null, forceBlockIndent = false))

/** [value] written where a sequence's item starts at [indent]; null where it holds a value placed twice. */
internal fun yamlItem(value: Value, indent: String): String? = YamlWriter(value).takeIf { it.unanchored }
    ?.write(value, YamlContext(DEFAULT_WIDTH, indent, implicitKey = false, indentAtStart = null, forceBlockIndent = false))

private const val DEFAULT_WIDTH = 80

private class YamlWriter(private val root: Value) {
    /** Whether no anchor is needed: no sequence or mapping is placed twice. */
    val unanchored: Boolean get() = anchors.isEmpty()

    private val anchors = IdentityHashMap<Value, String>()
    private val written = IdentityHashMap<Value, Unit>()

    init {
        name(root, IdentityHashMap())
    }

    // Names an anchor for each collection the second time it is met, without going into it again.
    private fun name(value: Value, seen: IdentityHashMap<Value, Unit>) {
        val children = when (value) {
            is Value.Sequence -> value.items
            is Value.Mapping -> value.entries.map { it.second }
            is Value.Text, is Value.Number, is Value.Flag, Value.Null -> return
        }
        if (value in seen) {
            if (value !in anchors) anchors[value] = "a${anchors.size + 1}"
            return
        }
        seen[value] = Unit
        children.forEach { name(it, seen) }
    }

    fun document(lineWidth: Int): String =
        write(root, YamlContext(lineWidth, indent = "", implicitKey = false, indentAtStart = null, forceBlockIndent = false)) + "\n"

    private fun isAlias(value: Value): Boolean = value in written

    fun write(value: Value, context: YamlContext): String {
        if (isAlias(value)) return "*${anchors.getValue(value)}" + if (context.implicitKey) " " else ""
        val anchor = anchors[value]?.let { "&$it" }
        if (anchor != null) context.indentAtStart = (context.indentAtStart ?: 0) + anchor.length + 1
        val text = when (value) {
            is Value.Text -> yamlString(value.text, context)
            is Value.Number -> yamlNumber(value.number)
            is Value.Flag -> value.flag.toString()
            Value.Null -> "null"
            is Value.Sequence -> {
                written[value] = Unit
                block(value.items, "- ", "[]", "${context.indent}  ", context) { item, items -> write(item, items) }
            }
            is Value.Mapping -> {
                written[value] = Unit
                block(value.entries, "", "{}", context.indent, context) { (name, item), items -> pair(name, item, items) }
            }
        }
        return when {
            anchor == null -> text
            text.startsWith('[') || text.startsWith('{') -> "$anchor $text"
            else -> "$anchor\n${context.indent}$text"
        }
    }

    private fun <T> block(
        members: List<T>,
        prefix: String,
        empty: String,
        itemIndent: String,
        context: YamlContext,
        member: (T, YamlContext) -> String,
    ): String {
        if (members.isEmpty()) return empty
        val items = context.copy(indent = itemIndent)
        val lines = members.map { prefix + member(it, items) }
        return lines.drop(1).fold(lines[0]) { text, line -> if (line.isEmpty()) "$text\n" else "$text\n${context.indent}$line" }
    }

    fun pair(name: String, value: Value, mapping: YamlContext): String {
        val context = mapping.copy(indent = mapping.indent + mapping.indentStep).apply { implicitKey = true }
        val key = write(Value.Text(name), context)
        require(key.length <= MAX_KEY_LENGTH) { "A name longer than $MAX_KEY_LENGTH characters: ${name.take(40)}…" }
        val head = "$key:"
        context.implicitKey = false
        val scalar = when (value) {
            is Value.Text, is Value.Number, is Value.Flag, Value.Null -> true
            is Value.Sequence, is Value.Mapping -> false
        }
        if (scalar) context.indentAtStart = head.length + 1
        val collection = !scalar && !isAlias(value)
        val empty = when (value) {
            is Value.Sequence -> value.items.isEmpty()
            is Value.Mapping -> value.entries.isEmpty()
            is Value.Text, is Value.Number, is Value.Flag, Value.Null -> false
        }
        val text = write(value, context)
        val space = when {
            collection -> {
                val newline = text.indexOf('\n')
                val propsLine = newline != -1 && text.startsWith('&') && text.indexOf(' ').let { it == -1 || newline < it }
                if ((newline != -1 || !empty) && !propsLine) "\n${context.indent}" else " "
            }
            text.isEmpty() || text.startsWith('\n') -> ""
            else -> " "
        }
        return head + space + text
    }
}

// A name longer than this is written as an explicit key, which no file the importer writes holds.
private const val MAX_KEY_LENGTH = 1024

private fun yamlNumber(number: Double): String = when {
    number.isNaN() -> ".nan"
    number.isInfinite() -> if (number < 0) "-.inf" else ".inf"
    number.toRawBits() == (-0.0).toRawBits() -> "-0"
    else -> numberText(number)
}
