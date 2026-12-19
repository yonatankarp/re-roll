package com.yonatankarp.reroll.importer.dnd

import kotlin.system.exitProcess

/** The importer's command line over D&D. */
fun main(args: Array<String>) {
    exitProcess(ImportCommandLine(System.err).run(args.toList()))
}
