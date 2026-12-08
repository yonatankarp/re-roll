package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The tactics a stat block lets a creature take with its Bonus Action, offered before those it takes with its action
// and in the rules' order (Dash, Disengage, Dodge) whatever order the stat block names them in: a goblin warrior made
// up to Dash and Dodge with it, on 5,4 beside the fighter on 5,5, its turn.

private val PLAYER = ActorId.PLAYER
private val PASS = TurnChoice.Pass.option
private val AT_THE_FIGHTER = listOf("monster:0", "monster:1").map { attackOption(it, PLAYER, "12 HP") }

class BonusTacticChoiceTest {
    @Test
    fun `a goblin that may dash and dodge with its bonus action is offered both before its action's`() {
        // Given
        val fight = anArena(aSwiftGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = AT_THE_FIGHTER + moveOption(30) + bonusDashOption() + BONUS_DODGE_OPTION + THE_PLAIN_TACTICS +
            PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin already dodging is not offered to dodge with its bonus action`() {
        // Given
        val dodging = aSwiftGoblin().copy(effects = listOf(tookThe(Tactic.Dodge, by = GOBLIN)))
        val fight = anArena(dodging to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = AT_THE_FIGHTER + moveOption(30) + bonusDashOption() + THE_PLAIN_TACTICS + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grappled goblin is not offered to dash with its bonus action`() {
        // Given
        val grappled = aSwiftGoblin().copy(effects = listOf(given(Condition.Grappled, by = PLAYER)))
        val fight = anArena(grappled to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = AT_THE_FIGHTER + BONUS_DODGE_OPTION + DODGE_OPTION + escapeOption(PLAYER, 13) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with its bonus action spent is offered only its action's tactics`() {
        // Given
        val spent = aSwiftGoblin().copy(budget = BONUS_ACTION_SPENT)
        val fight = anArena(spent to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = AT_THE_FIGHTER + moveOption(30) + THE_PLAIN_TACTICS + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }
}
