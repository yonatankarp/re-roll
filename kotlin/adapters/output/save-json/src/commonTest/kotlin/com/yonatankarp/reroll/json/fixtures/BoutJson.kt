package com.yonatankarp.reroll.json.fixtures

import com.yonatankarp.reroll.json.save.Fields
import com.yonatankarp.reroll.json.save.Kinded
import com.yonatankarp.reroll.json.save.SystemJson
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** The bout written to JSON as its own seam would: each class under one name, its fields as they read. */
internal object BoutJson : SystemJson<Corner, Exchange, Bell, Breathe, Winded> {
    override val system: PluginId = Bout.definition.id

    override fun writeState(state: Corner) = JsonObject(mapOf("breath" to JsonPrimitive(state.breath)))

    override fun readState(fields: Fields) = Corner(fields.whole("breath"))

    override fun writeFrame(frame: Exchange) = Kinded(
        "exchange",
        mapOf("encounter" to JsonPrimitive(frame.encounter.value), "move" to JsonPrimitive(frame.move.option.value)),
    )

    override fun readFrame(name: String, fields: Fields) = when (name) {
        "exchange" -> Exchange(
            fields.value("encounter", Encounter::Id),
            fields.value("move") { text -> Move.entries.find { it.option.value == text } },
        )
        else -> null
    }

    override fun writeResume(resume: Bell) = Kinded("bell", mapOf("encounter" to JsonPrimitive(resume.encounter.value)))

    override fun readResume(name: String, fields: Fields) = when (name) {
        "bell" -> Bell(fields.value("encounter", Encounter::Id))
        else -> null
    }

    override fun writeEffect(effect: Breathe) = Kinded("breathe", mapOf("by" to JsonPrimitive(effect.by)))

    override fun readEffect(name: String, fields: Fields) = when (name) {
        "breathe" -> Breathe(fields.whole("by"))
        else -> null
    }

    override fun writeEvent(event: Winded) = Kinded("winded", mapOf("by" to JsonPrimitive(event.by)))

    override fun readEvent(name: String, fields: Fields) = when (name) {
        "winded" -> Winded(fields.whole("by"))
        else -> null
    }
}
