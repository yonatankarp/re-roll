package com.yonatankarp.reroll.application.port.input.library

/**
 * A section of [book] that what is played links, for the DM who runs it: where it opens now ([section]), `<file stem>`
 * or `<file stem>#<anchor>`, and its [heading]. What it says, the DM's notes among it, is read through [ReadSection]; a
 * player is shown only its read-aloud part, and never its heading.
 */
data class BookSection(val book: String, val section: String, val heading: String) {
    /** The book's file the section is in. */
    val file: String get() = "${section.substringBefore('#')}.md"

    /** The heading inside [file] the section opens at, or null where it is the file's own. */
    val anchor: String? get() = section.substringAfter('#', "").ifEmpty { null }
}
