package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.shop.Merchant
import com.yonatankarp.reroll.dnd.system.A_HUMMING_WAND
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.WAND_RULEBOOK
import com.yonatankarp.reroll.dnd.system.aRunAs
import com.yonatankarp.reroll.dnd.system.chargesLeft
import com.yonatankarp.reroll.dnd.system.withPlayer
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The charges a charged item has spent are kept by the copy it carries, in the order it came by them: a copy that
// leaves takes its own with it, and one that comes has all of its seven.

private val PLAYER = ActorId.PLAYER
private val A_PEDDLER = Merchant.of("Tam the Peddler")

// A run as the fighter carrying two humming wands, the first having spent [first] charges and the second [second].
private fun carryingTwoWands(first: Int, second: Int): DndState = aRunAs(SRD_FIGHTER).withPlayer {
    it.copy(
        inventory = Actor.Inventory(listOf(A_HUMMING_WAND, A_HUMMING_WAND), emptyList()),
        chargesSpent = mapOf(A_HUMMING_WAND to listOf(first, second)),
    )
}

// A run as the fighter with one humming wand at hand, having spent [spent] charges.
private fun carryingAWandAtHand(spent: Int): DndState = aRunAs(SRD_FIGHTER).withPlayer {
    it.copy(inventory = Actor.Inventory(listOf(A_HUMMING_WAND), emptyList()), chargesSpent = mapOf(A_HUMMING_WAND to listOf(spent)))
}

private fun DndState.wandsLeft(): List<Int> = actors.getValue(PLAYER).chargesLeft(A_HUMMING_WAND, WAND_RULEBOOK)

private fun selling(bought: Boolean = false) =
    DndEvent.Traded(PLAYER, A_PEDDLER, A_HUMMING_WAND, Coins.None, bought = bought, stowed = false)

class ChargesFollowTheCopyTest {
    @Test
    fun `selling a wand takes the first copy with its charges`() {
        // Given
        val expected = listOf(6)

        // When
        val actual = carryingTwoWands(3, 1).apply(selling()).wandsLeft()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wand bought comes with all its charges after those carried`() {
        // Given
        val expected = listOf(4, 6, 7)

        // When
        val actual = carryingTwoWands(3, 1).apply(selling(bought = true)).wandsLeft()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wand bought for the pack goes before the one at hand, which keeps its charges`() {
        // Given: the copies stowed are the first carried
        val expected = listOf(7, 2)

        // When
        val actual = carryingAWandAtHand(spent = 5)
            .apply(DndEvent.Traded(PLAYER, A_PEDDLER, A_HUMMING_WAND, Coins.None, bought = true, stowed = true)).wandsLeft()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wand found for the pack goes before the one at hand, which keeps its charges`() {
        // Given: the copies stowed are the first carried
        val expected = listOf(7, 2)

        // When
        val actual = carryingAWandAtHand(spent = 5)
            .apply(DndEvent.TreasureFound(PLAYER, Coins.None, listOf(A_HUMMING_WAND), listOf(A_HUMMING_WAND))).wandsLeft()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two wands found for the pack at once both go before the empty one at hand`() {
        // Given: the copies stowed are the first carried
        val expected = listOf(7, 7, 0)

        // When
        val actual = carryingAWandAtHand(spent = 7)
            .apply(DndEvent.TreasureFound(PLAYER, Coins.None, listOf(A_HUMMING_WAND, A_HUMMING_WAND), listOf(A_HUMMING_WAND, A_HUMMING_WAND)))
            .wandsLeft()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wand used up by its copy takes that copy's charges`() {
        // Given
        val expected = listOf(4)

        // When
        val actual = carryingTwoWands(3, 1).apply(DndEvent.ItemUsed(PLAYER, A_HUMMING_WAND, 1)).wandsLeft()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wand regaining all it spent beside a full one keeps no charges spent`() {
        // Given
        val expected = emptyMap<ContentId, List<Int>>()

        // When
        val actual = carryingTwoWands(0, 2).apply(DndEvent.ChargesRegained(PLAYER, A_HUMMING_WAND, 1, 2)).actors.getValue(PLAYER).chargesSpent

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wand regaining more than it spent is refused`() {
        // Given
        val expected = "player's a:item/humming-wand regains more charges than it spent"

        // When
        val actual = assertFailsWith<Refusal> { carryingTwoWands(0, 2).apply(DndEvent.ChargesRegained(PLAYER, A_HUMMING_WAND, 1, 3)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spending from a copy not carried is refused`() {
        // Given
        val expected = "player carries no copy 2 of a:item/humming-wand"

        // When
        val actual = assertFailsWith<Refusal> { carryingTwoWands(0, 2).apply(DndEvent.ChargesSpent(PLAYER, A_HUMMING_WAND, 2, 1)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `using up a copy not carried is refused`() {
        // Given
        val expected = "player carries no copy 2 of a:item/humming-wand"

        // When
        val actual = assertFailsWith<Refusal> { carryingTwoWands(0, 2).apply(DndEvent.ItemUsed(PLAYER, A_HUMMING_WAND, 2)) }.message

        // Then
        assertEquals(expected, actual)
    }
}
