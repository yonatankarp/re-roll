package com.yonatankarp.reroll.notices

import java.nio.file.FileVisitOption
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes
import kotlin.io.path.exists
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.name

// The folders whose bundled media list their credits, in the order the notices list them: the plugins, then the
// Kotlin game's own folders, never books/ (private) or .claude/ (worktrees).
private val CREDITED = listOf(
    "plugins", "build-logic", "reroll-adapters", "reroll-app", "reroll-application", "reroll-domain", "reroll-fixtures",
    "reroll-plugins", "reroll-tools", "testing", "third-party",
)

// Folders that hold what a build writes, never what is bundled.
private val PASSED_OVER = setOf("build", ".gradle")

/**
 * Every `credits.json` under the [repository]'s plugins, then under its Kotlin game's folders, each a path from the repository
 * with forward slashes, in code-unit order within its folder, folders linked to followed; build outputs are passed
 * over.
 */
fun creditFiles(repository: Path): List<String> = CREDITED.filter { repository.resolve(it).exists() }.flatMap { folder ->
    val top = repository.resolve(folder)
    val found = mutableListOf<String>()
    Files.walkFileTree(
        top,
        setOf(FileVisitOption.FOLLOW_LINKS),
        Int.MAX_VALUE,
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
