package com.yonatankarp.reroll.importer.library

import com.yonatankarp.reroll.application.port.input.library.withoutReadAloudMarks
import com.yonatankarp.reroll.importer.page.Block
import com.yonatankarp.reroll.importer.page.blocksOf
import com.yonatankarp.reroll.importer.page.render

/** A section of a book's library: its heading [path] from the top of the book, its heading's [anchor] or "", its [file], its [words] and [kind]. */
data class LibraryEntry(val path: List<String>, val anchor: String, val file: String, val words: Int, val kind: LibraryKind)

/** A book's library: its [title], each section's Markdown by its file name in order, and the [entries] that index them. */
class Library(val title: String, val files: Map<String, String>, val entries: List<LibraryEntry>)

// Sections are cut at headings down to this level. Deeper headings stay inside their section.
private const val CUT_LEVEL = 3

/**
 * A saved page as one Markdown file per section, by code alone: cut at each heading of level 3 or above, each file
 * named by its number and its heading's slug, the text before the first heading a section of its own under the book's
 * title. A section with no words but its headings is left out, its heading staying in the paths below it. Each
 * section's kind is the rule system's [systemKind] where that names one, else read from its path.
 */
fun buildLibrary(html: String, systemKind: (String) -> LibraryKind? = { null }): Library {
    val page = blocksOf(html)
    val files = LinkedHashMap<String, String>()
    val entries = mutableListOf<LibraryEntry>()
    val trail = mutableListOf<Block.Heading>()
    var current: Section? = null
    var intro = mutableListOf<String>()

    fun close() {
        val section = current ?: Section(listOf(page.title.ifEmpty { "Front matter" }), "", intro)
        val text = section.parts.joinToString("\n\n")
        // The read-aloud marks are no words of the book: they count for neither its words nor its kind.
        val printed = withoutReadAloudMarks(text)
        if (wordCount(headingLines.replace(printed, "")) == 0) return
        val file = "${(entries.size + 1).toString().padStart(4, '0')}-${slugOf(section.path.lastOrNull().orEmpty())}.md"
        files[file] = "$text\n"
        entries += LibraryEntry(section.path, section.anchor, file, wordCount(printed), kindOf(section.path, printed, systemKind))
    }

    for (block in page.blocks) {
        if (block is Block.Heading) {
            while (trail.isNotEmpty() && trail.last().level >= block.level) trail.removeAt(trail.lastIndex)
            trail += block
            if (block.level <= CUT_LEVEL) {
                close()
                intro = mutableListOf()
                current = Section(trail.map { it.text }, block.id, mutableListOf(render(block)))
                continue
            }
        }
        (current?.parts ?: intro) += render(block)
    }
    close()
    return Library(page.title, files, entries)
}

private class Section(val path: List<String>, val anchor: String, val parts: MutableList<String>)
