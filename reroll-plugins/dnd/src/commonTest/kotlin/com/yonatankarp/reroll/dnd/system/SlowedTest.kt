package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A Slowed creature walks 10 feet slower however often it was slowed, never below 0: it moves and dashes that much less,
// and dodges only while it can still walk; standing up still costs half its own speed. A goblin warrior (30 feet) on
// 5,4 beside the fighter on 5,5, its turn.

private val PLAYER = ActorId.PLAYER
private val PASS = TurnChoice.Pass.option
private val AT_THE_FIGHTER = listOf("monster:0", "monster:1").map { attackOption(it, PLAYER, "12 HP") }

/** The fighter's longsword swung at the goblin, on d20s showing [faces]: what the roll reported. */
private fun DndState.swungAt(vararg faces: Int) =
    TACTIC_RULES.runFrame(DndFrame.AttackRoll(PLAYER, LONGSWORD, GOBLIN), this, ScriptedDice(faces.toList())).events

private fun aGoblinTurn(vararg effects: ActiveEffect) =
    anArena(aGoblin(effects = effects.toList()) to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))

class SlowedTest {
    @Test
    fun `a slowed goblin moves and dashes 20 feet`() {
        // Given
        val expected = AT_THE_FIGHTER + moveOption(20) + BONUS_DISENGAGE_OPTION + dashOption(20) + DODGE_OPTION + PASS

        // When
        val actual = aGoblinTurn(slowedBy(PLAYER)).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin slowed twice walks 10 feet slower, not 20`() {
        // Given
        val expected = AT_THE_FIGHTER + moveOption(20) + BONUS_DISENGAGE_OPTION + dashOption(20) + DODGE_OPTION + PASS

        // When
        val actual = aGoblinTurn(slowedBy(PLAYER), slowedBy(ALLY)).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin slowed after another effect is slowed all the same`() {
        // Given
        val expected = AT_THE_FIGHTER + moveOption(20) + BONUS_DISENGAGE_OPTION + dashOption(20) + DODGE_OPTION + PASS

        // When
        val actual = aGoblinTurn(aDeafness(), slowedBy(PLAYER)).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a slowed prone goblin still stands up for half its own speed`() {
        // Given
        val expected = AT_THE_FIGHTER + moveOption(20) + standUpOption(15) + BONUS_DISENGAGE_OPTION + dashOption(20) +
            DODGE_OPTION + PASS

        // When
        val actual = aGoblinTurn(given(Condition.Prone, by = PLAYER), slowedBy(PLAYER)).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a slowed goblin that dashed has 40 feet to move`() {
        // Given
        val dashed = aGoblin(effects = listOf(tookThe(Tactic.Dash, by = GOBLIN), slowedBy(PLAYER))).copy(budget = ACTION_SPENT)
        val fight = anArena(dashed to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = listOf(moveOption(40), BONUS_DISENGAGE_OPTION, PASS)

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a slowed goblin that walks 5 feet can neither move nor dash`() {
        // Given
        val stopped = aSlowGoblin().copy(effects = listOf(slowedBy(PLAYER)))
        val fight = anArena(stopped to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = AT_THE_FIGHTER + BONUS_DISENGAGE_OPTION + DODGE_OPTION + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dodging goblin slowed to a standstill is not dodging`() {
        // Given
        val stopped = aSlowGoblin().copy(effects = listOf(tookThe(Tactic.Dodge, by = GOBLIN), slowedBy(PLAYER)))
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), stopped to Square(5, 4))
        val expected = listOf(reported(PLAYER, LONGSWORD, 18, 23, GOBLIN, 15, A_HIT))

        // When
        val actual = fight.swungAt(18, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dodging goblin slowed but still walking is dodging`() {
        // Given
        val slowed = aGoblin(effects = listOf(tookThe(Tactic.Dodge, by = GOBLIN), slowedBy(PLAYER)))
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), slowed to Square(5, 4))
        val expected = listOf(reported(PLAYER, LONGSWORD, 3, 8, GOBLIN, 15, A_MISS, setAside = 18))

        // When
        val actual = fight.swungAt(18, 3)

        // Then
        assertEquals(expected, actual)
    }
}
