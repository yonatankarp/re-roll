package com.yonatankarp.reroll.fidelity.readaloud

import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.io.path.writeText

/**
 * The read-aloud filler's command line, its paths relative to [folder]: `<book.html> <scenes.yaml> <map.json>`, the
 * scenes file filled in place and a count told, never the book's text. Other arguments are refused, exit 2, and a map
 * that cannot be filled in, exit 1.
 */
class ReadAloudCommandLine(private val folder: Path, private val out: Appendable, private val err: Appendable) {
    fun run(args: List<String>): Int {
        if (args.size != 3) {
            err.appendLine("Usage: readAloud <book.html> <scenes.yaml> <map.json>")
            return 2
        }
        val (html, scenes, map) = args.map(folder::resolve)
        return try {
            val sources = readAloudMap(map.readText())
            scenes.writeText(fillScenes(html.readText(), scenes.readText(), sources))
            out.appendLine("Filled ${sources.size} scenes in ${args[1]}")
            0
        } catch (refused: IllegalArgumentException) {
            err.appendLine(refused.message)
            1
        } catch (unplaced: IllegalStateException) {
            err.appendLine(unplaced.message)
            1
        }
    }
}
