package com.yonatankarp.reroll.kernel.system

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private fun keys(vararg names: String) = names.map(::OutcomeKey)

class OutcomesTest {
    // Rows 4 to 7 of tests/system.test.ts, with the message each must carry, and each fault tried first, in the
    // middle and last, so no position goes unchecked. The blank name is the rule that a story must be able to name
    // a group.
    @Test
    fun refusesBadOutcomeSets() {
        val good = "ok" to keys("a")
        val broken = listOf<Pair<String, () -> Outcomes>>(
            "at least one outcome" to { Outcomes(emptyList()) },
            "unique" to { Outcomes(keys("a", "a", "b")) },
            "unique" to { Outcomes(keys("a", "b", "a")) },
            "unique" to { Outcomes(keys("b", "a", "a")) },
            "group \"a\" has the same name" to { Outcomes(keys("a", "b", "c"), mapOf("a" to keys("b"))) },
            "group \"b\" has the same name" to { Outcomes(keys("a", "b", "c"), mapOf("b" to keys("a"))) },
            "group \"c\" has the same name" to { Outcomes(keys("a", "b", "c"), mapOf("c" to keys("a"))) },
            "group \"g\" has unknown key \"x\"" to { Outcomes(keys("a", "b"), mapOf("g" to keys("x", "a", "b"))) },
            "group \"g\" has unknown key \"x\"" to { Outcomes(keys("a", "b"), mapOf("g" to keys("a", "x", "b"))) },
            "group \"g\" has unknown key \"x\"" to { Outcomes(keys("a", "b"), mapOf("g" to keys("a", "b", "x"))) },
            "group \"g\" has unknown key \"x\"" to { Outcomes(keys("a"), mapOf("g" to keys("x"), good, "fine" to keys("a"))) },
            "group \"g\" has unknown key \"x\"" to { Outcomes(keys("a"), mapOf(good, "g" to keys("x"), "fine" to keys("a"))) },
            "group \"g\" has unknown key \"x\"" to { Outcomes(keys("a"), mapOf(good, "fine" to keys("a"), "g" to keys("x"))) },
            "needs a name" to { Outcomes(keys("a"), mapOf(" " to keys("a"))) },
        )
        for ((message, build) in broken) {
            assertContains(assertFailsWith<IllegalArgumentException>(message) { build() }.message.orEmpty(), message)
        }
    }

    // A group may hold any of the keys, whichever position they were declared in.
    @Test
    fun aGroupMayNameAnyKey() {
        val outcomes = Outcomes(keys("a", "b", "c"), mapOf("first" to keys("a"), "middle" to keys("b"), "last" to keys("c")))
        assertEquals(setOf("first", "middle", "last"), outcomes.groups.keys)
    }

    @Test
    fun keepsItsKeysAndGroupsWhenTheCallersCollectionsChange() {
        val callerKeys = keys("hit", "miss").toMutableList()
        val members = keys("hit").toMutableList()
        val groups = mutableMapOf<String, List<OutcomeKey>>("good" to members)
        val outcomes = Outcomes(callerKeys, groups)
        callerKeys += OutcomeKey("hit")
        members += OutcomeKey("nonsense")
        groups["miss"] = keys("nonsense")
        assertEquals(keys("hit", "miss"), outcomes.keys)
        assertEquals(mapOf("good" to keys("hit")), outcomes.groups)
    }
}
