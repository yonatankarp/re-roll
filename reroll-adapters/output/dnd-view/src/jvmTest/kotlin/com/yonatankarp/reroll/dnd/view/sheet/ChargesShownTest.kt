package com.yonatankarp.reroll.dnd.view.sheet

import com.yonatankarp.reroll.dnd.shop.Merchant
import com.yonatankarp.reroll.dnd.shop.Shop
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.A_HUMMING_WAND
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.ShopChoice
import com.yonatankarp.reroll.dnd.system.SrdItems
import com.yonatankarp.reroll.dnd.system.WAND_RULEBOOK
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.dnd.view.DndView
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.ShippedWords
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// A charged item's charges shown by its name: on the sheet, each copy's left out of the seven a humming wand holds, and
// at a stall the first copy's, which is the one sold.

private val THE_WAND_VIEW = DndView(WAND_RULEBOOK, ShippedWords)

/** Hollis carrying [copies] humming wands, having spent [spent] charges from the first. */
private fun hollisWithWands(copies: Int, spent: Int): DndState {
    val found = HOLLIS_CHOSEN.apply(DndEvent.TreasureFound(ActorId.PLAYER, Coins.None, List(copies) { A_HUMMING_WAND }, emptyList()))
    return if (spent == 0) found else found.apply(DndEvent.ChargesSpent(ActorId.PLAYER, A_HUMMING_WAND, 0, spent))
}

/** The labels of the rows of Hollis's Equipment that name the wand, which the shipped words name by its id. */
private fun DndState.wandRows(): List<String> =
    THE_WAND_VIEW.party(this).first { it.actor == ActorId.PLAYER }.sections.first { it.title == "Equipment" }.rows
        .map { it.label }.filter { it.startsWith("$A_HUMMING_WAND") }

/** Tam's stall, where Hollis may sell a humming wand. */
private val TAM_BUYING_THE_WAND = ShopChoice(
    DndFrame.ShopStep(0, Shop(Merchant.of("Tam"), listOf(Shop.Stock(SrdItems.dagger)))),
    emptyList(),
    listOf(ShopChoice.Offer(A_HUMMING_WAND, "Humming Wand", Coins.of(500))),
)

private fun DndState.soldAs(): List<String>? = THE_WAND_VIEW.shop(
    Pending.OfSystem(Decision("moment", ActorId.PLAYER, "", TAM_BUYING_THE_WAND.options, TAM_BUYING_THE_WAND)),
    this,
)?.sell?.map { it.name }

class ChargesShownTest {
    @Test
    fun `a wand with five charges spent is shown with two of seven left`() {
        // Given
        val expected = listOf("$A_HUMMING_WAND (2 of 7 charges)")

        // When
        val actual = hollisWithWands(1, 5).wandRows()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a full wand is shown with all seven`() {
        // Given
        val expected = listOf("$A_HUMMING_WAND (7 of 7 charges)")

        // When
        val actual = hollisWithWands(1, 0).wandRows()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two wands are shown with each copy's charges in the order carried`() {
        // Given
        val expected = listOf("$A_HUMMING_WAND ×2 (4, 7 of 7 charges)")

        // When
        val actual = hollisWithWands(2, 3).wandRows()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wand at a stall is sold with the first copy's charges`() {
        // Given
        val expected = listOf("Humming Wand (4 of 7 charges)")

        // When
        val actual = hollisWithWands(2, 3).soldAs()

        // Then
        assertEquals(expected, actual)
    }
}
