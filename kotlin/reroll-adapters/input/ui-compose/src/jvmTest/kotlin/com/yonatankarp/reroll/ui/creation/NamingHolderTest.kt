package com.yonatankarp.reroll.ui.creation

import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.EDRIC
import com.yonatankarp.reroll.ui.fixtures.NEXT
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.WatchedAnswers
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.makingAHero
import com.yonatankarp.reroll.ui.fixtures.playHolder
import com.yonatankarp.reroll.ui.fixtures.theNameAsked
import com.yonatankarp.reroll.ui.fixtures.theRuns
import com.yonatankarp.reroll.ui.table.Opening
import com.yonatankarp.reroll.ui.table.PlayScreen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle

// The hero's name given at the step that asks it, as the goblin ambush's elf wizard was named: typed text sent as the
// decision takes it, and the way on after it.
class NamingHolderTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)

    private val bruni = Option.Id("name:Bruni")

    private fun aHeroNamedFrom(starts: StartRun, answers: WatchedAnswers) =
        playHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), theRuns(starts, answers), table, worker).also { table.advanceUntilIdle() }

    private fun askedTheName(ways: Map<Option.Id, String> = emptyMap(), creation: Creation = theNameAsked()) =
        makingAHero("creation-name", ways, creation)

    @Test
    fun `a name typed is given after the prefix the step asks, trimmed`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aHeroNamedFrom(askedTheName(mapOf(bruni to "creation-name")), answers)
        val expected = listOf(bruni)

        // When
        holder.name("  Bruni ", null)
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name typed then the way on gives both in turn`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aHeroNamedFrom(askedTheName(mapOf(bruni to "creation-name", NEXT to "creation-review")), answers)
        val expected = listOf(bruni, NEXT)

        // When
        holder.name("Bruni", NEXT)
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the name the hero goes by already is not given again, the way on alone is`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aHeroNamedFrom(askedTheName(mapOf(NEXT to "creation-review")), answers)
        val expected = listOf(NEXT)

        // When
        holder.name(EDRIC, NEXT)
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name of nothing but spaces is not given`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aHeroNamedFrom(askedTheName(), answers)
        val expected = emptyList<Option.Id>()

        // When
        holder.name("   ", null)
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a way on the step does not show is not given after the name`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aHeroNamedFrom(askedTheName(mapOf(bruni to "creation-name")), answers)
        val expected = listOf(bruni)

        // When
        holder.name("Bruni", Option.Id("accept"))
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no name is given at a step that asks none`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aHeroNamedFrom(makingAHero("creation-name", mapOf(bruni to "creation-name")), answers)
        val expected = emptyList<Option.Id>()

        // When
        holder.name("Bruni", null)
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no name is given while anything is open over the page`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aHeroNamedFrom(askedTheName(mapOf(bruni to "creation-name")), answers)
        holder.toggleJournal()
        val expected = emptyList<Option.Id>() to PlayScreen.Open.Journal

        // When
        holder.name("Bruni", null)
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first } to holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a step gone to along the bar gives the name typed first`() {
        // Given
        val answers = WatchedAnswers()
        val species = Option.Id("at:species")
        val holder = aHeroNamedFrom(askedTheName(mapOf(bruni to "creation-name", species to "creation-species")), answers)
        holder.type("Bruni")
        val expected = listOf(bruni, species)

        // When
        holder.pick(species)
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the name typed is kept when the step refuses it`() {
        // Given
        val holder = aHeroNamedFrom(askedTheName(), WatchedAnswers())
        holder.type("Bruni")
        val expected = "Bruni"

        // When
        holder.name("Bruni", null)
        table.advanceUntilIdle()
        val actual = holder.screen.value.typed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the name typed is forgotten once the next page is shown`() {
        // Given
        val holder = aHeroNamedFrom(askedTheName(mapOf(bruni to "creation-review")), WatchedAnswers())
        holder.type("Bruni")
        val expected: String? = null

        // When
        holder.name("Bruni", null)
        table.advanceUntilIdle()
        val actual = holder.screen.value.typed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing is kept typed at a step that asks no name`() {
        // Given
        val holder = aHeroNamedFrom(makingAHero("creation-name"), WatchedAnswers())
        val expected: String? = null

        // When
        holder.type("Bruni")
        val actual = holder.screen.value.typed

        // Then
        assertEquals(expected, actual)
    }
}
