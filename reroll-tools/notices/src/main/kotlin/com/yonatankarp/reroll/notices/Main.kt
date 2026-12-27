package com.yonatankarp.reroll.notices

import kotlin.io.path.Path
import kotlin.system.exitProcess

/** The notices' command line, run from the repository. */
fun main(args: Array<String>) {
    exitProcess(NoticesCommandLine(Path(""), System.out, System.err).run(args.toList()))
}
