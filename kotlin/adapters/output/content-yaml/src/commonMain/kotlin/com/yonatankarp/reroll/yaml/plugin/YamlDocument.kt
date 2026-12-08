package com.yonatankarp.reroll.yaml.plugin

import it.krzeminski.snakeyaml.engine.kmp.api.LoadSettings
import it.krzeminski.snakeyaml.engine.kmp.api.lowlevel.Compose
import it.krzeminski.snakeyaml.engine.kmp.api.lowlevel.Parse
import it.krzeminski.snakeyaml.engine.kmp.events.CollectionEndEvent
import it.krzeminski.snakeyaml.engine.kmp.events.CollectionStartEvent
import it.krzeminski.snakeyaml.engine.kmp.events.Event
import it.krzeminski.snakeyaml.engine.kmp.exceptions.YamlEngineException
import it.krzeminski.snakeyaml.engine.kmp.nodes.MappingNode
import it.krzeminski.snakeyaml.engine.kmp.nodes.Node
import it.krzeminski.snakeyaml.engine.kmp.nodes.ScalarNode
import it.krzeminski.snakeyaml.engine.kmp.nodes.SequenceNode
import it.krzeminski.snakeyaml.engine.kmp.nodes.Tag
import it.krzeminski.snakeyaml.engine.kmp.resolver.ScalarResolver
import it.krzeminski.snakeyaml.engine.kmp.schema.CoreSchema
import it.krzeminski.snakeyaml.engine.kmp.schema.Schema

/** The text of one YAML file, read as YAML 1.2's core schema reads it: one document, or why it cannot be read. */
internal sealed interface YamlDocument {
    data class Read(val yaml: Yaml) : YamlDocument

    /** Not one YAML document. The [reason] is the YAML reader's own. */
    data class Unreadable(val reason: String) : YamlDocument

    companion object {
        fun of(text: String): YamlDocument = try {
            val source = text.removePrefix(BYTE_ORDER_MARK)
            val settings = LoadSettings(schema = core12)
            checkDepth(Parse(settings).parseString(source))
            val root = Compose(settings).compose(source)
            Read(if (root == null) Yaml.Nothing else Reading().yamlOf(root))
        } catch (problem: YamlEngineException) {
            Unreadable(problem.message.orEmpty())
        } catch (refused: Refused) {
            Unreadable(refused.message.orEmpty())
        }
    }
}

private const val BYTE_ORDER_MARK = "\uFEFF"

// The YAML reader nests a call for each collection inside another, so a document nested deeper than this would run
// it out of stack. The events are read one after another, which needs no stack, to find out first.
private const val MOST_NESTED = 500

// Aliases can lead into one collection many times over, so a few lines can stand for more values than memory holds.
private const val MOST_REPEATED = 10_000

private val core = CoreSchema()

// YAML 1.2's core schema has no merge key: "<<" is a key like any other.
private val core12 = object : Schema by core {
    override val scalarResolver = object : ScalarResolver {
        override fun resolve(value: String, implicit: Boolean): Tag =
            core.scalarResolver.resolve(value, implicit).takeUnless { it == Tag.MERGE } ?: Tag.STR
    }
}

/** Why a document the YAML reader could read is not read all the same. */
private class Refused(reason: String) : Exception(reason)

private fun checkDepth(events: Iterable<Event>) {
    var depth = 0
    for (event in events) {
        if (event is CollectionStartEvent) depth++
        if (event is CollectionEndEvent) depth--
        if (depth > MOST_NESTED) throw Refused("it is nested more than $MOST_NESTED deep")
    }
}

// The YAML library's nodes are open classes, so this is the one place they are told apart.
private class Reading {
    private val open = mutableSetOf<Node>()
    private val met = mutableSetOf<Node>()
    private var repeated = 0

    // A collection met again inside itself, through an alias, is read there as an empty one of its kind.
    fun yamlOf(node: Node): Yaml {
        if (!met.add(node) && ++repeated > MOST_REPEATED) {
            throw Refused("its aliases repeat more than $MOST_REPEATED values")
        }
        if (!open.add(node)) return if (node is MappingNode) Yaml.Mapping(emptyList()) else Yaml.Sequence(emptyList())
        val yaml = when (node) {
            is ScalarNode -> scalarOf(node)
            is MappingNode -> Yaml.Mapping(node.value.map { keyOf(it.keyNode) to yamlOf(it.valueNode) }.alone())
            is SequenceNode -> Yaml.Sequence(node.value.map { yamlOf(it) })
            else -> error("No YAML document holds a ${node.nodeType} node")
        }
        open.remove(node)
        return yaml
    }
}

private fun List<Pair<String, Yaml>>.alone(): List<Pair<String, Yaml>> {
    val keys = mutableSetOf<String>()
    forEach { (key) -> if (!keys.add(key)) throw Refused("the key \"$key\" is written twice in one map") }
    return this
}

// A key is taken as written: a key written 1.0 is "1.0". The YAML reader refuses a key that is a list or a map.
private fun keyOf(node: Node): String = when (node) {
    is ScalarNode -> node.value
    else -> error("No YAML document has a key that is a ${node.nodeType}")
}

// A core tag on text that the core schema does not read as that tag, as `!!float abc` or `!!int 1.5`, leaves the text
// as it is written.
private fun scalarOf(node: ScalarNode): Yaml = when (node.tag) {
    core12.scalarResolver.resolve(node.value, implicit = true) -> valueOf(node)
    else -> Yaml.Text(node.value)
}

private fun valueOf(node: ScalarNode): Yaml = when (node.tag) {
    Tag.NULL -> Yaml.Nothing
    Tag.BOOL -> Yaml.TrueOrFalse(node.value.lowercase() == "true")
    Tag.INT -> Yaml.Number(wholeNumber(node.value))
    Tag.FLOAT -> Yaml.Number(decimal(node.value))
    else -> Yaml.Text(node.value)
}

// The core schema writes a whole number in decimal with a sign or none, in hex after 0x, or in octal after 0o.
private fun wholeNumber(text: String): Double = when {
    text.startsWith("0x") -> digits(text.drop(2), 16)
    text.startsWith("0o") -> digits(text.drop(2), 8)
    else -> text.toDouble()
}

// Past 2^53 the sum rounds as it goes, where every reader refuses the number as too big; past the largest number it
// is infinite.
private fun digits(text: String, radix: Int): Double =
    text.fold(0.0) { number, digit -> number * radix + digit.digitToInt(radix) }

private fun decimal(text: String): Double = when (text.trimStart('+', '-').lowercase()) {
    ".nan" -> Double.NaN
    ".inf" -> if (text.startsWith("-")) Double.NEGATIVE_INFINITY else Double.POSITIVE_INFINITY
    else -> text.toDouble()
}
