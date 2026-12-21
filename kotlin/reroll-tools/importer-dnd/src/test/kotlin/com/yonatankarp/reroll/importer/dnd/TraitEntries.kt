package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import java.io.File

// The invented traits of `testing/importer/monsters/traits.json`, beside what reading each as an area and as a
// passive gives.
object TraitEntries {
    private val folder = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/monsters")
    private val entries = readYamlValue(File(folder, "traits.json").readText()) as Value.Mapping
    private val reads = readYamlValue(File(folder, "traits.read.json").readText()) as Value.Mapping

    /** What reading the traits named gives, each under its name, written as JSON. */
    fun expectedFor(names: List<String>): String = jsonText(Value.Mapping(names.map { it to (reads[it] ?: error("no read for $it")) }))

    /** The traits named, each read as an area and as a passive, under its name, written as JSON. */
    fun readAll(names: List<String>): String = jsonText(
        Value.Mapping(
            names.map { name ->
                val (label, text) = (entries[name] as Value.Sequence).items.map { (it as Value.Text).text }
                val left = mutableListOf<String>()
                val area = areaTrait(label, text, left)
                name to Value.Mapping(
                    listOf(
                        "area" to (area?.let { Value.Sequence(it) } ?: Value.Null),
                        "left" to Value.Sequence(left.map(Value::Text)),
                        "passive" to (traitPassive(label, text) ?: Value.Null),
                    ),
                )
            },
        ),
    )
}
