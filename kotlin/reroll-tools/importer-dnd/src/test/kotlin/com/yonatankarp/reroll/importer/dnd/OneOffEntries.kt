package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import java.io.File

// The invented one-of-a-kind entries of `testing/importer/oneoffs`, each file of them beside what reading it gives.
class OneOffEntries(file: String) {
    private val folder = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/oneoffs")
    private val entries = read("$file.json") as Value.Mapping
    private val reads = read("$file.read.json") as Value.Mapping

    private fun read(name: String): Value = readYamlValue(File(folder, name).readText())

    /** What reading the entries named gives, each under its name, written as JSON. */
    fun expectedFor(names: List<String>): String = jsonText(Value.Mapping(names.map { it to (reads[it] ?: error("no read for $it")) }))

    /** The entries named, each a text, read by [reader], under its name, written as JSON. */
    fun readTexts(names: List<String>, reader: (String) -> Value): String =
        jsonText(Value.Mapping(names.map { name -> name to reader((entries[name] as Value.Text).text) }))

    /** The entries named, each a label and its text, read by [reader], under its name, written as JSON. */
    fun readLabelled(names: List<String>, reader: (String, String) -> OneOff?): String = jsonText(
        Value.Mapping(
            names.map { name ->
                val (label, text) = (entries[name] as Value.Sequence).items.map { (it as Value.Text).text }
                name to valueOf(reader(label, text))
            },
        ),
    )

    companion object {
        /** A one-off as the oracle's reader gives it: its actions, passives and notes, or null. */
        fun valueOf(oneOff: OneOff?): Value = oneOff?.let {
            Value.Mapping(
                listOf(
                    "actions" to Value.Sequence(it.actions),
                    "passives" to Value.Sequence(it.passives),
                    "notes" to Value.Sequence(it.notes.map(Value::Text)),
                ),
            )
        } ?: Value.Null
    }
}
