package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.A_SHORT_REST
import com.yonatankarp.reroll.ui.fixtures.BrokenStarts
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.SHORT_REST
import com.yonatankarp.reroll.ui.fixtures.SPEND_HIT_DICE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.UP_THE_HILL
import com.yonatankarp.reroll.ui.fixtures.WatchedAnswers
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.playHolder
import com.yonatankarp.reroll.ui.fixtures.theRuns
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

// The bar's camp, Menu and More, and that one thing is open over the page at a time.
class BarHolderTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)
    private val aShortRest = ChoiceGroup.Choice(SHORT_REST, A_SHORT_REST, SPEND_HIT_DICE)

    private fun aRunOnTheOldRoad(answers: WatchedAnswers = WatchedAnswers(), chest: Chest = Chest()) =
        playHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), theRuns(answers = answers, chest = chest), table, worker)
            .also { table.advanceUntilIdle() }

    private fun PlayHolder.upTheHill() {
        choose(checkNotNull(screen.value.page).numbered.first { it.option == UP_THE_HILL })
        table.advanceUntilIdle()
    }

    @Test
    fun `the bar's rest opens the camp`() {
        // Given
        val holder = aRunOnTheOldRoad()
        val expected = PlayScreen.Open.Camp

        // When
        holder.camp()
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rest the camp offers is given as an answer and the camp put away`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aRunOnTheOldRoad(answers)
        holder.camp()
        val expected: Pair<List<Option.Id>, PlayScreen.Open?> = listOf(SHORT_REST) to null

        // When
        holder.takeRest(aShortRest)
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first } to holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rest is not given while the camp is put away`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aRunOnTheOldRoad(answers)
        val expected = emptyList<Option.Id>()

        // When
        holder.takeRest(aShortRest)
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rest of a camp before is not given where the scene offers none`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aRunOnTheOldRoad(answers)
        holder.upTheHill()
        holder.camp()
        val expected = listOf(UP_THE_HILL)

        // When
        holder.takeRest(aShortRest)
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the camp opens where the scene offers no rest, to say why`() {
        // Given
        val holder = aRunOnTheOldRoad()
        holder.upTheHill()
        val expected = PlayScreen.Open.Camp

        // When
        holder.camp()
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the menu opens in the place of the party's drawer`() {
        // Given
        val holder = aRunOnTheOldRoad()
        holder.toggleParty()
        val expected = PlayScreen.Open.Menu

        // When
        holder.toggleMenu()
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the journal opens in the place of the menu`() {
        // Given
        val holder = aRunOnTheOldRoad()
        holder.toggleMenu()
        val expected = PlayScreen.Open.Journal

        // When
        holder.toggleJournal()
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the menu pressed again is put away`() {
        // Given
        val holder = aRunOnTheOldRoad()
        holder.toggleMenu()
        val expected = null

        // When
        holder.toggleMenu()
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the menu does not open over a question`() {
        // Given
        val holder = aRunOnTheOldRoad()
        holder.leave()
        val expected = PlayScreen.Open.Leaving

        // When
        holder.toggleMenu()
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the menu opens on a run that could not be begun`() {
        // Given
        val holder = playHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), theRuns(BrokenStarts()), table, worker)
        table.advanceUntilIdle()
        val expected = PlayScreen.Open.Menu

        // When
        holder.toggleMenu()
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `restart pressed in the menu asks in its place`() {
        // Given
        val holder = aRunOnTheOldRoad()
        holder.toggleMenu()
        val expected = PlayScreen.Open.Restarting

        // When
        holder.restart()
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `leaving from the menu asks in its place`() {
        // Given
        val holder = aRunOnTheOldRoad()
        holder.toggleMenu()
        val expected = PlayScreen.Open.Leaving

        // When
        holder.leave()
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `save pressed in more saves the run and puts more away`() {
        // Given
        val chest = Chest()
        val holder = aRunOnTheOldRoad(chest = chest)
        holder.toggleMore()
        val expected = 1 to null

        // When
        holder.save()
        table.advanceUntilIdle()
        val actual = chest.saved.size to holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rest pressed in more opens the camp in its place`() {
        // Given
        val holder = aRunOnTheOldRoad()
        holder.toggleMore()
        val expected = PlayScreen.Open.Camp

        // When
        holder.camp()
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }
}
