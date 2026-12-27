package com.yonatankarp.reroll.importer.draft

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Writes [text] to [file] whole or not at all: to a file beside it, then moved over it. */
fun writeWhole(file: File, text: String) {
    val target = file.absoluteFile
    target.parentFile.mkdirs()
    val written = File.createTempFile(".${target.name}", ".tmp", target.parentFile)
    written.writeText(text)
    Files.move(written.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
}
