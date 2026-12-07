package com.yonatankarp.reroll.fixtures.d6.yaml

import it.krzeminski.snakeyaml.engine.kmp.api.Load
import kotlin.io.path.readText

/**
 * A black-box case recorded from the d6 packs: the [adventure] and the [seed] a run of it starts from, and each step:
 * the command given, an answer as an option id, label or number, or a save or load by name, the screen it led to,
 * and the refusal it met, if any, in the [refusals]. The first step is the start, which answers nothing.
 */
internal class Recorded(
    val adventure: String,
    val seed: String,
    val steps: List<Pair<Any?, Screen>>,
    val refusals: List<String?>,
) {
    /** Each answer, as the id of the option it names on the screen before it. */
    val answers: List<String>
        get() = steps.zipWithNext { (_, before), (command, _) -> before.optionFor(command) }

    val screens: List<Screen> get() = steps.map { it.second }

    companion object {
        /** The case [name] of [adventure] as recorded; its JSON is read as the YAML it also is. */
        fun of(adventure: String, name: String): Recorded {
            val case = Load().loadOne(repository.resolve("kotlin/testing/blackbox/cases/d6/$adventure/$name.json").readText())
            val steps = case.at("steps").items()
            return Recorded(
                adventure,
                steps.first().at("command").at("start").at("seed").text(),
                steps.map { it.at("command") to it.at("screen").screen() },
                steps.map { it.at("refused").textOrNull() },
            )
        }
    }
}

// The option a command names on this screen: its number counted from 1, its id, or its label in any case.
internal fun Screen.optionFor(command: Any?): String = when (command) {
    is Int -> choices[command - 1].first
    is String -> choices.find { it.first == command }?.first
        ?: choices.single { it.second.equals(command, ignoreCase = true) }.first
    is Map<*, *> -> optionFor(command["choose"])
    else -> error("Not an answer by number, id or label: $command")
}

private fun Any?.screen() = Screen(
    at("scene").textOrNull(), at("told").items().map { it.text() }, at("decision").textOrNull(),
    at("actor").textOrNull(), at("prompt").textOrNull(),
    at("choices").items().map { it.at("id").text() to it.at("label").text() }, at("ended").textOrNull(),
)

private fun Any?.at(key: String): Any? = when (this) {
    is Map<*, *> -> this[key]
    else -> error("Not a map: $this")
}

private fun Any?.items(): List<Any?> = when (this) {
    is List<*> -> this
    else -> error("Not a list: $this")
}

private fun Any?.textOrNull(): String? = when (this) {
    null -> null
    else -> text()
}

private fun Any?.text(): String = when (this) {
    is String -> this
    else -> error("Not text: $this")
}
