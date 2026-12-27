package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Slug
import com.yonatankarp.reroll.yaml.content.Content
import kotlin.test.Test
import kotlin.test.assertEquals

private fun scene(text: String) = Scene.Id(requireNotNull(Slug.parse(text)))

// How an adventure's scenes are shown beside its story: the adventure a, whose gate is titled and painted, whose hall
// writes no title and whose notes are a picture of no kind a painting is read as, a page of text.
class ScenePresentationTest {
    private val adventure = anAdventure(
        mapOf(
            "scenes.yaml" to
                "- { id: start, title: The Gate, art: assets/gate.webp, text: S, choices: [{ label: In, effects: [{ kind: goto, scene: hall }] }] }\n" +
                "- { id: hall, art: assets/notes.txt, text: H }\n",
        ),
    ) {
        file("$A/assets/gate.webp")
        file("$A/assets/notes.txt")
    }

    private val shown = when (val read = adventure.read()) {
        is Content.Read -> read.presentations.getValue(PluginId.of("a"))
        is Content.Refused -> error("Refused: ${read.issues}")
    }

    @Test
    fun `a scene that writes a title is shown by it`() {
        // Given
        val expected = "The Gate"

        // When
        val actual = shown.title(scene("start"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene that writes no title is shown by its name`() {
        // Given
        val expected = "Hall"

        // When
        val actual = shown.title(scene("hall"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scenes painting is read from under its plugins folder`() {
        // Given
        val expected = PicturePath.of("$A/assets/gate.webp")

        // When
        val actual = shown.picture(scene("start"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scenes picture that is no painting shows nothing`() {
        // Given
        val expected: PicturePath? = null

        // When
        val actual = shown.picture(scene("hall"))

        // Then
        assertEquals(expected, actual)
    }
}
