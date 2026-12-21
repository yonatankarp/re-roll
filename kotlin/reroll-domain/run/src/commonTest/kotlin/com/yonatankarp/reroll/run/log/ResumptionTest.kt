package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.run.fixtures.D6
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Why taking a saved run up again was refused.
class ResumptionTest {
    @Test
    fun `a refusal keeps its findings when the callers list changes`() {
        // Given
        val given = mutableListOf<Resumption.Finding>(Resumption.Finding.NoRunStart, Resumption.Finding.StartedTwice)
        val refused = Resumption.Refused(given)
        val expected = listOf(Resumption.Finding.NoRunStart, Resumption.Finding.StartedTwice)

        // When
        given.reverse()
        given.removeLast()
        val actual = refused.findings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save cannot be refused for nothing`() {
        // Given
        val expected = "A save is refused for something"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Resumption.Refused(emptyList()) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save of the system being played cannot be found to be of another`() {
        // Given
        val expected = "A save of the system being played is of no other"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Resumption.Finding.AnotherSystem(D6, D6) }.message

        // Then
        assertEquals(expected, actual)
    }
}
