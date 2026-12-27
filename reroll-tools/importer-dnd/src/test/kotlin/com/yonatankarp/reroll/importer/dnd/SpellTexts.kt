package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import java.io.File

// The invented spell texts and Duration lines of `testing/importer/spells`, each file beside what reading it gives.
class SpellTexts(file: String) {
    private val folder = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/spells")
    private val texts = read("$file.json") as Value.Mapping
    private val reads = read("$file.read.json") as Value.Mapping

    private fun read(name: String): Value = readYamlValue(File(folder, name).readText())

    /** What reading the texts named gives, each under its name, written as JSON. */
    fun expectedFor(names: List<String>): String = jsonText(Value.Mapping(names.map { it to (reads[it] ?: error("no read for $it")) }))

    /** The texts named, each read by [reader] into a value, under its name, written as JSON. */
    fun readAll(names: List<String>, reader: (String) -> Value): String =
        jsonText(Value.Mapping(names.map { name -> name to reader((texts[name] as Value.Text).text) }))
}

/** The spells [text] is cut into, each written as a value with its facts. */
fun splitValues(text: String): Value = Value.Sequence(
    splitSpells(text).map { source ->
        Value.Mapping(
            listOf(
                "name" to Value.Text(source.name),
                "slug" to Value.Text(source.slug),
                "text" to Value.Text(source.text),
                "data" to (source.facts?.value() ?: Value.Null),
                "problem" to (source.problem?.let(Value::Text) ?: Value.Null),
            ),
        )
    },
)

private fun SpellFacts.value() = Value.Mapping(
    listOf(
        "name" to Value.Text(name),
        "level" to Value.Number(level.toDouble()),
        "school" to Value.Text(school),
        "classNames" to Value.Sequence(classNames.map(Value::Text)),
        "castingTime" to Value.Text(castingTime),
        "ritual" to Value.Flag(ritual),
        "range" to Value.Text(range),
        "components" to Value.Text(components),
        "duration" to duration,
        "description" to Value.Text(description),
    ),
)
