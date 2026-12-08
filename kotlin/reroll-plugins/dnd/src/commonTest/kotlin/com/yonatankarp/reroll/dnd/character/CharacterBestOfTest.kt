package com.yonatankarp.reroll.dnd.character

import kotlin.test.Test
import kotlin.test.assertEquals

class CharacterBestOfTest {
    @Test
    fun `of armours worn the best counts wherever it is`() {
        // Given: chain mail (17 with Defense) first, in the middle and last among lighter armour
        val table = listOf(
            listOf(chainMail, leather) to 17,
            listOf(leather, chainMail, padded) to 17,
            listOf(leather, chainMail) to 17,
        )
        val expected = table.map { (_, ac) -> ac }

        // When
        val actual = table.map { (gear, _) -> theFighter(gear = gear).armorClass }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of shields held the best counts wherever it is`() {
        // Given: chain mail 16 and Defense 1, the shield of 2 first, in the middle and last beside bucklers of 1
        val table = listOf(
            listOf(chainMail, shield, buckler) to 19,
            listOf(chainMail, buckler, shield, buckler) to 19,
            listOf(chainMail, buckler, shield) to 19,
        )
        val expected = table.map { (_, ac) -> ac }

        // When
        val actual = table.map { (gear, _) -> theFighter(gear = gear).armorClass }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one untrained armour makes the rogue untrained wherever it is`() {
        // Given: chain mail first, in the middle and last among leather and padded armour
        val table = listOf(
            listOf(chainMail, leather) to true,
            listOf(leather, chainMail, padded) to true,
            listOf(leather, chainMail) to true,
        )
        val expected = table.map { (_, untrained) -> untrained }

        // When
        val actual = table.map { (gear, _) -> theRogue(gear = gear).untrainedArmor }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one armour too heavy slows wherever it is`() {
        // Given: Strength 12, chain mail first, in the middle and last among leather and padded armour
        val table = listOf(
            listOf(chainMail, leather) to 20,
            listOf(leather, chainMail, padded) to 20,
            listOf(leather, chainMail) to 20,
        )
        val expected = table.map { (_, speed) -> speed }

        // When
        val actual = table.map { (gear, _) -> theFighterWithStrength(10, gear).speed }

        // Then
        assertEquals(expected, actual)
    }
}
