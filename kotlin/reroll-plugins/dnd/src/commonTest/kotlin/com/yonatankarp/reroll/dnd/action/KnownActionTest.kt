package com.yonatankarp.reroll.dnd.action

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class KnownActionTest {
    @Test
    fun `a printed actions place is never below the first`() {
        // Given
        val table = listOf(
            -1 to "A printed action's place is 0 or more, not -1",
            Int.MIN_VALUE to "A printed action's place is 0 or more, not -2147483648",
        )
        val expected = table.map { (_, message) -> message }

        // When
        val actual = table.map { (index, _) ->
            assertFailsWith<IllegalArgumentException> { KnownAction.Id.Printed(index) }.message
        }

        // Then
        assertEquals(expected, actual)
    }
}
