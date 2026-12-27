package com.yonatankarp.reroll.ui.creation

import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.BUILD
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.theNameAsked
import kotlin.test.Test
import kotlin.test.assertEquals

// What each number key does on a step of making a hero, as the goblin ambush recorded the steps: the seals the tiles
// carry, in the order they are drawn, and none past the twelfth key.
class KeyedTest {
    private val theWaysIn = RecordedView.of("creation-ways-in").creation
    private val theReadyHeroes = theWaysIn.doors[0]
    private val theQuestion = theWaysIn.doors[1]
    private val upClose = requireNotNull(theQuestion.question).answers[0]

    @Test
    fun `at the ways in each key looks through its way, or gives the one that answers at once`() {
        // Given
        val expected = listOf(Keyed.Looks(Making.Through(theReadyHeroes)), Keyed.Looks(Making.Through(theQuestion)), Keyed.Gives(BUILD))

        // When
        val actual = theWaysIn.keyed(Making.AllWaysIn)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `behind a way in that asks a question each key looks at an answer's heroes`() {
        // Given
        val expected = requireNotNull(theQuestion.question).answers.map { Keyed.Looks(Making.ByAnswer(theQuestion, it)) }

        // When
        val actual = theWaysIn.keyed(Making.Through(theQuestion))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `beside an answer's heroes the answers keep their keys and the heroes take the next`() {
        // Given
        val expected = requireNotNull(theQuestion.question).answers.map { Keyed.Looks(Making.ByAnswer(theQuestion, it)) } +
            upClose.choices.map { Keyed.Gives(it.option) }

        // When
        val actual = theWaysIn.keyed(Making.ByAnswer(theQuestion, upClose))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the way the scores are set takes no key, and a raise the hero has is held rather than given again`() {
        // Given
        val abilities = RecordedView.of("creation-abilities").creation
        val expected = abilities.groups[1].choices.map { if (it.selected) Keyed.Holds(it.option) else Keyed.Gives(it.option) }

        // When
        val actual = abilities.keyed(Making.AllWaysIn)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grid that would pass the twelfth key carries no seals, nor any grid after it`() {
        // Given
        val skills = RecordedView.of("creation-skills").creation
        val expected = skills.groups[0].choices.map { if (it.selected) Keyed.Holds(it.option) else Keyed.Gives(it.option) }

        // When
        val actual = skills.keyed(Making.AllWaysIn)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `twelve picks each carry a seal, a thirteenth leaves the grid with none`() {
        // Given
        val classes = RecordedView.of("creation-class").creation
        val oneSpecies = RecordedView.of("creation-species").creation.groups[0].choices.take(1)
        val thirteen = with(classes) {
            Creation(steps, heading, intro, groups[0].choices + oneSpecies, summary, doors, emptyList(), steppers, hero, review, next)
        }
        val expected = listOf(classes.groups[0].choices.size, 0)

        // When
        val actual = listOf(classes.keyed(Making.AllWaysIn).size, thirteen.keyed(Making.AllWaysIn).size)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a step with a name to type keeps its keys for typing, picks beside the name or not`() {
        // Given
        val species = RecordedView.of("creation-species").creation
        val besidePicks = with(species) {
            Creation(steps, heading, intro, choices, summary, doors, groups, steppers, hero, review, next, theNameAsked().name)
        }
        val expected = emptyList<Keyed>()

        // When
        val actual = besidePicks.keyed(Making.AllWaysIn)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tile's seal is its place among the keys, counted from one`() {
        // Given
        val expected = listOf(3, null)

        // When
        val actual = listOf(BUILD, Option.Id("nowhere")).map { theWaysIn.keyed(Making.AllWaysIn).numberOf(it) }

        // Then
        assertEquals(expected, actual)
    }
}
