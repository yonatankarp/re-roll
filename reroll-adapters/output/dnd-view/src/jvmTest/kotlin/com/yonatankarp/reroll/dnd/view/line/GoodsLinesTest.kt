package com.yonatankarp.reroll.dnd.view.line

import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.shop.Merchant
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.told
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// What the player is told of treasure, gold, trades and gear, and of a tool it lacks.

private val POTION = srdItem("potion-of-healing")
private val SCALE_MAIL = srdItem("scale-mail")
private val SHORTBOW = srdItem("shortbow")
private val THIEVES_TOOLS = srdItem("thieves-tools")
private val A_MERCHANT = Merchant.of("peddler")

class GoodsLinesTest {
    @Test
    fun `treasure found is told with its gold and each item`() {
        // Given
        val found = DndEvent.TreasureFound(ActorId.PLAYER, Coins.of(1200), listOf(POTION), emptyList())
        val expected = "Found: 12 gp, Potion of Healing."

        // When
        val actual = told(found, HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gold alone found is told`() {
        // Given
        val found = DndEvent.TreasureFound(ActorId.PLAYER, Coins.of(700), emptyList(), emptyList())
        val expected = "Found: 7 gp."

        // When
        val actual = told(found, HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `items alone found are told in the order found, stowed or not`() {
        // Given
        val found = DndEvent.TreasureFound(ActorId.PLAYER, Coins.None, listOf(SCALE_MAIL, SHORTBOW), listOf(SCALE_MAIL))
        val expected = "Found: Scale Mail, Shortbow."

        // When
        val actual = told(found, HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing found is not told`() {
        // Given
        val found = DndEvent.TreasureFound(ActorId.PLAYER, Coins.None, emptyList(), emptyList())

        // When
        val actual = told(found, HOLLIS_CHOSEN)

        // Then
        assertNull(actual)
    }

    @Test
    fun `an item used is told by its name`() {
        // Given
        val used = DndEvent.ItemUsed(ActorId.PLAYER, POTION)
        val expected = "Hollis Brand uses Potion of Healing."

        // When
        val actual = told(used, HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check not tried for want of a tool is told by the tool's name`() {
        // Given
        val missing = DndEvent.ToolMissing(ActorId.PLAYER, THIEVES_TOOLS)
        val expected = "Hollis Brand has no Thieves' Tools to do it with."

        // When
        val actual = told(missing, HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gold paid is counted out in each coin`() {
        // Given
        val paid = DndEvent.GoldSpent(Coins.of(1255))
        val expected = "The party pays 12 gp, 5 sp, 5 cp."

        // When
        val actual = told(paid, HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `silver alone paid is told in silver`() {
        // Given
        val paid = DndEvent.GoldSpent(Coins.of(30))
        val expected = "The party pays 3 sp."

        // When
        val actual = told(paid, HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing paid is told as no gold`() {
        // Given
        val paid = DndEvent.GoldSpent(Coins.None)
        val expected = "The party pays 0 gp."

        // When
        val actual = told(paid, HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item bought is told with its price`() {
        // Given
        val bought = DndEvent.Traded(ActorId.PLAYER, A_MERCHANT, SHORTBOW, Coins.of(2500), bought = true, stowed = true)
        val expected = "Hollis Brand buys Shortbow for 25 gp."

        // When
        val actual = told(bought, HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item sold is told with its price`() {
        // Given
        val sold = DndEvent.Traded(ActorId.PLAYER, A_MERCHANT, SCALE_MAIL, Coins.of(2505), bought = false, stowed = false)
        val expected = "Hollis Brand sells Scale Mail for 25 gp, 5 cp."

        // When
        val actual = told(sold, HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gear changed is told`() {
        // Given
        val changed = DndEvent.GearChanged(ActorId.PLAYER, emptyList())
        val expected = "Hollis Brand changes gear."

        // When
        val actual = told(changed, HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }
}
