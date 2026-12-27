package com.yonatankarp.reroll.importer.rulings

/** What a ruling book's top heading names: a book an erratum corrects, one the library lacks, or no book at all. */
sealed interface TopHeading {
    /** A book the library holds: its rules [plugin] and the [edition] it plays. */
    data class Book(val plugin: String, val edition: String) : TopHeading

    /** A book the library doesn't have: its errata rule on nothing. */
    data object Unheld : TopHeading

    /** No book: the compendium's own heading, whose questions rule on what they name. */
    data object NotABook : TopHeading
}
