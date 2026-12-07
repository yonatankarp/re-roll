package com.yonatankarp.reroll.json.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.log.LogEntry
import com.yonatankarp.reroll.run.log.Save
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.turn.Input
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Saves of runs under one rule system written as JSON and read back, the system's own things through its [system]
 * seam. A save says which version of the format it is in, whose run it is and its log: each input with everything it
 * brought about. Text that is not JSON, a version this format does not read, another system's save, a kind nothing
 * here knows, and a field missing or of another shape each leave the text unreadable, for the first found.
 */
class JsonSaveFormat<S : SystemState, F : SystemFrame, R : Resume<F>, E : SystemEffect, V : SystemEvent>(
    private val system: SystemJson<S, F, R, E, V>,
) : SaveFormat<S, F, R, E, V> {
    private val run = RunJson(system)

    override fun write(save: Save<S, F, R, E, V>): SavedText = SavedText(
        buildJsonObject {
            put("formatVersion", VERSION)
            put("system", save.header.system.toString())
            put("adventure", save.header.adventure.toString())
            put("seed", save.header.seed.toString())
            put("log", buildJsonArray { save.log.forEach { add(write(it)) } })
        }.toString(),
    )

    override fun read(text: SavedText): SaveFormat.Read<S, F, R, E, V> {
        val json = try {
            Json.parseToJsonElement(text.text)
        } catch (garbled: SerializationException) {
            return SaveFormat.Read.Unreadable(SaveFlaw.Garbled)
        }
        if (!json.writtenAsJson()) return SaveFormat.Read.Unreadable(SaveFlaw.Garbled)
        return try {
            SaveFormat.Read.Saved(Fields.top(json, ::readSave))
        } catch (flawed: Flawed) {
            SaveFormat.Read.Unreadable(flawed.flaw)
        }
    }

    private fun readSave(fields: Fields): Save<S, F, R, E, V> {
        val version = fields.wholeAsWritten("formatVersion")
        if (version.toDouble() > VERSION) throw Flawed(SaveFlaw.NewerFormat(version))
        if (version.toDouble() < VERSION) throw Flawed(SaveFlaw.UnknownFormat(version))
        val saved = fields.text("system")
        if (saved != system.system.toString()) throw Flawed(SaveFlaw.AnotherSystem(saved, system.system))
        val header = Save.Header(system.system, fields.value("adventure", PluginId::parse), fields.value("seed", Seed::parse))
        return Save(header, fields.objects("log", ::readEntry))
    }

    private fun write(entry: LogEntry<S, F, R, E, V>): JsonObject = buildJsonObject {
        put("input", write(entry.input))
        put("events", buildJsonArray { entry.events.forEach { add(run.write(it)) } })
    }

    private fun readEntry(fields: Fields) =
        LogEntry(fields.fields("input", ::readInput), fields.objects("events", run::readHappened))

    private fun write(input: Input): JsonObject = when (input) {
        is Input.Start -> kind("start") {
            val settings = input.settings.entries.associate { (setting, option) -> setting.value to JsonPrimitive(option.value) }
            put("settings", JsonObject(settings))
        }
        is Input.Answer -> kind("answer") {
            put("decision", input.decision)
            put("option", input.option.value)
        }
    }

    private fun readInput(fields: Fields): Input = fields.ofKind { kind ->
        when (kind) {
            "start" -> Input.Start(fields.texts("settings", SystemSetting::Id, Option::Id))
            "answer" -> Input.Answer(fields.text("decision"), fields.value("option", Option::Id))
            else -> null
        }
    }

    private companion object {
        /** The version of the format this writes, and the only one it reads. */
        const val VERSION = 1

        /** A number as JSON writes one: no sign but a minus, no leading zero, digits on both sides of a point. */
        val NUMBER = Regex("""-?(0|[1-9][0-9]*)(\.[0-9]+)?([eE][+-]?[0-9]+)?""")

        /**
         * Whether every bare word in this is one JSON has: a number as JSON writes one, `true`, `false` or `null`. The
         * reader takes any bare word as written; a save holding another is not JSON. Walked without recursion, as
         * deep as the reader reads.
         */
        fun JsonElement.writtenAsJson(): Boolean {
            val next = ArrayDeque(listOf(this))
            while (next.isNotEmpty()) {
                when (val element = next.removeLast()) {
                    is JsonObject -> next.addAll(element.values)
                    is JsonArray -> next.addAll(element)
                    is JsonPrimitive -> if (!element.isString && element.content !in WORDS && !NUMBER.matches(element.content)) {
                        return false
                    }
                }
            }
            return true
        }

        val WORDS = setOf("true", "false", "null")
    }
}
