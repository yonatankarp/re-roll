package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.SaveEdge
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// A save that goes worse for creatures of some types, as SRD 5.2.1 prints Shatter's for a Construct (Disadvantage) and
// Blight's for a Plant (failed with no roll). The ruiner's Blast (FailureFixture) gives a Construct Disadvantage, alone
// at monster:0 and in a 10-foot Sphere at monster:1.

private const val BLAST = 0
private const val WIDE_BLAST = 1

private val A_PLANT_FAILS = listOf(SaveEdge(setOf(CreatureType.Plant), SaveEdge.Roll.Fails))

/** The save a companion of [statBlock] made against the Blast printed at [place], its d8 showing 4 and its d20s [faces]. */
private fun savesAgainstTheBlast(place: Int, statBlock: ContentId, vararg faces: Int): List<DndEvent.RollReported> =
    theRuinFacing(A_RUINER, aCompanionOf(statBlock)).ruinedBy(place, ALLY, 4, *faces)
        .filterIsInstance<DndEvent.RollReported>()

/** How [statBlock]'s Constitution save against DC 5, which a Plant fails, went on a d20 showing 20, and how many dice it rolled. */
private fun savingWherePlantsFail(statBlock: ContentId): Pair<Boolean, Int> {
    val companion = aCompanionOf(statBlock)
    val dice = ScriptedDice(listOf(20))
    val save = companion.rollSave(
        Ability.Constitution, Dc.of(5), anArena(companion to Square(5, 5)), ARENA_RULEBOOK, dice, edges = A_PLANT_FAILS,
    )
    return save.saved to 1 - dice.left.size
}

class SaveEdgeTest {
    @Test
    fun `a construct saves against the blast on the lower of two d20s`() {
        // Given
        val expected = listOf(aSave(ALLY, Ability.Constitution, 13, 6, 6, setAside = 17))

        // When
        val actual = savesAgainstTheBlast(BLAST, A_LARGE_CONSTRUCT, 17, 6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature of another type saves against the blast on one d20`() {
        // Given
        val expected = listOf(aSave(ALLY, Ability.Constitution, 13, 17, 17))

        // When
        val actual = savesAgainstTheBlast(BLAST, A_SHRUB, 17)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a construct caught in the blast's area saves on the lower of two d20s too`() {
        // Given
        val expected = listOf(aSave(ALLY, Ability.Constitution, 13, 6, 6, setAside = 17))

        // When
        val actual = savesAgainstTheBlast(WIDE_BLAST, A_LARGE_CONSTRUCT, 17, 6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plant fails a save that plants fail without a roll, and a construct rolls it`() {
        // Given
        val expected = listOf(false to 0, true to 1)

        // When
        val actual = listOf(A_SHRUB, A_LARGE_CONSTRUCT).map(::savingWherePlantsFail)

        // Then
        assertEquals(expected, actual)
    }
}
