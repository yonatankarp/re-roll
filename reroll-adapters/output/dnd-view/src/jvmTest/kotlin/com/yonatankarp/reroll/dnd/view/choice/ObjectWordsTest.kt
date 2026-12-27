package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.view.aCart
import com.yonatankarp.reroll.dnd.view.theRoadsideWith
import kotlin.test.Test
import kotlin.test.assertEquals

// Hollis Brand's turn at the roadside, with a cart on the road, Armor Class 15 and 18 Hit Points, called by its id.

private val THE_CART = aCart()
private val WITH_THE_LONGSWORD = KnownAction.Id.Wielded(srdItem("longsword"))

/** The roadside with the cart left at [hp] Hit Points. */
private fun theRoadsideWithTheCart(hp: Int): DndState = theRoadsideWith(THE_CART, hp)

class ObjectWordsTest {
    @Test
    fun `attacking an object names it and the weapon`() {
        // Given
        val expected = "Attack the supply cart with Longsword"

        // When
        val actual = wordsFor(TurnChoice.Smash(WITH_THE_LONGSWORD, THE_CART.id), theRoadsideWithTheCart(18))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `attacking an object its map names calls it by that name`() {
        // Given
        val named = aCart(name = "the quartermaster's cart")
        val expected = "Attack the quartermaster's cart with Longsword"

        // When
        val actual = wordsFor(TurnChoice.Smash(WITH_THE_LONGSWORD, named.id), theRoadsideWith(named))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `attacking an object is drawn among the attacks`() {
        // Given
        val expected = listOf("Attacks" to listOf("smash:weapon:srd52:item/longsword|supply-cart"))

        // When
        val actual = drawn(TurnChoice.Smash(WITH_THE_LONGSWORD, THE_CART.id), state = theRoadsideWithTheCart(18)).headings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the small print of an attack on an object tells its armor class and how broken it looks, then the weapon`() {
        // Given
        val expected = "AC 15, badly hurt"

        // When
        val actual = smallPrintAt(9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an object with more than half its hit points left looks hurt, not wounded`() {
        // Given
        val expected = "AC 15, hurt"

        // When
        val actual = smallPrintAt(10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an object not yet struck looks unhurt`() {
        // Given
        val expected = "AC 15, unhurt"

        // When
        val actual = smallPrintAt(18)

        // Then
        assertEquals(expected, actual)
    }

    /** The first paragraph of the small print of attacking the cart left at [hp] Hit Points. */
    private fun smallPrintAt(hp: Int): String? =
        drawn(TurnChoice.Smash(WITH_THE_LONGSWORD, THE_CART.id), state = theRoadsideWithTheCart(hp))
            .single().choices.single().detail?.substringBefore("\n\n")
}
