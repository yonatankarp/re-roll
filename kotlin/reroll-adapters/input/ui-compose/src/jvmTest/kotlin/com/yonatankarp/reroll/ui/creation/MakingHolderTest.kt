package com.yonatankarp.reroll.ui.creation

import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.ACCEPT
import com.yonatankarp.reroll.ui.fixtures.ASH
import com.yonatankarp.reroll.ui.fixtures.BUILD
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.WatchedAnswers
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.makingAHero
import com.yonatankarp.reroll.ui.fixtures.playHolder
import com.yonatankarp.reroll.ui.fixtures.theRuns
import com.yonatankarp.reroll.ui.table.Opening
import com.yonatankarp.reroll.ui.table.Page
import com.yonatankarp.reroll.ui.table.PlayHolder
import com.yonatankarp.reroll.ui.table.PlayScreen
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

// Making a hero on the game screen: the step drawn in place of the choices, its presses answered as choices are, and
// where the player looks among the ways in and a pick's details kept as the screen's own state.
class MakingHolderTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)

    private fun aHeroMadeFrom(starts: StartRun, answers: WatchedAnswers = WatchedAnswers()) =
        playHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), theRuns(starts, answers), table, worker).also { table.advanceUntilIdle() }

    private fun PlayHolder.page(): Page = requireNotNull(screen.value.page)

    private val theWaysIn = RecordedView.of("creation-ways-in").creation
    private val theReadyHeroes = theWaysIn.doors.first()
    private val theQuestion = theWaysIn.doors[1]

    @Test
    fun `the step of making a hero is shown in place of the choices`() {
        // Given
        val holder = aHeroMadeFrom(makingAHero("creation-species"))
        val expected = RecordedView.of("creation-species").creation

        // When
        val actual = holder.page().creation

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the decision's options are not listed under the step, so no number key takes one unseen`() {
        // Given
        val holder = aHeroMadeFrom(makingAHero("creation-species"))
        val expected = emptyList<Option.Id>()

        // When
        val actual = holder.page().numbered.map { it.option }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer the step shows is given`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aHeroMadeFrom(makingAHero("creation-ways-in", mapOf(BUILD to "creation-species")), answers)
        val expected = listOf(BUILD)

        // When
        holder.pick(BUILD)
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the step answered gives way to the next`() {
        // Given
        val holder = aHeroMadeFrom(makingAHero("creation-ways-in", mapOf(BUILD to "creation-species")))
        val expected = RecordedView.of("creation-species").creation

        // When
        holder.pick(BUILD)
        table.advanceUntilIdle()
        val actual = holder.page().creation

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `taking the hero early, which the decision lists but the step does not show, is never given`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aHeroMadeFrom(makingAHero("creation-species", mapOf(ACCEPT to "creation-review")), answers)
        val expected = emptyList<Option.Id>()

        // When
        holder.pick(ACCEPT)
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a press meant for the step before is not given on the next`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aHeroMadeFrom(makingAHero("creation-ways-in", mapOf(BUILD to "creation-species")), answers)
        holder.pick(BUILD)
        table.advanceUntilIdle()
        val expected = listOf(BUILD)

        // When
        holder.pick(BUILD)
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `another answer pressed while a pick's details are open is not given`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aHeroMadeFrom(makingAHero("creation-ways-in", mapOf(BUILD to "creation-species")), answers)
        holder.showDetails(theReadyHeroes.choices.first())
        val expected = emptyList<Option.Id>()

        // When
        holder.pick(BUILD)
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the pick whose details are open, given from inside them, is answered`() {
        // Given
        val answers = WatchedAnswers()
        val cleric = theReadyHeroes.choices.first()
        val holder = aHeroMadeFrom(makingAHero("creation-ways-in", mapOf(cleric.option to "creation-review")), answers)
        holder.showDetails(cleric)
        val expected = listOf(cleric.option)

        // When
        holder.pick(cleric.option)
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the pick given from inside its details puts them away at once`() {
        // Given
        val cleric = theReadyHeroes.choices.first()
        val holder = aHeroMadeFrom(makingAHero("creation-ways-in", mapOf(cleric.option to "creation-review")))
        holder.showDetails(cleric)
        val expected: PlayScreen.Open? = null

        // When
        holder.pick(cleric.option)
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer pressed while the journal is open is not given`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aHeroMadeFrom(makingAHero("creation-ways-in", mapOf(BUILD to "creation-species")), answers)
        holder.toggleJournal()
        val expected = emptyList<Option.Id>()

        // When
        holder.pick(BUILD)
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a new level's pick pressed as a hero's is not given, since only the choices take it`() {
        // Given
        val answers = WatchedAnswers()
        val arcana = Option.Id("arcana")
        val holder = aHeroMadeFrom(makingAHero("level-up-skill", mapOf(arcana to "level-up-spell")), answers)
        val expected = emptyList<Option.Id>()

        // When
        holder.pick(arcana)
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second press while the first is answered is not given`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aHeroMadeFrom(makingAHero("creation-ways-in", mapOf(BUILD to "creation-species")), answers)
        val expected = listOf(BUILD)

        // When
        holder.pick(BUILD)
        holder.pick(BUILD)
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ways in are all in view as making begins`() {
        // Given
        val holder = aHeroMadeFrom(makingAHero("creation-ways-in"))
        val expected = Making.AllWaysIn

        // When
        val actual = holder.screen.value.making

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `looking through a way in is kept by the screen`() {
        // Given
        val holder = aHeroMadeFrom(makingAHero("creation-ways-in"))
        val expected = Making.ByAnswer(theQuestion, theQuestion.question!!.answers.first())

        // When
        holder.lookAt(expected)
        val actual = holder.screen.value.making

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `looking through a way in answers nothing`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aHeroMadeFrom(makingAHero("creation-ways-in"), answers)
        val expected = emptyList<Option.Id>()

        // When
        holder.lookAt(Making.Through(theReadyHeroes))
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the next session shows every way in again`() {
        // Given
        val holder = aHeroMadeFrom(makingAHero("creation-ways-in", mapOf(BUILD to "creation-ways-in")))
        holder.lookAt(Making.Through(theQuestion))
        val expected = Making.AllWaysIn

        // When
        holder.pick(BUILD)
        table.advanceUntilIdle()
        val actual = holder.screen.value.making

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a refused answer leaves the player looking where they were`() {
        // Given
        val holder = aHeroMadeFrom(makingAHero("creation-ways-in"))
        val expected = Making.Through(theReadyHeroes)
        holder.lookAt(expected)

        // When
        holder.pick(BUILD)
        table.advanceUntilIdle()
        val actual = holder.screen.value.making

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pick's details open over the page`() {
        // Given
        val holder = aHeroMadeFrom(makingAHero("creation-ways-in"))
        val fighter = theReadyHeroes.choices[1]
        val expected = PlayScreen.Open.Details(fighter)

        // When
        holder.showDetails(fighter)
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pick's details do not open over the journal`() {
        // Given
        val holder = aHeroMadeFrom(makingAHero("creation-ways-in"))
        holder.toggleJournal()
        val expected = PlayScreen.Open.Journal

        // When
        holder.showDetails(theReadyHeroes.choices.first())
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the journal opens in place of a pick's details`() {
        // Given
        val holder = aHeroMadeFrom(makingAHero("creation-ways-in"))
        holder.showDetails(theReadyHeroes.choices.first())
        val expected = PlayScreen.Open.Journal

        // When
        holder.toggleJournal()
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the party's drawer opens in place of a pick's details`() {
        // Given
        val holder = aHeroMadeFrom(makingAHero("creation-ways-in", party = listOf(ASH)))
        holder.showDetails(theReadyHeroes.choices.first())
        val expected = PlayScreen.Open.Party

        // When
        holder.toggleParty()
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pick's details are put away as the next session is shown`() {
        // Given
        val holder = aHeroMadeFrom(makingAHero("creation-ways-in", mapOf(BUILD to "creation-species")))
        holder.showDetails(theReadyHeroes.choices.first())
        holder.close()
        holder.pick(BUILD)
        holder.showDetails(theReadyHeroes.choices.first())
        val expected = null

        // When
        table.advanceUntilIdle()
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }
}
