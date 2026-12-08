package com.yonatankarp.reroll.save.run

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.save.record.Fields
import com.yonatankarp.reroll.save.record.Stored

/** What a rule system told, as a save stores it. */
internal object ToldRecords {
    fun write(event: NarrativeEvent): Stored.Record = when (event) {
        is NarrativeEvent.ActorDefeated -> kind("actorDefeated", "actor" to Stored.Text(event.actor.value))
        is NarrativeEvent.ActorDowned -> kind("actorDowned", "actor" to Stored.Text(event.actor.value))
        is NarrativeEvent.EncounterStarted -> kind("encounterStarted", "encounter" to Stored.Text(event.encounter.toString()))
        is NarrativeEvent.EncounterEnded -> kind(
            "encounterEnded",
            "encounter" to Stored.Text(event.encounter.toString()),
            "outcome" to Stored.Text(event.outcome.word),
        )
        NarrativeEvent.GmOpportunity -> kind("gmOpportunity")
        is NarrativeEvent.LevelGained -> kind("levelGained", "actor" to Stored.Text(event.actor.value))
        NarrativeEvent.PartyDefeated -> kind("partyDefeated")
    }

    /** What was told of [kind], or none when the kind is not one. */
    fun read(kind: String, fields: Fields): NarrativeEvent? = when (kind) {
        "actorDefeated" -> NarrativeEvent.ActorDefeated(fields.value("actor", ::ActorId))
        "actorDowned" -> NarrativeEvent.ActorDowned(fields.value("actor", ::ActorId))
        "encounterStarted" -> NarrativeEvent.EncounterStarted(fields.value("encounter", Encounter::Id))
        "encounterEnded" -> NarrativeEvent.EncounterEnded(fields.value("encounter", Encounter::Id), fields.value("outcome", ::outcome))
        "gmOpportunity" -> NarrativeEvent.GmOpportunity
        "levelGained" -> NarrativeEvent.LevelGained(fields.value("actor", ::ActorId))
        "partyDefeated" -> NarrativeEvent.PartyDefeated
        else -> null
    }
}
