package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.json.save.JsonSaveFormat
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/** Saves of D&D runs over [THE_CONTENT], written as JSON. */
val dndJsonSaves = JsonSaveFormat(DndRecords(THE_CONTENT))

/**
 * A save holding one of every D&D kind: the state's, and every frame, question, story effect and event, then a run
 * started again at every difficulty.
 */
val EVERY_KIND: DndSave =
    aSaveHolding(EVERY_STATE, EVERY_FRAME, EVERY_RESUME, EVERY_EFFECT_OF_A_STORY, EVERY_EVENT, EVERY_START_OF_EVERY_NAME)

/** The golden save: [EVERY_KIND] as its JSON is committed. */
val EVERY_KIND_AS_JSON: String = theResource("/every-dnd-kind.json")

/**
 * A save of every kind as the first golden save held it, before events kept what was rolled, damage's type, a
 * Reaction's spell and the pregen chosen, a creature its pregen, and an aimed area's squares whom they caught.
 */
val EVERY_KIND_AS_FIRST_SAVED: DndSave = aSaveHolding(
    EVERY_STATE_AS_FIRST_SAVED, EVERY_FRAME_AS_FIRST_SAVED, EVERY_RESUME_AS_FIRST_SAVED, EVERY_EFFECT_AS_FIRST_SAVED, EVERY_EVENT_AS_FIRST_SAVED,
)

/** The first golden save, kept as it was committed. */
val THE_FIRST_GOLDEN_JSON: String = theResource("/every-dnd-kind-as-first-saved.json")

private fun theResource(path: String): String =
    requireNotNull(object {}.javaClass.getResource(path)) { "No golden save at $path" }.readText()

/**
 * The JSON of a save of D&D whose run starts with nothing in its state and whose log then holds each of [happened],
 * as JSON, after the start: the first is at `save.log.0.events.1`.
 */
fun aSaveTextWith(vararg happened: String): SavedText {
    val save = Json.parseToJsonElement(dndJsonSaves.write(aSaveHolding()).text).jsonObject
    val entry = save.getValue("log").jsonArray.single().jsonObject
    val events = JsonArray(entry.getValue("events").jsonArray + happened.map(Json::parseToJsonElement))
    val log = JsonArray(listOf(JsonObject(entry + ("events" to events))))
    return SavedText(JsonObject(save + ("log" to log)).toString())
}

/** The JSON of a step of the rules pushed, [frame] its JSON. */
fun pushed(frame: String) = """{"kind":"framePushed","frame":$frame}"""

/** The JSON of a decision waiting on the player, [resume] the JSON of what it asks about. */
fun waitingOn(resume: String) = pushed(
    """{"kind":"waiting","decision":{"id":"asked","actor":"player","prompt":"What now?",""" +
        """"options":[{"id":"on","label":"On"}],"resume":$resume}}""",
)

/** The JSON of the story making the rules do [effect], its JSON. */
fun applying(effect: String) = pushed("""{"kind":"applyEffects","effects":[$effect]}""")

/** The JSON [save]'s log holds after its start, of the one thing it holds there. */
fun theJsonOfTheOneIn(save: DndSave): String =
    Json.parseToJsonElement(dndJsonSaves.write(save).text).jsonObject.getValue("log").jsonArray.single().jsonObject
        .getValue("events").jsonArray[1].toString()
