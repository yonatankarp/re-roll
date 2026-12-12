package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.play.Saved
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.Autosave
import com.yonatankarp.reroll.application.port.input.save.Deleted
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.output.SaveStore
import kotlin.jvm.Synchronized
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * [Autosave] into [saves]: each run kept under a name of its own, its seed followed by `-autosave`, so starting again
 * or taking up another run never writes over an earlier run's autosave, with a card saying the game kept it when
 * [clock] says. Once a run is kept, only the autosaves of the [KEPT] runs kept newest, of all adventures together,
 * stay, the run's own among them: those of the others, those with no time first, are thrown away. A run's autosave and
 * its earlier one, kept aside when a save was taken up, stay or go together, so taking up a save again and again never
 * puts out another run's autosave. A save is an autosave when its card says the game kept it, whatever its name, or,
 * having no card that can be read, when its name ends as autosaves do, which no save the player names may. The player's
 * own saves are never thrown away.
 */
class AutosaveService(private val saves: SaveStore, private val clock: Clock = Clock.System) : Autosave {
    // The run the autosaves were last pruned for, every old one thrown away: until another run is kept, keeping it
    // again adds no run to throw away, so the saves are not listed after each answer.
    // shortcut: an autosave written past this service (another copy of the game on the same saves) is thrown away only
    // once another run is kept; list the saves every time if two copies ever share them.
    private var pruned: SaveName? = null

    // One autosave at a time: leaving a run does not stop its last autosave writing, and the next run's may begin.
    @Synchronized
    override operator fun invoke(session: Session): Saved {
        val own = autosaveOf(session.adventure, session.seed)
        val saved = saves.write(own, session.saved(), cardOf(session, SaveCard.Kind.Autosave, clock.now()))
        if (saved == Saved.Kept && runOf(own) != pruned) prune(own)
        return saved
    }

    // An old autosave that cannot be thrown away stays, tried again at the next answer: the run is kept all the same.
    private fun prune(own: SaveName) {
        pruned = null
        val thrown = saves.list().filter { listed ->
            when (listed) {
                is SaveStore.Listed.Carded -> listed.card.kind == SaveCard.Kind.Autosave
                is SaveStore.Listed.Bare, is SaveStore.Listed.Unreadable -> listed.name.name.endsWith(AUTOSAVE)
            }
        }
            .groupBy { runOf(it.name) }
            .filterKeys { it != runOf(own) }
            .entries
            .sortedWith(NEWEST_FIRST)
            .drop(KEPT - 1)
            .flatMap { it.value }
            .map { saves.delete(it.name) }
        if (thrown.all { it == Deleted.Gone }) pruned = runOf(own)
    }

    private companion object {
        /** How many runs' autosaves are kept, the run's own included. */
        const val KEPT = 5

        /** A run's autosaves by when the newest of them was kept, none with a time last; then by the run, last first. */
        val NEWEST_FIRST: Comparator<Map.Entry<SaveName, List<SaveStore.Listed>>> =
            compareBy<Map.Entry<SaveName, List<SaveStore.Listed>>, Instant?>(nullsLast(reverseOrder())) { (_, autosaves) ->
                autosaves.mapNotNull { listed ->
                    when (listed) {
                        is SaveStore.Listed.Carded -> listed.card.savedAt
                        is SaveStore.Listed.Bare, is SaveStore.Listed.Unreadable -> null
                    }
                }.maxOrNull()
            }.thenByDescending { it.key.adventure.value }.thenByDescending { it.key.name }
    }
}
