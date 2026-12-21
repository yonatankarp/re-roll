package com.yonatankarp.reroll.fidelity.readaloud

import kotlin.io.path.Path
import kotlin.system.exitProcess

/** The read-aloud filler, run from the repository. */
fun main(args: Array<String>) {
    exitProcess(ReadAloudCommandLine(Path(""), System.out, System.err).run(args.toList()))
}
