package com.yonatankarp.reroll.kernel.check

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private fun keys(vararg names: String) = names.map(Outcomes::Key)

private fun groups(vararg groups: Pair<String, List<Outcomes.Key>>) =
    groups.associate { (name, members) -> Outcomes.Name(name) to members }

class OutcomesTest {
    // Rows 4 to 7 of tests/system.test.ts, with the message each must carry, and each fault tried first, in the
    // middle and last, so no position goes unchecked.
    @Test
    fun `refuses bad outcome sets`() {
        // Given
        val good = "ok" to keys("a")
        val fine = "fine" to keys("a")
        val unique = "outcome keys must be unique"
        val unknown = "outcome group \"g\" has unknown key \"x\""
        val broken = listOf<Pair<String, () -> Outcomes>>(
            "must declare at least one outcome" to { Outcomes(emptyList()) },
            unique to { Outcomes(keys("a", "a", "b")) },
            unique to { Outcomes(keys("a", "b", "a")) },
            unique to { Outcomes(keys("b", "a", "a")) },
            "outcome group \"a\" has the same name as a key" to
                { Outcomes(keys("a", "b", "c"), groups("a" to keys("b"))) },
            "outcome group \"b\" has the same name as a key" to
                { Outcomes(keys("a", "b", "c"), groups("b" to keys("a"))) },
            "outcome group \"c\" has the same name as a key" to
                { Outcomes(keys("a", "b", "c"), groups("c" to keys("a"))) },
            unknown to { Outcomes(keys("a", "b"), groups("g" to keys("x", "a", "b"))) },
            unknown to { Outcomes(keys("a", "b"), groups("g" to keys("a", "x", "b"))) },
            unknown to { Outcomes(keys("a", "b"), groups("g" to keys("a", "b", "x"))) },
            unknown to { Outcomes(keys("a"), groups("g" to keys("x"), good, fine)) },
            unknown to { Outcomes(keys("a"), groups(good, "g" to keys("x"), fine)) },
            unknown to { Outcomes(keys("a"), groups(good, fine, "g" to keys("x"))) },
        )
        val expected = broken.map { (message, _) -> message }

        // When
        val actual = broken.map { (_, build) -> assertFailsWith<IllegalArgumentException> { build() }.message }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `keeps its keys and groups when the callers collections change`() {
        // Given
        val callerKeys = keys("hit", "miss").toMutableList()
        val members = keys("hit").toMutableList()
        val groups = mutableMapOf<Outcomes.Name, List<Outcomes.Key>>(Outcomes.Name("good") to members)
        val outcomes = Outcomes(callerKeys, groups)
        val expectedKeys = keys("hit", "miss")
        val expectedNamed = listOf(keys("hit"), null)

        // When
        callerKeys += Outcomes.Key("hit")
        members += Outcomes.Key("nonsense")
        groups[Outcomes.Name("bad")] = keys("nonsense")
        groups.remove(Outcomes.Name("good"))
        val actualKeys = outcomes.keys
        val actualNamed = listOf("good", "bad").map { outcomes.named(Outcomes.Name(it)) }

        // Then
        assertEquals(expectedKeys, actualKeys)
        assertEquals(expectedNamed, actualNamed)
    }

    // checkResults in engine/story/adventure.ts: `keys.includes(name) ? [name] : own(groups, name)`. A key stands
    // for itself, wherever it was declared; a group for its members, as listed; a name must match exactly.
    @Test
    fun `a name is a key or a group of them`() {
        // Given
        val outcomes = Outcomes(
            keys("a", "b", "c"),
            groups("pair" to keys("c", "a"), "one" to keys("b"), "none" to emptyList(), "twice" to keys("b", "b")),
        )
        val expected = mapOf(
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

        // When
        val actual = expected.keys.associateWith { outcomes.named(Outcomes.Name(it)) }

        // Then
        assertEquals(expected, actual)
    }
}
