package com.yonatankarp.reroll.importer.dnd.srd

/**
 * A shape a library's section takes when its text was read badly from a book's pages: what the shipped SRD library
 * must hold none of.
 */
internal enum class LibraryShape {
    /** A table set as four or more paragraphs of a few words each, its cells. */
    TableAsWords,

    /** A paragraph that starts in lower case, cut off from the one it goes on from. */
    CutParagraph,

    /** A paragraph that starts with a run-in heading left unmarked. */
    UnmarkedRunIn,

    /** A monster's abilities out of their order, or an ability row left outside the table of abilities. */
    AbilitiesInterleaved,

    /** A section whose path another section has too. */
    RepeatedPath,
}
