package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import com.yonatankarp.reroll.importer.yaml.yamlText

private const val REQUIRES = "requires:"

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
 * A rules plugin's manifest [text] requiring its new [world] plugin too, every other line kept as written: the world
 * after the last item of a block list, at its items' indent, appended to a one-line flow list on its line, or, where the
 * manifest requires nothing, a block list of it at the end. An edit that would not read back as the manifest's values
 * with the world added is not made: the manifest is written again from those values instead.
 */
// shortcut: the fallback loses the manifest's comments and layout (a flow list over several lines, a list with no item
// on a line of its own, anything else whose edit does not read back); edit those by line too if a book's manifest
// ever needs a world plugin made with one of them.
internal fun requiringWorld(text: String, world: String): String {
    val manifest = manifestOf(text)
    val needed = Value.Mapping(listOf("plugin" to Value.Text(world), "version" to Value.Text("^1")))
    val requires = (manifest["requires"] as? Value.Sequence)?.items.orEmpty()
    val wanted = Value.Mapping(manifest.entries + ("requires" to Value.Sequence(requires + needed)))
    val edited = runCatching { editedText(text, world) }.getOrNull()
    val readBack = edited?.let { runCatching { jsonText(readYamlValue(it)) }.getOrNull() }
    return if (edited != null && readBack == jsonText(wanted)) edited else yamlText(wanted)
}

// The manifest's text with the world added by line, or null where its `requires` is laid out in a way not edited so.
private fun editedText(text: String, world: String): String? {
    val lines = text.split("\n").toMutableList()
    val at = lines.indexOfFirst { it.startsWith(REQUIRES) }
    if (at < 0) return "${text.trimEnd()}\n$REQUIRES\n  - plugin: $world\n    version: ^1\n"
    val written = lines[at].removePrefix(REQUIRES).trim()
    val flow = FLOW.matchEntire(written)
    if (flow != null) {
        val items = flow.groupValues[1].trim()
        val item = "{ plugin: $world, version: ^1 }"
        lines[at] = "$REQUIRES [ ${if (items.isEmpty()) item else "$items, $item"} ]${flow.groupValues[2]}"
        return lines.joinToString("\n")
    }
    // The list's lines run on through its items, blank lines and comments, up to the next name; the world goes after
    // its last item's line, at the indent of its items.
    var last = at
    var indent: String? = null
    var i = at + 1
    while (i < lines.size && (lines[i].isBlank() || lines[i].startsWith(" ") || lines[i].startsWith("-") || lines[i].startsWith("#"))) {
        val line = lines[i].trimStart()
        if (indent == null && line.startsWith("-")) indent = lines[i].substringBefore("-")
        if (lines[i].isNotBlank() && !line.startsWith("#")) last = i
        i += 1
    }
    val items = indent ?: return null
    lines.addAll(last + 1, listOf("$items- plugin: $world", "$items  version: ^1"))
    return lines.joinToString("\n")
}

// A one-line flow list, its items and a comment after it.
private val FLOW = Regex("""\[(.*?)\](\s+#.*)?""")

/** The manifest [text] read, a manifest that is no mapping read as an empty one. */
internal fun manifestOf(text: String): Value.Mapping = readYamlValue(text) as? Value.Mapping ?: Value.Mapping(emptyList())
