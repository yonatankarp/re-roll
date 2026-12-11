package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.story.state.EndReason
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * This screen as the black-box contract writes it: its core fields, then what the rule system draws around them under
 * `shown`, each field under its contract name, every closed set by its contract word, a value left out as null.
 */
fun Screen.json(): JsonObject = JsonObject(
    linkedMapOf(
        "scene" to scene.json(),
        "told" to JsonArray(told.map { it.json() }),
        "decision" to decision.json(),
        "actor" to actor?.value.json(),
        "prompt" to prompt.json(),
        "choices" to JsonArray(choices.map { JsonObject(linkedMapOf("id" to it.id.value.json(), "label" to it.label.json())) }),
        "ended" to ended?.word.json(),
        "shown" to JsonObject(
            linkedMapOf(
                "ending" to ending.json(),
                "log" to JsonArray(log.map { JsonObject(linkedMapOf("kind" to it.kind.word.json(), "text" to it.text.json())) }),
                "details" to JsonObject(details.entries.associate { (choice, detail) -> choice.value to detail.json() }),
                // The choices that end the adventure early, in the order they are numbered.
                "endsEarly" to JsonArray(choices.map { it.id }.filter { it in endsEarly }.map { it.value.json() }),
                "party" to JsonArray(
                    party.map { sheet ->
                        JsonObject(
                            linkedMapOf(
                                "id" to sheet.actor.value.json(),
                                "title" to sheet.title.json(),
                                "subtitle" to sheet.subtitle.json(),
                                "summary" to JsonArray(sheet.summary.map { JsonObject(linkedMapOf("label" to it.label.json(), "value" to it.value.json())) }),
                                "tags" to JsonArray(sheet.tags.map { it.json() }),
                            ),
                        )
                    },
                ),
                "playerDied" to JsonPrimitive(playerDied),
            ),
        ),
    ),
)

/** This save as a listing of the saves writes it. */
fun KeptSave.json(): JsonObject = JsonObject(
    linkedMapOf(
        "kind" to kind.word.json(),
        "name" to name.json(),
        "adventure" to adventure.value.json(),
        "steps" to JsonPrimitive(steps),
        "ended" to JsonPrimitive(ended),
    ),
)

private fun String?.json(): JsonElement = this?.let(::JsonPrimitive) ?: JsonNull

/** How the story ended, in the contract's word. */
internal val EndReason.word: String
    get() = when (this) {
        EndReason.Ending -> "ending"
        EndReason.DeadEnd -> "deadEnd"
        EndReason.Defeat -> "defeat"
    }

private val Line.Kind.word: String
    get() = when (this) {
        Line.Kind.Scene -> "scene"
        Line.Kind.Event -> "event"
    }

private val SaveCard.Kind.word: String
    get() = when (this) {
        SaveCard.Kind.Autosave -> "autosave"
        SaveCard.Kind.Manual -> "manual"
    }
