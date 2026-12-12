// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.usecase.AnswerDecisionService
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import it.krzeminski.snakeyaml.engine.kmp.api.Load
import kotlin.io.path.readLines
import kotlin.test.Test
import kotlin.test.assertEquals

/** A run of the recording: the [adventure], the [seed], the [answers] after the start, and the [dice] it rolled. */
private class Recorded(val adventure: String, val seed: String, val answers: List<Pair<String, String>>, val dice: Any?)

/** Each run of `kotlin/testing/bot/dice.tsv`, its JSON read as the YAML it also is. */
private val recorded: List<Recorded> by lazy {
    repository.resolve("kotlin/testing/bot/dice.tsv").readLines().filterNot { it.startsWith("#") }.map { line ->
        val (adventure, seed, answers, dice) = line.split("\t")
        val answered = Load().loadOne(answers).items().map { it.items().let { (decision, option) -> decision.text() to option.text() } }
        Recorded(adventure, seed, answered, Load().loadOne(dice))
    }.also { require(it.isNotEmpty()) { "No run is recorded" } }
}

/** For the start and each answer in turn, the dice rolled as a save of this session writes them. */
private fun Session.diceRolled(): List<List<Any>> = Load().loadOne(saved().text).at("log").items().map { entry ->
    entry.at("events").items().filter { it.at("kind") == "diceRolled" }.map { event ->
        listOf(event.at("rolls").items().map { listOf(it.at("below"), it.at("value")) }, listOf("a", "b", "c", "d").map(event.at("dice")::at))
    }
}

// Every die a run of the d6 packs rolls, wired as the headless game wires them and seen in what the run would save, is
// the die the old engine rolled for the same seed and answers, and leaves the dice where it left them.
class DiceRolledOnD6Test {
    private val content = theD6Packs()

    private fun played(run: Recorded): Session {
        val start = when (val started = StartRunService(content, OneSeed(run.seed), autosave = null)(PluginId.of(run.adventure), emptyMap())) {
            is Started.Playing -> started.session
            is Started.Refused -> error("Refused: ${started.issues}")
        }
        return run.answers.fold(start) { session, (decision, option) ->
            check(session.pending?.id == decision) { "${run.seed} waits on ${session.pending?.id}, not $decision" }
            when (val answered = AnswerDecisionService(autosave = null)(session, Option.Id(option))) {
                is Answered.Next -> answered.session
                is Answered.Refused -> error("Refused: ${answered.reason.said}")
            }
        }
    }

    @Test
    fun `every die the bots runs of the d6 packs roll is the one the old engine rolled`() {
        // Given
        val expected = recorded.map { "${it.adventure} ${it.seed}" to it.dice }

        // When
        val actual = recorded.map { "${it.adventure} ${it.seed}" to played(it).diceRolled() }

        // Then
        assertEquals(expected, actual)
    }
}
