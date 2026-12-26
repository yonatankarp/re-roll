package com.yonatankarp.reroll.yaml.library

import com.yonatankarp.reroll.application.port.input.library.LibraryBook
import com.yonatankarp.reroll.application.port.input.library.ShelvedBook
import com.yonatankarp.reroll.application.port.output.LibrarySource
import com.yonatankarp.reroll.yaml.plugin.FileText
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.YamlDocument
import com.yonatankarp.reroll.yaml.plugin.fileText
import com.yonatankarp.reroll.yaml.plugin.mapping
import com.yonatankarp.reroll.yaml.plugin.sequence
import com.yonatankarp.reroll.yaml.plugin.text
import java.nio.file.Path
import kotlin.io.path.isDirectory
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name

/**
 * The library's books under the [roots] of [storage], root by root: first the library each rules plugin ships in its
 * own folder (`rules/<plugin>/library`), known by the plugin's id and given under the licence its index names, then
 * each book of the root's `library` folder, the player's own, known by its folder's name; each in the order of its
 * name, and a book of a name already met left out. A book is its `index.json`, its title and its sections, each a
 * Markdown file beside it; a section of a name that would leave the book's folder is no section. A rules plugin with no
 * `library` folder ships no book and hides none of its name. Nothing is read
 * outside the folder a root is placed in.
 */
class FolderLibrary(private val storage: Folders, private val roots: List<String>) : LibrarySource {
    /** Each book's folder by its id, in the order the books are kept. */
    fun folders(): Map<String, Path> = kept().mapValues { (_, kept) -> storage.locate(kept.at).file }

    override fun books(): List<ShelvedBook> = kept().map { (id, kept) -> opened(id, kept) }

    /**
     * What is wrong with each book a rules plugin ships, book by book: one that cannot be opened, an entry of its
     * index that names no heading or no file of the book, and a file an entry names that cannot be read.
     */
    fun shippedFaults(): List<LibraryFault> = kept().filterValues { it.shipped }.flatMap { (id, kept) ->
        val index = "${kept.at}/$INDEX"
        when (val book = opened(id, kept)) {
            is ShelvedBook.Unopened -> listOf(LibraryFault(id, index, book.why))
            is ShelvedBook.Opened -> entriesOf(kept).orEmpty().flatMapIndexed { at, entry ->
                val section = section(entry)
                when {
                    section == null -> listOf(LibraryFault(id, index, "entry $at names no heading or no file of the book"))
                    fileText(storage, "${kept.at}/${section.file}") !is FileText.Read ->
                        listOf(LibraryFault(id, index, "entry $at: ${section.file} can't be read"))
                    else -> emptyList()
                }
            }
        }
    }

    override suspend fun section(book: String, file: String, anchor: String?): String? = text(book, file, anchor)

    /** What [section] reads, the same lookup, for a caller that does not suspend: the pack check. */
    internal fun text(book: String, file: String, anchor: String?): String? {
        val kept = kept()[book] ?: return null
        if (!PLAIN_NAME.matches(file)) return null
        val text = when (val read = fileText(storage, "${kept.at}/$file")) {
            is FileText.Read -> read.text
            FileText.Missing, is FileText.Failed -> return null
        }
        return if (anchor == null) text else partOf(book, file, anchor, text)
    }

    // A book's folder, a path of the storage, and whether a rules plugin ships it.
    private class Kept(val at: String, val shipped: Boolean)

    private fun kept(): Map<String, Kept> {
        val found = linkedMapOf<String, Kept>()
        for (root in roots) {
            // A rules plugin with no library of its own ships no book, so it hides no book of its name.
            for (plugin in foldersIn("$root/rules")) {
                val at = "$root/rules/$plugin/library"
                if (storage.locate(at).file.isDirectory()) found.putIfAbsent(plugin, Kept(at, shipped = true))
            }
            for (book in foldersIn("$root/library")) found.putIfAbsent(book, Kept("$root/library/$book", shipped = false))
        }
        return found
    }

