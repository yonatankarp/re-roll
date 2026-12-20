package com.yonatankarp.reroll.notices

import java.nio.file.Path
import kotlin.io.path.isRegularFile
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readText

// A file that carries a licence, a notice or a copyright, by its name.
private val LICENCE_FILE = Regex("""^(licen[cs]e|copying|notice|copyright)([-._].*)?$""", RegexOption.IGNORE_CASE)

/** The texts of the licence files in [folder], in the order of their names, each with Unix line ends and no trailing space. */
fun licenceTexts(folder: Path): List<String> =
    folder.listDirectoryEntries().filter { LICENCE_FILE.matches(it.name) && it.isRegularFile() }
        .sortedBy { it.name }
        .map { it.readText().replace(Regex("\r\n?"), "\n").trimEnd() }
