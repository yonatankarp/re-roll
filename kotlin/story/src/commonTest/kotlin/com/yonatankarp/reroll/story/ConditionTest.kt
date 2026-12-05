package com.yonatankarp.reroll.story

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class ConditionTest {
    // ConditionSchema's visited leaf: atLeast is min(1) ("visited" rows of oracle-story.ts).
    @Test
    fun aSceneIsVisitedAtLeastOnce() {
        assertEquals(
            mapOf(
                -1 to "Visited at least -1 times is always true",
                0 to "Visited at least 0 times is always true",
                1 to null,
                2 to null,
            ),
            listOf(-1, 0, 1, 2).associateWith { times -> refusal { Condition.Visited(sceneId("hall"), times) } },
        )
    }

    // ConditionSchema: all and any are min(1) ("all/any" rows of oracle-story.ts).
    @Test
    fun allAndAnyNeedALeaf() {
        val one = listOf(visited("hall"))
        assertEquals(
            listOf(
                "A condition on all of nothing says nothing", null, "A condition on any of nothing never holds", null,
            ),
            listOf(
                refusal { Condition.AllOf(emptyList()) },
                refusal { Condition.AllOf(one) },
                refusal { Condition.AnyOf(emptyList()) },
                refusal { Condition.AnyOf(one) },
            ),
        )
    }

    @Test
    fun allAndAnyKeepTheirLeavesWhenTheCallersListChanges() {
        val first = visited("hall")
        val leaves = mutableListOf<Condition.Leaf>(first)
        val all = Condition.AllOf(leaves)
        val any = Condition.AnyOf(leaves)
        leaves.clear()
        leaves += clockAt("dread")
        assertSame(first, all.leaves.single())
        assertSame(first, any.leaves.single())
    }
}
