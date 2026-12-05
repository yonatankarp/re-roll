package com.yonatankarp.reroll.story

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import com.yonatankarp.reroll.story.Bounds.AtLeast
import com.yonatankarp.reroll.story.Bounds.AtMost
import com.yonatankarp.reroll.story.Bounds.Between

private class Asked(val what: String, val condition: Condition, val atTheOpening: Boolean, val whenBusy: Boolean)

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

    // evaluateLeaf in engine/story/runtime.ts, asked of the two stories of Fixtures.kt ("leaves on opening and
    // busy" rows of oracle-story5.ts). Nothing has set barred or seen, advanced tide, or entered the cellar, and
    // the adventure declares no storm, favor or stranger: each reads as down or as 0.
    @Test
    fun aLeafAsksItsOwnPartOfTheStory() {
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
        assertEquals(
            rows.map { it.what to (it.atTheOpening to it.whenBusy) },
            rows.map { it.what to (it.condition.holds(opening) to it.condition.holds(busy)) },
        )
    }

    // "lit cleared" row: a flag set and then cleared reads like one never set.
    @Test
    fun aClearedFlagReadsAsNeverSet() {
        val cleared = busy().after(flagSet("lit", false))
        assertEquals(listOf(false, true), listOf(flagIs("lit"), flagIs("lit", false)).map { it.holds(cleared) })
    }

    // evaluateCondition: `all` is every leaf, `any` is some leaf ("all / any" rows). T is a leaf that holds in the
    // busy story (the hall was visited) and f one that does not (the cellar was not).
    @Test
    fun allNeedsEveryLeafAndAnyNeedsOne() {
        val verdicts = mapOf(
            "T" to (true to true), "f" to (false to false),
            "TTT" to (true to true), "fTT" to (false to true), "TfT" to (false to true), "TTf" to (false to true),
            "fff" to (false to false), "Tff" to (false to true), "fTf" to (false to true), "ffT" to (false to true),
        )
        val busy = busy()
        assertEquals(
            verdicts,
            verdicts.keys.associateWith { pattern ->
                val leaves = pattern.map { if (it == 'T') visited("hall") else visited("cellar") }
                Condition.AllOf(leaves).holds(busy) to Condition.AnyOf(leaves).holds(busy)
            },
        )
    }
}
