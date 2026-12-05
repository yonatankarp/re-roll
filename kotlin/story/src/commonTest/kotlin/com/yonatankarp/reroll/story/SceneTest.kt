package com.yonatankarp.reroll.story

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class SceneTest {
    // validateAdventure reports `scene "hall": duplicate choice id "a"`; here the scene can't be built, and says the
    // same of the first id it meets again ("choices" rows of oracle-story.ts, whose first message this is). Choices
    // without an id are known by their place, so any number of them is fine.
    @Test
    fun twoChoicesCannotShareAnId() {
        val verdicts = mapOf(
            listOf("a", "a", "b") to "Scene hall: duplicate choice id \"a\"",
            listOf("a", "b", "a") to "Scene hall: duplicate choice id \"a\"",
            listOf("b", "a", "a") to "Scene hall: duplicate choice id \"a\"",
            listOf("a", "b", "b", "a") to "Scene hall: duplicate choice id \"b\"",
            listOf("c", "b", "a", "b") to "Scene hall: duplicate choice id \"b\"",
            listOf("a", "b", "a", "b") to "Scene hall: duplicate choice id \"a\"",
            listOf("a", "b", "c") to null,
            listOf(null, null, "a") to null,
            listOf(null, null, null) to null,
        )
        assertEquals(
            verdicts,
            verdicts.keys.associateWith { ids ->
                val choices = ids.map { choice(goto("hall"), id = it) }
                refusal { Scene(sceneId("hall"), choices) }
            },
        )
    }

    @Test
    fun keepsItsChoicesWhenTheCallersListChanges() {
        val first = choice(goto("hall"), id = "a")
        val choices = mutableListOf(first)
        val scene = Scene(sceneId("hall"), choices)
        choices += choice(goto("hall"), id = "a")
        choices.removeFirst()
        assertSame(first, scene.choices.single())
    }
}
