package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import com.yonatankarp.reroll.yaml.plugin.Yaml
import kotlin.math.abs
import kotlin.math.floor

/**
 * The spell schema drafts were first written against, kept as data in `spell-schema.json`: a list of nodes, each a
 * schema named by its place, the first a spell's. [read] reads a spell as that schema does: each default filled where
 * the file leaves it out, each map's keys in the schema's order, or null where the schema refuses it. Every map is
 * strict but for a key no map of the schema names, one written since the schema was (`seen`, `endsWith`, `material`):
 * that is kept as written, after the keys the map reads, so the rest of the spell is still read and its defaults filled.
 * A refinement written in code is not in the data and is not checked.
 */
internal object OldSpellSchema {
    private val nodes: List<Value.Mapping> by lazy {
        val text = checkNotNull(OldSpellSchema::class.java.getResource("spell-schema.json")) { "No spell schema" }.readText()
        (readYamlValue(text) as? Value.Sequence)?.items.orEmpty().filterIsInstance<Value.Mapping>()
    }

    /** The spell [written], as the schema reads it, or null where it refuses it. */
    fun read(written: Yaml): Value.Mapping? = try {
        read(0, written) as? Value.Mapping
    } catch (_: Refused) {
        null
    }

    // What the node [at] makes of [input], null for nothing (a key left out stays out).
    private fun read(at: Int, input: Yaml?): Value? {
        val node = nodes[at]
        val made: Value? = when (node.textAt("t")) {
            "optional" -> return input?.let { read(node.place("of"), it) }
            // Each default filled is a value of its own, so two never print as one placed twice.
            "default" -> return if (input == null) node["value"]?.let(::copied) else read(node.place("of"), input)
            "unknown" -> return input?.let(::valueOf)
            "object" -> objectOf(node, input as? Yaml.Mapping ?: throw Refused)
            "array" -> Value.Sequence((input as? Yaml.Sequence ?: throw Refused).items.map { read(node.place("of"), it) ?: throw Refused })
            "union" -> unionOf(node, input ?: throw Refused)
            "literal", "enum" -> valueOf(input ?: throw Refused).takeIf { it in node.itemsAt("values") }
            "string" -> (input as? Yaml.Text)?.let(::valueOf)
            "number" -> (input as? Yaml.Number)?.takeIf { it.value.isFinite() }?.let(::valueOf)
            "boolean" -> (input as? Yaml.TrueOrFalse)?.let(::valueOf)
            else -> error("A schema node the reader does not know: ${node.textAt("t")}")
        }
        if (made == null || node.itemsAt("checks").filterIsInstance<Value.Mapping>().any { !passes(it, input) }) throw Refused
        return made
    }

    private fun copied(value: Value): Value = when (value) {
        is Value.Sequence -> Value.Sequence(value.items.map(::copied))
        is Value.Mapping -> Value.Mapping(value.entries.map { (key, item) -> key to copied(item) })
        is Value.Text, is Value.Number, is Value.Flag, Value.Null -> value
    }

    // No key the object does not name that another map does; each it names read in its order, then each no map names.
    private fun objectOf(node: Value.Mapping, input: Yaml.Mapping): Value.Mapping {
        val shape = node.itemsAt("shape").map { pair -> pair.items() }.associate { (key, place) -> key.text() to place.place() }
        val newer = input.entries.filter { (key) -> key !in shape }
        if (newer.any { (key) -> key in named }) throw Refused
        return Value.Mapping(shape.mapNotNull { (key, place) -> read(place, input[key])?.let { key to it } } + newer.map { (key, value) -> key to valueOf(value) })
    }

    // Every key a map of the schema names: one in a map that does not name it belongs to another map, a misplaced key.
    private val named: Set<String> by lazy {
        nodes.filter { it.textAt("t") == "object" }.flatMap { node -> node.itemsAt("shape").map { it.items().first().text() } }.toSet()
    }

    // A union with a discriminating key reads the option its value names, alone; any other, the first option that reads.
    private fun unionOf(node: Value.Mapping, input: Yaml): Value? {
        val options = node.itemsAt("of").map { it.place() }
        val key = node.textAt("disc") ?: return options.firstNotNullOfOrNull { option ->
            try {
                read(option, input)
            } catch (_: Refused) {
                null
            }
        }
        val value = (input as? Yaml.Mapping)?.get(key)?.let(::valueOf) ?: throw Refused
        val option = node.itemsAt("by").map { it.items() }.firstOrNull { it.firstOrNull() == value }?.getOrNull(1) ?: throw Refused
        return read(options[option.place()], input)
    }

    private fun passes(check: Value.Mapping, input: Yaml?): Boolean {
        val limit = check.numberAt("v") ?: 0.0
        val inclusive = (check["inclusive"] as? Value.Flag)?.flag == true
        val number = (input as? Yaml.Number)?.value
        val length = when (input) {
            is Yaml.Text -> input.text.length.toDouble()
            is Yaml.Sequence -> input.items.size.toDouble()
            else -> null
        }
        return when (check.textAt("c")) {
            "min" -> length == null || length >= limit
            "max" -> length == null || length <= limit
            "gt" -> number == null || if (inclusive) number >= limit else number > limit
            "lt" -> number == null || if (inclusive) number <= limit else number < limit
            "int" -> number == null || (number == floor(number) && abs(number) <= MAX_SAFE_INTEGER)
            "regex" -> input !is Yaml.Text || patternOf(check).test(input.text)
            else -> error("A check the reader does not know: ${check.textAt("c")}")
        }
    }

    // A pattern read as the schema library reads it, in JavaScript's flavour: `$` is the end of the text only. Each
    // pattern of the schema has no flags; one with flags would need them read too.
    private fun patternOf(check: Value.Mapping): JsRegex {
        val flags = check.textAt("flags").orEmpty()
        if (flags.isNotEmpty()) error("A pattern with flags the reader does not read: $flags")
        return check.textAt("source").orEmpty().let { source -> patterns.getOrPut(source) { JsRegex(source) } }
    }

    private val patterns = mutableMapOf<String, JsRegex>()

    private fun Value.place(): Int = (this as? Value.Number)?.number?.toInt() ?: error("No node's place: $this")

    private fun Value.items(): List<Value> = (this as? Value.Sequence)?.items.orEmpty()

    private fun Value.text(): String = (this as? Value.Text)?.text.orEmpty()

    private fun Value.Mapping.place(name: String): Int = (this[name] ?: Value.Null).place()

    // The schema refuses what it reads: thrown to a union, which tries its next option, or to [read].
    private object Refused : RuntimeException() {
        private fun readResolve(): Any = Refused

        override fun fillInStackTrace(): Throwable = this
    }
}

// The largest integer a number of the schema holds exactly.
private const val MAX_SAFE_INTEGER = 9007199254740991.0
