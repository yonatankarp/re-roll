package com.yonatankarp.reroll.fidelity

import com.yonatankarp.reroll.installed.contentRoots
import kotlin.io.path.Path
import kotlin.system.exitProcess

/** The headings dump, run from the repository over the content roots, or those `RE_ROLL_ROOTS` names. */
fun main(args: Array<String>) {
    exitProcess(HeadingsCommandLine(Path(""), contentRoots(System.getenv("RE_ROLL_ROOTS")), System.out, System.err).run(args.toList()))
}
