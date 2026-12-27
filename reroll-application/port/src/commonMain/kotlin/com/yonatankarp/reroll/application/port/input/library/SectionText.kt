package com.yonatankarp.reroll.application.port.input.library

/** What a section of a book says. */
sealed interface SectionText {
    /** The section as its book has it, in Markdown. */
    data class Readable(val markdown: String) : SectionText

    /** The book or the section cannot be read. */
    data object Unreadable : SectionText
}
