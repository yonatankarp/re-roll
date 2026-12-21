package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

/**
 * The command [json] writes, as a black-box case and `play --script` write one: a number or a text naming a choice on
 * screen, or an object of one key, `start`, `choose`, `act`, `save`, `saves`, `load`, `delete` or `restart`. A restart
 * written with a null seed starts from the seed [randomSeed] gives. Anything else is refused with an
 * [IllegalArgumentException] saying what is wrong with it.
 */
fun commandOf(json: JsonElement, randomSeed: () -> String = { throw IllegalArgumentException("A restart needs a seed") }): Command =
    when (json) {
        is JsonPrimitive -> Command.Choose(json.pick())
        is JsonObject -> {
            require(json.size == 1) { "A command is an object of one key, not $json" }
            val (key, value) = json.entries.single()
            when (key) {
                "start" -> value.start()
                "choose" -> Command.Choose(value.pick())
                "act" -> Command.Act(value.texts("act"))
                "save" -> Command.Save(value.name("save"))
                "saves" -> Command.ListSaves.also { require(value == JsonPrimitive(true)) { "saves is written true, not $value" } }
                "load" -> Command.Load(value.name("load"))
                "delete" -> Command.Delete(value.name("delete"))
                "restart" -> Command.Restart(if (value is JsonNull) randomSeed() else value.text("restart"))
                else -> throw IllegalArgumentException("No command is named $key")
            }
        }
        is JsonArray -> throw IllegalArgumentException("A command is a choice or an object, not a list: $json")
    }

/** A choice on screen named by its place, a number, or by a text, its id or label. */
private fun JsonElement.pick(): Pick = when {
    this !is JsonPrimitive || this is JsonNull -> throw IllegalArgumentException("A choice is a number or a text, not $this")
    isString -> Pick.Text(content)
    else -> Pick.Place(doubleOrNull ?: throw IllegalArgumentException("A choice is a number or a text, not $this"))
}

private fun JsonElement.start(): Command.Start {
    require(this is JsonObject) { "start is an object, not $this" }
    val settings = this["settings"]
    return Command.Start(
        PluginId.of(getValue("adventure", "start").text("start's adventure")), getValue("seed", "start").text("start's seed"),
        when (settings) {
            null, JsonNull -> emptyMap()
            is JsonObject -> settings.mapValues { (setting, option) -> option.text("the setting $setting") }
            else -> throw IllegalArgumentException("start's settings are an object, not $settings")
        },
    )
}

private fun JsonObject.getValue(key: String, of: String): JsonElement = this[key] ?: throw IllegalArgumentException("$of has no $key")

private fun JsonElement.texts(of: String): List<String> {
    require(this is JsonArray && isNotEmpty()) { "$of is a list of at least one option id, not $this" }
    return map { it.text("each of $of's ids") }
}

private fun JsonElement.name(of: String): String = text(of).also { require(it.isNotEmpty()) { "$of names a save, not an empty text" } }

private fun JsonElement.text(of: String): String {
    require(this is JsonPrimitive && isString) { "$of is a text, not $this" }
    return content
}
