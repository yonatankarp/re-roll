package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.Autosave
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.save.Saved
import com.yonatankarp.reroll.application.port.output.SaveStore
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * [Autosave] into [saves]: each run kept under a name of its own, its seed followed by `-autosave`, so starting again
 * or taking up another run never writes over an earlier run's autosave, with a card saying the game kept it when
 * [clock] says. Once a run is kept, only the [KEPT] newest autosaves of every adventure stay, the run's own among them:
 * the oldest of the others, those with no time first, are thrown away. A save is an autosave when its card says the
 * game kept it, whatever its name, or, having no card that can be read, when its name ends as autosaves do, which no
 * save the player names may. The player's own saves are never thrown away.
 */
class AutosaveService(private val saves: SaveStore, private val clock: Clock = Clock.System) : Autosave {
    override operator fun invoke(session: Session): Saved {
        val own = autosaveOf(session.adventure, session.seed)
        val saved = saves.write(own, session.saved(), cardOf(session, SaveCard.Kind.Autosave, clock.now()))
        if (saved == Saved.Kept) prune(own)
        return saved
    }

    // An old autosave that cannot be thrown away stays: the run is kept all the same.
    private fun prune(own: SaveName) {
        saves.list().filter { listed ->
            listed.name != own && when (listed) {
                is SaveStore.Listed.Carded -> listed.card.kind == SaveCard.Kind.Autosave
                is SaveStore.Listed.Bare, is SaveStore.Listed.Unreadable -> listed.name.name.endsWith(AUTOSAVE)
            }
        }
            .sortedWith(NEWEST_FIRST)
            .drop(KEPT - 1)
            .forEach { saves.delete(it.name) }
    }

    private companion object {
        /** How many autosaves are kept, the run's own included. */
        const val KEPT = 5

        val NEWEST_FIRST: Comparator<SaveStore.Listed> = compareBy<SaveStore.Listed, Instant?>(nullsLast(reverseOrder())) { listed ->
            when (listed) {
                is SaveStore.Listed.Carded -> listed.card.savedAt
                is SaveStore.Listed.Bare, is SaveStore.Listed.Unreadable -> null
            }
        }.thenByDescending { it.name.adventure.value }.thenByDescending { it.name.name }
    }
}
