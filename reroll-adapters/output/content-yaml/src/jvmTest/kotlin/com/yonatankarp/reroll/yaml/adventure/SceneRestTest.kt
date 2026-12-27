package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Slug
import com.yonatankarp.reroll.yaml.content.Content
import kotlin.test.Test
import kotlin.test.assertEquals

// Whether the party may rest in a scene, as its file says: a camp that says so, a ledge that says not, and a road that
// says nothing, where the party may.
class SceneRestTest {
    private val adventure = anAdventure(
        mapOf(
            "adventure.yaml" to "title: T\nstartScene: road\n",
            "scenes.yaml" to
                "- { id: road, text: The road., choices: [{ label: Climb, effects: [{ kind: goto, scene: ledge }] }] }\n" +
                "- { id: ledge, text: A narrow ledge., rest: false, choices: [{ label: On, effects: [{ kind: goto, scene: camp }] }] }\n" +
                "- { id: camp, text: A quiet camp., rest: true }\n",
        ),
    )

    @Test
    fun `a scene lets the party rest unless its file says it may not`() {
        // Given
        val expected = listOf(true, false, true)

        // When
        val read = when (val content = adventure.read()) {
            is Content.Read -> content.adventures.getValue(PluginId.of("a"))
            is Content.Refused -> error("Refused: ${content.issues}")
        }
        val actual = listOf("road", "ledge", "camp").map { read.scene(Scene.Id(requireNotNull(Slug.parse(it)))).rest }

        // Then
        assertEquals(expected, actual)
    }
}
