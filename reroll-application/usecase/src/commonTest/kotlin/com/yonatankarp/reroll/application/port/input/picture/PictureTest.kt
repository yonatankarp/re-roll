package com.yonatankarp.reroll.application.port.input.picture

import kotlin.test.Test
import kotlin.test.assertEquals

class PictureTest {
    @Test
    fun `a picture keeps its bytes when the callers array changes`() {
        // Given
        val bytes = byteArrayOf(82, 73, 70, 70)
        val picture = Picture.Found(bytes)
        val expected = listOf<Byte>(82, 73, 70, 70)

        // When
        bytes[0] = 0
        val actual = picture.bytes.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `changing the bytes read leaves the picture as it was`() {
        // Given
        val picture = Picture.Found(byteArrayOf(82, 73, 70, 70))
        val expected = listOf<Byte>(82, 73, 70, 70)

        // When
        picture.bytes[0] = 0
        val actual = picture.bytes.toList()

        // Then
        assertEquals(expected, actual)
    }
}
