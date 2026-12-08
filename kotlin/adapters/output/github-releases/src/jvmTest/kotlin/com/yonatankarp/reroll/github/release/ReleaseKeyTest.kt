package com.yonatankarp.reroll.github.release

import java.security.KeyPairGenerator
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals

// Checking an installer against the release key, with a key made for each test.
class ReleaseKeyTest {
    private val releaseKey = ThrowawayKey()
    private val installer = "the Re-roll 1.2.0 installer".encodeToByteArray()

    @Test
    fun `an installer signed with the release key is accepted`() {
        // Given
        val signature = releaseKey.sign(installer)
        val expected = true

        // When
        val actual = ReleaseKey.of(releaseKey.public).signs(installer, signature)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an installer with one byte changed after signing is refused`() {
        // Given
        val signature = releaseKey.sign(installer)
        val tampered = installer.copyOf().also { it[it.lastIndex] = (it.last() + 1).toByte() }
        val expected = false

        // When
        val actual = ReleaseKey.of(releaseKey.public).signs(tampered, signature)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an installer signed with another key is refused`() {
        // Given
        val signature = ThrowawayKey().sign(installer)
        val expected = false

        // When
        val actual = ReleaseKey.of(releaseKey.public).signs(installer, signature)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a signature that is no signature is refused and never thrown`() {
        // Given
        val signatures = listOf("not base64!", "", Base64.getEncoder().encodeToString(ByteArray(12)))
        val expected = signatures.map { false }

        // When
        val actual = signatures.map { ReleaseKey.of(releaseKey.public).signs(installer, it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a key that is not an Ed25519 public key is no release key`() {
        // Given
        val notOne = listOf(
            "not base64!",
            Base64.getEncoder().encodeToString("an ed25519 key".encodeToByteArray()),
            Base64.getEncoder().encodeToString(KeyPairGenerator.getInstance("EC").generateKeyPair().public.encoded),
        )
        val expected = notOne.map { null }

        // When
        val actual = notOne.map(ReleaseKey::parse)

        // Then
        assertEquals(expected, actual)
    }
}
