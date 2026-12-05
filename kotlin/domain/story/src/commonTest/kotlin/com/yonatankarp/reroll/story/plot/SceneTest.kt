package com.yonatankarp.reroll.story.plot

import com.yonatankarp.reroll.story.fixtures.check
import com.yonatankarp.reroll.story.fixtures.choice
import com.yonatankarp.reroll.story.fixtures.effects
import com.yonatankarp.reroll.story.fixtures.goto
import com.yonatankarp.reroll.story.fixtures.refusal
import com.yonatankarp.reroll.story.fixtures.sceneId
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

    // "ids …" rows of oracle-story6.ts: a check choice's id is taken like a direct choice's, whichever of the two
    // comes first, and two choices of either kind with different ids are fine.
    @Test
    fun aCheckChoiceSharesItsScenesIdsWithEveryOtherChoice() {
        fun direct(id: String) = choice(goto("attic"), id = id)
        fun check(id: String) = check("hit" to effects(goto("attic")), id = id)
        val taken = "Scene hall: duplicate choice id \"a\""
        val verdicts = mapOf(
            "direct a, check a" to (taken to listOf(direct("a"), check("a"))),
            "check a, direct a" to (taken to listOf(check("a"), direct("a"))),
            "check a, check a" to (taken to listOf(check("a"), check("a"))),
            "direct a, check b" to (null to listOf(direct("a"), check("b"))),
            "check a, check b" to (null to listOf(check("a"), check("b"))),
        )
        assertEquals(
            verdicts.mapValues { it.value.first },
            verdicts.mapValues { (_, row) -> refusal { Scene(sceneId("hall"), row.second) } },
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
