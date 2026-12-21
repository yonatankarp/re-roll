package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.DRINK_THE_POTION
import com.yonatankarp.reroll.ui.fixtures.STOW_THE_SHORTBOW
import com.yonatankarp.reroll.ui.fixtures.StartsChangingGear
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH_READS
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_PARTY_CHANGING_GEAR
import com.yonatankarp.reroll.ui.fixtures.WatchedAnswers
import com.yonatankarp.reroll.ui.fixtures.answerOf
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.playHolder
import com.yonatankarp.reroll.ui.fixtures.theRuns
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

// The party's drawer is open over the game screen as its state, at the sheet last turned to, and a row's answer is
// given from it. On the old road Corin's party changes gear: stowing the shortbow is offered, and leads up the hill
// path; drinking the potion is not, at full health.
class SheetHolderTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)
    private val stowTheShortbow = answerOf(THE_PARTY_CHANGING_GEAR, STOW_THE_SHORTBOW)
    private val tobin = ActorId("companion-1")

    private fun aRunChangingGear(answers: WatchedAnswers = WatchedAnswers()) =
        playHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), theRuns(StartsChangingGear(), answers), table, worker).also { table.advanceUntilIdle() }

    @Test
    fun `the party's drawer opens at the player's sheet`() {
        // Given
        val holder = aRunChangingGear()
        val expected = PlayScreen.Open.Party to null

        // When
        holder.toggleParty()
        val actual = holder.screen.value.let { it.open to it.sheet }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `turning to a friend's sheet shows it`() {
        // Given
        val holder = aRunChangingGear().apply { toggleParty() }
        val expected = tobin

        // When
        holder.showSheet(tobin)
        val actual = holder.screen.value.sheet

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a friend's sheet is not turned to while the party's drawer is put away`() {
        // Given
        val holder = aRunChangingGear()
        val expected: ActorId? = null

        // When
        holder.showSheet(tobin)
        val actual = holder.screen.value.sheet

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the party's drawer opens again at the sheet last turned to`() {
        // Given
        val holder = aRunChangingGear().apply {
            toggleParty()
            showSheet(tobin)
            toggleParty()
        }
        val expected = tobin

        // When
        holder.toggleParty()
        val actual = holder.screen.value.sheet

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer a row offers is given to the decision`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aRunChangingGear(answers).apply { toggleParty() }
        val expected = listOf(STOW_THE_SHORTBOW)

        // When
        holder.giveAnswer(stowTheShortbow)
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the party's drawer stays open over the page a row's answer brings`() {
        // Given
        val holder = aRunChangingGear().apply { toggleParty() }
        val expected = PlayScreen.Open.Party to THE_AMBUSH_READS

        // When
        holder.giveAnswer(stowTheShortbow)
        table.advanceUntilIdle()
        val actual = holder.screen.value.let { it.open to it.page?.lines?.first()?.text }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer a row shows but does not offer is not given`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aRunChangingGear(answers).apply { toggleParty() }
        val expected = emptyList<Option.Id>()

        // When
        holder.giveAnswer(answerOf(THE_PARTY_CHANGING_GEAR, DRINK_THE_POTION))
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a row's answer is not given while the party's drawer is put away`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aRunChangingGear(answers)
        val expected = emptyList<Option.Id>()

        // When
        holder.giveAnswer(stowTheShortbow)
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer no sheet of the page offers is not given, though it says it is offered`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aRunChangingGear(answers).apply { toggleParty() }
        val stowALongbow = stowTheShortbow.copy(option = Option.Id("stow:srd52:item/longbow"))
        val expected = emptyList<Option.Id>()

        // When
        holder.giveAnswer(stowALongbow)
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second press of a row's answer while the first is answered gives it once`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aRunChangingGear(answers).apply { toggleParty() }
        val expected = listOf(STOW_THE_SHORTBOW)

        // When
        holder.giveAnswer(stowTheShortbow)
        holder.giveAnswer(stowTheShortbow)
        table.advanceUntilIdle()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }
}
