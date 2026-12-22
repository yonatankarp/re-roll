package com.yonatankarp.reroll.desktop

import java.lang.ProcessBuilder.Redirect
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

// The system's opener as a process: how its answer is heard, and where what it writes goes.
class ThisComputerOpenerTest {
    @Test
    fun `an opener that ends at once is heard answering whether it worked`() {
        // Given
        val java = Path.of(System.getProperty("java.home"), "bin", "java").toString()
        val expected = listOf(0, 1)

        // When
        val actual = listOf(opened(listOf(java, "-version")), opened(listOf(java, "--no-such-option")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the system's opener runs with its output let go`() {
        // Given
        val expected = Redirect.DISCARD to Redirect.DISCARD

        // When
        val actual = opening(listOf("open", "https://github.com/o/r/releases/tag/kotlin-v1.2.0"))
            .let { it.redirectOutput() to it.redirectError() }

        // Then
        assertEquals(expected, actual)
    }
}
