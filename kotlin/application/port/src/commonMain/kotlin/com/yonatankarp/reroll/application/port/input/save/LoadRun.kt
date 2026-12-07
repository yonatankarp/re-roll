package com.yonatankarp.reroll.application.port.input.save

/**
 * A saved run taken up again: the text kept under [the name][invoke] is read, and only when there is one is the
 * adventure the name gives opened and the run loaded at its table.
 */
interface LoadRun {
    operator fun invoke(name: SaveName): Restored
}
