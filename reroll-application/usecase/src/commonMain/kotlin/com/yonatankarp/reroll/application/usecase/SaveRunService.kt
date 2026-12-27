package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.play.Saved
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.save.SaveRun
import com.yonatankarp.reroll.application.port.output.SaveStore
import kotlin.time.Clock

/**
 * [SaveRun] into [saves], as the session's table writes it, with a card saying the player kept it when [clock] says.
 * A name ending as the game's own autosaves do is not kept: the game would write over it or throw it away.
 */
class SaveRunService(private val saves: SaveStore, private val clock: Clock = Clock.System) : SaveRun {
    override operator fun invoke(session: Session, name: String): Saved =
        if (name.endsWith(AUTOSAVE)) {
            Saved.NotKept("A save's name cannot end in $AUTOSAVE, as the game's own autosaves do")
        } else {
            saves.write(SaveName(session.adventure, name), session.saved(), cardOf(session, SaveCard.Kind.Manual, clock.now()))
        }
}
