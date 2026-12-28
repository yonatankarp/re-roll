package com.yonatankarp.reroll.yaml.library

/** What starts the fragment of a link to some of its part's read-aloud boxes, `#box=N` or `#box=N-M`. */
internal const val BOX = "#box="

/**
 * The fragment of a link to its part's notes for the DM: the part's text without its read-aloud boxes.
 * shortcut: a heading "Notes" of a file has this for its anchor too, so a link to it reads the notes around it instead;
 * no book has such a heading. Give the form another word when one does.
 */
internal const val NOTES = "#notes"

// A section id [id] without the fragment at its end, and that fragment, `#box=…` or `#notes`, or "" where it has none.
internal fun boxesApart(id: String): Pair<String, String> {
    if (id.endsWith(NOTES)) return id.removeSuffix(NOTES) to NOTES
    val at = id.lastIndexOf(BOX)
    return if (at < 0) id to "" else id.substring(0, at) to id.substring(at)
}

/** The link to the notes alone of the part [link] names, or null where it names only read-aloud boxes. */
internal fun notesLink(link: String): String? {
    val (part, fragment) = boxesApart(link)
    return if (fragment.startsWith(BOX)) null else part + NOTES
}
