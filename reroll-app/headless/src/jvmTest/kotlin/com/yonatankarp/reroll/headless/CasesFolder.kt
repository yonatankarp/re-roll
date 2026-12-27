package com.yonatankarp.reroll.headless

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.readText
import kotlin.io.path.writeText

/** The committed recording of the case [path] among the cases, as kept. */
internal fun keptRecording(path: String): String = repository.resolve("$BLACKBOX_CASES/cases/$path").readText()

/**
 * A folder of cases of its own: a corpus listing only the committed corpus's d6 goblin ambush cases [names], in its
 * order, each with its committed recording beside it.
 */
internal fun aCasesFolder(vararg names: String): Path {
    val folder = Files.createTempDirectory("cases-")
    val corpus = Json.parseToJsonElement(repository.resolve("$BLACKBOX_CASES/corpus.json").readText()).jsonObject
    val listed = corpus.getValue("cases").jsonArray.filter { case ->
        case.jsonObject.let { it.text("pack") == "d6" && it.text("adventure") == "goblin-ambush" && it.text("name") in names }
    }
    folder.resolve("corpus.json").writeText(JsonObject(mapOf("contract" to JsonPrimitive("blackbox/1"), "cases" to JsonArray(listed))).toString())
    for (name in names) folder.resolve("cases/${goblinAmbush(name)}").also { it.parent.createDirectories() }.writeText(keptRecording(goblinAmbush(name)))
    return folder
}

/** The path among the cases of the d6 goblin ambush's case [name]. */
internal fun goblinAmbush(name: String): String = "d6/goblin-ambush/$name.json"

/** The case file at [path] in this folder of cases. */
internal fun Path.case(path: String): Path = resolve("cases/$path")

private fun JsonObject.text(key: String): String = getValue(key).jsonPrimitive.content
