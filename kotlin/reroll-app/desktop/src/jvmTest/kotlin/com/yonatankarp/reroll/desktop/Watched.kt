package com.yonatankarp.reroll.desktop

import java.nio.file.Path

/** A viewer that keeps each file it is shown, in the order shown. */
class Watched : Viewer {
    val shown = mutableListOf<Path>()

    override fun show(file: Path) {
        shown.add(file)
    }
}
