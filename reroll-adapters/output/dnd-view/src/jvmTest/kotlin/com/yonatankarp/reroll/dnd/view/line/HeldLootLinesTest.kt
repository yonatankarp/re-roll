package com.yonatankarp.reroll.dnd.view.line

import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.ALLY
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.hollisWithAClericCompanion
import com.yonatankarp.reroll.dnd.view.told
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// What the journal tells of the loot the companions win while the hero, Hollis Brand, is set apart, kept for them
// until no one is left apart and they take it up. The companion beside them is the cleric pregen, Dara Wynn.

private val POTION = srdItem("potion-of-healing")
private val SCALE_MAIL = srdItem("scale-mail")
private val SHORTBOW = srdItem("shortbow")

private val SET_APART = DndEvent.ApartChanged(ActorId.PLAYER, apart = true)
private val BROUGHT_BACK = DndEvent.ApartChanged(ActorId.PLAYER, apart = false)

/** The loot of one fight won while the player's character is away: [gold] copper and the [items]. */
private fun lootHeld(gold: Int, vararg items: ContentId) =
    DndEvent.TreasureFound(ActorId.PLAYER, if (gold == 0) Coins.None else Coins.of(gold), items.toList(), emptyList(), held = true)

/** Hollis set apart from the party, with the loot of each of [fights] held for them. */
private fun hollisApartHolding(vararg fights: DndEvent.TreasureFound, from: DndState = HOLLIS_CHOSEN): DndState =
    fights.fold(from.apply(SET_APART), DndState::apply)

class HeldLootLinesTest {
    @Test
    fun `gold alone won while the hero is away is told kept for them`() {
        // Given
        val expected = "The party keeps for Hollis Brand: 7 gp."

        // When
        val actual = told(lootHeld(700), hollisApartHolding())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `items alone won while the hero is away are told kept for them in the order won`() {
        // Given
        val expected = "The party keeps for Hollis Brand: Scale Mail, Shortbow."

        // When
        val actual = told(lootHeld(0, SCALE_MAIL, SHORTBOW), hollisApartHolding())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gold and items won while the hero is away are told kept for them, the gold first`() {
        // Given
        val expected = "The party keeps for Hollis Brand: 12 gp, Potion of Healing."

        // When
        val actual = told(lootHeld(1200, POTION), hollisApartHolding())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero rejoining with no one else apart releases and takes up the loot of every fight held for them, added up`() {
        // Given
        val before = hollisApartHolding(lootHeld(1200, POTION), lootHeld(500, SHORTBOW))
        val expected = "Hollis Brand rejoins the party and takes: 17 gp, Potion of Healing, Shortbow."

        // When
        val actual = told(BROUGHT_BACK, before)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero rejoining takes up the same item found in two fights twice`() {
        // Given
        val before = hollisApartHolding(lootHeld(1200, POTION), lootHeld(500, POTION))
        val expected = "Hollis Brand rejoins the party and takes: 17 gp, Potion of Healing, Potion of Healing."

        // When
        val actual = told(BROUGHT_BACK, before)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion set apart while loot is held for the hero is told set apart`() {
        // Given
        val before = hollisApartHolding(lootHeld(1200, POTION), from = hollisWithAClericCompanion())
        val expected = "Dara Wynn is set apart from the party."

        // When
        val actual = told(DndEvent.ApartChanged(ALLY, apart = true), before)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero rejoining with nothing held is told only rejoining`() {
        // Given
        val expected = "Hollis Brand rejoins the party."

        // When
        val actual = told(BROUGHT_BACK, hollisApartHolding())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion rejoining that leaves the loot held for the hero is told only rejoining`() {
        // Given
        val before = hollisApartHolding(lootHeld(1200, POTION), from = hollisWithAClericCompanion())
            .apply(DndEvent.ApartChanged(ALLY, apart = true))
        val expected = "Dara Wynn rejoins the party."

        // When
        val actual = told(DndEvent.ApartChanged(ALLY, apart = false), before)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion rejoining after the hero releases the loot held and is told the hero takes it`() {
        // Given
        val before = hollisApartHolding(lootHeld(1200, POTION), from = hollisWithAClericCompanion())
            .apply(DndEvent.ApartChanged(ALLY, apart = true))
            .apply(BROUGHT_BACK)
        val expected = "Dara Wynn rejoins the party, and Hollis Brand takes: 12 gp, Potion of Healing."

        // When
        val actual = told(DndEvent.ApartChanged(ALLY, apart = false), before)

        // Then
        assertEquals(expected, actual)
    }
}
