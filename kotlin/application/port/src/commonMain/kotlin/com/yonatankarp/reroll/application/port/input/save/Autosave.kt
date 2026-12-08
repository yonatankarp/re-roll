package com.yonatankarp.reroll.application.port.input.save

import com.yonatankarp.reroll.application.port.input.play.Session

/**
 * A run kept by the game as it is played: saved under its adventure's one autosave, in place of whatever was kept
 * there, with a card saying the game kept it, or why it was not.
 */
interface Autosave {
    operator fun invoke(session: Session): Saved
}
