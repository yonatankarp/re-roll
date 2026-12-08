package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.github.release.ReleaseKey
import java.nio.file.Files
import java.security.KeyPairGenerator
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals

// Whether a copy of the game looks for updates, with a release key made for the test unless a case says otherwise.
class UpdatesTest {
    private val releaseKey = Base64.getEncoder().encodeToString(KeyPairGenerator.getInstance("Ed25519").generateKeyPair().public.encoded)

    @Test
    fun `an installed game looks for updates`() {
        // Given
        val expected = true

        // When
        val actual = updatesOf("1.1.0", releaseKey) != null

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the release key built into the game is an Ed25519 public key`() {
        // Given
        val expected = true

        // When
        val actual = ReleaseKey.parse(RELEASE_KEY) != null && updatesOf("1.1.0") != null

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the release key built into the game is the owner's whose private half signs each release`() {
        // Given
        val expected = "MCowBQYDK2VwAyEA0BbgTTeaHI90vwqclUuwA+BOapaVgdRB887kRyV8H/g="

        // When
        val actual = RELEASE_KEY

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the newest release is looked for on github over https`() {
        // Given
        val expected = "https" to "github.com"

        // When
        val actual = LATEST.scheme to LATEST.host

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an installed game deletes at launch the installers earlier launches handed over`() {
        // Given
        val left = Files.createTempDirectory("re-roll-update")
        val expected = false

        // When
        updatesOf("1.1.0", releaseKey)
        val actual = Files.exists(left)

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
    fun `a release key that is not one turns updates off and never stops the game`() {
        // Given
        val keys = listOf("", "not base64!", Base64.getEncoder().encodeToString(KeyPairGenerator.getInstance("EC").generateKeyPair().public.encoded))
        val expected = keys.map { null }

        // When
        val actual = keys.map { updatesOf("1.1.0", it) }

        // Then
        assertEquals(expected, actual)
    }
}
