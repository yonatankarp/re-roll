package com.yonatankarp.reroll.json.save

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.put

/** What a rule system told, as a save holds it. */
internal object ToldJson {
    fun write(event: NarrativeEvent): JsonObject = when (event) {
        is NarrativeEvent.ActorDefeated -> kind("actorDefeated") { put("actor", event.actor.value) }
        is NarrativeEvent.ActorDowned -> kind("actorDowned") { put("actor", event.actor.value) }
        is NarrativeEvent.EncounterStarted -> kind("encounterStarted") { put("encounter", event.encounter.toString()) }
        is NarrativeEvent.EncounterEnded -> kind("encounterEnded") {
            put("encounter", event.encounter.toString())
            put("outcome", event.outcome.word)
        }
        NarrativeEvent.GmOpportunity -> kind("gmOpportunity") {}
        is NarrativeEvent.LevelGained -> kind("levelGained") { put("actor", event.actor.value) }
        NarrativeEvent.PartyDefeated -> kind("partyDefeated") {}
    }

    /** What was told of [kind], or none when the kind is not one. */
    fun read(kind: String, fields: Fields): NarrativeEvent? = when (kind) {
        "actorDefeated" -> NarrativeEvent.ActorDefeated(fields.value("actor", ::ActorId))
        "actorDowned" -> NarrativeEvent.ActorDowned(fields.value("actor", ::ActorId))
        "encounterStarted" -> NarrativeEvent.EncounterStarted(fields.value("encounter", Encounter::Id))
        "encounterEnded" -> NarrativeEvent.EncounterEnded(
            fields.value("encounter", Encounter::Id),
            fields.value("outcome") { text -> Encounter.Outcome.entries.find { it.word == text } },
        )
        "gmOpportunity" -> NarrativeEvent.GmOpportunity
        "levelGained" -> NarrativeEvent.LevelGained(fields.value("actor", ::ActorId))
        "partyDefeated" -> NarrativeEvent.PartyDefeated
        else -> null
    }
}
