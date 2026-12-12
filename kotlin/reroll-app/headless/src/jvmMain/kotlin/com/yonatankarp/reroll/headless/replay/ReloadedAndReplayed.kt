// A harness's determinism check, not a player: it compares the save texts of a run and of the run taken up again.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.headless.replay

import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.ReplayRun
import com.yonatankarp.reroll.application.port.input.play.Replayed
import com.yonatankarp.reroll.application.port.input.play.Saved
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.LoadRun
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.save.SaveRun
import com.yonatankarp.reroll.run.turn.Step

/** The name every session is saved under on its way through, each written over by the next. */
private const val NAME = "soak"

/**
 * A session played again from its seed and inputs through [replayRun], once it has been saved through [saveRun] and
 * taken up again through [loadRun] as the very run it was: one whose save is not kept, is not taken up, or is taken up
 * as another run is refused, in words that say which.
 */
class ReloadedAndReplayed(private val saveRun: SaveRun, private val loadRun: LoadRun, private val replayRun: ReplayRun) : ReplayRun {
    override operator fun invoke(session: Session): Replayed {
        when (val saved = saveRun(session, NAME)) {
            Saved.Kept -> Unit
            Saved.NameTooLong -> return refused("Its save's name is too long")
            is Saved.NotKept -> return refused("Its save was not kept: ${saved.said}")
        }
        when (val restored = loadRun(SaveName(session.adventure, NAME))) {
            is Restored.Playing -> when {
                restored.session.saved() != session.saved() -> return refused("Its save was taken up as another run")
                // A save that loses an outcome on writing reads back as the same text, so what the run shows is compared too.
                restored.session.shown() != session.shown() -> return refused("Its save was taken up showing another run")
            }
            Restored.NoSuchSave -> return refused("Its save was not found")
            is Restored.NotRead -> return refused("Its save was not read: ${restored.said}")
            is Restored.Unplayable -> return refused("Its save's adventure was refused: ${restored.issues.joinToString("; ")}")
            is Restored.Refused -> return refused("Its save was refused: ${restored.findings.joinToString("; ") { it.said }}")
        }
        return replayRun(session)
    }

    private fun refused(said: String): Replayed = Replayed.Refused(Step.Refused.Unplayable(said))
}

/** What the run shows that its state gives, leaving out what was told on the way, which a run taken up has not told. */
private fun Session.shown(): List<Any?> = listOf(
    pending?.id, ended, standsIn, visited, scene, sceneTitle, choices, rests, actions, party, card, shop, creation,
    playerDied, endsEarly, ending, tally, leads, picture, ambience, reading,
)
