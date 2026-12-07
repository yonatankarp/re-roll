package com.yonatankarp.reroll.fixtures.d6.json

import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.Cost
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.json.save.Fields
import com.yonatankarp.reroll.json.save.Kinded
import com.yonatankarp.reroll.json.save.SystemJson
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * d6 written to JSON and read back: the luck each actor has, a round against the foes still standing and the cost
 * paid to win through one, the cost decision's resume, the luck an effect gains, and luck changing.
 */
object D6Json : SystemJson<D6State, D6Frame, ChooseCost, GainLuck, LuckChanged> {
    override val system: PluginId = D6System.definition.id

    override fun writeState(state: D6State): JsonObject =
        JsonObject(mapOf("luck" to JsonObject(state.luck.entries.associate { (actor, luck) -> actor.value to JsonPrimitive(luck) })))

    override fun readState(fields: Fields): D6State = D6State(fields.longWholes("luck", ::ActorId))

    override fun writeFrame(frame: D6Frame): Kinded = when (frame) {
        is D6Frame.Round -> Kinded("round", fight(frame.encounter, frame.remaining))
        is D6Frame.PayCost ->
            Kinded("payCost", fight(frame.encounter, frame.remaining) + ("cost" to JsonPrimitive(frame.cost.option.value)))
    }

    override fun readFrame(name: String, fields: Fields): D6Frame? = when (name) {
        "round" -> D6Frame.Round(fields.value("encounter", Encounter::Id), fields.values("remaining", ContentId::parse))
        "payCost" -> D6Frame.PayCost(
            fields.value("encounter", Encounter::Id),
            fields.values("remaining", ContentId::parse),
            fields.value("cost") { text -> Cost.entries.find { it.option.value == text } },
        )
        else -> null
    }

    override fun writeResume(resume: ChooseCost): Kinded = Kinded("chooseCost", fight(resume.encounter, resume.remaining))

    override fun readResume(name: String, fields: Fields): ChooseCost? = when (name) {
        "chooseCost" -> ChooseCost(fields.value("encounter", Encounter::Id), fields.values("remaining", ContentId::parse))
        else -> null
    }

    override fun writeEffect(effect: GainLuck): Kinded = Kinded("gainLuck", mapOf("amount" to JsonPrimitive(effect.amount)))

    override fun readEffect(name: String, fields: Fields): GainLuck? = when (name) {
        "gainLuck" -> GainLuck(fields.whole("amount"))
        else -> null
    }

    override fun writeEvent(event: LuckChanged): Kinded =
        Kinded("luckChanged", mapOf("actor" to JsonPrimitive(event.actor.value), "by" to JsonPrimitive(event.by)))

    override fun readEvent(name: String, fields: Fields): LuckChanged? = when (name) {
        "luckChanged" -> LuckChanged(fields.value("actor", ::ActorId), fields.whole("by"))
        else -> null
    }

    // The encounter a fight is of and the foes still standing in it, the next one first.
    private fun fight(encounter: Encounter.Id, remaining: List<ContentId>) = mapOf(
        "encounter" to JsonPrimitive(encounter.value),
        "remaining" to JsonArray(remaining.map { JsonPrimitive(it.toString()) }),
    )
}
