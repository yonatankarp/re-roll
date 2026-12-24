package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import com.yonatankarp.reroll.importer.yaml.yamlText

/** A new [world] plugin's manifest: it names no system, and is shared as its book's rules are ([distribution]). */
internal fun worldManifest(world: String, distribution: Value?): String = yamlText(
    Value.Mapping(
        listOf(
            "id" to Value.Text(world),
            "kind" to Value.Text("world"),
            "version" to Value.Text("1.0.0"),
            "sdk" to Value.Text("^1"),
        ) + listOfNotNull(distribution?.let { "distribution" to it }),
    ),
)

/**
 * A rules plugin's [manifest] requiring its new [world] plugin too, after what it requires already, or as its last
 * field where it requires nothing.
 */
// shortcut: written again from its values, so a comment, quoting or a flow list in the manifest is not kept; edit the
// text in place if a book's rules manifest ever needs a world plugin made with one of those.
internal fun requiringWorld(manifest: Value.Mapping, world: String): String {
    val requires = (manifest["requires"] as? Value.Sequence)?.items.orEmpty()
    val needed = Value.Mapping(listOf("plugin" to Value.Text(world), "version" to Value.Text("^1")))
    return yamlText(Value.Mapping(manifest.entries + ("requires" to Value.Sequence(requires + needed))))
}

/** The manifest [text] read, a manifest that is no mapping read as an empty one. */
internal fun manifestOf(text: String): Value.Mapping = readYamlValue(text) as? Value.Mapping ?: Value.Mapping(emptyList())
