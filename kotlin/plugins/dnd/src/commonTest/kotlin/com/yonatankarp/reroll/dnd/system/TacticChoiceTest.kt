package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The tactics a turn offers after its attacks and moving: with the action, Dash while the creature can move and Dodge,
// and for the player alone Disengage. The fighter on 5,5 and a goblin warrior beside it on 5,4 on open ground of 30
// by 30, the first creature's turn.

private val PLAYER = ActorId.PLAYER
private val PASS = TurnChoice.Pass.option
private val MOVE = moveOption(30)
private val AT_THE_GOBLIN =
    listOf("weapon:srd52:item/longsword", "weapon:srd52:item/shortbow").map { attackOption(it, GOBLIN, "unhurt") } +
        SECOND_WIND_OPTION + attackOption("unarmed-strike", GOBLIN, "unhurt")
private val AT_THE_FIGHTER = listOf("monster:0", "monster:1").map { attackOption(it, PLAYER, "12 HP") }

class TacticChoiceTest {
    @Test
    fun `a restrained fighter may dodge or disengage but not dash`() {
        // Given
        val restrained = thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Restrained, by = GOBLIN)))
        val fight = anArena(restrained to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = AT_THE_GOBLIN + DODGE_OPTION + DISENGAGE_OPTION + studyOption(GOBLIN) + grapplingAndShoving(GOBLIN) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter that dashed may move its speed twice over`() {
        // Given
        val dashed = thePlayer(SRD_FIGHTER, effects = listOf(tookThe(Tactic.Dash, by = PLAYER))).copy(budget = ACTION_SPENT)
        val fight = anArena(dashed to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = listOf(SECOND_WIND_OPTION, moveOption(60), PASS)

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter that dashed twice and moved 50 feet has 40 left`() {
        // Given
        val dashed = thePlayer(SRD_FIGHTER, effects = List(2) { tookThe(Tactic.Dash, by = PLAYER) })
            .copy(budget = ACTION_SPENT)
        val fight = anArena(dashed to Square(5, 5), aGoblin() to Square(5, 4)).standing(PLAYER, Square(5, 5), moved = 50)
        val expected = listOf(SECOND_WIND_OPTION, moveOption(40), PASS)

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally the rules play may dash or dodge but not disengage`() {
        // Given
        val fight = anArena(anAlly() to Square(5, 6), thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = listOf(secondWindOption(ALLY), MOVE) + THE_PLAIN_TACTICS + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin chief, with no nimble escape, may dash or dodge`() {
        // Given
        val fight = anArena(aGoblin(REARGUARD_CHIEF, statBlock = GOBLIN_CHIEF) to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = listOf(attackOption("monster:0", PLAYER, "12 HP"), MOVE) + THE_PLAIN_TACTICS + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin chief with its action spent has no tactic to take`() {
        // Given
        val spent = aGoblin(REARGUARD_CHIEF, statBlock = GOBLIN_CHIEF).copy(budget = ACTION_SPENT)
        val fight = anArena(spent to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = listOf(MOVE, PASS)

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with its action spent may still disengage with its bonus action`() {
        // Given
        val fight = anArena(aGoblin().copy(budget = ACTION_SPENT) to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = listOf(MOVE, BONUS_DISENGAGE_OPTION, PASS)

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with its action and bonus action spent has no tactic to take`() {
        // Given
        val spent = aGoblin().copy(budget = ACTION_AND_BONUS_ACTION_SPENT)
        val fight = anArena(spent to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = listOf(MOVE, PASS)

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin that already disengaged is not offered it again`() {
        // Given
        val disengaged = aGoblin(effects = listOf(tookThe(Tactic.Disengage, by = GOBLIN)))
        val fight = anArena(disengaged to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = AT_THE_FIGHTER + MOVE + THE_PLAIN_TACTICS + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin already dodging may dodge again with its action`() {
        // Given
        val dodging = aGoblin(effects = listOf(tookThe(Tactic.Dodge, by = GOBLIN)))
        val fight = anArena(dodging to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = AT_THE_FIGHTER + MOVE + A_GOBLINS_TACTICS + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grappled goblin may disengage or dodge but not dash`() {
        // Given
        val grappled = aGoblin(effects = listOf(given(Condition.Grappled, by = PLAYER)))
        val fight = anArena(grappled to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = AT_THE_FIGHTER + BONUS_DISENGAGE_OPTION + DODGE_OPTION + escapeOption(PLAYER, 13) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin that walks 5 feet dashes 5 feet more`() {
        // Given
        val fight = anArena(aSlowGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = AT_THE_FIGHTER + moveOption(5) + BONUS_DISENGAGE_OPTION + dashOption(5) + DODGE_OPTION + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }
}
