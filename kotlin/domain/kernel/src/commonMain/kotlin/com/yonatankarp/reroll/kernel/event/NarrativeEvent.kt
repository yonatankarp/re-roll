package com.yonatankarp.reroll.kernel.event

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter

/** The events every system shares, which the story reacts to without knowing the rules behind them. */
sealed interface NarrativeEvent {
    data class ActorDefeated(val actor: ActorId) : NarrativeEvent

    data class EncounterStarted(val encounter: Encounter.Id) : NarrativeEvent

    data class EncounterEnded(val encounter: Encounter.Id, val outcome: Encounter.Outcome) : NarrativeEvent

    data object GmOpportunity : NarrativeEvent

    /**
     * The whole party is down: the run's defeat. The run keeps it as changing nothing; turning it into the
     * adventure's end is the run loop's job, still to come.
     */
    data object PartyDefeated : NarrativeEvent
}
