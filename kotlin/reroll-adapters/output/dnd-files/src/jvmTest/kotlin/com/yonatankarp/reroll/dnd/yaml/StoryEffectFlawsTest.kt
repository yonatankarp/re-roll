package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// What the author is told of a D&D effect or predicate written wrong: each thing wrong at its place, in the order its
// keys are read, then the keys none reads.
class StoryEffectFlawsTest {
    @Test
    fun `an effect of no keys is written with none`() {
        // Given
        val expected = listOf("dnd5.5e:grantInspiration: Unrecognized key: \"a\"")

        // When
        val actual = doing("dnd5.5e:grantInspiration", "{ a: 1 }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `treasure is told each bad amount and item, then its unknown keys`() {
        // Given
        val expected = listOf(
            "dnd5.5e:treasure.gold: Too small: expected number to be >=0",
            "dnd5.5e:treasure.items.0: Invalid input",
            "dnd5.5e:treasure.items.1: must look like plugin:kind/name",
            "dnd5.5e:treasure.goldEach: Invalid input: expected int, received number",
            "dnd5.5e:treasure: Unrecognized key: \"zeta\"",
        )

        // When
        val actual = doing(
            "dnd5.5e:treasure",
            "{ gold: -1, items: ['srd52:monster/goblin-warrior', 'x'], goldEach: 1.5, zeta: 1 }",
        ).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `treasure holds no more gold pieces than coins can count`() {
        // Given
        val expected = listOf("dnd5.5e:treasure.gold: Too big: expected number to be <=21474836")

        // When
        val actual = doing("dnd5.5e:treasure", "{ gold: 21474837 }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gold spent is a whole number of 1 or more`() {
        // Given
        val expected = listOf(
            "dnd5.5e:spendGold.gold: Too small: expected number to be >=1",
            "dnd5.5e:spendGold.gold: Invalid input: expected number, received undefined",
        )

        // When
        val actual = doing("dnd5.5e:spendGold", "{ gold: 0 }").told() + doing("dnd5.5e:spendGold", "{}").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shop has a merchant, something in stock and a discount of at most 100`() {
        // Given
        val expected = listOf(
            "dnd5.5e:shop.merchant: Too small: expected string to have >=1 characters",
            "dnd5.5e:shop.stock: Too small: expected array to have >=1 items",
            "dnd5.5e:shop.discount: Too big: expected number to be <=100",
        )

        // When
        val actual = doing("dnd5.5e:shop", "{ merchant: '', stock: [], discount: 101 }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a merchant has a name of more than spaces and stocks at least one of each item`() {
        // Given
        val expected = listOf(
            "dnd5.5e:shop.merchant: must not be blank",
            "dnd5.5e:shop.stock.0.quantity: Too small: expected number to be >=1",
        )

        // When
        val actual = doing("dnd5.5e:shop", "{ merchant: '  ', stock: [{ item: 'srd52:item/dagger', quantity: 0 }] }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each item in stock is told its bad price and its unknown keys at its place`() {
        // Given
        val expected = listOf(
            "dnd5.5e:shop.stock.1.price: Too small: expected number to be >=0",
            "dnd5.5e:shop.stock.1: Unrecognized key: \"zeta\"",
        )

        // When
        val actual = doing(
            "dnd5.5e:shop",
            "{ merchant: Tam, stock: [{ item: 'srd52:item/dagger', price: 2 }, " +
                "{ item: 'srd52:item/shield', price: -1, zeta: 2 }] }",
        ).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item in stock is named by a content id and a discount is whole`() {
        // Given
        val expected = listOf(
            "dnd5.5e:shop.stock.0.item: must look like plugin:kind/name",
            "dnd5.5e:shop.discount: Invalid input: expected int, received number",
        )

        // When
        val actual = doing("dnd5.5e:shop", "{ merchant: Tam, stock: [{ item: x }], discount: 2.5 }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stock price is no more gold pieces than coins can count`() {
        // Given
        val expected = listOf("dnd5.5e:shop.stock.0.price: Too big: expected number to be <=21474836")

        // When
        val actual = doing("dnd5.5e:shop", "{ merchant: Tam, stock: [{ item: 'srd52:item/dagger', price: 21474836.01 }] }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the side caught unaware is the party or the enemies`() {
        // Given
        val expected = listOf("dnd5.5e:surprise.side: Invalid option: expected one of \"party\"|\"enemies\"")

        // When
        val actual = doing("dnd5.5e:surprise", "{ side: enemy }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an award is 1 experience point or more`() {
        // Given
        val expected = listOf("dnd5.5e:awardXp.amount: Too small: expected number to be >=1")

        // When
        val actual = doing("dnd5.5e:awardXp", "{ amount: 0 }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a potion drunk is named by a content id and nothing else is written`() {
        // Given
        val expected = listOf(
            "dnd5.5e:drink.item: must look like plugin:kind/name",
            "dnd5.5e:drink: Unrecognized key: \"zeta\"",
            "dnd5.5e:drink.item: Invalid input: expected string, received undefined",
        )

        // When
        val actual = doing("dnd5.5e:drink", "{ item: potion }").told() +
            doing("dnd5.5e:drink", "{ item: 'srd52:item/potion-of-healing', zeta: 1 }").told() +
            doing("dnd5.5e:drink", "{}").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gold asked for is a whole number of 1 or more`() {
        // Given
        val expected = listOf(
            "dnd5.5e:hasGold.atLeast: Too small: expected number to be >=1",
            "dnd5.5e:hasGold.atLeast: Invalid input: expected int, received number",
        )

        // When
        val actual = asking("dnd5.5e:hasGold", "{ atLeast: 0 }").told() + asking("dnd5.5e:hasGold", "{ atLeast: 1.5 }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `heroic inspiration is asked about with no keys`() {
        // Given
        val expected = listOf("dnd5.5e:hasInspiration: Unrecognized key: \"a\"")

        // When
        val actual = asking("dnd5.5e:hasInspiration", "{ a: 1 }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an effect or a predicate d&d does not have is told so`() {
        // Given
        val expected = listOf(
            "system dnd5.5e has no story effect \"dnd5.5e:nap\"",
            "system dnd5.5e has no predicate \"dnd5.5e:isTall\"",
        )

        // When
        val actual = doing("dnd5.5e:nap", "{}").told() + asking("dnd5.5e:isTall", "{}").told()

        // Then
        assertEquals(expected, actual)
    }
}
