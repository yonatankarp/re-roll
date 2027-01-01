package com.yonatankarp.reroll.yaml.check

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.art.bookIndexes
import com.yonatankarp.reroll.yaml.art.borrowingNone
import com.yonatankarp.reroll.yaml.art.entriesOf
import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.text
import com.yonatankarp.reroll.yaml.plugin.yamlAt
import kotlin.io.path.isRegularFile

/**
 * The books' own art indexes under the [roots] of [storage], `<root>/assets/<book>/index.json`, checked once every run
 * is read: each [hold]s what its run loads of the monsters, items, pregens, classes and species they show, as a book's
 * art may show what any plugin loads.
 */
internal class BookArtCheck(private val storage: Folders, roots: List<String>) {
    private val indexes = bookIndexes(storage, roots).map { it to entriesOf(yamlAt(storage, it)) }
    private val wanted = indexes.flatMap { (_, entries) -> entries.orEmpty().flatMap { shownBy(it) + heroesShownBy(it) } }.mapNotNull(ContentId::parse).toSet()
    private val held = mutableSetOf<ContentId>()

    /** Keeps what the run [content] loads of what the indexes show. */
    fun hold(content: Content.Read<*, *, *, *, *>) {
        wanted.filterTo(held) { content.library.entry(it) != null }
    }

    /**
     * What is wrong with each index: it is a list of pictures, each a file beside it and each face in its picture; what each shows a run loads, its
     * people each of the [npcs] or content loaded, as a pregen, and the heroes it shows of classes and species loaded; no
     * id is in two of its entries; and it lists nobody as borrowing no picture, which only an adventure's index does.
     */
    fun findings(npcs: Set<String>): List<PackFinding> = indexes.flatMap { (file, entries) ->
        val folder = file.substringBeforeLast('/')
        val book = folder.substringAfterLast('/')
        if (entries == null) return@flatMap listOf(PackFinding.BookIndexNotAList(book, file))
        borrowingNone(yamlAt(storage, file)).take(1).map { PackFinding.BookIndexBorrowers(book, file) } + shownTwice(book, file, entries) + entries.flatMap { entry ->
            val picture = requireNotNull(entry["file"]?.text())
            val found = mutableListOf<PackFinding>()
            // Only a file in the index's own folder, or one under it, is beside it.
            val inside = picture.split('/').none { it.isEmpty() || it == "." || it == ".." || '\\' in it }
            if (!inside || !storage.locate("$folder/$picture").file.isRegularFile()) found += PackFinding.BookIndexPictureMissing(book, file, picture)
            else if (!PICTURE.containsMatchIn(picture)) found += PackFinding.BookIndexNotAPicture(book, file, picture)
            for (shown in listOfNotNull(entry["monster"]?.text()) + names(entry["items"])) {
                if (ContentId.parse(shown)?.let { it in held } != true) found += PackFinding.BookIndexNotLoaded(book, file, picture, shown)
            }
            found += people(book, file, picture, entry, npcs, { it in held }) { PackFinding.BookIndexNotLoaded(book, file, picture, it) }
            found += heroes(book, file, picture, entry) { it in held }
            found += face(book, file, picture, entry)
            found
        }
    }
}
