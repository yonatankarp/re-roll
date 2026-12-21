package com.yonatankarp.reroll.dnd.view.moment

import com.yonatankarp.reroll.dnd.shop.Merchant
import com.yonatankarp.reroll.dnd.shop.Shop
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.GearChoice
import com.yonatankarp.reroll.dnd.system.ShopChoice
import com.yonatankarp.reroll.dnd.system.player
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// Hollis Brand's moments between the scenes: a find with no coins in it, and Tam's stall once the last of one ware and
// one of two of another are sold.

private val DAGGER = ContentId.parse("srd52:item/dagger")!!
private val POTION = ContentId.parse("srd52:item/potion-of-healing")!!
private val TAM = Merchant.of("Tam")

/** The player asked [resume]'s choice, its options as [resume] gives them. */
private fun asked(resume: DndResume, options: List<Option>): Pending<DndFrame, DndResume> =
    Pending.OfSystem(Decision("moment", ActorId.PLAYER, "", options, resume))

class MomentsTest {
    @Test
    fun `a find with no coins lists only the items found`() {
        // Given
        val found = GearChoice(DndFrame.GearStep(0, Coins.None, listOf(DAGGER)), emptyList())
        val expected = listOf("Dagger")

        // When
        val actual = THE_VIEW.card(asked(found, found.options), HOLLIS_CHOSEN)?.lines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ware whose last one was bought is sold out and one with one left says so`() {
        // Given
        val stall = Shop(TAM, listOf(Shop.Stock(POTION, quantity = 1), Shop.Stock(DAGGER, quantity = 2)))
        val choice = ShopChoice(DndFrame.ShopStep(2, stall), listOf(ShopChoice.Offer(DAGGER, "Dagger", Coins.of(200))), emptyList())
        val state = DndState(listOf(HOLLIS_CHOSEN.player), shopBought = mapOf(TAM to listOf(POTION, DAGGER)))
        val expected = listOf("Sold out", "1 left")

        // When
        val actual = THE_VIEW.shop(asked(choice, choice.options), state)?.buy?.map { it.note }

        // Then
        assertEquals(expected, actual)
    }
}
