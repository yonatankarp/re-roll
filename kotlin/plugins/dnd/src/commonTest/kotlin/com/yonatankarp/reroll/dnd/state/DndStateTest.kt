package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.kernel.system.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d10.ts (applyDndEvent on hand-built states, the
// actor printed after each event with isDown, isDead and isStable), turned into this table by gen-dnd-d10.py.
// Death save counts past three are kept at three here; the rows where TS goes past are marked.
class DndStateTest {
    private class Scenario(
        val label: String,
        val start: List<Actor>,
        val steps: List<Pair<DndEvent, Seen>>,
        val others: List<Seen> = emptyList(),
    )

    @Test
    fun eachEventChangesItsActorAsTheTypeScriptGameDoes() {
        // Given
        val table = listOf(
            Scenario(
                "temporary hit points absorb first",
                listOf(hero(hp = 10, tempHp = 5)),
                listOf(
                    damaged(HERO, 3) to seen(10, 2, 0, 0, false, false, false),
                    damaged(HERO, 4) to seen(8, 0, 0, 0, false, false, false),
                    damaged(HERO, 0) to seen(8, 0, 0, 0, false, false, false),
                    damaged(HERO, 8) to seen(0, 0, 0, 0, true, false, false),
                ),
            ),
            Scenario(
                "temporary hit points exactly absorb",
                listOf(hero(hp = 10, tempHp = 4)),
                listOf(
                    damaged(HERO, 4) to seen(10, 0, 0, 0, false, false, false),
                ),
            ),
            Scenario(
                "temporary hit points keep the larger",
                listOf(hero(hp = 10)),
                listOf(
                    DndEvent.TempHpGained(HERO, 5) to seen(10, 5, 0, 0, false, false, false),
                    DndEvent.TempHpGained(HERO, 3) to seen(10, 5, 0, 0, false, false, false),
                    DndEvent.TempHpGained(HERO, 8) to seen(10, 8, 0, 0, false, false, false),
                    DndEvent.TempHpGained(HERO, 0) to seen(10, 8, 0, 0, false, false, false),
                    DndEvent.TempHpGained(HERO, 8) to seen(10, 8, 0, 0, false, false, false),
                ),
            ),
            Scenario(
                "damage to 0, then while down",
                listOf(hero(hp = 4)),
                listOf(
                    damaged(HERO, 10) to seen(0, 0, 0, 0, true, false, false),
                    damaged(HERO, 1) to seen(0, 0, 0, 1, true, false, false),
                    damaged(HERO, 1, critical = true) to seen(0, 0, 0, 3, true, true, false),
                    // TS: 0 successes and 4 failures, kept at three
                    damaged(HERO, 5) to seen(0, 0, 0, 3, true, true, false),
                    // TS: 0 successes and 6 failures, kept at three
                    damaged(HERO, 5, critical = true) to seen(0, 0, 0, 3, true, true, false),
                ),
            ),
            Scenario(
                "exactly to 0",
                listOf(hero(hp = 4)),
                listOf(
                    damaged(HERO, 4) to seen(0, 0, 0, 0, true, false, false),
                    damaged(HERO, 0) to seen(0, 0, 0, 0, true, false, false),
                    damaged(HERO, 0, critical = true) to seen(0, 0, 0, 0, true, false, false),
                ),
            ),
            Scenario(
                "down with temporary hit points: absorbed damage is no failure",
                listOf(hero(hp = 0, tempHp = 3)),
                listOf(
                    damaged(HERO, 2, critical = true) to seen(0, 1, 0, 0, true, false, false),
                    damaged(HERO, 2) to seen(0, 0, 0, 1, true, false, false),
                    damaged(HERO, 1) to seen(0, 0, 0, 2, true, false, false),
                ),
            ),
            Scenario(
                "massive damage, party",
                listOf(hero(hp = 5)),
                listOf(
                    damaged(HERO, 30, massive = true) to seen(0, 0, 0, 3, true, true, false),
                ),
            ),
            Scenario(
                "massive damage, enemy",
                listOf(foe(hp = 7)),
                listOf(
                    damaged(FOE, 30, massive = true) to seen(0, 0, 0, 3, true, true, false),
                ),
            ),
            Scenario(
                "massive flag while hit points remain",
                listOf(hero(hp = 20)),
                listOf(
                    damaged(HERO, 3, massive = true) to seen(17, 0, 0, 3, false, false, false),
                    damaged(HERO, 17) to seen(0, 0, 0, 3, true, true, false),
                ),
            ),
            Scenario(
                "massive while down with failures",
                listOf(hero(hp = 0, successes = 2, failures = 1)),
                listOf(
                    damaged(HERO, 2, critical = true, massive = true) to seen(0, 0, 2, 3, true, true, false),
                ),
            ),
            Scenario(
                "stabilised, then damaged",
                listOf(hero(hp = 0)),
                listOf(
                    DndEvent.Stabilized(HERO) to seen(0, 0, 3, 0, true, false, true),
                    damaged(HERO, 0) to seen(0, 0, 3, 0, true, false, true),
                    damaged(HERO, 1) to seen(0, 0, 0, 1, true, false, false),
                ),
            ),
            Scenario(
                "stabilised, then a critical",
                listOf(hero(hp = 0, successes = 1, failures = 2)),
                listOf(
                    DndEvent.Stabilized(HERO) to seen(0, 0, 3, 0, true, false, true),
                    damaged(HERO, 1, critical = true) to seen(0, 0, 0, 2, true, false, false),
                ),
            ),
            Scenario(
                "stable from three successes, damage absorbed by temp",
                listOf(hero(hp = 0, tempHp = 4, successes = 3)),
                listOf(
                    damaged(HERO, 4) to seen(0, 0, 3, 0, true, false, true),
                    damaged(HERO, 1) to seen(0, 0, 0, 1, true, false, false),
                ),
            ),
            Scenario(
                "stable, then massive damage: its successes are gone too",
                listOf(hero(hp = 0, successes = 3)),
                listOf(
                    damaged(HERO, 1, massive = true) to seen(0, 0, 0, 3, true, true, false),
                ),
            ),
            Scenario(
                "stable with failures: damage keeps its successes",
                listOf(hero(hp = 0, successes = 3, failures = 3)),
                listOf(
                    // TS: 3 successes and 4 failures, kept at three
                    damaged(HERO, 1) to seen(0, 0, 3, 3, true, true, false),
                ),
            ),
            Scenario(
                "death saves to stable",
                listOf(hero(hp = 0)),
                listOf(
                    DndEvent.DeathSaveRolled(HERO, 10, 10) to seen(0, 0, 1, 0, true, false, false),
                    DndEvent.DeathSaveRolled(HERO, 9, 9) to seen(0, 0, 1, 1, true, false, false),
                    DndEvent.DeathSaveRolled(HERO, 15, 15) to seen(0, 0, 2, 1, true, false, false),
                    DndEvent.DeathSaveRolled(HERO, 2, 12) to seen(0, 0, 3, 1, true, false, true),
                    DndEvent.DeathSaveRolled(HERO, 12, 9) to seen(0, 0, 3, 2, true, false, true),
                ),
            ),
            Scenario(
                "natural 20 revives at 1",
                listOf(hero(hp = 0, successes = 2, failures = 2)),
                listOf(
                    DndEvent.DeathSaveRolled(HERO, 20, 5) to seen(1, 0, 0, 0, false, false, false),
                ),
            ),
            Scenario(
                "natural 1 fails twice whatever the total",
                listOf(hero(hp = 0, successes = 1)),
                listOf(
                    DndEvent.DeathSaveRolled(HERO, 1, 25) to seen(0, 0, 1, 2, true, false, false),
                    // TS: 1 successes and 4 failures, kept at three
                    DndEvent.DeathSaveRolled(HERO, 1, 1) to seen(0, 0, 1, 3, true, true, false),
                ),
            ),
            Scenario(
                "failures past three",
                listOf(hero(hp = 0, failures = 2)),
                listOf(
                    // TS: 0 successes and 4 failures, kept at three
                    DndEvent.DeathSaveRolled(HERO, 1, 1) to seen(0, 0, 0, 3, true, true, false),
                    // TS: 0 successes and 6 failures, kept at three
                    damaged(HERO, 3, critical = true) to seen(0, 0, 0, 3, true, true, false),
                ),
            ),
            Scenario(
                "successes past three",
                listOf(hero(hp = 0, successes = 3)),
                listOf(
                    // TS: 4 successes and 0 failures, kept at three
                    DndEvent.DeathSaveRolled(HERO, 15, 15) to seen(0, 0, 3, 0, true, false, true),
                ),
            ),
            Scenario(
                "healing from 0 clears death saves",
                listOf(hero(hp = 0, successes = 2, failures = 2)),
                listOf(
                    DndEvent.Healed(HERO, 3) to seen(3, 0, 0, 0, false, false, false),
                ),
            ),
            Scenario(
                "healing by 0 at 0 clears death saves",
                listOf(hero(hp = 0, successes = 1, failures = 2)),
                listOf(
                    DndEvent.Healed(HERO, 0) to seen(0, 0, 0, 0, true, false, false),
                ),
            ),
            Scenario(
                "healing while up",
                listOf(hero(hp = 4)),
                listOf(
                    DndEvent.Healed(HERO, 5) to seen(9, 0, 0, 0, false, false, false),
                    DndEvent.Healed(HERO, 1) to seen(10, 0, 0, 0, false, false, false),
                ),
            ),
            Scenario(
                "healing past the maximum stops at it (the Kotlin event carries the 2 left under it)",
                listOf(hero(hp = 8)),
                listOf(
                    DndEvent.Healed(HERO, 2) to seen(10, 0, 0, 0, false, false, false),
                ),
            ),
            Scenario(
                "healing a stable character",
                listOf(hero(hp = 0, successes = 3)),
                listOf(
                    DndEvent.Healed(HERO, 1) to seen(1, 0, 0, 0, false, false, false),
                ),
            ),
            Scenario(
                "an enemy at 0: dead, no failures from damage",
                listOf(foe(hp = 7)),
                listOf(
                    damaged(FOE, 7) to seen(0, 0, 0, 0, true, true, false),
                    damaged(FOE, 3, critical = true) to seen(0, 0, 0, 0, true, true, false),
                    DndEvent.DeathSaveRolled(FOE, 15, 15) to seen(0, 0, 1, 0, true, true, false),
                ),
            ),
            Scenario(
                "an enemy healed from 0",
                listOf(foe(hp = 0, failures = 1)),
                listOf(
                    DndEvent.Healed(FOE, 4) to seen(4, 0, 0, 0, false, false, false),
                ),
            ),
            Scenario(
                "stabilized while up",
                listOf(hero(hp = 6, failures = 1)),
                listOf(
                    DndEvent.Stabilized(HERO) to seen(6, 0, 3, 0, false, false, false),
                ),
            ),
            Scenario(
                "revived, then hit to 0 again",
                listOf(hero(hp = 0, failures = 2)),
                listOf(
                    DndEvent.DeathSaveRolled(HERO, 20, 20) to seen(1, 0, 0, 0, false, false, false),
                    damaged(HERO, 1) to seen(0, 0, 0, 0, true, false, false),
                    damaged(HERO, 1) to seen(0, 0, 0, 1, true, false, false),
                ),
            ),
            Scenario(
                "events leave other actors alone",
                listOf(hero(hp = 3), foe(tempHp = 2)),
                listOf(
                    damaged(HERO, 5) to seen(0, 0, 0, 0, true, false, false),
                    DndEvent.TempHpGained(HERO, 9) to seen(0, 9, 0, 0, true, false, false),
                ),
                others = listOf(seen(7, 2, 0, 0, false, false, false)),
            ),
            Scenario(
                "stable with one failure, then damaged",
                listOf(hero(hp = 0, successes = 3, failures = 1)),
                listOf(
                    damaged(HERO, 1) to seen(0, 0, 0, 1, true, false, false),
                ),
            ),
            Scenario(
                "stable with two failures, then a critical",
                listOf(hero(hp = 0, successes = 3, failures = 2)),
                listOf(
                    damaged(HERO, 1, critical = true) to seen(0, 0, 0, 2, true, false, false),
                ),
            ),
            Scenario(
                "healing while up clears death saves",
                listOf(hero(hp = 4, successes = 1, failures = 1)),
                listOf(
                    DndEvent.Healed(HERO, 2) to seen(6, 0, 0, 0, false, false, false),
                ),
            ),
            Scenario(
                "stabilized when dead",
                listOf(hero(hp = 0, failures = 3)),
                listOf(
                    DndEvent.Stabilized(HERO) to seen(0, 0, 3, 0, true, false, true),
                ),
            ),
            Scenario(
                "natural 20 while up sets 1 hit point",
                listOf(hero(hp = 5)),
                listOf(
                    DndEvent.DeathSaveRolled(HERO, 20, 20) to seen(1, 0, 0, 0, false, false, false),
                ),
            ),
            Scenario(
                "an enemy at 0 rolling a natural 20",
                listOf(foe(hp = 0)),
                listOf(
                    DndEvent.DeathSaveRolled(FOE, 20, 20) to seen(1, 0, 0, 0, false, false, false),
                ),
            ),
            Scenario(
                "dead, then a natural 20",
                listOf(hero(hp = 0, successes = 1, failures = 3)),
                listOf(
                    DndEvent.DeathSaveRolled(HERO, 20, 3) to seen(1, 0, 0, 0, false, false, false),
                ),
            ),
            Scenario(
                "huge damage",
                listOf(hero(hp = 10, tempHp = 3)),
                listOf(
                    damaged(HERO, 2147483647) to seen(0, 0, 0, 0, true, false, false),
                ),
            ),
        )
        val expected = table.map { Triple(it.label, it.steps.map { (_, seen) -> seen }, it.others) }

        // When
        val actual = table.map { scenario ->
            val start = DndState(scenario.start)
            val states = scenario.steps.runningFold(start) { state, (event, _) -> state.apply(event) }
            val after = states.drop(1).map { it.actors.getValue(scenario.start.first().id).seen() }
            val others = scenario.start.drop(1).map { states.last().actors.getValue(it.id).seen() }
            Triple(scenario.label, after, others)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun anEventForAnActorNotInTheStateFails() {
        // Given
        val state = DndState(listOf(hero()))
        val expected = "Unknown actor nobody"

        // When
        val actual = assertFailsWith<IllegalStateException> {
            state.apply(damaged(ActorId("nobody"), 1))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun healingPastTheLargestHitPointsFailsAndUpToThemIsKept() {
        // Given
        val state = DndState(listOf(hero(hp = Int.MAX_VALUE - 5)))
        val expectedMessage = "Hit Points can't go past ${Int.MAX_VALUE}"
        val expectedHp = Int.MAX_VALUE

        // When
        val actualMessage = assertFailsWith<IllegalStateException> { state.apply(DndEvent.Healed(HERO, 6)) }.message
        val actualHp = state.apply(DndEvent.Healed(HERO, 5)).actors.getValue(HERO).hp

        // Then
        assertEquals(expectedMessage, actualMessage)
        assertEquals(expectedHp, actualHp)
    }

    @Test
    fun twoActorsCannotShareAnId() {
        // Given
        val actors = listOf(hero(), foe(), hero(hp = 3))
        val expected = "Two actors share an id"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { DndState(actors) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun applyingAnEventLeavesTheStateItWasAppliedToAsItWas() {
        // Given
        val state = DndState(listOf(hero(hp = 4), foe()))
        val expected = DndState(listOf(hero(hp = 4), foe()))
        val expectedAfter = DndState(listOf(hero(hp = 0), foe()))

        // When
        val after = state.apply(damaged(HERO, 6))
        val actual = state

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedAfter, after)
    }

    @Test
    fun statesWithTheSameActorsAreEqualWhateverTheirOrder() {
        // Given
        val expected = DndState(listOf(hero(), foe()))
        val expectedHash = expected.hashCode()
        val expectedOther = DndState(listOf(hero(hp = 9), foe()))

        // When
        val actual = DndState(listOf(foe(), hero()))
        val actualHash = actual.hashCode()

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedHash, actualHash)
        assertNotEquals(expectedOther, actual)
    }
}
