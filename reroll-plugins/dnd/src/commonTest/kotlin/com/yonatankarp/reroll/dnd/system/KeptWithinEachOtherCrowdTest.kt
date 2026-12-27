package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.Together
import com.yonatankarp.reroll.dnd.spellcasting.testSpellId
import com.yonatankarp.reroll.dnd.state.DndState
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

// A crowd of 30 goblins within 120 feet of the wizard on 15,28, and a made-up fear cast from a high slot: up to nine
// foes, every two within 30 feet of each other. How long the rules take to pick, well under what a turn may take.

private val GREAT_FEAR = Spell(
    testSpellId("great-fear"), Spell.Level.of(1), 120,
    Spell.Resolution.Save(Ability.Wisdom, Spell.Resolution.Save.OnFail.Afflicts(listOf(Condition.Frightened)), targets = 9, together = Together.WithinEachOther(30)),
    concentration = 1,
)

private val A_TURN_AT_MOST = 2.seconds

/** The wizard and a goblin on each of [squares]. */
private fun theCrowd(squares: List<Square>): DndState = anArena(
    aWizardKnowingOnly(GREAT_FEAR) to Square(15, 28),
    *squares.mapIndexed { place, square -> aGoblin(goblinNumbered(place + 1)) to square }.toTypedArray(),
)

/** 30 squares scattered over the 13 by 13 squares from 8,5, each 37 squares on from the last, row by row. */
private val SCATTERED = (0 until 30).map { (it * 37) % 169 }.map { Square(8 + it % 13, 5 + it / 13) }

/** 30 squares packed six by five from 12,10, every two within 25 feet. */
private val PACKED = (0 until 30).map { Square(12 + it % 6, 10 + it / 6) }

/** 30 squares two apart along a row and four apart down a column from 8,5: eight in any 30-foot box, never nine. */
private val SPREAD = (0 until 30).map { Square(8 + 2 * (it % 6), 5 + 4 * (it / 6)) }

class KeptWithinEachOtherCrowdTest {
    @Test
    fun `the rules pick from a crowd spread so no nine fit within a turn's time`() {
        // Given
        val crowd = theCrowd(SPREAD)
        val start = TimeSource.Monotonic.markNow()

        // When
        crowd.thePlayersPicks(GREAT_FEAR)
        val actual = start.elapsedNow()

        // Then
        assertTrue(actual < A_TURN_AT_MOST, "took $actual")
    }

    @Test
    fun `the rules pick from a scattered crowd within a turn's time`() {
        // Given
        val crowd = theCrowd(SCATTERED)
        val start = TimeSource.Monotonic.markNow()

        // When
        crowd.thePlayersPicks(GREAT_FEAR)
        val actual = start.elapsedNow()

        // Then
        assertTrue(actual < A_TURN_AT_MOST, "took $actual")
    }

    @Test
    fun `the rules pick from a packed crowd within a turn's time`() {
        // Given
        val crowd = theCrowd(PACKED)
        val start = TimeSource.Monotonic.markNow()

        // When
        crowd.thePlayersPicks(GREAT_FEAR)
        val actual = start.elapsedNow()

        // Then
        assertTrue(actual < A_TURN_AT_MOST, "took $actual")
    }
}
