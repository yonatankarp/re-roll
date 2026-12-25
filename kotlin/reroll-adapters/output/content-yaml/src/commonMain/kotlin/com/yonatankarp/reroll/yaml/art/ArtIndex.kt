package com.yonatankarp.reroll.yaml.art

import com.yonatankarp.reroll.yaml.plugin.Shape
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.mapping
import com.yonatankarp.reroll.yaml.plugin.sequence
import com.yonatankarp.reroll.yaml.plugin.text

/** What an entry of an art index may name a list of: other names, the plugins it covers, chapters, items, treasure, people. */
private val NAMES = listOf("subjects", "cover", "chapter", "items", "treasure", "people")

/** Where a face is in a picture, each a number. */
private val FACE = listOf("x", "y", "size")

/**
 * The covers an art index (a plugin's `assets/index.json`) gives, in the order written: for each plugin an entry names
 * as one it is the cover of, the entry's file. A file is a cover only when it is a bare name, with no folder in it.
 * An index is a list of entries, each a map of a `file`, and, any of them or none, a `monster`, a `face` of numbers and
 * lists of names; a pictures index that is not, in any entry, gives no cover at all, since a damaged index loses only
 * its own pictures.
 */
internal fun coversIn(index: Yaml): List<Pair<String, String>> =
    entriesOf(index).orEmpty().flatMap { entry ->
        val file = requireNotNull(entry["file"]?.text())
        val bare = file.isNotEmpty() && '/' !in file && '\\' !in file
        if (bare) entry["cover"]?.sequence().orEmpty().map { requireNotNull(it.text()) to file } else emptyList()
    }

/** The entries of an art [index], in the order written, or null when it is not a list of entries, each as above. */
internal fun entriesOf(index: Yaml?): List<Yaml.Mapping>? {
    val entries = index?.sequence()?.map { it.mapping() ?: return null } ?: return null
    return entries.takeIf { it.all(::isEntry) }
}

private fun isEntry(entry: Yaml.Mapping): Boolean =
    entry["file"]?.text() != null &&
        entry["monster"].let { it == null || it.text() != null } &&
        NAMES.all { key -> entry[key].let { it == null || it.sequence()?.all { name -> name.text() != null } == true } } &&
        entry["face"].let { face -> face == null || face.mapping()?.let { place -> FACE.all { place[it]?.shape == Shape.Number } } == true }
