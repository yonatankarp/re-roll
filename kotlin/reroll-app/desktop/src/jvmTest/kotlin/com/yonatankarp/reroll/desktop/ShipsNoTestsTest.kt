package com.yonatankarp.reroll.desktop

import kotlin.test.Test
import kotlin.test.assertEquals

// What the desktop game is built with leaves out the harness and the test rule system it wires, which the build alone
// could bring in without a line of the game naming them.
class ShipsNoTestsTest {
    /** Whether a class of [name] can be loaded beside the desktop game. */
    private fun loadable(name: String): Boolean = runCatching { Class.forName(name) }.isSuccess

    @Test
    fun `the desktop game is built without the test rule system`() {
        // Given
        val expected = false

        // When
        val actual = loadable("com.yonatankarp.reroll.fixtures.d6.D6System")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the desktop game is built without the harness`() {
        // Given
        val expected = false

        // When
        val actual = loadable("com.yonatankarp.reroll.headless.NumberedSeeds")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the desktop game is built with the rule systems it is installed with`() {
        // Given
        val expected = true

        // When
        val actual = loadable("com.yonatankarp.reroll.installed.InstalledKt")

        // Then
        assertEquals(expected, actual)
    }
}
