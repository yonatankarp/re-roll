package com.yonatankarp.reroll.desktop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// Each system's own setting for less motion, by what its question answers; a question it is not asked answers nothing.
class StillnessTest {
    @Test
    fun `each system asks for less motion only when its own setting says so`() {
        // Given
        val expected = mapOf(
            Triple("Mac OS X", MAC, "1\n") to true,
            Triple("Mac OS X", MAC, "0\n") to false,
            Triple("Mac OS X", MAC, null) to false,
            Triple("Mac OS X", GNOME, "false\n") to false,
            Triple("Windows 11", WINDOWS, "False\r\n") to true,
            Triple("Windows 11", WINDOWS, "True\r\n") to false,
            Triple("Windows 11", MAC, "1\n") to false,
            Triple("Linux", GNOME, "false\n") to true,
            Triple("Linux", GNOME, "true\n") to false,
            Triple("Linux", GNOME, null) to false,
            Triple("Linux", WINDOWS, "False\n") to false,
            Triple("FreeBSD", GNOME, "false\n") to false,
        )

        // When
        val actual = expected.keys.associateWith { (system, question, answer) ->
            stillAsked(system) { asked -> answer.takeIf { asked == question } }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a question no program answers is answered by nothing`() {
        // Given
        val noSuchProgram = listOf("re-roll-no-such-program")

        // When
        val actual = answered(noSuchProgram)

        // Then
        assertNull(actual)
    }
}
