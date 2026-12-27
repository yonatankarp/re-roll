package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.application.port.input.sound.Ambience
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Slug
import com.yonatankarp.reroll.yaml.content.Content
import kotlin.test.Test
import kotlin.test.assertEquals

// How scenes with no text are shown beside the story: a cave, which reads as nothing once a torch is lit, leads to a
// ledge with no text of its own, which reads as something once the torch is lit.
class EmptyTextsShownTest {
    private val adventure = anAdventureWith(
        "scenes.yaml",
        "- { id: start, text: The cave drips., ambience: cave, textVariants: [{ when: { kind: flag, flag: lit }, text: '' }], " +
            "choices: [{ label: On, effects: [{ kind: goto, scene: ledge }] }] }\n" +
            "- { id: ledge, text: '', textVariants: [{ when: { kind: flag, flag: lit }, text: You see far. }] }\n",
    )

    private val shown = when (val read = adventure.read()) {
        is Content.Read -> read.presentations.getValue(PluginId.of("a"))
        is Content.Refused -> error("Refused: ${read.issues}")
    }

    private val ledge = Scene.Id(requireNotNull(Slug.parse("ledge")))

    @Test
    fun `an empty text has no recorded reading while the texts beside it have theirs`() {
        // Given
        val expected = mapOf("The cave drips." to true, "" to false, "You see far." to true)

        // When
        val actual = expected.mapValues { (text, _) -> shown.reading(text) != null }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene with no text is heard as the place that led to it`() {
        // Given
        val expected = Ambience.Cave

        // When
        val actual = shown.ambience(ledge, "")

        // Then
        assertEquals(expected, actual)
    }
}
