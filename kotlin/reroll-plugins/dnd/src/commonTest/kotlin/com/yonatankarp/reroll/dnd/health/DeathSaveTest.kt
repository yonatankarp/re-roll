package com.yonatankarp.reroll.dnd.health

import com.yonatankarp.reroll.dnd.dice.face
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DeathSaveTest {
    private class Row(val natural: Int, val total: Int, val expected: DeathSave)

    @Test
    fun `a twenty revives a one fails twice and otherwise ten or more succeeds`() {
        // Given
        val table = listOf(
            Row(natural = 20, total = 20, expected = DeathSave.Revived),
            Row(natural = 20, total = 5, expected = DeathSave.Revived),
            Row(natural = 20, total = 25, expected = DeathSave.Revived),
            Row(natural = 1, total = 1, expected = DeathSave.Failures(2)),
            Row(natural = 1, total = 15, expected = DeathSave.Failures(2)),
            Row(natural = 1, total = 10, expected = DeathSave.Failures(2)),
            Row(natural = 2, total = 9, expected = DeathSave.Failures(1)),
            Row(natural = 2, total = 10, expected = DeathSave.Success),
            Row(natural = 2, total = 2, expected = DeathSave.Failures(1)),
            Row(natural = 9, total = 9, expected = DeathSave.Failures(1)),
            Row(natural = 9, total = 10, expected = DeathSave.Success),
            Row(natural = 10, total = 10, expected = DeathSave.Success),
            Row(natural = 10, total = 9, expected = DeathSave.Failures(1)),
            Row(natural = 11, total = 11, expected = DeathSave.Success),
            Row(natural = 19, total = 19, expected = DeathSave.Success),
            Row(natural = 19, total = 25, expected = DeathSave.Success),
            Row(natural = 19, total = 9, expected = DeathSave.Failures(1)),
            Row(natural = 5, total = 10, expected = DeathSave.Success),
            Row(natural = 12, total = 9, expected = DeathSave.Failures(1)),
            Row(natural = 15, total = 0, expected = DeathSave.Failures(1)),
            Row(natural = 3, total = -2, expected = DeathSave.Failures(1)),
        )
        val expected = table.map { it.expected }

        // When
        val actual = table.map { DeathSave.of(face(it.natural), it.total) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save fails once or twice and no other number of times`() {
        // Given
        val refused = listOf(0, 3, -1)
        val expected = refused.map { "A Death Saving Throw fails once or twice, not $it times" }

        // When
        val actual = refused.map { count ->
            assertFailsWith<IllegalArgumentException> { DeathSave.Failures(count) }.message
        }

        // Then
        assertEquals<List<String?>>(expected, actual)
    }
}
