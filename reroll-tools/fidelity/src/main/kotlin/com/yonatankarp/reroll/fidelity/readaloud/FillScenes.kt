package com.yonatankarp.reroll.fidelity.readaloud

import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.value.numberText
import com.yonatankarp.reroll.importer.value.same
import com.yonatankarp.reroll.importer.yaml.Rewrite
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import com.yonatankarp.reroll.importer.yaml.rewriteEntry
import com.yonatankarp.reroll.importer.yaml.yamlText

// Where a scene of the list starts: a line that opens an item of the top-level list.
private val ITEM = Regex("^-( |$)")

// A line outside any item's value: a comment or a blank line at the left edge.
private val LOOSE = Regex("^(#.*)?\\s*$")

/**
 * The scenes file [scenesYaml] with each scene the [map] names given its read-aloud text from the book's saved page
 * [html], its line ends made `\n`. Each scene is set in place where it can be, so the file's comments and layout
 * survive; a scene that cannot be (a flow map, an anchor, a comment on a line that must become several) is written
 * again whole, with the comments after it kept. A file whose scenes cannot be told apart line by line, or that would
 * not read back as filled, is written again whole, with the comments before its first scene kept. A scene in the map
 * the file has not is refused, and so is a file that is not a list.
 */
fun fillScenes(html: String, scenesYaml: String, map: Map<String, ReadAloudSource>): String {
    val text = scenesYaml.replace("\r\n", "\n")
    val scenes = readYamlValue(text) as? Value.Sequence ?: throw IllegalArgumentException("scenes.yaml must be a list")
    val remaining = map.keys.toMutableSet()
    val filled = scenes.items.map { scene ->
        val entries = (scene as? Value.Mapping)?.entries ?: return@map scene
        val id = idOf(entries.firstOrNull { it.first == "id" }?.second) ?: return@map scene
        val source = map[id] ?: return@map scene
        remaining -= id
        val readAloud = Value.Text(readAloudText(html, source))
        Value.Mapping(if (entries.any { it.first == "text" }) entries.map { if (it.first == "text") "text" to readAloud else it } else entries + ("text" to readAloud))
    }
    if (remaining.isNotEmpty()) throw IllegalArgumentException("Unknown scenes in the map: ${remaining.joinToString(", ")}")
    val expected = Value.Sequence(filled)
    return inPlace(text, scenes.items, filled)?.takeIf { readsAs(it, expected) } ?: (leadingComments(text) + yamlText(expected))
}

// The file with each changed scene set in place, or written again whole where it cannot be; null where the file's
// scenes cannot be told apart line by line.
private fun inPlace(text: String, scenes: List<Value>, filled: List<Value>): String? {
    val (lead, items) = itemsOf(text)
    if (items.size != scenes.size) return null
    return lead + items.indices.joinToString("") { index ->
        val item = items[index]
        if (filled[index] === scenes[index]) return@joinToString item
        when (val rewrite = rewriteEntry(item, filled[index])) {
            Rewrite.Unchanged -> item
            is Rewrite.Rewritten -> rewrite.text
            is Rewrite.Unplaced -> yamlText(Value.Sequence(listOf(filled[index]))) + trailingComments(item)
        }
    }
}

// Whether [text] reads back as [expected].
private fun readsAs(text: String, expected: Value): Boolean = runCatching { same(readYamlValue(text), expected) }.getOrDefault(false)

// The comment and blank lines at the end of an item's text, which belong to what follows it.
private fun trailingComments(item: String): String = linesOf(item).takeLastWhile { LOOSE.matches(it.removeSuffix("\n")) }.joinToString("")

// The comment and blank lines at the start of the file.
private fun leadingComments(text: String): String = linesOf(text).takeWhile { LOOSE.matches(it.removeSuffix("\n")) }.joinToString("")

// A scene's id as the map names it: text as written, a number, flag or null by its words; a list or a map names none.
private fun idOf(written: Value?): String? = when (written) {
    is Value.Text -> written.text
    is Value.Number -> numberText(written.number)
    is Value.Flag -> written.flag.toString()
    Value.Null -> "null"
    is Value.Sequence, is Value.Mapping, null -> null
}

// The text's lines, each with its line end but a last line that has none.
private fun linesOf(text: String): List<String> =
    text.split("\n").let { all -> all.mapIndexed { index, line -> if (index < all.size - 1) "$line\n" else line } }.filter { it.isNotEmpty() }

// The file's text before its first item, and each item's text with the lines after it up to the next.
private fun itemsOf(text: String): Pair<String, List<String>> {
    val lines = linesOf(text)
    val first = lines.indexOfFirst { ITEM.containsMatchIn(it.removeSuffix("\n")) }
    if (first < 0) return text to emptyList()
    val items = mutableListOf<StringBuilder>()
    for (line in lines.drop(first)) {
        if (ITEM.containsMatchIn(line.removeSuffix("\n"))) items += StringBuilder()
        items.last().append(line)
    }
    return lines.take(first).joinToString("") to items.map { it.toString() }
}
