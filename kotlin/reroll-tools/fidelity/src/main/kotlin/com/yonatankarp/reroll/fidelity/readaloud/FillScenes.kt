package com.yonatankarp.reroll.fidelity.readaloud

import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.value.numberText
import com.yonatankarp.reroll.importer.yaml.Rewrite
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import com.yonatankarp.reroll.importer.yaml.rewriteEntry

// Where a scene of the list starts: a line that opens an item of the top-level list.
private val ITEM = Regex("^-( |$)")

/**
 * The scenes file [scenesYaml] with each scene the [map] names given its read-aloud text from the book's saved page
 * [html], set in place so the file's comments and layout survive. A scene in the map the file has not is refused, and
 * so is a file that is not a list.
 */
fun fillScenes(html: String, scenesYaml: String, map: Map<String, ReadAloudSource>): String {
    val scenes = readYamlValue(scenesYaml) as? Value.Sequence ?: throw IllegalArgumentException("scenes.yaml must be a list")
    val (lead, items) = itemsOf(scenesYaml)
    check(items.size == scenes.items.size) { "scenes.yaml's list items could not be told apart line by line" }
    val remaining = map.keys.toMutableSet()
    val filled = items.zip(scenes.items).map { (text, scene) ->
        val entries = (scene as? Value.Mapping)?.entries ?: return@map text
        val id = idOf(entries.firstOrNull { it.first == "id" }?.second) ?: return@map text
        val source = map[id] ?: return@map text
        remaining -= id
        val readAloud = Value.Text(readAloudText(html, source))
        val merged = Value.Mapping(if (entries.any { it.first == "text" }) entries.map { if (it.first == "text") "text" to readAloud else it } else entries + ("text" to readAloud))
        when (val rewrite = rewriteEntry(text, merged)) {
            Rewrite.Unchanged -> text
            is Rewrite.Rewritten -> rewrite.text
            is Rewrite.Unplaced -> throw IllegalStateException("Scene $id's text could not be set in place (${rewrite.paths.joinToString()})")
        }
    }
    if (remaining.isNotEmpty()) throw IllegalArgumentException("Unknown scenes in the map: ${remaining.joinToString(", ")}")
    return lead + filled.joinToString("")
}

// A scene's id as the map names it: text as written, a number, flag or null by its words; a list or a map names none.
private fun idOf(written: Value?): String? = when (written) {
    is Value.Text -> written.text
    is Value.Number -> numberText(written.number)
    is Value.Flag -> written.flag.toString()
    Value.Null -> "null"
    is Value.Sequence, is Value.Mapping, null -> null
}

// The file's text before its first item, and each item's text with the lines after it up to the next.
private fun itemsOf(text: String): Pair<String, List<String>> {
    val lines = text.split("\n").let { all -> all.mapIndexed { index, line -> if (index < all.size - 1) "$line\n" else line } }
    val first = lines.indexOfFirst { ITEM.containsMatchIn(it.removeSuffix("\n")) }
    if (first < 0) return text to emptyList()
    val items = mutableListOf<StringBuilder>()
    for (line in lines.drop(first)) {
        if (ITEM.containsMatchIn(line.removeSuffix("\n"))) items += StringBuilder()
        items.last().append(line)
    }
    return lines.take(first).joinToString("") to items.map { it.toString() }
}
