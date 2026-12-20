package com.yonatankarp.reroll.notices

import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes
import kotlin.io.path.exists
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.name

// The folders whose bundled media list their credits, in the order the notices list them.
private val CREDITED = listOf("plugins", "kotlin")

// Folders that hold what a build writes or downloads, never what is bundled.
private val PASSED_OVER = setOf("build", ".gradle", "node_modules")

/**
 * Every `credits.json` under the [repository]'s plugins, then under its Kotlin game, each a path from the repository
 * with forward slashes, in code-unit order within its folder; build outputs are passed over.
 */
fun creditFiles(repository: Path): List<String> = CREDITED.filter { repository.resolve(it).exists() }.flatMap { folder ->
    val top = repository.resolve(folder)
    val found = mutableListOf<String>()
    Files.walkFileTree(
        top,
        object : SimpleFileVisitor<Path>() {
            override fun preVisitDirectory(dir: Path, attrs: BasicFileAttributes): FileVisitResult =
                if (dir != top && dir.name in PASSED_OVER) FileVisitResult.SKIP_SUBTREE else FileVisitResult.CONTINUE

            override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
                if (file.name.endsWith("credits.json")) found += top.relativize(file).invariantSeparatorsPathString
                return FileVisitResult.CONTINUE
            }
        },
    )
    found.sorted().map { "$folder/$it" }
}
