package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// An amount's `min`, beside its `dice` and `bonus`, is the least its whole total comes to. A healing amount is compared
// as its doubled average, worked out for ACreature (Dexterity 16, +3).
class AmountLeastReadTest {
    private val file = "equipment/e.yaml"

    private fun healingOf(amount: String) = "{ id: 'a:item/x', name: X, type: gear, healing: $amount }"

    private fun healing(amount: String): Int? = readOf<EquipmentEntry>(file, "a:item/x", healingOf(amount)).item.healing?.doubledAverage(ACreature)

    @Test
    fun `a least on the total floors dice and bonus together`() {
        // Given
        val expected = listOf(6, 1)

        // When
        val actual = listOf("{ dice: 1d4, bonus: { base: -2 }, min: 3 }", "{ dice: 1d4, bonus: { base: -2 } }").map(::healing)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a least on the total below the amount changes nothing`() {
        // Given
        val expected = 11

        // When
        val actual = healing("{ dice: 1d4, bonus: { add: [{ kind: abilityMod, ability: dex }] }, min: 1 }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a least on the bonus still floors the bonus alone`() {
        // Given
        val expected = 7

        // When
        val actual = healing("{ dice: 1d4, bonus: { base: -2, min: 1 } }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a least of 0 is read`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = toldOf(file, healingOf("{ dice: 1d4, bonus: { base: -10 }, min: 0 }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a negative least is refused`() {
        // Given
        val expected = listOf("0.healing.min: must be at least 0")

        // When
        val actual = toldOf(file, healingOf("{ dice: 1d4, min: -1 }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a least that is text or not whole is refused`() {
        // Given
        val expected = listOf("0.healing.min: expected a number, found text", "1.healing.min: must be a whole number")

        // When
        val actual = toldOf(file, healingOf("{ dice: 1d4, min: one }"), healingOf("{ dice: 1d4, min: 1.5 }").replace("a:item/x", "a:item/y"))

        // Then
        assertEquals(expected, actual)
    }
}
