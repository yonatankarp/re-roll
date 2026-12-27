package com.yonatankarp.reroll.save.run

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// One family of the save's own kinds: a name made twice would leave one of its readers unreachable.
class KindTableTest {
    @Test
    fun `a kind named twice in one family is refused`() {
        // Given
        val table = KindTable<String>()
        table.kind<String>("rested") { "first" }
        val expected = "The save already has a kind named rested"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { table.kind<String>("rested") { "second" } }.message

        // Then
        assertEquals(expected, actual)
    }
}
