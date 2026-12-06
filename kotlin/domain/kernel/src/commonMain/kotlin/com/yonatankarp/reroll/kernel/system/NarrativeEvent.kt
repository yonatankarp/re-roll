package com.yonatankarp.reroll.kernel.system

/** The events every system shares, which the story reacts to without knowing the rules behind them. */
sealed interface NarrativeEvent : SystemEvent {
    data class ActorDefeated(val actor: ActorId) : NarrativeEvent

    data class EncounterStarted(val encounter: Encounter.Id) : NarrativeEvent

    /** The party won it. */
    data class EncounterEnded(val encounter: Encounter.Id) : NarrativeEvent

    data object GmOpportunity : NarrativeEvent
}
