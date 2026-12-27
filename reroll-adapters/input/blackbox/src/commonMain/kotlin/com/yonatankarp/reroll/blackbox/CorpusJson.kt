package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

/** The contract the corpus and its cases are written under, the only one read or recorded. */
const val CONTRACT: String = "blackbox/1"

/**
 * The cases the corpus [text] lists, in its order. A corpus written under another contract, a case answered both by
 * commands and by the bot or by neither, or a field missing or of another kind is refused with an
 * [IllegalArgumentException] saying what is wrong.
 */
fun corpusOf(text: String): List<ListedCase> {
    val corpus = parsed(text)
    val contract = corpus.text("contract", "The corpus")
    require(contract == CONTRACT) { "The corpus is written under $contract, not $CONTRACT" }
    val cases = corpus["cases"]
    require(cases is JsonArray) { "The corpus lists its cases, not $cases" }
    return cases.map { case ->
        require(case is JsonObject) { "A case is an object, not $case" }
        val name = case.text("name", "A case")
        val commands = case["commands"]
        val bot = case["bot"]
        ListedCase(
            case.text("pack", name), PluginId.of(case.text("adventure", name)), name, case.text("milestone", name),
            case.text("purpose", name), case.text("seed", name), case["settings"]?.settings(name),
            when {
                commands is JsonArray && bot == null -> ListedCase.Answered.Written(commands)
                bot is JsonObject && commands == null -> ListedCase.Answered.ByTheBot(
                    requireNotNull((bot["smart"] as? JsonPrimitive)?.booleanOrNull) { "$name's bot is smart or not, not $bot" },
                )
                else -> throw IllegalArgumentException("$name is answered by its commands or by the bot, not by ${listOfNotNull(commands, bot)}")
            },
        )
    }
}

/** The commit a recorded case's [text] says it was recorded at; none where it says none. */
fun stampOf(text: String): String? = (parsed(text)["recordedAt"] as? JsonPrimitive)?.takeIf { it.isString }?.content

private fun parsed(text: String): JsonObject {
    val parsed = runCatching { Json.parseToJsonElement(text) }.getOrNull()
    require(parsed is JsonObject) { "Not a JSON object" }
    return parsed
}

private fun JsonObject.text(key: String, of: String): String {
    val value = this[key]
    require(value is JsonPrimitive && value.isString) { "$of has no text $key" }
    return value.content
}

private fun JsonElement.settings(of: String): Map<String, String> {
    require(this is JsonObject) { "$of's settings are an object, not $this" }
    return mapValues { (setting, option) ->
        require(option is JsonPrimitive && option.isString) { "$of's setting $setting is a text, not $option" }
        option.content
    }
}
