package com.yonatankarp.reroll.desktop

import java.security.KeyPairGenerator
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals

// Whether a copy of the game looks for updates, with a release key made for the test.
class UpdatesTest {
    private val releaseKey = Base64.getEncoder().encodeToString(KeyPairGenerator.getInstance("Ed25519").generateKeyPair().public.encoded)

    @Test
    fun `an installed game with a release key looks for updates`() {
        // Given
        val expected = true

        // When
        val actual = updatesOf("1.1.0", releaseKey) != null

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a game run from its sources tells no version and never looks for updates`() {
        // Given
        val expected = null

        // When
        val actual = updatesOf(null, releaseKey)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a game whose launcher tells no version it reads never looks for updates`() {
        // Given
        val expected = null

        // When
        val actual = updatesOf("1.1", releaseKey)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a game built without a release key never looks for updates`() {
        // Given
        val expected = null

        // When
        val actual = updatesOf("1.1.0", key = null)

        // Then
        assertEquals(expected, actual)
    }
}
