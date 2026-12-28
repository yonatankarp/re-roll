package com.yonatankarp.reroll.yaml.library

import com.yonatankarp.reroll.yaml.plugin.FileText
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.fileText
import java.io.IOException
import kotlin.io.path.isRegularFile

/**
 * The sections of the books whose records of section ids [read] gives, by book, read the first time a heading is
 * asked for: where each heading an entry names is now, so a section a re-save moved still opens; and what each one's
 * heading is, from the Markdown of its book's file that [markdown] gives, or none.
 */
class BookSections(private val markdown: (book: String, file: String) -> String? = { _, _ -> null }, read: () -> Map<String, SectionIds>) {
    private val records by lazy(read)

    /**
     * Where the heading [id], `<book>/<section id>`, is now, as `<book>/<section id>`: through its book's record, its
     * aliases included, with the fragment written at its end (`#box=N`, `#box=N-M` or `#notes`) kept; or null where its book
     * has no record, or the record leads it to no heading.
     */
    fun resolve(id: String): String? {
        val book = id.substringBefore('/')
        val (heading, fragment) = boxesApart(id.substringAfter('/'))
        return records[book]?.resolve(heading)?.let { "$book/$it$fragment" }
    }

    /**
     * Where each of [links] is now, as [resolve] gives it, in the order written, each once and none that leads nowhere. The
     * notes alone of a part are left out where another link reads them too: the part whole, or a part that holds it, whole
     * or its notes. A part's boxes are no part of its notes, so a link to them leaves the notes in, and is never left out.
     */
    fun resolveAll(links: List<String>): List<String> {
        val found = links.mapNotNull(::resolve).distinct()
        return found.filter { link ->
            val (part, fragment) = boxesApart(link)
            fragment != NOTES || found.none { it != link && part in partsReadBy(it) }
        }
    }

    /**
     * The heading of the section [at], `<book>/<section id>` where it is now, as its book's file prints it; or null where
     * the file cannot be read or holds no heading of that id.
     */
    fun heading(at: String): String? {
        val heading = boxesApart(at).first
        return headingsBeside(at).firstOrNull { it.id == heading }?.text
    }

    // The ids of the parts whose notes the link [at] reads: its own and those under it, a file's own holding all of the
    // file; none where it reads only boxes, or its file prints no heading of it.
    private fun partsReadBy(at: String): List<String> {
        val (part, fragment) = boxesApart(at)
        if (fragment.startsWith(BOX)) return emptyList()
        val from = headingsBeside(at).dropWhile { it.id != part }
        val own = from.firstOrNull() ?: return emptyList()
        return listOf(part) + from.drop(1).takeWhile { '#' !in part || it.level > own.level }.map { it.id }
    }

    // Every heading of the file the section [at] is in, in the order printed, or none where it cannot be read.
    private fun headingsBeside(at: String): List<Heading> {
        val book = at.substringBefore('/')
        // Only a book with a record is one of the library's folders, so a name that is no folder of it is never read.
        if (book !in records) return emptyList()
        val file = "${at.substringAfter('/').substringBefore('#')}.md"
        return markdown(book, file)?.let { headingsOf(book, file, it) }.orEmpty()
    }

    companion object {
        /**
         * The sections of every book's library under the [roots] of [storage], each book's files read in the library
         * whose record leads them: the last root's that holds one.
         */
        fun under(storage: Folders, roots: List<String>): BookSections = BookSections({ book, file ->
            val root = roots.lastOrNull { storage.locate("$it/library/$book/${SectionIds.FILE}").file.isRegularFile() }
            root?.takeIf { PLAIN_NAME.matches(file) }?.let { markdownAt(storage, "$it/library/$book/$file") }
        }) { sectionRecords(storage, roots) }
    }
}

// The text at [path] of [storage], or null where it cannot be read.
private fun markdownAt(storage: Folders, path: String): String? = when (val read = fileText(storage, path)) {
    is FileText.Read -> read.text
    FileText.Missing, is FileText.Failed -> null
}

/**
 * Every book's record of its section ids in its library under the [roots] of [storage], by book. A record that cannot
 * be read, or is none, is no record of its book, and goes to [damaged] by its book and path.
 */
internal fun sectionRecords(storage: Folders, roots: List<String>, damaged: (book: String, path: String) -> Unit = { _, _ -> }): Map<String, SectionIds> {
    val records = mutableMapOf<String, SectionIds>()
    for (root in roots) {
        for ((book, _) in libraryOf(storage, root)) {
            val path = "$root/library/$book/${SectionIds.FILE}"
            if (!storage.locate(path).file.isRegularFile()) continue
            val record = try {
                SectionIds.of(textAt(storage, path))
            } catch (_: IOException) {
                null
            }
            if (record == null) damaged(book, path) else records[book] = record
        }
    }
    return records
}
