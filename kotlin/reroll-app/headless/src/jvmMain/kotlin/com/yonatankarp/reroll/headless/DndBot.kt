package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.installed.contentRoots
import com.yonatankarp.reroll.installed.dndAdventures
import java.nio.file.Path
import kotlin.system.exitProcess

/**
 * The bot over the D&D adventures, run from the repository's folder: those the game ships and those of the books beside
 * them, or those of the roots `RE_ROLL_ROOTS` names instead, separated by commas:
 * `[runs] [adventure] [--seed-prefix=<prefix>] [--difficulty=<option>] [--smart] [--rests]`. A root that would read
 * outside the folder is refused as the arguments are, playing nothing.
 */
fun main(args: Array<String>) {
    val content = try {
        dndAdventures(Path.of("").toAbsolutePath(), contentRoots(System.getenv("RE_ROLL_ROOTS")))
    } catch (refused: IllegalArgumentException) {
        System.err.println(refused.message)
        exitProcess(2)
    }
    exitProcess(botCommandLine(content).run(args.toList(), ::println, System.err::println))
}
