package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.application.port.output.SystemView
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.log.Telling

/**
 * D&D's [view], shown as it shows its runs, with what it does not show yet beside it: a clue the party found, told as
 * it reads, and what an ending counts, each foe of the party defeated and each level the hero gained, a count of each
 * in words, foes first, one that never happened left out. A member of the party who falls is no foe defeated, and a
 * companion's level is not the hero's.
 */
// shortcut: the clue's line and the tally are here, beside D&D's view, while another slice fills that view's own
// module; they move into the view once that slice has landed.
internal class CompletedDndView(
    private val view: SystemView<DndState, DndFrame, DndResume, DndEvent>,
) : SystemView<DndState, DndFrame, DndResume, DndEvent> by view {
    override fun tally(said: List<Telling.Said<DndState, DndEvent>>): List<String> {
        val moments = said.mapNotNull { it.moment() }
        return Moment.entries.mapNotNull { moment -> moments.count { it == moment }.takeIf { it > 0 }?.let(moment::counted) }
    }

    override fun clue(text: String): String = text

    // The party is told by its side: in D&D's runs today the party's side holds the hero and the companions and no one
    // else, and no creature changes sides. A creature that joins the party's side mid-run (a summoned or charmed one)
    // would count as the party's here; telling the party by who set out with it would then be needed.
    private fun Telling.Said<DndState, DndEvent>.moment(): Moment? = when (val occurrence = occurrence) {
        is Occurrence.Own -> null
        is Occurrence.Told -> when (val event = occurrence.event) {
            is NarrativeEvent.ActorDefeated -> Moment.FoeDefeated.takeIf { before.actors[event.actor]?.side != Actor.Side.Party }
            is NarrativeEvent.LevelGained -> Moment.LevelGained.takeIf { event.actor == ActorId.PLAYER }
            is NarrativeEvent.ActorDowned, is NarrativeEvent.EncounterStarted, is NarrativeEvent.EncounterEnded,
            NarrativeEvent.GmOpportunity, NarrativeEvent.PartyDefeated,
            -> null
        }
    }

    /** A moment the ending counts, in the words for one of it and for more. */
    private enum class Moment(private val one: String, private val many: String) {
        FoeDefeated("foe defeated", "foes defeated"),
        LevelGained("level gained", "levels gained"),
        ;

        fun counted(count: Int): String = "$count ${if (count == 1) one else many}"
    }
}
