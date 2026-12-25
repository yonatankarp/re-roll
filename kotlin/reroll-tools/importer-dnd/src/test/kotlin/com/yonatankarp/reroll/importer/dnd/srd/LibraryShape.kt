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

    /** An action or trait run on into the damage line before it, its name and use ("(Recharge 5–6)") left unmarked. */
    GluedAction,

    /** A damage roll cut from its damage type, the type starting the next paragraph. */
    SplitDamage,

    /** A magic item's name and kind line run into another section, the item lost from the index. */
    SwallowedEntry,

    /** A spell's labelled line cut in two, its end a paragraph of its own, or a label left unmarked. */
    CutSpellLine,

    /** A list's item with no words, its bullet set apart from them. */
    EmptyListItem,

    /** A table of rolls with a row set as a paragraph ("21–30 An animate statue…") or a table of one column. */
    RollAsProse,

    /**
     * A table the text scrambled: its last row left short where every other is whole; a header cell empty, cut at its
     * start ("antrips"), of column labels run into one ("Dex. Con. Int.", "Proficiency Level Bonus Class Features"),
     * holding a row's values or a sentence; its header said again in a row; one column of numbers under a label; or a
     * class's features table set as a paragraph.
     */
    ScrambledTable,
}
