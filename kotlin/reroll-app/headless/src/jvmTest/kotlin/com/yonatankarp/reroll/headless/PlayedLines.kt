package com.yonatankarp.reroll.headless

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.readText

/** What the play command wrote, all of it, and the exit code it gave. */
internal data class Written(val text: String, val code: Int) {
    /** Each line written, read as JSON, as a script's output is. */
    val lines: List<JsonObject> get() = text.lines().filter { it.isNotBlank() }.map { Json.parseToJsonElement(it).jsonObject }
}

/**
 * The play command over the shipped D&D adventures alone, run with [args] and the folder of [saves], a fresh one unless
 * named, the player typing [typed] one line after another.
 */
internal fun playShipped(args: List<String>, typed: List<String>, saves: Path = Files.createTempDirectory("saves")): Written {
    val out = StringBuilder()
    val code = play(repository, "plugins", args + "--saves=$saves", typed.asSequence(), { out.append(it) }, { out.append("error: $it\n") })
    return Written(out.toString(), code)
}

/** The recorded D&D case [name] of [adventure], as its JSON is written. */
internal fun recordedDndCase(adventure: String, name: String): JsonObject =
    Json.parseToJsonElement(repository.resolve("kotlin/testing/blackbox/cases/dnd/$adventure/$name.json").readText()).jsonObject

/** Each step of this recorded case, as written. */
internal val JsonObject.steps: List<JsonObject> get() = getValue("steps").jsonArray.map { it.jsonObject }

/**
 * The screen a recorded step shows, but for the treasure card and the board's turn order, which the black box's screen
 * does not hold.
 */
internal val JsonObject.recordedScreen: JsonElement
    get() {
        val screen = getValue("screen").jsonObject
        return JsonObject(screen + ("shown" to JsonObject(screen.getValue("shown").jsonObject - "card" - "combat")))
    }

/** The screen a written line shows. */
internal val JsonObject.screen: JsonElement get() = getValue("screen")

/** The commands of a recorded case after its start, each as one line of JSON. */
internal val JsonObject.scriptLines: List<String> get() = steps.drop(1).map { it.getValue("command").toString() }

/** The commands of a recorded case after its start, as a script file holds them. */
internal val JsonObject.scriptFile: String get() = JsonArray(steps.drop(1).map { it.getValue("command") }).toString()

/** This screen as a command that plays nothing leaves it: no scene told and no line logged since. */
internal fun JsonElement.withNothingTold(): JsonElement {
    val screen = jsonObject
    return JsonObject(screen + ("told" to JsonArray(emptyList())) + ("shown" to JsonObject(screen.getValue("shown").jsonObject + ("log" to JsonArray(emptyList())))))
}
