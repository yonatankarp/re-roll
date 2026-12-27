package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * A table looked up by a printed key rather than rolled on, as a Challenge Rating band: its name, the heading of its
 * key column (`keyedBy`), the headings of the columns after it, one or more, its rows, one or more, the notes printed
 * under it (`footnotes`), one or more where it has any, the picture every row shares the back of (`back`) and its book,
 * checked, and kept by its id. Each row has its key, its cells and may have its own picture (`art`), as a card's face.
 * Write a note as printed, opening with the mark its cells carry; that they match is not checked.
 */
internal fun readLookup(item: Yaml): Decoded<UnplayedEntry> = Keys.entry(item) {
    val (id, replaces, library) = base()
    val name = required("name", Values.words)
    val keyedBy = required("keyedBy", Values.words)
    val columns = required("columns", Values.list(Values.text, atLeastOne = true))
    val rows = required("rows", Values.list(ROW, atLeastOne = true))
    optional("footnotes", Values.list(Values.words, atLeastOne = true))
    optional("back", BOOK_PICTURE)
    val source = required("source", Values.words)
    if (id != null && name != null && keyedBy != null && columns != null && rows != null && source != null) {
        UnplayedEntry(id, replaces, library)
    } else {
        null
    }
}

// A row: its key, its cells and its picture.
private val ROW: Reads<Unit> = Keys.map {
    val key = required("key", Values.words)
    val cells = required("cells", Values.list(Values.text))
    optional("art", BOOK_PICTURE)
    if (key != null && cells != null) Unit else null
}

// A book's picture by its path from the content's folder: the books keep their art outside the plugins.
private val BOOK_PICTURE: Reads<String> = { value, at, found ->
    Values.text(value, at, found)?.let { written ->
        written.takeIf { BOOK_PICTURE_PATH.matches(it) } ?: null.also { found.flaws += Flaw(at, Problem.NotABookPicture) }
    }
}

private val BOOK_PICTURE_PATH = Regex("books/assets/[a-z0-9-]+/[^/\\s]+\\.(png|jpe?g|webp|gif)")
