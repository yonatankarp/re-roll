package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.ui.fixtures.A_DAGGER_WITH_ADVANTAGE
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.ORENS_SHOT
import com.yonatankarp.reroll.ui.fixtures.StartsAt
import com.yonatankarp.reroll.ui.fixtures.THE_CHIEFS_SWING
import com.yonatankarp.reroll.ui.fixtures.THE_DAGGERS_DAMAGE
import com.yonatankarp.reroll.ui.fixtures.THE_DAGGER_THROWN
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_THROW_TAKEN
import com.yonatankarp.reroll.ui.fixtures.THROW_THE_DAGGER
import com.yonatankarp.reroll.ui.fixtures.aThrowInTheFight
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.playHolder
import com.yonatankarp.reroll.ui.fixtures.theRuns
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

// The dice the game screen's holder throws on the table for an answer: the player's own d20s, and never for a run
// begun, taken up or taken back.
class DiceHolderTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)

    private fun aRunStandingAt(start: Session, chest: Chest = Chest(), opening: Opening = Opening.New(emptyMap())) =
        playHolder(cardOf(THE_OLD_ROAD), opening, theRuns(StartsAt(start), chest = chest), table, worker)
            .also { table.advanceUntilIdle() }

    private fun PlayHolder.throwTheDagger() {
        choose(checkNotNull(screen.value.page).numbered.first { it.option == THROW_THE_DAGGER })
        table.advanceUntilIdle()
    }

    @Test
    fun `throwing the dagger throws the player's d20s of the answer in the order rolled`() {
        // Given
        val holder = aRunStandingAt(aThrowInTheFight(listOf(THE_DAGGER_THROWN, THE_DAGGERS_DAMAGE, ORENS_SHOT, THE_CHIEFS_SWING, A_DAGGER_WITH_ADVANTAGE)))
        val expected = listOf(THE_DAGGER_THROWN, A_DAGGER_WITH_ADVANTAGE)

        // When
        holder.throwTheDagger()
        val actual = holder.screen.value.thrown

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer where only others rolled throws no dice`() {
        // Given
        val holder = aRunStandingAt(aThrowInTheFight(listOf(ORENS_SHOT, THE_CHIEFS_SWING)))
        val expected = emptyList<Roll>()

        // When
        holder.throwTheDagger()
        val actual = holder.screen.value.thrown

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice put away leave the table`() {
        // Given
        val holder = aRunStandingAt(aThrowInTheFight(listOf(THE_DAGGER_THROWN)))
        holder.throwTheDagger()
        val expected = emptyList<Roll>()

        // When
        holder.putAwayTheDice()
        val actual = holder.screen.value.thrown

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run begun just after a throw throws no dice`() {
        // Given
        val expected = emptyList<Roll>()

        // When
        val actual = aRunStandingAt(aThrowInTheFight(listOf(THE_DAGGER_THROWN)).walkedTo(THE_THROW_TAKEN)).screen.value.thrown

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run taken up from a save kept just after a throw throws no dice`() {
        // Given
        val save = SaveName(PluginId.of(THE_OLD_ROAD), "after the throw")
        val chest = Chest().apply { keep(aThrowInTheFight(listOf(THE_DAGGER_THROWN)).walkedTo(THE_THROW_TAKEN), save.name) }
        val expected = emptyList<Roll>()

        // When
        val actual = aRunStandingAt(aThrowInTheFight(emptyList()), chest, Opening.Load(save)).screen.value.thrown

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `taking back the answer after a throw throws no dice again`() {
        // Given
        val holder = aRunStandingAt(aThrowInTheFight(listOf(THE_DAGGER_THROWN), forgiving = true))
        holder.throwTheDagger()
        holder.throwTheDagger()
        val expected = emptyList<Roll>()

        // When
        holder.undo()
        table.advanceUntilIdle()
        val actual = holder.screen.value.thrown

        // Then
        assertEquals(expected, actual)
    }
}
