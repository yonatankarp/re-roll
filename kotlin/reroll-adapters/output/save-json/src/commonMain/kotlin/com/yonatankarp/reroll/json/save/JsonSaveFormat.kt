package com.yonatankarp.reroll.json.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.output.PluginStamp
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.log.Save
import com.yonatankarp.reroll.save.run.StoredSaves
import com.yonatankarp.reroll.save.system.SystemRecords
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Saves of runs under one rule system written as JSON and read back: the save as its records store it, the system's
 * own things through its [system] seam, written as a JSON object after the version of the format it is in. Text that
 * is not JSON, JSON that is not an object, and a version this format does not read each leave the text unreadable;
 * past them, so does whatever leaves its record unreadable, for the first found.
 */
class JsonSaveFormat<S : SystemState, F : SystemFrame, R : Resume<F>, E : SystemEffect, V : SystemEvent>(
    system: SystemRecords<S, F, R, E, V>,
) : SaveFormat<S, F, R, E, V> {
    private val saves = StoredSaves(system)

    override fun write(save: Save<S, F, R, E, V>, plugins: List<PluginStamp>): SavedText =
        SavedText(JsonObject(mapOf(FORMAT_VERSION to JsonPrimitive(VERSION)) + JsonValues.write(saves.write(save, plugins))).toString())

    override fun read(text: SavedText): SaveFormat.Read<S, F, R, E, V> {
        val json = try {
            Json.parseToJsonElement(text.text)
        } catch (garbled: SerializationException) {
            return SaveFormat.Read.Unreadable(SaveFlaw.Garbled)
        }
        if (!json.writtenAsJson()) return SaveFormat.Read.Unreadable(SaveFlaw.Garbled)
        val save = when (json) {
            is JsonObject -> json
            is JsonArray, is JsonPrimitive -> return SaveFormat.Read.Unreadable(SaveFlaw.Malformed(TOP))
        }
        val version = save[FORMAT_VERSION].asWritten()
            ?: return SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$TOP.$FORMAT_VERSION"))
        if (version.toDouble() > VERSION) return SaveFormat.Read.Unreadable(SaveFlaw.NewerFormat(version))
        if (version.toDouble() < VERSION) return SaveFormat.Read.Unreadable(SaveFlaw.UnknownFormat(version))
        return saves.read(JsonValues.read(save))
    }

    private companion object {
        /** The version of the format this writes, and the only one it reads. */
        const val VERSION = 1

        const val FORMAT_VERSION = "formatVersion"

        /** The place a save's top is told at, as its records tell the places under it. */
        const val TOP = "save"

        /** A whole number of any size, as the save writes it, or none for anything else. */
        fun JsonElement?.asWritten(): String? = when (this) {
            is JsonPrimitive -> takeUnless { it.isString }?.content?.takeIf { it.toDoubleOrNull()?.isWhole() == true }
            is JsonArray, is JsonObject, null -> null
        }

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
