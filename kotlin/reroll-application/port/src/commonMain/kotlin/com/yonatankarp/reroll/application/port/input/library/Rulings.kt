package com.yonatankarp.reroll.application.port.input.library

/** A ruling on a book section: the [heading] in [file] of [book] that it sits under. */
data class RulingRef(val book: String, val file: String, val heading: String)

/** What a ruling says, where its book can be read. */
sealed interface RulingText {
    /** The ruling's part of its book, as the book has it. */
    data class Readable(val markdown: String) : RulingText

    /** The book or the ruling's part of it cannot be read. */
    data object Unreadable : RulingText
}

/** The rulings the installed books make on each other's sections. */
interface Rulings {
    /** The rulings on [section], `<file>` of [book], from every installed book. None of their text is read. */
    fun on(book: String, section: String): List<RulingRef>

    /** The text of [ref]. */
    suspend fun read(ref: RulingRef): RulingText
}
