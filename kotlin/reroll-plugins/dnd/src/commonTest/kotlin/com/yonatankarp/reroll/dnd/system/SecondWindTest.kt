package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A Fighter using Second Wind in a fight: the Bonus Action and a use spent, then 1d10 plus its Fighter level regained.
// The fighter stands beside a goblin with nowhere to move.

private val PLAYER = ActorId.PLAYER

private val BONUS_ACTION_USED = Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.BonusAction))

private val A_USE_SPENT = Occurrence.Own(DndEvent.ResourceSpent(PLAYER, Actor.Resource.of("second-wind"), 1))

private fun healed(amount: Int) = Occurrence.Own(DndEvent.Healed(PLAYER, amount))

class SecondWindTest {
    @Test
    fun `second wind spends the bonus action and a use, then heals the d10 and the fighter level`() {
        // Given
        val skirmish = aSkirmish(aFighter(hp = 3))
        val expected = listOf(BONUS_ACTION_USED, A_USE_SPENT, healed(5))

        // When
        val actual = skirmish.running(USING_SECOND_WIND, ScriptedDice(listOf(4))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level three fighter adds three to the d10`() {
        // Given
        val skirmish = aSkirmish(aFighter(A_LEVEL_THREE_FIGHTER, hp = 3))
        val expected = listOf(BONUS_ACTION_USED, A_USE_SPENT, healed(10))

        // When
        val actual = skirmish.running(USING_SECOND_WIND, ScriptedDice(listOf(7))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue level adds nothing to second wind`() {
        // Given
        val skirmish = aSkirmish(aFighter(A_FIGHTER_WITH_A_ROGUE_LEVEL, hp = 3))
        val expected = listOf(BONUS_ACTION_USED, A_USE_SPENT, healed(8))

        // When
        val actual = skirmish.running(USING_SECOND_WIND, ScriptedDice(listOf(7))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing past the maximum is lost`() {
        // Given
        val skirmish = aSkirmish(aFighter(hp = 11))
        val expected = listOf(BONUS_ACTION_USED, A_USE_SPENT, healed(1))

        // When
        val actual = skirmish.running(USING_SECOND_WIND, ScriptedDice(listOf(6))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at full health the use is spent for no healing`() {
        // Given
        val skirmish = aSkirmish(aFighter())
        val expected = listOf(BONUS_ACTION_USED, A_USE_SPENT, healed(0))

        // When
        val actual = skirmish.running(USING_SECOND_WIND, ScriptedDice(listOf(5))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while something stops it healing the fighter rolls nothing and the use is spent`() {
        // Given
        val noHealing = ActiveEffect(
            ActiveEffect.Source.of("test:wound"), GOBLIN, ActiveEffect.What.Changes(Modifier.NoHealing),
            ActiveEffect.Lasts.UntilEnded,
        )
        val skirmish = aSkirmish(aFighter(hp = 3).copy(effects = listOf(noHealing)))
        val expected = listOf(BONUS_ACTION_USED, A_USE_SPENT)

        // When
        val actual = skirmish.running(USING_SECOND_WIND, noDice()).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the d10 is drawn from the seeded dice as they come`() {
        // Given
        val skirmish = aSkirmish(aFighter(hp = 3))
        val expected = listOf(healed(6), healed(9))

        // When
        val actual = listOf("wind-1", "wind-2").map { seed ->
            skirmish.running(USING_SECOND_WIND, seeded(seed)).events.last()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after second wind, whether the fight is over is checked, then whether the turn goes on`() {
        // Given
        val skirmish = aSkirmish(aFighter(hp = 3))
        val expected = listOf(DndFrame.CheckCombatEnd, DndFrame.AfterAction(PLAYER))

        // When
        val actual = skirmish.running(USING_SECOND_WIND, ScriptedDice(listOf(4))).framesRun()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its action spent the turn ends after second wind`() {
        // Given
        val skirmish = aSkirmish(aFighter(hp = 3, budget = ACTION_SPENT))
        val used = skirmish.running(USING_SECOND_WIND, ScriptedDice(listOf(2)))
        val expected = listOf(Occurrence.Own(DndEvent.TurnAdvanced))

        // When
        val actual = skirmish.after(used.events).running(DndFrame.AfterAction(PLAYER)).events

        // Then
        assertEquals(expected, actual)
    }
}
