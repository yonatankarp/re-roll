package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.A_SHORT_REST
import com.yonatankarp.reroll.ui.fixtures.HeldWorker
import com.yonatankarp.reroll.ui.fixtures.SHORT_REST
import com.yonatankarp.reroll.ui.fixtures.SPEND_HIT_DICE
import com.yonatankarp.reroll.ui.fixtures.STOW_THE_SHORTBOW
import com.yonatankarp.reroll.ui.fixtures.StartsChangingGear
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_PARTY_CHANGING_GEAR
import com.yonatankarp.reroll.ui.fixtures.TURN_HOME
import com.yonatankarp.reroll.ui.fixtures.UP_THE_HILL
import com.yonatankarp.reroll.ui.fixtures.WatchedAnswers
import com.yonatankarp.reroll.ui.fixtures.WatchedStarts
import com.yonatankarp.reroll.ui.fixtures.answerOf
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.playHolder
import com.yonatankarp.reroll.ui.fixtures.theRuns
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

// Presses on the old road while the game writes a save the player asked for, held by a slow disk: none is taken, and
// what was open stays open. Only an answer is waited for.
class PlayPressedWhileSavingTest {
    private val table = TestScope()
    private val disk = HeldWorker(free = true)
    private val aShortRest = ChoiceGroup.Choice(SHORT_REST, A_SHORT_REST, SPEND_HIT_DICE)

    private fun aRunOnTheOldRoad(starts: StartRun = WatchedStarts(), answers: WatchedAnswers = WatchedAnswers()) =
        playHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), theRuns(starts, answers), table, disk).also { table.advanceUntilIdle() }

    /** A save asked for and left writing on the slow disk. */
    private fun PlayHolder.saving() {
        disk.hold()
        save()
        table.advanceUntilIdle()
    }

    /** The save written and all that follows it done. */
    private fun written() {
        disk.letGo()
        table.advanceUntilIdle()
    }

    @Test
    fun `a row's answer pressed while a save is written is not given`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aRunOnTheOldRoad(StartsChangingGear(), answers).apply { toggleParty() }
        holder.saving()
        val expected = emptyList<Option.Id>()

        // When
        holder.giveAnswer(answerOf(THE_PARTY_CHANGING_GEAR, STOW_THE_SHORTBOW))
        written()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice that ends the adventure early is not put to the player while a save is written`() {
        // Given
        val holder = aRunOnTheOldRoad()
        val turnHome = checkNotNull(holder.screen.value.page).numbered.first { it.option == TURN_HOME }
        holder.saving()
        val expected: PlayScreen.Open? = null

        // When
        holder.choose(turnHome)
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rest pressed while a save is written is not given and the camp stays open`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aRunOnTheOldRoad(answers = answers).apply { camp() }
        holder.saving()
        val expected: Pair<List<Option.Id>, PlayScreen.Open?> = emptyList<Option.Id>() to PlayScreen.Open.Camp

        // When
        holder.takeRest(aShortRest)
        written()
        val actual = answers.asked.map { it.first } to holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `undo pressed while a save is written takes nothing back and the menu stays open`() {
        // Given
        val holder = aRunOnTheOldRoad(WatchedStarts(forgiving = true))
        holder.choose(checkNotNull(holder.screen.value.page).numbered.first { it.option == UP_THE_HILL })
        table.advanceUntilIdle()
        holder.saving()
        holder.toggleMenu()
        val expected = holder.screen.value.page to PlayScreen.Open.Menu

        // When
        holder.undo()
        written()
        val actual = holder.screen.value.page to holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }
}
