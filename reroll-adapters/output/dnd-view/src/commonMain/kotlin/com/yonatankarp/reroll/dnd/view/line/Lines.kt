package com.yonatankarp.reroll.dnd.view.line

import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.dnd.view.words.ofTheParty
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence

/**
 * The line the player reads for each thing that happens, from the run as it stood just before it. What happens to a
 * foe the party does not see is not told, unless it is done to a member of the party.
 */
internal class Lines(private val rulebook: Rulebook, private val names: Names) {
    fun of(occurrence: Occurrence<DndEvent>, before: DndState): String? {
        val about = about(occurrence)
        val hidden = about != null && names.unseen(about.actor, before) &&
            before.actors[about.against]?.ofTheParty != true
        return if (hidden) null else wordsFor(occurrence, before)
    }

    private fun wordsFor(occurrence: Occurrence<DndEvent>, before: DndState): String? = when (occurrence) {
        is Occurrence.Told -> told(occurrence.event, before)
        is Occurrence.Own -> OwnLines(rulebook, names, before).of(occurrence.event)
    }

    private fun told(event: NarrativeEvent, before: DndState): String? = when (event) {
        is NarrativeEvent.EncounterStarted -> "A fight breaks out!"
        is NarrativeEvent.EncounterEnded -> when (event.outcome) {
            Encounter.Outcome.Flee -> "You get away."
            Encounter.Outcome.Defeat -> "The fight is lost."
            Encounter.Outcome.Victory -> "The fight is over."
        }
        is NarrativeEvent.ActorDowned -> "${names.of(event.actor, before)} is down!"
        is NarrativeEvent.ActorDefeated -> "${names.of(event.actor, before)} is defeated."
        NarrativeEvent.PartyDefeated -> "The fight is lost."
        is NarrativeEvent.LevelGained -> levelGained(event.actor, before)
        NarrativeEvent.GmOpportunity -> null
    }

    /** Told once the level is taken: the level the character has reached and the Hit Points it has now. */
    private fun levelGained(id: ActorId, before: DndState): String {
        val actor = before.actors[id]
        val level = actor?.build?.levels?.size?.let { "level $it" } ?: "a new level"
        return "${names.of(id, before)} reaches $level, with ${actor?.hp ?: 0} HP."
    }

    /** Whom [occurrence] is about, and whom it was done against: none when it names no creature. */
    private fun about(occurrence: Occurrence<DndEvent>): About? = when (occurrence) {
        is Occurrence.Told -> when (val event = occurrence.event) {
            is NarrativeEvent.ActorDowned -> About(event.actor)
            is NarrativeEvent.ActorDefeated -> About(event.actor)
            is NarrativeEvent.LevelGained -> About(event.actor)
            is NarrativeEvent.EncounterStarted, is NarrativeEvent.EncounterEnded, NarrativeEvent.PartyDefeated,
            NarrativeEvent.GmOpportunity,
            -> null
        }
        is Occurrence.Own -> when (val event = occurrence.event) {
            is DndEvent.ToActor -> About(event.actor)
            is DndEvent.RollReported -> About(event.actor, event.against.target)
            is DndEvent.ConcentrationEnded -> About(event.actor)
            is DndEvent.Moved -> About(event.actor)
            is DndEvent.ItemPickedUp -> About(event.actor)
            is DndEvent.AttackLost -> About(event.attacker, event.target)
            is DndEvent.SearchedBlind -> About(event.searcher)
            is DndEvent.Warded -> About(event.target)
            is DndEvent.Approved -> About(event.companion)
            is DndEvent.DieRolled -> About(event.actor)
            is DndEvent.ObjectDamaged -> About(event.by)
            is DndEvent.LeftFight -> About(event.actor)
            is DndEvent.RestFinished, is DndEvent.TimePassed, is DndEvent.SurpriseSet, is DndEvent.GoldSpent, is DndEvent.XpAwarded,
            is DndEvent.CombatStarted, is DndEvent.SquaresSeen, is DndEvent.DamageShareLowered,
            is DndEvent.WeaponThrown, DndEvent.CombatEnded, is DndEvent.Retreated, DndEvent.TurnAdvanced, is DndEvent.InitiativeSwapped,
            is DndEvent.EnvironmentEntered, is DndEvent.MonstersArrived, is DndEvent.ObjectDestroyed, is DndEvent.DoorChanged,
            -> null
        }
    }

    /** The creature an event is about, and the one it was done [against], if any. */
    private data class About(val actor: ActorId, val against: ActorId? = null)
}

/** The creature a roll was made against: an attack's target, none for a check or a save. */
internal val DndEvent.RollReported.Against.target: ActorId?
    get() = when (this) {
        is DndEvent.RollReported.Against.Attack -> target
        is DndEvent.RollReported.Against.Check, is DndEvent.RollReported.Against.Save, is DndEvent.RollReported.Against.Object -> null
    }
