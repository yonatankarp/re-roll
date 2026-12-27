package com.yonatankarp.reroll.blackbox

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Records black-box cases afresh from their starting inputs: each case's start, then its commands as the corpus writes
 * them, or the answers of the bot's run from its seed, each by its option's id, played through the [BlackBox] that
 * [boxFor] opens for the case's pack with no saves, and every screen written as the contract writes it. The bot's
 * answers come from [botAnswers]; each must answer the decision on screen when its turn comes, and be taken.
 */
class Recorder(
    private val boxFor: (pack: String) -> BlackBox,
    private val botAnswers: (case: ListedCase, smart: Boolean) -> BotAnswers,
) {
    /** The file of [case], stamped as recorded at [stamp]; or why it cannot be recorded. */
    fun record(case: ListedCase, stamp: String): Recorded {
        val answers = when (val answered = case.answered) {
            is ListedCase.Answered.Written -> null
            is ListedCase.Answered.ByTheBot -> when (val bot = botAnswers(case, answered.smart)) {
                is BotAnswers.Given -> bot.answers
                is BotAnswers.Unfinished -> return Recorded.Failed("${case.path}: ${bot.said}")
            }
        }
        val written = when (val answered = case.answered) {
            is ListedCase.Answered.Written -> answered.commands
            is ListedCase.Answered.ByTheBot -> answers.orEmpty().map { JsonPrimitive(it.option.value) }
        }
        val box = boxFor(case.pack)
        val start = startOf(case)
        val steps = mutableListOf<String>()
        var screen = when (val played = box.play(commandOf(start))) {
            is Played.Shown -> played.screen.also { steps += step(start, played) }
            is Played.Stopped -> return Recorded.Failed("${case.path}: its start stopped: ${played.said}")
        }
        for ((index, command) in written.withIndex()) {
            val awaited = answers?.get(index)?.decision
            if (awaited != null && screen.decision != awaited) {
                return Recorded.Failed("${case.path}: step ${index + 1} waits on ${screen.decision}, the bot answered $awaited")
            }
            screen = when (val played = box.play(commandOf(command))) {
                is Played.Shown -> {
                    if (awaited != null && played.refused != null) return Recorded.Failed("${case.path}: the bot's answer $command is not on screen")
                    steps += step(command, played)
                    played.screen
                }
                is Played.Stopped -> return Recorded.Failed("${case.path}: step ${index + 1}, $command, stopped: ${played.said}")
            }
        }
        return Recorded.Case(fileOf(case, stamp, steps), steps.size)
    }

    private fun startOf(case: ListedCase): JsonObject = JsonObject(
        mapOf(
            "start" to JsonObject(
                linkedMapOf<String, JsonElement>("adventure" to JsonPrimitive(case.adventure.value), "seed" to JsonPrimitive(case.seed)) +
                    listOfNotNull(case.settings?.let { settings -> "settings" to JsonObject(settings.mapValues { JsonPrimitive(it.value) }) }),
            ),
        ),
    )

    // The command as written, then the refusal met, a listing's saves and the screen, each only where there is one.
    private fun step(command: JsonElement, played: Played.Shown): String = JsonObject(
        linkedMapOf("command" to command) +
            listOfNotNull(
                played.refused?.let { "refused" to JsonPrimitive(it.code) },
                played.saves?.let { saves -> "saves" to JsonArray(saves.map { it.json() }) },
            ) +
            ("screen" to played.screen.json()),
    ).toString()

    // The case's head as an indented object, then its steps one a line, so a change shows as the step it changed.
    private fun fileOf(case: ListedCase, stamp: String, steps: List<String>): String {
        val head = listOf(
            "contract" to CONTRACT, "recordedAt" to stamp, "pack" to case.pack, "adventure" to case.adventure.value,
            "name" to case.name, "milestone" to case.milestone, "purpose" to case.purpose,
        ).joinToString(",\n") { (key, value) -> "  ${JsonPrimitive(key)}: ${JsonPrimitive(value)}" }
        return "{\n$head,\n  \"steps\": [\n    ${steps.joinToString(",\n    ")}\n  ]\n}\n"
    }
}

/** Why a command was refused, in the contract's code. */
private val Refusal.code: String
    get() = when (this) {
        Refusal.NotAChoice -> "notAChoice"
        Refusal.Ambiguous -> "ambiguous"
        Refusal.NoSuchSave -> "noSuchSave"
    }
