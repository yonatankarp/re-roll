package com.yonatankarp.reroll.yaml.art

import com.yonatankarp.reroll.application.port.input.picture.Likeness
import com.yonatankarp.reroll.yaml.plugin.Shape
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.mapping
import com.yonatankarp.reroll.yaml.plugin.number
import com.yonatankarp.reroll.yaml.plugin.sequence
import com.yonatankarp.reroll.yaml.plugin.text

/** What an entry of an art index may name a list of: other names, the plugins it covers, chapters, items, treasure, people. */
private val NAMES = listOf("subjects", "cover", "chapter", "items", "treasure", "people")

/**
 * What an entry with no `file` holds instead, and nothing else: a list of those who show no picture borrowed from the
 * monster whose stats they use, each a person (`<adventure>:npc/<id>`) or a fighter (`<encounter>:<monster>-<n>`).
 * Only an adventure's own index is read for it.
 */
internal const val NO_BORROWED_PICTURE = "noBorrowedPicture"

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

/**
 * The entries of an art [index] that show a picture, each with its `file`, in the order written, or null when it is not
 * a list of entries, each as above or one of [NO_BORROWED_PICTURE].
 */
internal fun entriesOf(index: Yaml?): List<Yaml.Mapping>? = writtenIn(index)?.filter { it[NO_BORROWED_PICTURE] == null }

/** Those the art [index] lists under [NO_BORROWED_PICTURE], as written; none when it is not a list of entries. */
internal fun borrowingNone(index: Yaml?): List<String> =
    writtenIn(index).orEmpty().flatMap { it[NO_BORROWED_PICTURE]?.sequence().orEmpty() }.mapNotNull { it.text() }

/** The face in its picture an [entry] of an art index gives, or null where it gives none or its numbers cannot be one. */
internal fun faceIn(entry: Yaml.Mapping): Likeness.Face? {
    val (x, y, size) = FACE.map { entry["face"]?.mapping()?.get(it)?.number() ?: return null }
    return Likeness.Face.parse(x, y, size)
}

private fun writtenIn(index: Yaml?): List<Yaml.Mapping>? {
    val entries = index?.sequence()?.map { it.mapping() ?: return null } ?: return null
    return entries.takeIf { it.all { entry -> isEntry(entry) || listsBorrowers(entry) } }
}

private fun listsBorrowers(entry: Yaml.Mapping): Boolean = entry.entries.size == 1 && isListOfNames(entry[NO_BORROWED_PICTURE])

private fun isListOfNames(names: Yaml?): Boolean = names?.sequence()?.all { it.text() != null } == true

private fun isEntry(entry: Yaml.Mapping): Boolean =
    entry["file"]?.text() != null &&
        entry[NO_BORROWED_PICTURE] == null &&
        entry["monster"].let { it == null || it.text() != null } &&
        NAMES.all { key -> entry[key].let { it == null || isListOfNames(it) } } &&
        entry["face"].let { face -> face == null || face.mapping()?.let { place -> FACE.all { place[it]?.shape == Shape.Number } } == true }
