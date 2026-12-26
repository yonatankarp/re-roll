package com.yonatankarp.reroll.application.port.input.library

/** A section of a book read. */
interface ReadSection {
    /**
     * What [file] of the book [book] says: all of it, or, at an [anchor], the heading inside it of that anchor and what
     * follows, up to the next heading of its level or a higher one. It is the book's whole text there, a DM's notes and
     * all.
     */
    suspend fun read(book: String, file: String, anchor: String? = null): SectionText

    /**
     * What the same part of [file] of the book [book] marks to be read aloud to the players ([READ_ALOUD_MARK]): each
     * such box in the order printed, without its mark. None where it marks none, or cannot be read: a blockquote with
     * no mark, as a sidebar's, is never one.
     */
    suspend fun readAloud(book: String, file: String, anchor: String? = null): List<String>
}
