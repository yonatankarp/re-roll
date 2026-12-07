package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.Gallery
import com.yonatankarp.reroll.application.port.input.content.Picture
import com.yonatankarp.reroll.application.port.input.content.PicturePath
import kotlin.test.Test
import kotlin.test.assertEquals

class ReadPictureTest {
    private val cover = PicturePath.of("plugins/adventures/goblin-ambush/assets/cover.webp")
    private val chief = PicturePath.of("plugins/adventures/goblin-ambush/assets/goblin-chief.webp")
    private val gallery = Gallery(mapOf(cover to byteArrayOf(82, 73, 70, 70), chief to byteArrayOf(1, 2)))

    @Test
    fun `a picture there is read as its bytes`() {
        // Given
        val expected = listOf<Byte>(82, 73, 70, 70)

        // When
        val actual = when (val picture = ReadPictureService(gallery)(cover)) {
            is Picture.Found -> picture.bytes.toList()
            Picture.Missing -> emptyList()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a picture that is not there is missing`() {
        // Given
        val expected = Picture.Missing

        // When
        val actual = ReadPictureService(gallery)(PicturePath.of("plugins/adventures/goblin-ambush/assets/map.png"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the picture is read from the path asked for`() {
        // Given
        val expected = listOf(chief)

        // When
        ReadPictureService(gallery)(chief)
        val actual = gallery.asked

        // Then
        assertEquals(expected, actual)
    }
}
