package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import java.io.File

// The invented saves and attacks of `testing/importer/readers`, each file beside what reading it gives.
class ReaderEntries(file: String) {
    private val folder = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/readers")
    private val entries = read("$file.json") as Value.Mapping
    private val reads = read("$file.read.json") as Value.Mapping

    private fun read(name: String): Value = readYamlValue(File(folder, name).readText())

    /** What reading the entries named gives, each under its name, written as JSON. */
    fun expectedFor(names: List<String>): String = jsonText(Value.Mapping(names.map { it to (reads[it] ?: error("no read for $it")) }))

    /** The entries named, each read by [reader] with what it leaves out, under its name, written as JSON. */
    fun readAll(names: List<String>, reader: (String, MutableList<String>) -> ParsedAction?): String = jsonText(
        Value.Mapping(
            names.map { name ->
                val left = mutableListOf<String>()
                val read = reader((entries[name] as Value.Text).text, left)
                name to Value.Mapping(listOf("out" to (read?.fields ?: Value.Null), "left" to Value.Sequence(left.map(Value::Text))))
            },
        ),
    )
}
