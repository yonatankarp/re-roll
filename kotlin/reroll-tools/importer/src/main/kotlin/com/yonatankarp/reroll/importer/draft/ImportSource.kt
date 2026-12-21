package com.yonatankarp.reroll.importer.draft

/**
 * One entry cut from a book's text: its [name], its file's [slug], its [text] as found, which tells a run whether it
 * changed since the last, and the [problem] that keeps it from being drafted, or null.
 */
interface ImportSource {
    val name: String
    val slug: String
    val text: String
    val problem: String?
}
