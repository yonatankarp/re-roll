package com.yonatankarp.reroll.importer.value

import com.yonatankarp.reroll.importer.approve.valueOf
import kotlin.test.Test
import kotlin.test.assertEquals

// Whether two values hold the same.
class SameTest {
    @Test
    fun `numbers are the same as numbers and a mapping whatever its order`() {
        // Given
        val expected = listOf(false, true, true, false, false, false)

        // When
        val actual = listOf(
            same(Value.Number(Double.NaN), Value.Number(Double.NaN)),
            same(Value.Number(-0.0), Value.Number(0.0)),
            same(valueOf("a: 1\nb: 2\n"), valueOf("b: 2\na: 1\n")),
            same(valueOf("a: 1\n"), valueOf("a: 1\nb: null\n")),
            same(valueOf("[1, 2]"), valueOf("[2, 1]")),
            same(Value.Null, null),
        )

        // Then
        assertEquals(expected, actual)
    }
}
