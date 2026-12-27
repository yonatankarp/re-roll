package com.yonatankarp.reroll.github.store

import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.output.StoreList
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/**
 * The player's stores kept in [file], one `owner/name` a line, in the order added. A file that is missing or cannot be
 * read keeps none, and a line that names no store is passed over, so the Store still opens. It is written whole beside
 * itself first, then moved into place, so a write cut short leaves the stores as they were.
 */
class StoreListFile(private val file: Path) : StoreList {
    override fun repos(): List<StoreRepo> = try {
        Files.readAllLines(file).mapNotNull(StoreRepo::parse).distinct()
    } catch (_: IOException) {
        emptyList()
    }

    override fun keep(repos: List<StoreRepo>) {
        file.parent?.let(Files::createDirectories)
        val writing = file.resolveSibling("${file.fileName}.writing")
        Files.write(writing, repos.map(StoreRepo::value))
        Files.move(writing, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }
}
