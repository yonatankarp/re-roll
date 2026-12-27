package com.yonatankarp.reroll.desktop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.measureTimedValue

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

    @Test
    fun `a question that hangs is answered by nothing once its time is up`() {
        // Given
        val java = System.getProperty("java.home") + "/bin/java"
        val hanging = listOf(java, "-cp", System.getProperty("java.class.path"), Sleeper::class.java.name)

        // When
        val (actual, took) = measureTimedValue { answered(hanging, seconds = 1) }

        // Then
        assertNull(actual)
        assertTrue(took.inWholeSeconds < 20, "waited $took")
    }

    @Test
    fun `a warning beside the answer does not hide it`() {
        // Given
        val java = System.getProperty("java.home") + "/bin/java"
        val warned = listOf(java, "-cp", System.getProperty("java.class.path"), Warned::class.java.name)
        val expected = "false"

        // When
        val actual = answered(warned)

        // Then
        assertEquals(expected, actual)
    }
}