    // The names of the folders in [path], inside the folder its root is placed in, in the order of their names.
    private fun foldersIn(path: String): List<String> {
        val (folder, inside) = storage.locate(path)
        if (!folder.isDirectory() || !folder.toRealPath().startsWith(inside.toRealPath())) return emptyList()
        return folder.listDirectoryEntries().filter { it.isDirectory() }.map { it.name }.sorted()
    }

    private fun opened(id: String, kept: Kept): ShelvedBook {
        val index = when (val read = indexOf(kept)) {
            is Index.Unread -> return ShelvedBook.Unopened(id, read.why)
            is Index.Read -> read.fields
        }
        val title = index?.get("title")?.text()
        val entries = index?.get("entries")?.sequence()
        if (title == null || entries == null) return ShelvedBook.Unopened(id, "Its $INDEX has no title or no entries.")
        val licence = index["licence"]?.text()?.takeIf { kept.shipped }
        return ShelvedBook.Opened(LibraryBook(id, bookTitle(title), licence, entries.mapNotNull(::section)))
    }

    // The book's index read, its fields, or why it cannot be.
    private sealed interface Index {
        class Read(val fields: Yaml.Mapping?) : Index
        class Unread(val why: String) : Index
    }

    private fun indexOf(kept: Kept): Index = when (val read = fileText(storage, "${kept.at}/$INDEX")) {
        FileText.Missing -> Index.Unread("It has no $INDEX.")
        is FileText.Failed -> Index.Unread("Its $INDEX can't be read: ${read.reason}.")
        is FileText.Read -> when (val document = YamlDocument.of(read.text)) {
            is YamlDocument.Unreadable -> Index.Unread("Its $INDEX can't be read: ${document.reason}")
            is YamlDocument.Read -> Index.Read(document.yaml.mapping())
        }
    }

    // The entries of the book's index as written, or null where it has none.
    private fun entriesOf(kept: Kept): List<Yaml>? = when (val read = indexOf(kept)) {
        is Index.Unread -> null
        is Index.Read -> read.fields?.get("entries")?.sequence()
    }

    // An entry of the index as a section, or null where it names no heading or no file of the book.
    private fun section(entry: Yaml): LibraryBook.Section? {
        val fields = entry.mapping() ?: return null
        val path = fields["path"]?.sequence()?.map { it.text() ?: return null }?.takeIf { it.isNotEmpty() } ?: return null
        val file = fields["file"]?.text()?.takeIf { PLAIN_NAME.matches(it) } ?: return null
        return LibraryBook.Section(path, file)
    }
}

// The heading of [book]'s [file], whose Markdown is [markdown], at [anchor], and what follows it up to the next heading of
// its level or a higher one, so its own subsections are kept; or null where the file has no heading of that anchor.
// It is cut from the lines as written, so the library's read-aloud marks, which a heading's body leaves out, are kept.
private fun partOf(book: String, file: String, anchor: String, markdown: String): String? {
    val headings = headingsOf(book, file, markdown)
    val at = headings.indexOfFirst { it.id == "$book/${file.removeSuffix(".md")}#$anchor" }.takeIf { it >= 0 } ?: return null
    val end = (at + 1 until headings.size).firstOrNull { headings[it].level <= headings[at].level }
    val lines = markdown.split("\n")
    // The line each heading is written on, in order: a line that alone reads as a heading.
    val written = lines.indices.filter { headingsOf(book, file, lines[it]).isNotEmpty() }
    return lines.subList(written[at], end?.let(written::get) ?: lines.size).joinToString("\n").trimEnd()
}

/** The file a book's library is listed in. */
private const val INDEX = "index.json"

// A file's name alone, in the book's own folder: no folder in it, not hidden, and nothing a file system reads apart.
internal val PLAIN_NAME = Regex("""[^/\\:\u0000.][^/\\:\u0000]*""")
