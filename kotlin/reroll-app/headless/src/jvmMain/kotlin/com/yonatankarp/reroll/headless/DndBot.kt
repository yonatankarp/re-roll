package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.installed.DND_PLUGINS
import com.yonatankarp.reroll.installed.dndAdventures
import java.nio.file.Path
import kotlin.system.exitProcess

/**
 * The bot over the D&D adventures the game ships, run from the repository's folder:
 * `[runs] [adventure] [--seed-prefix=<prefix>] [--difficulty=<option>] [--smart] [--rests]`.
 */
fun main(args: Array<String>) {
    val content = dndAdventures(Path.of("").toAbsolutePath(), listOf(DND_PLUGINS))
    exitProcess(botCommandLine(content).run(args.toList(), ::println, System.err::println))
}
