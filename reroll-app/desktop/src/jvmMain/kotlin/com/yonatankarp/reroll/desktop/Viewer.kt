package com.yonatankarp.reroll.desktop

import java.nio.file.Path

/** Where a file put on paper is handed on: a desktop's own viewer for it, which prints it or keeps it. */
fun interface Viewer {
    /** Shows [file]. */
    fun show(file: Path)
}

/** The system's viewer for a file, opened with the system's own opener, not waited on. */
class SystemViewer(private val system: String = System.getProperty("os.name")) : Viewer {
    override fun show(file: Path) {
        ProcessBuilder(openerOf(system), file.toString()).start()
    }
}
