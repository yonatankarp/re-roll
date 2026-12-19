package com.yonatankarp.reroll.application.port.input.save

/**
 * A saved run taken up again: the text kept under [the name][invoke] is read, and only when there is one is the
 * adventure the name gives opened and the run loaded at its table. The run's own autosave, when it holds the run
 * somewhere else than the save taken up, is first copied to the run's one earlier autosave, so playing on never writes
 * over it; taking up that earlier autosave swaps the two, so playing on from it never writes over the other either.
 */
interface LoadRun {
    operator fun invoke(name: SaveName): Restored
}
