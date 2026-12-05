package com.yonatankarp.reroll.kernel.system

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private fun keys(vararg names: String) = names.map(::OutcomeKey)

private fun groups(vararg groups: Pair<String, List<OutcomeKey>>) =
    groups.associate { (name, members) -> OutcomeName(name) to members }

class OutcomesTest {
    // Rows 4 to 7 of tests/system.test.ts, with the message each must carry, and each fault tried first, in the
    // middle and last, so no position goes unchecked.
    @Test
    fun refusesBadOutcomeSets() {
        val good = "ok" to keys("a")
        val fine = "fine" to keys("a")
        val broken = listOf<Pair<String, () -> Outcomes>>(
            "at least one outcome" to { Outcomes(emptyList()) },
            "unique" to { Outcomes(keys("a", "a", "b")) },
            "unique" to { Outcomes(keys("a", "b", "a")) },
            "unique" to { Outcomes(keys("b", "a", "a")) },
            "group \"a\" has the same name" to { Outcomes(keys("a", "b", "c"), groups("a" to keys("b"))) },
            "group \"b\" has the same name" to { Outcomes(keys("a", "b", "c"), groups("b" to keys("a"))) },
            "group \"c\" has the same name" to { Outcomes(keys("a", "b", "c"), groups("c" to keys("a"))) },
            "group \"g\" has unknown key \"x\"" to { Outcomes(keys("a", "b"), groups("g" to keys("x", "a", "b"))) },
            "group \"g\" has unknown key \"x\"" to { Outcomes(keys("a", "b"), groups("g" to keys("a", "x", "b"))) },
            "group \"g\" has unknown key \"x\"" to { Outcomes(keys("a", "b"), groups("g" to keys("a", "b", "x"))) },
            "group \"g\" has unknown key \"x\"" to { Outcomes(keys("a"), groups("g" to keys("x"), good, fine)) },
            "group \"g\" has unknown key \"x\"" to { Outcomes(keys("a"), groups(good, "g" to keys("x"), fine)) },
            "group \"g\" has unknown key \"x\"" to { Outcomes(keys("a"), groups(good, fine, "g" to keys("x"))) },
        )
        for ((message, build) in broken) {
            assertContains(assertFailsWith<IllegalArgumentException>(message) { build() }.message.orEmpty(), message)
        }
    }

    // A group may hold any of the keys, whichever position they were declared in.
    @Test
    fun aGroupMayNameAnyKey() {
        val outcomes =
            Outcomes(keys("a", "b", "c"), groups("first" to keys("a"), "middle" to keys("b"), "last" to keys("c")))
        assertEquals(setOf("first", "middle", "last").map(::OutcomeName).toSet(), outcomes.groups.keys)
    }

    @Test
    fun keepsItsKeysAndGroupsWhenTheCallersCollectionsChange() {
        val callerKeys = keys("hit", "miss").toMutableList()
        val members = keys("hit").toMutableList()
        val groups = mutableMapOf<OutcomeName, List<OutcomeKey>>(OutcomeName("good") to members)
        val outcomes = Outcomes(callerKeys, groups)
        callerKeys += OutcomeKey("hit")
        members += OutcomeKey("nonsense")
        groups[OutcomeName("miss")] = keys("nonsense")
        assertEquals(keys("hit", "miss"), outcomes.keys)
        assertEquals(mapOf(OutcomeName("good") to keys("hit")), outcomes.groups)
    }

    // checkResults in engine/story/adventure.ts: `keys.includes(name) ? [name] : own(groups, name)`. A key stands
    // for itself, wherever it was declared; a group for its members, as listed; a name must match exactly.
    @Test
    fun aNameIsAKeyOrAGroupOfThem() {
        val outcomes = Outcomes(
            keys("a", "b", "c"),
            groups("pair" to keys("c", "a"), "one" to keys("b"), "none" to emptyList(), "twice" to keys("b", "b")),
        )
        val meant = mapOf(
            "a" to keys("a"),
            "b" to keys("b"),
            "c" to keys("c"),
            "pair" to keys("c", "a"),
            "one" to keys("b"),
            "none" to emptyList(),
            "twice" to keys("b", "b"),
            "d" to null,
            "A" to null,
            "Pair" to null,
            "pair " to null,
            "ab" to null,
        )
        assertEquals(meant, meant.keys.associateWith { outcomes.named(OutcomeName(it)) })
    }
}
