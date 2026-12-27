package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private val PLAYER = ActorId.PLAYER

private val DRINK = DndEffect.Drink(SrdItems.potionOfHealing)

/** The fighter, at [hp] of its 12 Hit Points, carrying two Potions of Healing. */
private fun aFighterWithTwoPotions(hp: Int, deathSaves: Actor.DeathSaves = Actor.DeathSaves.None): DndState =
    aRunAs(SRD_FIGHTER).withFound(listOf(SrdItems.potionOfHealing, SrdItems.potionOfHealing))
        .withPlayer { it.copy(hp = hp, deathSaves = deathSaves) }

private fun drunk(amount: Int) = listOf(
    Occurrence.Own(DndEvent.Healed(PLAYER, amount)),
    Occurrence.Own(DndEvent.ItemUsed(PLAYER, SrdItems.potionOfHealing)),
)

class DrinkTest {
    @Test
    fun `a potion drunk heals its 2d4 + 2 and is used up`() {
        // Given
        val run = aFighterWithTwoPotions(hp = 5)
        val expected = drunk(7)

        // When
        val actual = run.applying(DRINK, ScriptedDice(listOf(3, 4))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing past the maximum is lost`() {
        // Given
        val run = aFighterWithTwoPotions(hp = 11)
        val expected = drunk(1)

        // When
        val actual = run.applying(DRINK, ScriptedDice(listOf(4, 4))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a potion that heals exactly the hit points missing heals all of them`() {
        // Given
        val run = aFighterWithTwoPotions(hp = 5)
        val expected = drunk(7)

        // When
        val actual = run.applying(DRINK, ScriptedDice(listOf(2, 3))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a potion drunk at full health heals nothing and is still used up`() {
        // Given
        val run = aFighterWithTwoPotions(hp = 12)
        val expected = drunk(0)

        // When
        val actual = run.applying(DRINK, ScriptedDice(listOf(2, 2))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a potion drunk above the maximum heals nothing and takes nothing away`() {
        // Given
        val run = aFighterWithTwoPotions(hp = 14)
        val expected = Pair(drunk(0), 14)

        // When
        val events = run.applying(DRINK, ScriptedDice(listOf(4, 4))).events
        val actual = Pair(events, run.after(events).player.hp)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying character that drinks is up again with its death saving throws cleared`() {
        // Given
        val run = aFighterWithTwoPotions(hp = 0, deathSaves = Actor.DeathSaves(1, 2))
        val expected = Pair(4, Actor.DeathSaves.None)

        // When
        val player = run.after(run.applying(DRINK, ScriptedDice(listOf(1, 1))).events).player
        val actual = Pair(player.hp, player.deathSaves)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `outside a fight a potion heals even what stops healing`() {
        // Given
        val noHealing = ActiveEffect(
            ActiveEffect.Source.of("test:wound"), ActorId("goblin"), ActiveEffect.What.Changes(Modifier.NoHealing),
            ActiveEffect.Lasts.UntilEnded,
        )
        val run = aFighterWithTwoPotions(hp = 3).withPlayer { it.copy(effects = listOf(noHealing)) }
        val expected = drunk(6)

        // When
        val actual = run.applying(DRINK, ScriptedDice(listOf(2, 2))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a potion in the pack can be drunk`() {
        // Given
        val potion = listOf(SrdItems.potionOfHealing)
        val run = aRunAs(SRD_FIGHTER).withFound(potion, stowed = potion).withPlayer { it.copy(hp = 5) }
        val expected = drunk(5)

        // When
        val actual = run.applying(DRINK, ScriptedDice(listOf(1, 2))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `drinking rolls its dice in order on seeded dice`() {
        // Given
        val run = aFighterWithTwoPotions(hp = 2)
        val expected = listOf(drunk(8), drunk(6))

        // When
        val actual = listOf(run.applying(DRINK, seeded("drink-1")).events, run.applying(DRINK, seeded("drink-2")).events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a potion not carried can't be drunk`() {
        // Given
        val run = aRunAs(SRD_FIGHTER)
        val expected = "player has no srd52:item/potion-of-healing to drink"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { run.applying(DRINK, ScriptedDice(listOf(1, 1))) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item that heals no one can't be drunk`() {
        // Given
        val run = aRunAs(SRD_FIGHTER)
        val expected = "player has no srd52:item/longsword to drink"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            run.applying(DndEffect.Drink(SrdItems.longsword), ScriptedDice(listOf(1, 1)))
        }.message

        // Then
        assertEquals(expected, actual)
    }
}
