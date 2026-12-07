package com.yonatankarp.reroll.application.port.input.content

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PicturePathTest {
    // Each kind of picture, its extension in any case, then each way a path could lead out of the storage or name no
    // picture: a bad part first, in the middle and last. A control character, the NUL that ends a name to some systems
    // or any other, names no file.
    @Test
    fun `a path is a pictures path when it names a picture inside the storage`() {
        // Given
        val expected = mapOf(
            "plugins/adventures/goblin-ambush/assets/cover.webp" to true,
            "cover.png" to true,
            "a/b.jpg" to true,
            "a/b.jpeg" to true,
            "a/b.gif" to true,
            "a/Second.JPG" to true,
            "a/.png" to true,
            "a/b.WebP" to true,
            "a/b.svg" to false,
            "a/b.webp.txt" to false,
            "a/png" to false,
            "" to false,
            "/a/b.png" to false,
            "a//b.png" to false,
            "a/b.png/" to false,
            "../a/b.png" to false,
            "a/../b.png" to false,
            "a/./b.png" to false,
            "./b.png" to false,
            "a/..png/.." to false,
            "a\\b.png" to false,
            "C:/a/b.png" to false,
            "a/c:b.png" to false,
            "a\u0000/b.png" to false,
            "a/b\tc/d.png" to false,
            "a/b.png\u0000.png" to false,
            "a/b\u007f.png" to false,
        )

        // When
        val actual = expected.keys.associateWith { PicturePath.parse(it) != null }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a path keeps what was written`() {
        // Given
        val expected = "plugins/adventures/goblin-ambush/assets/cover.webp"

        // When
        val actual = PicturePath.of(expected).value

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a path that leads out of the storage cannot be made`() {
        // Given
        val expected = "Not a picture's path: ../cover.webp"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { PicturePath.of("../cover.webp") }.message

        // Then
        assertEquals(expected, actual)
    }
}
