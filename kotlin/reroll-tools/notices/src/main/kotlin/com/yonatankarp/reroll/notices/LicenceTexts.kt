package com.yonatankarp.reroll.notices

import java.nio.file.Path
import kotlin.io.path.isRegularFile
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readText

// A file that carries a licence, a notice or a copyright, by its name.
// The spaces and line ends at the end of a text: Unicode's spaces, the line ends and the byte order mark, never the other
// controls.
private val TRAILING_SPACE = Regex("[\\t\\n\\u000B\\f\\r \\u00A0\\u1680\\u2000-\\u200A\\u2028\\u2029\\u202F\\u205F\\u3000\\uFEFF]+\\z")

private val LICENCE_FILE = Regex("""^(licen[cs]e|copying|notice|copyright)([-._].*)?$""", RegexOption.IGNORE_CASE)

/** The texts of the licence files in [folder], in the order of their names, each with Unix line ends and no trailing space. */
fun licenceTexts(folder: Path): List<String> =
    folder.listDirectoryEntries().filter { LICENCE_FILE.matches(it.name) && it.isRegularFile() }
        .sortedBy { it.name }
        .map(::licenceText)

/** The text of the licence [file], with Unix line ends and no blank lines before it or trailing space after it. */
fun licenceText(file: Path): String =
    TRAILING_SPACE.replace(file.readText().replace(Regex("\r\n?"), "\n"), "").trimStart('\n')
