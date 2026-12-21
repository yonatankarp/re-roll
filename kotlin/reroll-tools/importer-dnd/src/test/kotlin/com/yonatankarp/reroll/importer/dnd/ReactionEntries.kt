package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import java.io.File

// The invented Reactions entries of `testing/importer/reactions`, the saves their save reader answers with, and what
// reading each gives.
object ReactionEntries {
    private val folder = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/reactions")

    private fun read(name: String): Value = readYamlValue(File(folder, name).readText())

    private val entries = read("entries.json") as Value.Mapping
    private val reads = read("read.json") as Value.Mapping
    private val saves = FakeActionReader((read("saves.json") as Value.Sequence).items.filterIsInstance<Value.Mapping>())

    private fun reaction(read: ReadReaction?): Value = read?.let {
        Value.Mapping(
            listOf(
                "trigger" to it.trigger,
                "targeting" to it.targeting,
                "resolution" to it.resolution,
                "left" to Value.Sequence(it.left.map(Value::Text)),
            ),
        )
    } ?: Value.Null

    /** What reading the entries named gives, each under its name, written as JSON. */
    fun expectedFor(names: List<String>): String = jsonText(Value.Mapping(names.map { it to (reads[it] ?: error("no read for $it")) }))

    /** The entries named, each read with the saves, under its name, written as JSON. */
    fun readAll(names: List<String>): String = jsonText(
        Value.Mapping(names.map { name -> name to reaction(reactionOf((entries[name] as Value.Text).text, saves)) }),
    )
}
