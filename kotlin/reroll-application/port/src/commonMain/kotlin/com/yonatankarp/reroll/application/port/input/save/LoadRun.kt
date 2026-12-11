package com.yonatankarp.reroll.application.port.input.save

/**
 * A saved run taken up again: the text kept under [the name][invoke] is read, and only when there is one is the
 * adventure the name gives opened and the run loaded at its table. The run's own autosave, when it holds the run
 * somewhere else than the save taken up, is first copied to the run's one earlier autosave, so playing on never writes
 * over it.
 */
interface LoadRun {
    operator fun invoke(name: SaveName): Restored
}
