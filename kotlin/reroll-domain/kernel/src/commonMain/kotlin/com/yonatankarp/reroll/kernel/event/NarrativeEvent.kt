package com.yonatankarp.reroll.kernel.event

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter

/** The events every system shares, which the story reacts to without knowing the rules behind them. */
sealed interface NarrativeEvent {
    data class ActorDefeated(val actor: ActorId) : NarrativeEvent

    /** A party member dropped to 0 Hit Points: out of the fight, though not dead. */
    data class ActorDowned(val actor: ActorId) : NarrativeEvent

    data class EncounterStarted(val encounter: Encounter.Id) : NarrativeEvent

    data class EncounterEnded(val encounter: Encounter.Id, val outcome: Encounter.Outcome) : NarrativeEvent

    data object GmOpportunity : NarrativeEvent

    /** A party member went up a level. */
    data class LevelGained(val actor: ActorId) : NarrativeEvent

    /**
     * The whole party is down: the run's defeat. Folding it changes nothing; the run ends the adventure in defeat
     * once the piece of work that told it has recorded the rest of what it gave.
     */
    data object PartyDefeated : NarrativeEvent
}
