package com.yonatankarp.reroll.json.fixtures

import com.yonatankarp.reroll.application.port.input.play.SavedText

/** The start of a run as a save's JSON says it, with no settings chosen. */
internal const val START = """{"kind":"start","settings":{}}"""

/**
 * The text of a save of the bout, each field given as the JSON it holds, and one left out where it is given as none:
 * a save of the ring from the seed s whose log is empty and that records no plugins, unless a test says otherwise.
 */
internal fun aSaveText(
    formatVersion: String? = "1",
    system: String? = "\"bout\"",
    adventure: String? = "\"the-ring\"",
    seed: String? = "\"s\"",
    log: String? = "[]",
    plugins: String? = null,
): SavedText = SavedText(
    mapOf(
        "formatVersion" to formatVersion, "system" to system, "adventure" to adventure, "seed" to seed, "log" to log,
        "plugins" to plugins,
    )
        .mapNotNull { (key, json) -> json?.let { "\"$key\":$it" } }
        .joinToString(",", "{", "}"),
)

/** The text of a save of the bout whose log is the start, with [events], then each of [answers] with nothing. */
internal fun aSaveTextWith(events: List<String> = emptyList(), answers: List<String> = emptyList()): SavedText =
    aSaveText(log = (listOf(anEntry(START, events)) + answers.map { anEntry(it, emptyList()) }).joinToString(",", "[", "]"))

/** One entry of a log as a save's JSON says it: [input] and the [events] it brought about. */
internal fun anEntry(input: String, events: List<String>) = """{"input":$input,"events":${events.joinToString(",", "[", "]")}}"""

/**
 * The ring's run start as a save's JSON says it, nothing stacked and its story empty but for [story], each a field of
 * the story's and the JSON it holds, and one left out where it is given as none.
 */
internal fun aRunStartWith(vararg story: Pair<String, String?>): String {
    val empty = mapOf(
        "visits" to "{}", "flags" to "{}", "clocks" to "{}", "attitudes" to "{}", "resources" to "{}",
        "revealed" to "[]", "fired" to "[]",
    )
    val fields = (empty + story).mapNotNull { (key, json) -> json?.let { "\"$key\":$it" } }.joinToString(",", "{", "}")
    return """{"kind":"runStarted","state":{"dice":{"a":1,"b":2,"c":3,"d":4},"stack":[],"story":$fields,""" +
        """"system":{"breath":3}}}"""
}
