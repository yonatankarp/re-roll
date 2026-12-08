package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.run.turn.Input
import kotlin.test.Test
import kotlin.test.assertEquals

// Milestone B: the D&D black-box cases recorded from the old game, played through the black box over the D&D
// adventures as they ship. Which cases there are is the corpus's to say. A case answering by place counts in the
// order the player was shown, so each place picked must name the choice the recorded screen numbered there: in the
// order the black box numbers, in the order the view draws, and as the black box answered it.
class DndBlackBoxCorpusTest {
    @Test
    fun `the dnd cases kept are those the corpus lists`() {
        // Given
        val expected = corpus.filter { it.pack == "dnd" }.map { it.adventure to it.name }.sortedBy { it.toString() }

        // When
        val actual = keptCases("dnd").sortedBy { it.toString() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every dnd case is recorded under the runners contract as what the corpus lists it as`() {
        // Given
        val listed = corpus.filter { it.pack == "dnd" }
        val expected = listed.toList()

        // When
        val actual = listed.map { Case.of(it.pack, it.adventure, it.name).listed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every command of every dnd case shows a screen and none stops the case`() {
        // Given
        val steps = watchedCases.filter { it.case.listed.pack == "dnd" }.flatMap { watched ->
            watched.played.mapIndexed { step, (played, _) -> watched.named(step) to played }
        }
        val expected = steps.map { (named, _) -> named to true }

        // When
        val actual = steps.map { (named, played) -> named to (played.screenOrNull() != null) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every place a dnd case picks names the choice the recorded screen numbered there`() {
        // Given
        val picks = watchedCases.filter { it.case.listed.pack == "dnd" }.flatMap { watched ->
            watched.case.commands.withIndex().mapNotNull { (step, command) -> command.place()?.let { Picked(watched, step, it) } }
        }
        val expected = picks.map { it.recorded().let { recorded -> it.named to Triple(recorded, recorded, recorded) } }

        // When
        val actual = picks.map { it.named to Triple(it.numbered(), it.drawn(), it.answered()) }

        // Then
        assertEquals(expected, actual)
    }

    /** The choice a case picks by [place] at [step]. */
    private class Picked(val watched: WatchedCase, val step: Int, val place: Double) {
        val named: String get() = "${watched.case.listed.adventure}/${watched.case.listed.name} step $step"

        /** The id the recorded screen before showed at the place. */
        fun recorded(): String? = watched.case.steps[step - 1].second.screen.choices.map { it.id.value }.at(place)

        /** The id the black box numbers at the place: the decision's options, in the order offered. */
        fun numbered(): String? = watched.before(step)?.pending?.options.orEmpty().map { it.id.value }.at(place)

        /** The id the view draws at the place: its groups' choices, in the order drawn. */
        fun drawn(): String? = watched.before(step)?.choices.orEmpty().flatMap { it.choices }.map { it.option.value }.at(place)

        /** The id the black box answered with, the player's input the pick added; none for a pick refused. */
        fun answered(): String? {
            val before = watched.before(step)?.inputs.orEmpty()
            return when (val input = watched.played[step].second?.inputs.orEmpty().drop(before.size).firstOrNull()) {
                is Input.Answer -> input.option.value
                is Input.Start, null -> null
            }
        }
    }
}
