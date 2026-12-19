package com.yonatankarp.reroll.save.run

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.save.record.Fields
import com.yonatankarp.reroll.save.record.Stored

/** What a rule system told, as a save stores it. */
internal object ToldRecords {
    private val told = KindTable<NarrativeEvent>()
    private val actorDefeated = told.kind(
        "actorDefeated",
        { event: NarrativeEvent.ActorDefeated -> listOf("actor" to Stored.Text(event.actor.value)) },
    ) { fields -> NarrativeEvent.ActorDefeated(fields.value("actor", ::ActorId)) }
    private val actorDowned = told.kind(
        "actorDowned",
        { event: NarrativeEvent.ActorDowned -> listOf("actor" to Stored.Text(event.actor.value)) },
    ) { fields -> NarrativeEvent.ActorDowned(fields.value("actor", ::ActorId)) }
    private val encounterStarted = told.kind(
        "encounterStarted",
        { event: NarrativeEvent.EncounterStarted -> listOf("encounter" to Stored.Text(event.encounter.toString())) },
    ) { fields -> NarrativeEvent.EncounterStarted(fields.value("encounter", Encounter::Id)) }
    private val encounterEnded = told.kind(
        "encounterEnded",
        { event: NarrativeEvent.EncounterEnded ->
            listOf("encounter" to Stored.Text(event.encounter.toString()), "outcome" to Stored.Text(event.outcome.word))
        },
    ) { fields -> NarrativeEvent.EncounterEnded(fields.value("encounter", Encounter::Id), fields.value("outcome", ::outcome)) }
    private val gmOpportunity = told.kind("gmOpportunity") { NarrativeEvent.GmOpportunity }
    private val levelGained = told.kind(
        "levelGained",
        { event: NarrativeEvent.LevelGained -> listOf("actor" to Stored.Text(event.actor.value)) },
    ) { fields -> NarrativeEvent.LevelGained(fields.value("actor", ::ActorId)) }
    private val partyDefeated = told.kind("partyDefeated") { NarrativeEvent.PartyDefeated }

    fun write(event: NarrativeEvent): Stored.Record = when (event) {
        is NarrativeEvent.ActorDefeated -> actorDefeated.write(event)
        is NarrativeEvent.ActorDowned -> actorDowned.write(event)
        is NarrativeEvent.EncounterStarted -> encounterStarted.write(event)
        is NarrativeEvent.EncounterEnded -> encounterEnded.write(event)
        NarrativeEvent.GmOpportunity -> gmOpportunity.write(NarrativeEvent.GmOpportunity)
        is NarrativeEvent.LevelGained -> levelGained.write(event)
        NarrativeEvent.PartyDefeated -> partyDefeated.write(NarrativeEvent.PartyDefeated)
    }

    /** What was told of [kind], or none when the kind is not one. */
    fun read(kind: String, fields: Fields): NarrativeEvent? = told.read(kind, fields)
}
