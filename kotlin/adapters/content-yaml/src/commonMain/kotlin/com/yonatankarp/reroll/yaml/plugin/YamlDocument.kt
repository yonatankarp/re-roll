package com.yonatankarp.reroll.yaml.plugin

import it.krzeminski.snakeyaml.engine.kmp.api.LoadSettings
import it.krzeminski.snakeyaml.engine.kmp.api.lowlevel.Compose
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
            val root = Compose(LoadSettings(schema = core12)).compose(text.removePrefix(BYTE_ORDER_MARK))
            Read(if (root == null) Yaml.Nothing else yamlOf(root, mutableSetOf()))
        } catch (problem: YamlEngineException) {
            Unreadable(problem.message.orEmpty())
        } catch (twice: KeyTwice) {
            Unreadable(twice.message.orEmpty())
        }
    }
}

private const val BYTE_ORDER_MARK = "\uFEFF"

private val core = CoreSchema()

// YAML 1.2's core schema has no merge key: "<<" is a key like any other.
private val core12 = object : Schema by core {
    override val scalarResolver = object : ScalarResolver {
        override fun resolve(value: String, implicit: Boolean): Tag =
            core.scalarResolver.resolve(value, implicit).takeUnless { it == Tag.MERGE } ?: Tag.STR
    }
}

private class KeyTwice(key: String) : Exception("the key \"$key\" is written twice in one map")

// The YAML library's nodes are open classes, so this is the one place they are told apart.
// A collection met again inside itself, through an alias, is read there as an empty one of its kind.
private fun yamlOf(node: Node, open: MutableSet<Node>): Yaml {
    if (!open.add(node)) return if (node is MappingNode) Yaml.Mapping(emptyList()) else Yaml.Sequence(emptyList())
    val yaml = when (node) {
        is ScalarNode -> scalarOf(node)
        is MappingNode -> Yaml.Mapping(node.value.map { keyOf(it.keyNode) to yamlOf(it.valueNode, open) }.alone())
        is SequenceNode -> Yaml.Sequence(node.value.map { yamlOf(it, open) })
        else -> error("No YAML document holds a ${node.nodeType} node")
    }
    open.remove(node)
    return yaml
}

private fun List<Pair<String, Yaml>>.alone(): List<Pair<String, Yaml>> {
    val keys = mutableSetOf<String>()
    forEach { (key) -> if (!keys.add(key)) throw KeyTwice(key) }
    return this
}

// A key is taken as written: a key written 1.0 is "1.0".
private fun keyOf(node: Node): String = if (node is ScalarNode) node.value else node.toString()

private fun scalarOf(node: ScalarNode): Yaml = when (node.tag) {
    Tag.NULL -> Yaml.Nothing
    Tag.BOOL -> Yaml.TrueOrFalse
    Tag.INT -> Yaml.Number(wholeNumber(node.value))
    Tag.FLOAT -> Yaml.Number(decimal(node.value))
    else -> Yaml.Text(node.value)
}

// shortcut: a number written in hex or octal is read as a finite number, however long; read it whole if that matters.
private fun wholeNumber(text: String): Double = text.toDoubleOrNull() ?: 0.0

private fun decimal(text: String): Double = when (text.trimStart('+', '-').lowercase()) {
    ".nan" -> Double.NaN
    ".inf" -> if (text.startsWith("-")) Double.NEGATIVE_INFINITY else Double.POSITIVE_INFINITY
    else -> text.toDouble()
}
