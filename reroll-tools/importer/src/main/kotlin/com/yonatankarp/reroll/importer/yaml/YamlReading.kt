package com.yonatankarp.reroll.importer.yaml

import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.value.numberText
import com.yonatankarp.reroll.importer.value.same
import it.krzeminski.snakeyaml.engine.kmp.api.LoadSettings
import it.krzeminski.snakeyaml.engine.kmp.api.lowlevel.Compose
import it.krzeminski.snakeyaml.engine.kmp.common.ScalarStyle
import it.krzeminski.snakeyaml.engine.kmp.exceptions.YamlEngineException
import it.krzeminski.snakeyaml.engine.kmp.nodes.MappingNode
import it.krzeminski.snakeyaml.engine.kmp.nodes.Node
import it.krzeminski.snakeyaml.engine.kmp.nodes.ScalarNode
import it.krzeminski.snakeyaml.engine.kmp.nodes.SequenceNode
import it.krzeminski.snakeyaml.engine.kmp.nodes.Tag
import it.krzeminski.snakeyaml.engine.kmp.resolver.ScalarResolver
import it.krzeminski.snakeyaml.engine.kmp.schema.CoreSchema
import it.krzeminski.snakeyaml.engine.kmp.schema.Schema
import java.util.IdentityHashMap

/**
 * A YAML document's text as a value, read with YAML 1.2's core schema: a plain scalar is null, a flag, a number
 * (octal `0o`, hexadecimal `0x`, `.inf`, `.nan`) or text by its form, a quoted or block one is text, a mapping's names
 * are text (a null name the empty text, a number its digits), and an alias is the very value its anchor names. Text
 * that is not one document is refused, and so is a mapping that gives one name twice (`a` twice, or `0x1` and `1`;
 * `1` and `"1"` are two names, the later's value kept).
 */
fun readYamlValue(text: String): Value {
    val root = Compose(LoadSettings(schema = coreWithoutMerge)).compose(text) ?: return Value.Null
    return Reading(lastNameWins = false).valueOf(root)
}

/**
 * A JSON document's text as a value, the way JSON.parse reads it: read as [readYamlValue] reads YAML, of which JSON is
 * a part, except that a name given twice keeps its first place and its last value. Text that is not one document is
 * refused with an [IllegalArgumentException] that says where.
 */
fun readJsonValue(text: String): Value = try {
    Compose(LoadSettings(schema = coreWithoutMerge)).compose(text)?.let(Reading(lastNameWins = true)::valueOf) ?: Value.Null
} catch (problem: YamlEngineException) {
    throw IllegalArgumentException(problem.message, problem)
}

private val core = CoreSchema()

// YAML 1.2's core schema has no merge key: "<<" is a name like any other.
private val coreWithoutMerge = object : Schema by core {
    override val scalarResolver = object : ScalarResolver {
        override fun resolve(value: String, implicit: Boolean): Tag =
            core.scalarResolver.resolve(value, implicit).takeUnless { it == Tag.MERGE } ?: Tag.STR
    }
}

private class Reading(private val lastNameWins: Boolean) {
    private val read = IdentityHashMap<Node, Value>()

    fun valueOf(node: Node): Value = read[node] ?: when (node) {
        is ScalarNode -> scalarOf(node)
        is SequenceNode -> Value.Sequence(node.value.map(::valueOf))
        is MappingNode -> {
            val names = mutableListOf<Value>()
            Value.Mapping(
                node.value.map { pair ->
                    val name = valueOf(pair.keyNode)
                    // A name given twice is a mistake in the file, never one value silently taking the other's place.
                    if (!lastNameWins && names.any { same(it, name) }) {
                        val at = checkNotNull(pair.keyNode.startMark)
                        throw IllegalArgumentException("Map keys must be unique at line ${at.line + 1}, column ${at.column + 1}")
                    }
                    names += name
                    // A mapping keeps a name's first place and its last value.
                    nameOf(name) to valueOf(pair.valueNode)
                },
            )
        }
        else -> throw IllegalArgumentException("Not a node a document holds: $node")
    }.also { read[node] = it }
}

// A mapping's name as text, the way a name that is not text is written as one.
private fun nameOf(name: Value): String = when (name) {
    is Value.Text -> name.text
    Value.Null -> ""
    is Value.Flag -> name.flag.toString()
    is Value.Number -> if (name.number.isFinite()) numberText(name.number) else if (name.number.isNaN()) "NaN" else if (name.number > 0) "Infinity" else "-Infinity"
    is Value.Sequence, is Value.Mapping -> throw IllegalArgumentException("A name that is a collection")
}

private val nullForm = JsRegex("^(?:~|[Nn]ull|NULL)?$")
private val trueForm = JsRegex("^(?:[Tt]rue|TRUE)$")
private val falseForm = JsRegex("^(?:[Ff]alse|FALSE)$")
private val octalForm = JsRegex("^0o[0-7]+$")
private val integerForm = JsRegex("^[-+]?[0-9]+$")
private val hexForm = JsRegex("^0x[0-9a-fA-F]+$")
private val notANumberForm = JsRegex("""^(?:[-+]?\.(?:inf|Inf|INF)|\.nan|\.NaN|\.NAN)$""")
private val exponentForm = JsRegex("""^[-+]?(?:\.[0-9]+|[0-9]+(?:\.[0-9]*)?)[eE][-+]?[0-9]+$""")
private val decimalForm = JsRegex("""^[-+]?(?:\.[0-9]+|[0-9]+\.[0-9]*)$""")

private fun scalarOf(node: ScalarNode): Value {
    val text = node.value
    if (node.scalarStyle != ScalarStyle.PLAIN) return Value.Text(text)
    fun matches(form: JsRegex) = form.test(text)
    return when {
        matches(nullForm) -> Value.Null
        matches(trueForm) -> Value.Flag(true)
        matches(falseForm) -> Value.Flag(false)
        matches(octalForm) -> Value.Number(text.drop(2).toBigInteger(8).toDouble())
        matches(integerForm) -> Value.Number(integer(text))
        matches(hexForm) -> Value.Number(text.drop(2).toBigInteger(16).toDouble())
        matches(notANumberForm) -> Value.Number(
            when {
                text.endsWith("nan", ignoreCase = true) -> Double.NaN
                text.startsWith('-') -> Double.NEGATIVE_INFINITY
                else -> Double.POSITIVE_INFINITY
            },
        )
        matches(exponentForm) || matches(decimalForm) -> Value.Number(text.toDouble())
        else -> Value.Text(text)
    }
}

// An integer's value, with the sign of a negative zero kept.
private fun integer(text: String): Double {
    val value = text.removePrefix("+").toBigInteger().toDouble()
    return if (value == 0.0 && text.startsWith('-')) -0.0 else value
}
