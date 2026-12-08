package com.yonatankarp.reroll.application.port.input.sound

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SoundPathTest {
    // The one kind of sound, its extension in any case, then each way a path could lead out of the storage or name no
    // sound: a bad part first, in the middle and last. A control character, the NUL that ends a name to some systems
    // or any other, names no file.
    @Test
    fun `a path is a sounds path when it names an ogg sound inside the storage`() {
        // Given
        val expected = mapOf(
            "plugins/adventures/goblin-ambush/narration/af_heart/bbabfafd9dc0d.ogg" to true,
            "page.ogg" to true,
            "a/b.OGG" to true,
            "a/.ogg" to true,
            "a/b.mp3" to false,
            "a/b.m4a" to false,
            "a/b.opus" to false,
            "a/b.ogg.txt" to false,
            "a/ogg" to false,
            "" to false,
            "/a/b.ogg" to false,
            "a//b.ogg" to false,
            "a/b.ogg/" to false,
            "../a/b.ogg" to false,
            "a/../b.ogg" to false,
            "a/./b.ogg" to false,
            "a/..ogg/.." to false,
            "a\\b.ogg" to false,
            "C:/a/b.ogg" to false,
            "a/c:b.ogg" to false,
            "a\u0000/b.ogg" to false,
            "a/b\tc/d.ogg" to false,
            "a/b.ogg\u0000.ogg" to false,
        )

        // When
        val actual = expected.keys.associateWith { SoundPath.parse(it) != null }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a path keeps what was written`() {
        // Given
        val expected = "plugins/adventures/goblin-ambush/narration/af_heart/bbabfafd9dc0d.ogg"

        // When
        val actual = SoundPath.of(expected).value

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a path that leads out of the storage cannot be made`() {
        // Given
        val expected = "Not a sound's path: ../page.ogg"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { SoundPath.of("../page.ogg") }.message

        // Then
        assertEquals(expected, actual)
    }
}
