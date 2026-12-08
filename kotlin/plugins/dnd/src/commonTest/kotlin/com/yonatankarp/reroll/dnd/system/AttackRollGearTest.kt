package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A character fights with the gear it has at hand: what it carries, less one copy for each item stowed in its pack.
// The fighter on 5,5, a goblin warrior (Armor Class 15, Scimitar +4) beside it on 5,4.

private val PLAYER = ActorId.PLAYER

/** The fighter carrying [items] (its pregen's gear unless the test says otherwise), with [stowed] in its pack. */
private fun theFighterCarrying(vararg stowed: String, items: List<String> = FIGHTER_GEAR): Actor =
    thePlayer(SRD_FIGHTER).copy(inventory = Actor.Inventory(items.map(::srdItem), stowed.map(::srdItem)))

private val FIGHTER_GEAR = listOf("longsword", "shortbow", "chain-mail", "shield")

class AttackRollGearTest {
    @Test
    fun `a weapon stowed in the pack is no action to attack with`() {
        // Given
        val fight = anArena(theFighterCarrying("longsword") to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = "player has no action Wielded(weapon=srd52:item/longsword)"

        // When
        val actual = assertFailsWith<IllegalStateException> { attacked(fight, PLAYER, LONGSWORD, GOBLIN, 10) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second longsword is still at hand when one is stowed`() {
        // Given
        val carrying = theFighterCarrying("longsword", items = listOf("longsword") + FIGHTER_GEAR)
        val fight = anArena(carrying to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 10, 15, GOBLIN, 15, A_HIT)), listOf(10))

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter with its shield stowed defends at 17`() {
        // Given
        val fight = anArena(aGoblin() to Square(5, 4), theFighterCarrying("shield") to Square(5, 5))
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 13, 17, PLAYER, 17, A_HIT)), listOf(13))

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, PLAYER, 13)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter with its chain mail stowed defends at 13`() {
        // Given
        val fight = anArena(aGoblin() to Square(5, 4), theFighterCarrying("chain-mail") to Square(5, 5))
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 9, 13, PLAYER, 13, A_HIT)), listOf(9))

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, PLAYER, 9)

        // Then
        assertEquals(expected, actual)
    }
}
