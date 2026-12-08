package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.system.GOBLIN
import com.yonatankarp.reroll.dnd.system.aFight
import com.yonatankarp.reroll.dnd.system.fighter
import com.yonatankarp.reroll.dnd.system.goblin
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// Weapons thrown in a fight: one leaves the thrower's hand and lies where it landed, in the order they land, until
// someone picks it up (into its hand, marking its turn) or the fight ends, when each goes back to whoever threw it.

private val PLAYER = ActorId.PLAYER

private fun aFightWithTheFighterCarrying(vararg items: ContentId, stowed: List<ContentId> = emptyList()) =
    aFight(fighter(PLAYER).copy(inventory = carrying(items.toList(), stowed)), goblin())

class ThrownWeaponsTest {
    @Test
    fun `a thrown dagger leaves the thrower's hand and lies where it landed`() {
        // Given
        val fight = aFightWithTheFighterCarrying(DAGGER, LONGSWORD)
        val expected = carrying(listOf(LONGSWORD)) to listOf(Combat.Dropped(DAGGER, Square(5, 9), PLAYER))

        // When
        val thrown = fight.after(DndEvent.WeaponThrown(PLAYER, DAGGER, Square(5, 9)))
        val actual = thrown.actors.getValue(PLAYER).inventory to thrown.combat?.dropped

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a thrown dagger still lies where it landed when a goblin moves`() {
        // Given
        val fight = aFightWithTheFighterCarrying(DAGGER).after(DndEvent.WeaponThrown(PLAYER, DAGGER, Square(5, 9)))
        val expected = listOf(Combat.Dropped(DAGGER, Square(5, 9), PLAYER))

        // When
        val actual = fight.after(DndEvent.Moved(GOBLIN, Square(6, 4), 5)).combat?.dropped

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a thrown dagger still lies where it landed when the turn passes`() {
        // Given
        val fight = aFightWithTheFighterCarrying(DAGGER).after(DndEvent.WeaponThrown(PLAYER, DAGGER, Square(5, 9)))
        val expected = listOf(Combat.Dropped(DAGGER, Square(5, 9), PLAYER))

        // When
        val actual = fight.after(DndEvent.TurnAdvanced).combat?.dropped

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a thrown dagger still lies where it landed when a goblin is hurt`() {
        // Given
        val fight = aFightWithTheFighterCarrying(DAGGER).after(DndEvent.WeaponThrown(PLAYER, DAGGER, Square(5, 9)))
        val expected = listOf(Combat.Dropped(DAGGER, Square(5, 9), PLAYER))

        // When
        val actual = fight.after(DndEvent.Damaged(GOBLIN, 3, critical = false, massive = false)).combat?.dropped

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of two daggers, one stowed, throwing one leaves the stowed one`() {
        // Given
        val fight = aFightWithTheFighterCarrying(DAGGER, DAGGER, stowed = listOf(DAGGER))
        val expected = carrying(listOf(DAGGER), listOf(DAGGER))

        // When
        val actual = fight.after(DndEvent.WeaponThrown(PLAYER, DAGGER, Square(5, 9))).actors.getValue(PLAYER).inventory

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon thrown outside a fight leaves the hand and lies nowhere`() {
        // Given
        val run = DndState(listOf(fighter(PLAYER).copy(inventory = carrying(listOf(DAGGER)))))
        val expected = carrying(emptyList()) to null

        // When
        val thrown = run.after(DndEvent.WeaponThrown(PLAYER, DAGGER, Square(5, 9)))
        val actual = thrown.actors.getValue(PLAYER).inventory to thrown.combat

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `picking up the second weapon lying about takes it to hand, marks the turn and leaves the first`() {
        // Given
        val fight = aFightWithTheFighterCarrying(DAGGER, LONGSWORD).after(
            DndEvent.WeaponThrown(PLAYER, DAGGER, Square(5, 9)), DndEvent.WeaponThrown(PLAYER, LONGSWORD, Square(1, 1)),
        )
        val expected = Triple(
            carrying(listOf(LONGSWORD)), listOf(DndEvent.ItemPickedUp.MARK), listOf(Combat.Dropped(DAGGER, Square(5, 9), PLAYER)),
        )

        // When
        val picked = fight.after(DndEvent.ItemPickedUp(PLAYER, 1))
        val fighter = picked.actors.getValue(PLAYER)
        val actual = Triple(fighter.inventory, fighter.usedThisTurn, picked.combat?.dropped)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `picking up from a place where nothing lies changes nothing`() {
        // Given
        val fight = aFightWithTheFighterCarrying(DAGGER).after(DndEvent.WeaponThrown(PLAYER, DAGGER, Square(5, 9)))
        val expected = fight

        // When
        val actual = fight.after(DndEvent.ItemPickedUp(PLAYER, 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `as the fight ends what lies about goes back to whoever threw it`() {
        // Given
        val fight = aFightWithTheFighterCarrying(DAGGER, LONGSWORD).after(DndEvent.WeaponThrown(PLAYER, DAGGER, Square(5, 9)))
        val expected = carrying(listOf(LONGSWORD, DAGGER))

        // When
        val actual = fight.after(DndEvent.CombatEnded).actors.getValue(PLAYER).inventory

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon a goblin threw leaves the run with it as the fight ends`() {
        // Given
        val fight = aFight(fighter(PLAYER), goblin().copy(inventory = carrying(listOf(DAGGER))))
            .after(DndEvent.WeaponThrown(GOBLIN, DAGGER, Square(5, 9)))
        val expected = carrying(emptyList())

        // When
        val actual = fight.after(DndEvent.CombatEnded).actors.getValue(PLAYER).inventory

        // Then
        assertEquals(expected, actual)
    }
}
