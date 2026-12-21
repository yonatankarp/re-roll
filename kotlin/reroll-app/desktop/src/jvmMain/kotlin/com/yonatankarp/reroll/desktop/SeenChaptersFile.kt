package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.application.port.output.SeenChapters
import java.io.IOException
import java.nio.file.Path
import java.nio.file.StandardOpenOption.APPEND
import java.nio.file.StandardOpenOption.CREATE
import kotlin.io.path.createParentDirectories
import kotlin.io.path.exists
import kotlin.io.path.readLines
import kotlin.io.path.writeText

/** The title pages each run has shown, a line each in [path]. A file that cannot be written keeps them while the app is open. */
class SeenChaptersFile(private val path: Path) : SeenChapters {
    private val lines: MutableSet<String> = read().toMutableSet()

    override fun seen(run: String): Set<String> =
        lines.filter { it.startsWith("$run\t") }.map { it.substringAfter('\t') }.toSet()

    override fun markSeen(run: String, chapter: String) {
        val line = "$run\t$chapter"
        if (!lines.add(line)) return
        try {
            path.createParentDirectories()
            path.writeText("$line\n", options = arrayOf(CREATE, APPEND))
        } catch (_: IOException) {
            // Kept in memory: the page is not shown again while the app is open.
        }
    }

    private fun read(): List<String> = try {
        if (path.exists()) path.readLines() else emptyList()
    } catch (_: IOException) {
        emptyList()
    }
}
