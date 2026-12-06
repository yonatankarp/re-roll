package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.story.fixtures.attitude
import com.yonatankarp.reroll.story.fixtures.busy
import com.yonatankarp.reroll.story.fixtures.clockAt
import com.yonatankarp.reroll.story.fixtures.d6Rules
import com.yonatankarp.reroll.story.fixtures.flagIs
import com.yonatankarp.reroll.story.fixtures.opening
import com.yonatankarp.reroll.story.fixtures.refusal
import com.yonatankarp.reroll.story.fixtures.resourceAt
import com.yonatankarp.reroll.story.fixtures.sceneId
import com.yonatankarp.reroll.story.fixtures.visited
import com.yonatankarp.reroll.story.scene.Bounds.AtLeast
import com.yonatankarp.reroll.story.scene.Bounds.AtMost
import com.yonatankarp.reroll.story.scene.Bounds.Between
import com.yonatankarp.reroll.testing.d6.HasLuck
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

private class Asked(
    val what: String,
    val condition: Condition<Nothing>,
    val atTheOpening: Boolean,
    val whenBusy: Boolean,
)

private fun hasLuck(atLeast: Int) = Condition.System(HasLuck(atLeast))

class ConditionTest {
    // ConditionSchema's visited leaf: atLeast is min(1) ("visited" rows of oracle-story.ts).
    @Test
    fun `a scene is visited at least once`() {
        // Given
        val expected = mapOf(
            -1 to "Visited at least -1 times is always true",
            0 to "Visited at least 0 times is always true",
            1 to null,
            2 to null,
        )

        // When
        val actual = expected.keys.associateWith { times -> refusal { Condition.Visited(sceneId("hall"), times) } }

        // Then
        assertEquals(expected, actual)
    }

