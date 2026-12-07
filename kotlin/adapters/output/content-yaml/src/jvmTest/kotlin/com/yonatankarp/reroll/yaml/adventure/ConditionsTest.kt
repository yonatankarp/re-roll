package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Slug
import com.yonatankarp.reroll.yaml.content.Content
import kotlin.test.Test
import kotlin.test.assertEquals

// A condition asks what its file says: a flag up unless asked down, a number from its least to its most, a scene
// visited once unless asked more, all of a list or any of it, and the rule system what only it can tell.
class ConditionsTest {
    private val conditions = listOf(
        "{ kind: flag, flag: f }", "{ kind: flag, flag: f, is: false }", "{ kind: clock, clock: c, atLeast: 2 }",
        "{ kind: clock, clock: c, atMost: 1 }", "{ kind: clock, clock: c, atLeast: 1, atMost: 2 }",
        "{ kind: resource, resource: gold, atLeast: 3 }", "{ kind: visited, scene: start }",
        "{ kind: visited, scene: start, atLeast: 2 }", "{ kind: attitude, npc: n, atMost: -1 }",
        "{ kind: attitude, npc: n, atLeast: -2, atMost: 0 }",
        "{ all: [{ kind: flag, flag: f }, { kind: clock, clock: c, atLeast: 3 }] }",
        "{ any: [{ kind: flag, flag: f }, { kind: clock, clock: c, atLeast: 3 }] }",
        "{ kind: system, predicate: 'd6:hasLuck', args: { atLeast: 2 } }",
    )

    private fun anAdventureOfConditions() = anAdventure(
        mapOf(
            "adventure.yaml" to "title: T\nstartScene: start\nresources: { gold: 0 }\n",
            "npcs.yaml" to "- { id: n, name: N, pronouns: p, motive: m }\n",
            "factions.yaml" to "- { id: f, name: F, goal: G, clocks: [{ id: c, label: L, max: 4 }] }\n",
            "scenes.yaml" to "- id: start\n  text: S\n  choices:\n" + conditions.withIndex().joinToString("") { (place, it) ->
                "    - { label: c$place, when: $it, effects: [{ kind: goto, scene: end }] }\n"
            } + "- { id: end, text: E }\n",
        ),
    )

    @Test
    fun `each condition is open where what it asks holds`() {
        // Given
        val places = listOf(
            Standing() to Luck(0),
            Standing(
                clocks = mapOf("c" to 1), resources = mapOf("gold" to 1), visits = mapOf("start" to 1),
                attitudes = mapOf("n" to -1),
            ) to Luck(2),
            Standing(
                flags = setOf("f"), clocks = mapOf("c" to 2), resources = mapOf("gold" to 3),
                visits = mapOf("start" to 2), attitudes = mapOf("n" to -2),
            ) to Luck(3),
            Standing(
                flags = setOf("f"), clocks = mapOf("c" to 3), resources = mapOf("gold" to 3),
                visits = mapOf("start" to 3), attitudes = mapOf("n" to 1),
            ) to Luck(1),
        )
        val expected = listOf(
            listOf(false, true, false, true, false, false, false, false, false, true, false, false, false),
            listOf(false, true, false, true, true, false, true, false, true, true, false, false, true),
            listOf(true, false, true, false, true, true, true, true, true, true, false, true, true),
            listOf(true, false, true, false, false, true, true, true, false, false, true, true, false),
        )

        // When
        val start = when (val content = anAdventureOfConditions().read()) {
            is Content.Read -> content.adventures.getValue(PluginId.of("a")).scene(Scene.Id(requireNotNull(Slug.parse("start"))))
            is Content.Refused -> error("Refused: ${content.issues}")
        }
        val actual = places.map { (story, rules) -> start.choices.map { it.isOpen(story, rules) } }

        // Then
        assertEquals(expected, actual)
    }
}
