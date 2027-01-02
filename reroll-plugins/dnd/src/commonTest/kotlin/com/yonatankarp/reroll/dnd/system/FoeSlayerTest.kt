package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.spellcasting.HUNTERS_MARK
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals

// Foe Slayer: the ranger's Hunter's Mark deals a d10 rather than a d6, cast with a slot or without one; no other spell's
// mark does, nor does a ranger's without the feature.

private val A_FOE_SLAYER = aRangerMarking().knowing(FOE_SLAYER)

private fun aForceMarkOf(dice: String) = listOf(Modifier.Marked(DiceExpression.of(dice), DamageType.Force))

/** The marks of [marker]'s on a goblin it marked with a d6 from [source]. */
private fun marksLeftBy(marker: Actor, source: ActiveEffect.Source): List<Modifier.Marked> =
    aGoblin(effects = listOf(MARKED_BY_THE_RANGER.copy(source = source))).marksBy(marker)

class FoeSlayerTest {
    @Test
    fun `a foe slayer's hit on the goblin it marked deals a d10 of force`() {
        // Given: 5 on the rapier's d8 and 9 on the mark's die
        val expected = listOf(damagedBy(GOBLIN, 8, DamageType.Piercing), damagedBy(GOBLIN, 9, DamageType.Force))

        // When
        val fight = theRangerBesideTheGoblins(A_FOE_SLAYER, aGoblin(hp = 30, effects = listOf(MARKED_BY_THE_RANGER)))
        val actual = fight.running(
            DndFrame.ApplyHit(A_FOE_SLAYER.id, RAPIER, GOBLIN, critical = false, edge = Edge.None),
            ScriptedDice(listOf(5, 9)), rules = RANGER_RULES,
        ).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mark cast without a slot deals the d10 too`() {
        // Given
        val expected = aForceMarkOf("1d10")

        // When
        val actual = marksLeftBy(A_FOE_SLAYER, ActiveEffect.Source.ofSpell(HUNTERS_MARK.id, free = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `another spell's mark keeps its d6`() {
        // Given
        val expected = aForceMarkOf("1d6")

        // When
        val actual = marksLeftBy(A_FOE_SLAYER, ActiveEffect.Source.of("spell:srd52:spell/hex"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ranger without the feature marks with a d6`() {
        // Given
        val expected = aForceMarkOf("1d6")

        // When
        val actual = marksLeftBy(aRangerMarking(), MARKING)

        // Then
        assertEquals(expected, actual)
    }
}