    // ConditionSchema: all and any are min(1) ("all/any" rows of oracle-story.ts).
    @Test
    fun `all and any need a leaf`() {
        // Given
        val none = emptyList<Condition.Leaf<Nothing>>()
        val one = listOf(visited("hall"))
        val expected = listOf(
            "A condition on all of nothing says nothing", null, "A condition on any of nothing never holds", null,
        )

        // When
        val actual = listOf(
            refusal { Condition.AllOf(none) },
            refusal { Condition.AllOf(one) },
            refusal { Condition.AnyOf(none) },
            refusal { Condition.AnyOf(one) },
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `all and any keep their leaves when the callers list changes`() {
        // Given
        val expected = visited("hall")
        val leaves = mutableListOf<Condition.Leaf<Nothing>>(expected)
        val all = Condition.AllOf(leaves)
        val any = Condition.AnyOf(leaves)

        // When
        leaves.clear()
        leaves += clockAt("dread")
        val actualInAll = all.leaves.single()
        val actualInAny = any.leaves.single()

        // Then
        assertSame(expected, actualInAll)
        assertSame(expected, actualInAny)
    }

    // evaluateLeaf in engine/story/runtime.ts, asked of the two stories of Fixtures.kt ("leaves on opening and
    // busy" rows of oracle-story5.ts). Nothing has set barred or seen, advanced tide, or entered the cellar, and
    // the adventure declares no storm, favor or stranger: each reads as down or as 0.
    @Test
    fun `a leaf asks its own part of the story`() {
        // Given
        val rows = listOf(
            Asked("flag lit is up", flagIs("lit"), false, true),
            Asked("flag lit is down", flagIs("lit", false), true, false),
            Asked("flag barred is up", flagIs("barred"), false, false),
            Asked("flag barred is down", flagIs("barred", false), true, true),
            Asked("clock dread at least 2", clockAt("dread", AtLeast(2)), false, true),
            Asked("clock dread at least 3", clockAt("dread", AtLeast(3)), false, false),
            Asked("clock dread at most 0", clockAt("dread", AtMost(0)), true, false),
            Asked("clock tide at most 0", clockAt("tide", AtMost(0)), true, true),
            Asked("clock tide at least 1", clockAt("tide", AtLeast(1)), false, false),
            Asked("clock storm at most 0", clockAt("storm", AtMost(0)), true, true),
            Asked("resource oil at least 3", resourceAt("oil", AtLeast(3)), true, false),
            Asked("resource oil at most 1", resourceAt("oil", AtMost(1)), false, true),
            Asked("resource food at least 2", resourceAt("food", AtLeast(2)), true, true),
            Asked("resource gold at most 0", resourceAt("gold", AtMost(0)), true, true),
            Asked("resource favor at most 0", resourceAt("favor", AtMost(0)), true, true),
            Asked("resource favor at least 1", resourceAt("favor", AtLeast(1)), false, false),
            Asked("attitude hale at least 2", attitude("hale", AtLeast(2)), true, true),
            Asked("attitude finch at most -1", attitude("finch", AtMost(-1)), true, true),
            Asked("attitude finch at least 0", attitude("finch", AtLeast(0)), false, false),
            Asked("attitude crow at least 5", attitude("crow", AtLeast(5)), false, true),
            Asked("attitude crow at most 0", attitude("crow", AtMost(0)), true, false),
            Asked("attitude stranger 0 to 0", attitude("stranger", Between(0, 0)), true, true),
            Asked("visited hall once", visited("hall"), false, true),
            Asked("visited hall twice", visited("hall", 2), false, true),
            Asked("visited hall three times", visited("hall", 3), false, false),
            Asked("visited attic once", visited("attic"), false, true),
            Asked("visited attic twice", visited("attic", 2), false, false),
            Asked("visited cellar once", visited("cellar"), false, false),
        )
        val opening = opening()
        val busy = busy()
        val rules = d6Rules()
        val expected = rows.map { it.what to (it.atTheOpening to it.whenBusy) }

        // When
        val actual = rows.map { it.what to (it.condition.holds(opening, rules) to it.condition.holds(busy, rules)) }

        // Then
        assertEquals(expected, actual)
    }

    // evaluateCondition: `all` is every leaf, `any` is some leaf ("all / any" rows). T is a leaf that holds in the
    // busy story (the hall was visited) and f one that does not (the cellar was not).
    @Test
    fun `all needs every leaf and any needs one`() {
        // Given
        val expected = mapOf(
            "T" to (true to true), "f" to (false to false),
            "TTT" to (true to true), "fTT" to (false to true), "TfT" to (false to true), "TTf" to (false to true),
            "fff" to (false to false), "Tff" to (false to true), "fTf" to (false to true), "ffT" to (false to true),
        )
        val busy = busy()
        val rules = d6Rules()

        // When
        val actual = expected.keys.associateWith { pattern ->
            val leaves = pattern.map { if (it == 'T') visited("hall") else visited("cellar") }
            Condition.AllOf(leaves).holds(busy, rules) to Condition.AnyOf(leaves).holds(busy, rules)
        }

        // Then
        assertEquals(expected, actual)
    }

    // evaluateLeaf's `case "system"`: the rule system answers, from its own state ("system predicate" rows of
    // oracle-story7.ts; tests/engine.test.ts "runs a system's story effect and predicate"). The predicate is
    // d6:hasLuck of tests/fixtures/system-d6, asked in runs whose player has no luck on record, then 0, 1, 2 and 3.
    // T and f are the story leaves of the test above.
    @Test
    fun `what only the rule system knows is asked of it`() {
        // Given
        val held = visited("hall")
        val failed = visited("cellar")
        val verdicts = mapOf(
            "luck 1" to (hasLuck(1) to listOf(false, false, true, true, true)),
            "luck 2" to (hasLuck(2) to listOf(false, false, false, true, true)),
            "luck 3" to (hasLuck(3) to listOf(false, false, false, false, true)),
            "all T, luck 2, T" to
                (Condition.AllOf(listOf(held, hasLuck(2), held)) to listOf(false, false, false, true, true)),
            "any f, luck 2, f" to
                (Condition.AnyOf(listOf(failed, hasLuck(2), failed)) to listOf(false, false, false, true, true)),
            "all luck 1, luck 2" to
                (Condition.AllOf(listOf(hasLuck(1), hasLuck(2))) to listOf(false, false, false, true, true)),
            "any luck 3, luck 2" to
                (Condition.AnyOf(listOf(hasLuck(3), hasLuck(2))) to listOf(false, false, false, true, true)),
        )
        val busy = busy()
        val runs = listOf(null, 0, 1, 2, 3).map(::d6Rules)
        val expected = verdicts.mapValues { (_, row) -> row.second }

        // When
        val actual = verdicts.mapValues { (_, row) -> runs.map { rules -> row.first.holds(busy, rules) } }

        // Then
        assertEquals(expected, actual)
    }
}
