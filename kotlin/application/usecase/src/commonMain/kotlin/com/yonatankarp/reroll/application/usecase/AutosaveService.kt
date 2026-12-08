package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.Autosave
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.save.Saved
import com.yonatankarp.reroll.application.port.output.SaveStore
import kotlin.time.Clock

/**
 * [Autosave] into [saves]: each adventure's run kept under the one name [AUTOSAVE], so the run played last of an
 * adventure is the one kept, with a card saying the game kept it when [clock] says.
 */
class AutosaveService(private val saves: SaveStore, private val clock: Clock = Clock.System) : Autosave {
    override operator fun invoke(session: Session): Saved =
        saves.write(SaveName(session.adventure, AUTOSAVE), session.saved(), cardOf(session, SaveCard.Kind.Autosave, clock.now()))

    companion object {
        /** The name each adventure's autosave is kept under. */
        const val AUTOSAVE = "autosave"
    }
}
