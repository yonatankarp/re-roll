package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.fixtures.sceneId
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import kotlin.test.Test
import kotlin.test.assertEquals

// How an adventure shows its scenes: the safe road titled, the village and the dark hollow not.
class PresentationTest {
    @Test
    fun `a scene that writes a title is shown by it`() {
        // Given
        val presentation = Presentation(mapOf(sceneId("safe-road") to "The Road Is Safe"), emptyMap())
        val expected = "The Road Is Safe"

        // When
        val actual = presentation.title(sceneId("safe-road"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene of several words without a title is shown by its name with spaces and a capital`() {
        // Given
        val presentation = Presentation(emptyMap(), emptyMap())
        val expected = "Dark hollow"

        // When
        val actual = presentation.title(sceneId("dark-hollow"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene of one word without a title is shown by its name with a capital`() {
        // Given
        val presentation = Presentation(emptyMap(), emptyMap())
        val expected = "Village"

        // When
        val actual = presentation.title(sceneId("village"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the titles and paintings are kept as given whatever becomes of the maps`() {
        // Given
        val titles = mutableMapOf(sceneId("safe-road") to "The Road Is Safe")
        val pictures = mutableMapOf(sceneId("road") to PicturePath.of("road.webp"))
        val presentation = Presentation(titles, pictures)
        titles.clear()
        pictures.clear()
        val expected = "The Road Is Safe" to PicturePath.of("road.webp")

        // When
        val actual = presentation.title(sceneId("safe-road")) to presentation.picture(sceneId("road"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `linking the books keeps the adventure's map`() {
        // Given
        val expected = PicturePath.of("plugins/adventures/lighthouse/assets/chart.webp")
        val presentation = Presentation(emptyMap(), emptyMap(), map = expected)

        // When
        val actual = presentation.linking { emptyList() }.map

        // Then
        assertEquals(expected, actual)
    }
}
