package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.shop.Shop
import com.yonatankarp.reroll.dnd.state.gold
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

// A run replayed from the same inputs asks the same: a find's gear step and a shop's wares compare by what they hold.

private val ARMOURY = with(SrdItems) { listOf(scaleMail, longsword, shield, potionOfHealing) }

class SameAskedTwiceTest {
    @Test
    fun `the gear step after the same find, asked twice, is the same decision`() {
        // Given
        val run = aRunAsHavingFound(SRD_FIGHTER, ARMOURY)
        val expected = run.foundStep(ARMOURY)

        // When
        val actual = run.foundStep(ARMOURY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wares of the same shop, shown twice, are the same decision`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withGold(gold(60))
        val expected = run.shownWares(TAMS_FRIENDLY_SHOP)

        // When
        val actual = run.shownWares(Shop(TAM, TAMS_STOCK.toList(), discount = 20))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the same answer to the same wares is the same frame`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withGold(gold(60))
        val answer = Option.Id("buy:${SrdItems.dagger}")
        val expected = run.shownWares(TAMS_SHOP).answered(answer)

        // When
        val actual = run.shownWares(TAMS_SHOP).answered(answer)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wares at another discount are another decision`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withGold(gold(60))
        val expected = run.shownWares(TAMS_SHOP)

        // When
        val actual = run.shownWares(TAMS_FRIENDLY_SHOP)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `the gear step after another find is another decision`() {
        // Given
        val run = aRunAsHavingFound(SRD_FIGHTER, ARMOURY)
        val expected = run.foundStep(ARMOURY)

        // When
        val actual = run.foundStep(ARMOURY.take(2))

        // Then
        assertNotEquals(expected, actual)
    }
}
