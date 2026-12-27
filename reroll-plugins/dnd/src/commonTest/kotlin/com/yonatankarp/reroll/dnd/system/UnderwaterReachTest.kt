package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A ranged weapon attack underwater misses past the weapon's normal range, so it reaches no farther. The fighter on
// 5,5 with its shortbow (80/320 feet), and a goblin 80 or 100 feet off.

private val PLAYER = ActorId.PLAYER

/** The ids of the foes [actor]'s [action] reaches in [this] fight. */
private fun DndState.reachedBy(actor: ActorId, action: KnownAction.Id): List<ActorId> {
    val attacker = actors.getValue(actor)
    val known = attacker.knownActions(WATER_RULEBOOK).first { it.id == action }
    return attacker.foesInReach(known, this, WATER_RULEBOOK).map { it.id }
}

private fun theFighterAndAGoblinOn(goblinAt: Square) = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to goblinAt)

class UnderwaterReachTest {
    @Test
    fun `underwater the fighter's shortbow reaches no goblin past its normal range`() {
        // Given
        val fight = theFighterAndAGoblinOn(Square(5, 25)).foughtUnderwater()
        val expected = emptyList<ActorId>()

        // When
        val actual = fight.reachedBy(PLAYER, SHORTBOW)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `out of the water the fighter's shortbow reaches a goblin within its long range`() {
        // Given
        val fight = theFighterAndAGoblinOn(Square(5, 25))
        val expected = listOf(GOBLIN)

        // When
        val actual = fight.reachedBy(PLAYER, SHORTBOW)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `underwater the fighter's shortbow reaches a goblin at its normal range`() {
        // Given
        val fight = theFighterAndAGoblinOn(Square(5, 21)).foughtUnderwater()
        val expected = listOf(GOBLIN)

        // When
        val actual = fight.reachedBy(PLAYER, SHORTBOW)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `underwater a goblin's water bolt still reaches past its normal range`() {
        // Given
        val fight = anUnderwaterArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblinMadeUp(SPELL_SLINGING_GOBLIN) to Square(5, 25))
        val expected = listOf(PLAYER)

        // When
        val actual = fight.reachedBy(GOBLIN, KnownAction.Id.Printed(0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `underwater a goblin 100 feet off swims its 15 feet toward the fighter to close on its shortbow's normal range`() {
        // Given
        val fight = theFighterAndAGoblinOn(Square(5, 25)).foughtUnderwater().onTurnOf(GOBLIN)
        val expected = 85

        // When
        val actual = fight.stepToward(fight.actors.getValue(GOBLIN), WATER_RULEBOOK)?.feetTo(Square(5, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `out of the water a goblin 100 feet off stays to shoot within its shortbow's long range`() {
        // Given
        val fight = theFighterAndAGoblinOn(Square(5, 25)).onTurnOf(GOBLIN)
        val expected: Square? = null

        // When
        val actual = fight.stepToward(fight.actors.getValue(GOBLIN), WATER_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }
}
