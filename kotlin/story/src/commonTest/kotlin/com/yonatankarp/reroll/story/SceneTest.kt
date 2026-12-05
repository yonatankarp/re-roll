package com.yonatankarp.reroll.story

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class SceneTest {
    // validateAdventure reports `duplicate choice id` per scene; here the scene can't be built ("choices" rows of
    // oracle-story.ts). Choices without an id are known by their place, so any number of them is fine.
    @Test
    fun twoChoicesCannotShareAnId() {
        val shared = "Scene hall has two choices with one id"
        val verdicts = mapOf(
            listOf("a", "a", "b") to shared,
            listOf("a", "b", "a") to shared,
            listOf("b", "a", "a") to shared,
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
