package com.yonatankarp.reroll.application.port.input.save

/** A save thrown away: what is kept under [the name][invoke], its card with it, or why it could not be. */
interface DeleteSave {
    operator fun invoke(name: SaveName): Deleted
}
