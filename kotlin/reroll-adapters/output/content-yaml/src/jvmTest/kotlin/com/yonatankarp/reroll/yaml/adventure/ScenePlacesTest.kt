package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.application.port.input.sound.Ambience
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Slug
import com.yonatankarp.reroll.yaml.content.Content
import kotlin.test.Test
import kotlin.test.assertEquals

private fun scene(text: String) = Scene.Id(requireNotNull(Slug.parse(text)))

private fun goingTo(vararg scenes: String) = scenes.joinToString(", ", "[", "]") { "{ kind: goto, scene: $it }" }

// The sounds of an adventure's places: rain falls on its gate, from which one goes to talk with an old man, which goes
// on in more talk, or to a chat that names itself quiet and falls into a silence. A shrine leads by a check to a question; a tavern that names
// the sea for its sound leads to an afterwards. The talk is listed before the gate.
class ScenePlacesTest {
    private val adventure = anAdventure(
        mapOf(
            "adventure.yaml" to "title: T\nstartScene: gate\n",
            "scenes.yaml" to
                "- { id: talk, text: You speak with the old man., choices: [{ label: On, effects: ${goingTo("more-talk")} }] }\n" +
                "- { id: gate, text: Rain falls on the gate., choices: [{ label: Talk, effects: ${goingTo("talk")} }, " +
                "{ label: Chat, effects: ${goingTo("chat")} }, { label: Shrine, effects: ${goingTo("shrine")} }, " +
                "{ label: Tavern, effects: ${goingTo("tavern")} }] }\n" +
                "- { id: chat, text: He nods., ambience: none, choices: [{ label: Wait, effects: ${goingTo("alone")} }] }\n" +
                "- { id: more-talk, text: He goes on. }\n" +
                "- { id: alone, text: Silence. }\n" +
                "- { id: ask, text: You ask. }\n" +
                "- { id: shrine, text: A shrine., choices: [{ label: Kneel, check: { risk: low }, results: " +
                "{ hit: [{ kind: setFlag, flag: knelt }, { kind: goto, scene: ask }], mixed: ${goingTo("ask")}, " +
                "miss: ${goingTo("ask")} } }] }\n" +
                "- { id: tavern, text: The tavern roars., ambience: sea, choices: [{ label: Then, effects: ${goingTo("after")} }] }\n" +
                "- { id: after, text: And then? }\n",
        ),
    )

    private val shown = when (val read = adventure.read()) {
        is Content.Read -> read.presentations.getValue(PluginId.of("a"))
        is Content.Refused -> error("Refused: ${read.issues}")
    }

    private fun heard(id: String, text: String) = shown.ambience(scene(id), text)

    @Test
    fun `a scene is heard as its text suggests`() {
        // Given
        val expected = Ambience.Rain

        // When
        val actual = heard("gate", "Rain falls on the gate.")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene that names its sound is heard by it whatever its text suggests`() {
        // Given
        val expected = Ambience.Sea

        // When
        val actual = heard("tavern", "The tavern roars.")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene that names itself quiet stays quiet though a place leads to it`() {
        // Given
        val expected = Ambience.None

        // When
        val actual = heard("chat", "He nods.")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `talk that names no place is heard in the place it began`() {
        // Given
        val expected = Ambience.Rain

        // When
        val actual = heard("talk", "You speak with the old man.")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `talk that goes on from talk listed before its place still carries the place`() {
        // Given
        val expected = Ambience.Rain

        // When
        val actual = heard("more-talk", "He goes on.")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene a check leads to carries the place of the check`() {
        // Given
        val expected = Ambience.Temple

        // When
        val actual = heard("ask", "You ask.")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene after one that names its sound carries the sound it named`() {
        // Given
        val expected = Ambience.Sea

        // When
        val actual = heard("after", "And then?")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene led to only from a quiet one is quiet`() {
        // Given
        val expected = Ambience.None

        // When
        val actual = heard("alone", "Silence.")

        // Then
        assertEquals(expected, actual)
    }
}
