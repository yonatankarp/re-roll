package com.yonatankarp.reroll.desktop

/**
 * The hit points' maximum and the temporary ones, read from the note D&D's sheet writes under them, "of 20, +3 temp";
 * each blank where the note has none.
 */
internal fun maximumAndTemporary(note: String?): Pair<String, String> {
    val parts = note?.removePrefix("of ")?.split(", +").orEmpty()
    return parts.getOrElse(0) { "" } to parts.getOrElse(1) { "" }.removeSuffix(" temp")
}
