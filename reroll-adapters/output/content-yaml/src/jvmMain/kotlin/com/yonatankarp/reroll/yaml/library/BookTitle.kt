package com.yonatankarp.reroll.yaml.library

/**
 * A book's [title] as a reader would write it: one written as a folder's name, with an underscore or no capital
 * (`Project_Lamordia`, `fixture tome`), with its underscores as spaces and each word begun with a capital.
 */
internal fun bookTitle(title: String): String {
    if ('_' !in title && title != title.lowercase()) return title
    return title.replace(UNDERSCORES, " ").replace(WORD_START) { it.value.uppercase() }
}

private val UNDERSCORES = Regex("_+")
private val WORD_START = Regex("""(?<=^|\s)\p{Ll}""")
