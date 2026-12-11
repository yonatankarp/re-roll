package com.yonatankarp.reroll.application.port.input.save

import com.yonatankarp.reroll.application.port.input.play.Session

/**
 * Every save kept, of every adventure, by its card, the newest first; the autosave of the run [playing], when the
 * saves are listed from a run, told as its current one.
 */
interface ListSaves {
    operator fun invoke(playing: Session? = null): List<ListedSave>
}
