package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DndEventTest {
    @Test
    fun `damage is never below 0`() {
        // Given
        val expected = "Damage can't be -1"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { damaged(HERO, -1) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no damage and the largest are damage`() {
        // Given
        val table = listOf(0, Int.MAX_VALUE)
        val expected = table

        // When
        val actual = table.map { damaged(HERO, it).amount }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing is never below 0`() {
        // Given
        val expected = "Healing can't be -1"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { DndEvent.Healed(HERO, -1) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no healing and the largest are healing`() {
        // Given
        val table = listOf(0, Int.MAX_VALUE)
        val expected = table

        // When
        val actual = table.map { DndEvent.Healed(HERO, it).amount }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `temporary hit points gained are never below 0`() {
        // Given
        val expected = "Temporary Hit Points can't be -1"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { DndEvent.TempHpGained(HERO, -1) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no temporary hit points and the largest are gained`() {
        // Given
        val table = listOf(0, Int.MAX_VALUE)
        val expected = table

        // When
        val actual = table.map { DndEvent.TempHpGained(HERO, it).amount }

        // Then
        assertEquals(expected, actual)
    }
}
