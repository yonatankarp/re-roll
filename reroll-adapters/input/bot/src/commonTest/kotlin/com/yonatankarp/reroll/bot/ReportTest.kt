package com.yonatankarp.reroll.bot

import com.yonatankarp.reroll.bot.Outcome.Ended.Replay
import com.yonatankarp.reroll.bot.fixtures.inputs
import com.yonatankarp.reroll.bot.fixtures.scene
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

// A village's runs, each from its own seed: where each stopped, and what it entered on the way.
class ReportTest {
    private val village = listOf("gate", "square", "inn", "well", "chapel", "crypt").map(::scene)
    private val gate = scene("gate")
    private val inn = scene("inn")
    private val crypt = scene("crypt")

    private fun aRun(seed: Int, outcome: Outcome) = BotRun(Seed("bot-$seed"), inputs(), outcome)

    private fun ended(reason: EndReason, at: Scene.Id, replay: Replay = Replay.Same) =
        Outcome.Ended(reason, at, setOf(gate, at), replay)

    private val toTheInn = aRun(0, ended(EndReason.Ending, inn))
    private val deadInTheCrypt = aRun(1, Outcome.DeadEnd(crypt, setOf(gate, crypt)))
    private val divergedAtTheInn = aRun(2, ended(EndReason.Defeat, inn, Replay.Diverged))
    private val broke = aRun(3, Outcome.Broke("No such foe"))
    private val tooLongBeforeAnyScene = aRun(4, Outcome.TooLong(null, emptySet()))
    private val defeatedInTheCrypt = aRun(5, ended(EndReason.Defeat, crypt, Replay.Refused("Unknown option \"1z\"")))
    private val runs = listOf(toTheInn, deadInTheCrypt, divergedAtTheInn, broke, tooLongBeforeAnyScene, defeatedInTheCrypt)

    @Test
    fun `the runs that failed are reported in the order they were played`() {
        // Given
        val orders = listOf(runs, runs.reversed(), runs.drop(2))
        val expected = listOf(
            listOf(deadInTheCrypt, divergedAtTheInn, broke, tooLongBeforeAnyScene, defeatedInTheCrypt),
            listOf(defeatedInTheCrypt, tooLongBeforeAnyScene, broke, divergedAtTheInn, deadInTheCrypt),
            listOf(divergedAtTheInn, broke, tooLongBeforeAnyScene, defeatedInTheCrypt),
        )

        // When
        val actual = orders.map { Report(it, village).failures }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each scene a run stopped in is counted in the order a run first stopped there`() {
        // Given
        val orders = listOf(runs, runs.reversed(), runs.drop(1))
        val expected = listOf(
            listOf(inn to 2, crypt to 2, null to 1),
            listOf(crypt to 2, null to 1, inn to 2),
            listOf(crypt to 2, inn to 1, null to 1),
        )

        // When
        val actual = orders.map { Report(it, village).endings.toList() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every defeat is counted whether or not it played the same again`() {
        // Given
        val orders = listOf(runs, runs.drop(3), listOf(toTheInn, deadInTheCrypt, broke))
        val expected = listOf(2, 1, 0)

        // When
        val actual = orders.map { Report(it, village).defeats }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the scenes no run entered are listed in the order the adventure lists them`() {
        // Given
        val square = aRun(6, Outcome.TooLong(scene("square"), setOf(gate, scene("square"))))
        val scenes = listOf(village, village.reversed(), village - scene("well"))
        val expected = listOf(
            listOf("well", "chapel").map(::scene),
            listOf("chapel", "well").map(::scene),
            listOf(scene("chapel")),
        )

        // When
        val actual = scenes.map { Report(runs + square, it).unvisited }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene is unvisited until some run enters it`() {
        // Given
        val orders = listOf(listOf(toTheInn), listOf(deadInTheCrypt), listOf(broke), emptyList())
        val expected = listOf(
            listOf("square", "well", "chapel", "crypt").map(::scene),
            listOf("square", "inn", "well", "chapel").map(::scene),
            village,
            village,
        )

        // When
        val actual = orders.map { Report(it, village).unvisited }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each scene a defeat fell in is counted in the order a run was first defeated there and an ending is not`() {
        // Given
        val defeatedAtTheInn = aRun(6, ended(EndReason.Defeat, inn))
        val defeatedBeforeAnyScene = aRun(7, Outcome.Ended(EndReason.Defeat, null, emptySet(), Replay.Same))
        val orders = listOf(
            runs + defeatedAtTheInn,
            runs.reversed(),
            runs.drop(3) + defeatedBeforeAnyScene,
            listOf(toTheInn, deadInTheCrypt, broke),
        )
        val expected = listOf(
            listOf(inn to 2, crypt to 1),
            listOf(crypt to 1, inn to 1),
            listOf(crypt to 1, null to 1),
            emptyList(),
        )

        // When
        val actual = orders.map { Report(it, village).defeatsByScene.toList() }

        // Then
        assertEquals(expected, actual)
    }
}
