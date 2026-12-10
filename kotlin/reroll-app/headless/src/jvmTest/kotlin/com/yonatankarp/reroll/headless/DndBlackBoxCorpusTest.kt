package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.blackbox.Played
import com.yonatankarp.reroll.run.turn.Input
import kotlin.test.Test
import kotlin.test.assertEquals

// Milestone B: the recorded D&D black-box cases, played through the black box over the D&D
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

    // Each case shows the recorded log, small print, party and hero's death on every step before the one listed, and
    // another there, for what it waits on:
    // - Rests and sheet actions in a scene (S10): the old scene offers a short and a long rest, whose small print the
    //   recorded screen holds ("Spend Hit Dice to heal"). This is the first difference of every case.
    // - The party's names (an engine seam owed on #237): the companions are titled by their ids ("companion-1") where
    //   the recorded sheets name them ("Sera"), on the same step, in every case.
    // - A ready hero's name (S8, typed and suggested names): a ready hero accepted is played as "the Elf Rogue" where
    //   the recorded one is named ("Sylas Quickstep"), on the same step, in the cases that differ at step 2.
    // - Also found there, the D&D track's: a monk companion's Armor Class is 13 where the recorded one's is 15 (Unarmored
    //   Defense, owed since D9a), and a ready barbarian or bard is recommended a Dragonborn where the recorded one is a
    //   Goliath or a Tiefling.
    @Test
    fun `every dnd case shows its recorded log small print party and death up to the step it waits at`() {
        // Given
        val expected = mapOf(
            "goblin-ambush/smart-story-bot-0" to 1,
            "goblin-ambush/smart-normal-bot-0" to 1,
            "goblin-ambush/smart-hard-bot-0" to 1,
            "goblin-ambush/smart-normal-bot-1" to 2,
            "goblin-ambush/random-story-bot-1" to 2,
            "goblin-ambush/random-normal-bot-2" to 2,
            "goblin-ambush/random-hard-bot-45" to 2,
            "goblin-ambush/random-normal-bot-21" to 2,
            "goblin-ambush/answer-forms" to 1,
            "goblin-ambush/not-a-choice" to 4,
            "goblin-ambush/map-move" to 1,
            "goblin-ambush/save-load-in-combat" to 1,
            "goblin-ambush/rest-and-sheet" to 1,
            "haunted-house/smart-normal-bot-0" to 1,
            "haunted-house/random-story-bot-1" to 2,
            "haunted-house/random-hard-bot-2" to 2,
            "haunted-house/restart" to 1,
        )

        // When
        val actual = watchedCases.filter { it.case.listed.pack == "dnd" }.associate { watched ->
            "${watched.case.listed.adventure}/${watched.case.listed.name}" to watched.case.shown.indices.firstOrNull { step ->
                watched.case.shown[step].drawnAround() != watched.played[step].first.drawnAround()
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    /** What the rule system draws around the screen this shows, as the d6 cases compare it; none for no screen. */
    private fun Played.drawnAround(): List<Any>? = screenOrNull()?.let { listOf(it.log, it.details, it.party, it.playerDied) }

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
