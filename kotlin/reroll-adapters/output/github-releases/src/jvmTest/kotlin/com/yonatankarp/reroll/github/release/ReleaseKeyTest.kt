package com.yonatankarp.reroll.github.release

import java.security.KeyPairGenerator
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals

// Checking a release's latest.json against the release key, with a key made for each test.
class ReleaseKeyTest {
    private val releaseKey = ThrowawayKey()
    private val key = requireNotNull(ReleaseKey.parse(releaseKey.public))
    private val listing = """{"version": "1.2.0", "platforms": {}}""".encodeToByteArray()

    @Test
    fun `a latest json signed with the release key is accepted`() {
        // Given
        val signature = releaseKey.sign(listing)
        val expected = true

        // When
        val actual = key.signs(listing, signature)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a latest json with one byte changed after signing is refused`() {
        // Given
        val signature = releaseKey.sign(listing)
        val tampered = listing.copyOf().also { it[it.lastIndex] = (it.last() + 1).toByte() }
        val expected = false

        // When
        val actual = key.signs(tampered, signature)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a latest json signed with another key is refused`() {
        // Given
        val signature = ThrowawayKey().sign(listing)
        val expected = false

        // When
        val actual = key.signs(listing, signature)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a signature that is no signature is refused and never thrown`() {
        // Given
        val signatures = listOf(ByteArray(0), ByteArray(12), ByteArray(64), "not a signature".encodeToByteArray())
        val expected = signatures.map { false }

        // When
        val actual = signatures.map { key.signs(listing, it) }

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
