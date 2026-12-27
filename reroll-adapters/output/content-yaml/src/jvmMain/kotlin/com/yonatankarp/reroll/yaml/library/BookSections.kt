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
     * aliases included, with the box fragment written at its end (`#box=N` or `#box=N-M`) kept; or null where its book
     * has no record, or the record leads it to no heading.
     */
    fun resolve(id: String): String? {
        val book = id.substringBefore('/')
        val (heading, boxes) = boxesApart(id.substringAfter('/'))
        return records[book]?.resolve(heading)?.let { "$book/$it$boxes" }
    }

    /**
     * The heading of the section [at], `<book>/<section id>` where it is now, as its book's file prints it; or null where
     * the file cannot be read or holds no heading of that id.
     */
    fun heading(at: String): String? {
        val book = at.substringBefore('/')
        // Only a book with a record is one of the library's folders, so a name that is no folder of it is never read.
        if (book !in records) return null
        val file = "${at.substringAfter('/').substringBefore('#')}.md"
        val text = markdown(book, file) ?: return null
        val heading = "$book/${boxesApart(at.substringAfter('/')).first}"
        return headingsOf(book, file, text).firstOrNull { it.id == heading }?.text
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

// A section id [id] without the box fragment at its end, and that fragment, `#box=…`, or "" where it has none.
internal fun boxesApart(id: String): Pair<String, String> {
    val at = id.lastIndexOf(BOX)
    return if (at < 0) id to "" else id.substring(0, at) to id.substring(at)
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
