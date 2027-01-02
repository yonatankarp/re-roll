package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

// A hampered creature's own turn: its action and its Bonus Action are spent together where it can take only one of
// them, and its speed is half what it would be. A goblin warrior (30 feet) on 5,4 beside the fighter on 5,5, its turn.

private val PLAYER = ActorId.PLAYER
private val PASS = TurnChoice.Pass.option
private val AT_THE_FIGHTER = listOf("monster:0", "monster:1").map { attackOption(it, PLAYER, "12 HP") }

private fun aGoblinTurn(goblin: Actor): DndState = anArena(goblin to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))

/** What the goblin under [modifiers] has left once it spends [part]. */
private fun leftAfterSpending(part: Actor.Budget.Part, vararg modifiers: Modifier): Actor.Budget =
    aGoblinTurn(aGoblin().hampered(*modifiers)).afterAll(listOf(DndEvent.BudgetSpent(GOBLIN, part))).actors.getValue(GOBLIN).budget

class HamperedTurnTest {
    @Test
    fun `an action or a bonus action spends both where only one of them can be taken`() {
        // Given
        val expected = listOf(ACTION_AND_BONUS_ACTION_SPENT, ACTION_AND_BONUS_ACTION_SPENT)

        // When
        val actual = listOf(Actor.Budget.Part.Action, Actor.Budget.Part.BonusAction)
            .map { leftAfterSpending(it, Modifier.OneActionOrBonusAction) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reaction spends neither the action nor the bonus action`() {
        // Given
        val expected = REACTION_SPENT

        // When
        val actual = leftAfterSpending(Actor.Budget.Part.Reaction, Modifier.OneActionOrBonusAction)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with half its speed and no reactions still has its bonus action after its action`() {
        // Given
        val expected = ACTION_SPENT

        // When
        val actual = leftAfterSpending(Actor.Budget.Part.Action, Modifier.HalfSpeed, Modifier.NoReactions)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter that can take only one of the two surges to no second action`() {
        // Given
        val fighter = aFighter(A_LEVEL_TWO_FIGHTER, hp = 3, budget = ACTION_SPENT).hampered(Modifier.OneActionOrBonusAction)

        // When
        val actual = ACTION_SURGE_OPTION.id in offeredTo(fighter)

        // Then
        assertFalse(actual)
    }

    @Test
    fun `a goblin at half its speed moves and dashes 15 feet`() {
        // Given
        val expected = AT_THE_FIGHTER + moveOption(15) + BONUS_DISENGAGE_OPTION + dashOption(15) + DODGE_OPTION + PASS

        // When
        val actual = aGoblinTurn(aGoblin().hampered(Modifier.HalfSpeed)).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two breaths halve its speed once`() {
        // Given
        val expected = AT_THE_FIGHTER + moveOption(15) + BONUS_DISENGAGE_OPTION + dashOption(15) + DODGE_OPTION + PASS

        // When
        val actual = aGoblinTurn(aGoblin().hampered(Modifier.HalfSpeed, Modifier.HalfSpeed)).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a slowed goblin at half its speed moves half of the 20 feet it has`() {
        // Given
        val expected = AT_THE_FIGHTER + moveOption(10) + BONUS_DISENGAGE_OPTION + dashOption(10) + DODGE_OPTION + PASS

        // When
        val actual = aGoblinTurn(aGoblin(effects = listOf(slowedBy(PLAYER))).hampered(Modifier.HalfSpeed)).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone goblin at half its speed stands up for half of its 15 feet, to the nearest square`() {
        // Given
        val expected = AT_THE_FIGHTER + moveOption(15) + standUpOption(10) + BONUS_DISENGAGE_OPTION + dashOption(15) + DODGE_OPTION + PASS

        // When
        val actual = aGoblinTurn(aGoblin(effects = listOf(given(Condition.Prone, by = PLAYER))).hampered(Modifier.HalfSpeed)).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hunter shark at half its speed swims 20 feet`() {
        // Given
        val fight = aStripFight("W".repeat(10), aHunterShark().hampered(Modifier.HalfSpeed), at = 0)
        val expected = listOf("1/5", "2/10", "3/15", "4/20")

        // When
        val actual = fight.swimsOf(SHARK)

        // Then
        assertEquals(expected, actual)
    }
}

private fun offeredTo(fighter: Actor): List<Option.Id> = checkNotNull(THE_RULES.nextDecision(aSkirmish(fighter))).options.map { it.id }
