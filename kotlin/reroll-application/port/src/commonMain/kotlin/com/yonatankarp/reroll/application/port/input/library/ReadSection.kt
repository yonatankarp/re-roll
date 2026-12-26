package com.yonatankarp.reroll.application.port.input.library

/** A section of a book read. */
interface ReadSection {
    /** What [file] of the book [book] says. */
    suspend fun read(book: String, file: String): SectionText
}
