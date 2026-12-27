package com.yonatankarp.reroll.application.port.input.save

import com.yonatankarp.reroll.application.port.input.play.Saved
import com.yonatankarp.reroll.application.port.input.play.Session

/**
 * A run kept by the game as it is played: saved under the run's own autosave, in place of what was kept there before,
 * with a card saying the game kept it, or why it was not; another run's autosave stays, the oldest runs' autosaves
 * thrown away once a handful of runs are kept, a run's earlier autosave with its own.
 */
interface Autosave {
    operator fun invoke(session: Session): Saved
}
