package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.fixtures.sceneId
import com.yonatankarp.reroll.application.port.input.sound.Ambience
import com.yonatankarp.reroll.application.port.input.sound.SoundPath
import kotlin.test.Test
import kotlin.test.assertEquals

// What an adventure's scenes sound like: the cellar door heard indoors while it stands shut and in the cave's echo
// once it is open, and the reading of its shut text recorded.
class PresentationSoundTest {
    private val shut = "The cellar door is shut fast."
    private val open = "The cellar door hangs open on the dark below."
    private val shutRead = SoundPath.of("plugins/adventures/haunted-house/narration/af_heart/500ec746a79e6.ogg")
    private val house = Presentation(
        emptyMap(), emptyMap(),
        mapOf(sceneId("cellar-door") to mapOf(shut to Ambience.Interior, open to Ambience.Cave)),
        mapOf(shut to shutRead),
    )

    @Test
    fun `a scene sounds as the text it reads as`() {
        // Given
        val expected = listOf(Ambience.Interior, Ambience.Cave)

        // When
        val actual = listOf(house.ambience(sceneId("cellar-door"), shut), house.ambience(sceneId("cellar-door"), open))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene is quiet in a text it never shows`() {
        // Given
        val expected = Ambience.None

        // When
        val actual = house.ambience(sceneId("cellar-door"), "The door is gone.")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene with no sounds of its own is quiet`() {
        // Given
        val expected = Ambience.None

        // When
        val actual = house.ambience(sceneId("hallway"), shut)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a text whose reading was recorded is read from where it is kept`() {
        // Given
        val expected = shutRead

        // When
        val actual = house.reading(shut)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a text with no recorded reading has none`() {
        // Given
        val expected: SoundPath? = null

        // When
        val actual = house.reading(open)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the sounds and readings are kept as given whatever becomes of the maps`() {
        // Given
        val heard = mutableMapOf(shut to Ambience.Interior)
        val ambiences = mutableMapOf(sceneId("cellar-door") to heard)
        val readings = mutableMapOf(shut to shutRead)
        val presentation = Presentation(emptyMap(), emptyMap(), ambiences, readings)
        heard.clear()
        ambiences.clear()
        readings.clear()
        val expected = Ambience.Interior to shutRead

        // When
        val actual = presentation.ambience(sceneId("cellar-door"), shut) to presentation.reading(shut)

        // Then
        assertEquals(expected, actual)
    }
}
