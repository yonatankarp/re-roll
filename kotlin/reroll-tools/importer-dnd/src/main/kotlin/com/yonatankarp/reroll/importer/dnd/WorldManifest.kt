package com.yonatankarp.reroll.importer.dnd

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
 * after the last item of a block list, appended to a flow list on its line, or, where the manifest requires nothing,
 * a block list of it at the end.
 */
// shortcut: a block list indented less than two spaces, a comment right after the list, or a flow list whose items are
// not written as `{ plugin: id, version: ^1 }` with single spaces would each be laid out again by a YAML writer; edit
// them here too if a book's manifest ever needs a world plugin made with one of those.
internal fun requiringWorld(text: String, world: String): String {
    val lines = text.split("\n").toMutableList()
    val at = lines.indexOfFirst { it.startsWith(REQUIRES) }
    if (at < 0) return "${text}${if (text.isEmpty() || text.endsWith("\n")) "" else "\n"}$REQUIRES\n  - plugin: $world\n    version: ^1\n"
    val written = lines[at].removePrefix(REQUIRES).trim()
    if (written.startsWith("[") && written.endsWith("]")) {
        val items = written.substring(1, written.length - 1).trim()
        val item = "{ plugin: $world, version: ^1 }"
        lines[at] = "$REQUIRES [ ${if (items.isEmpty()) item else "$items, $item"} ]"
        return lines.joinToString("\n")
    }
    // The list's lines run on through its items, blank lines and comments, up to the next name; the world goes after
    // its last item's line.
    var last = at
    var i = at + 1
    while (i < lines.size && (lines[i].isBlank() || lines[i].startsWith(" ") || lines[i].startsWith("-") || lines[i].startsWith("#"))) {
        if (lines[i].isNotBlank() && !lines[i].trimStart().startsWith("#")) last = i
        i += 1
    }
    lines.addAll(last + 1, listOf("  - plugin: $world", "    version: ^1"))
    return lines.joinToString("\n")
}

/** The manifest [text] read, a manifest that is no mapping read as an empty one. */
internal fun manifestOf(text: String): Value.Mapping = readYamlValue(text) as? Value.Mapping ?: Value.Mapping(emptyList())
