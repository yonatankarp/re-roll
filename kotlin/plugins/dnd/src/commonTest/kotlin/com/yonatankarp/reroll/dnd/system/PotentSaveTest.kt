package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.SACRED_FLAME
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Potent Cantrip on a save: a creature that saves against an Evoker's damaging cantrip takes half its damage, rounded
// down, where it would take none. The cleric pregen's first level turned Evoker (Wizard 3), whose spell save DC is 9,
// calls Sacred Flame down on a goblin warrior (+2 to Dexterity saves) beside it on 5,4, the d8 rolled first.

private val PLAYER = ActorId.PLAYER
private val THE_ACTION_SPENT: Occurrence<DndEvent> = Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Action))

private fun theGoblinSaving(natural: Int, dc: Int = 9): Occurrence<DndEvent> =
    Occurrence.Own(aSave(GOBLIN, Ability.Dexterity, dc, natural, natural + 2))

private fun theGoblinTaking(damage: Int): Occurrence<DndEvent> =
    Occurrence.Own(DndEvent.Damaged(GOBLIN, damage, false, false, DamageType.Radiant))

private fun theCasterBesideAGoblin(caster: Actor = aClericTurnedEvoker()) = anArena(caster to Square(5, 5), aGoblin() to Square(5, 4))

private fun DndState.calling(vararg faces: Int) =
    ARENA_RULES.runFrame(castingAt(SACRED_FLAME.id, GOBLIN), this, ScriptedDice(faces.toList())).events

/** The evoking cleric as a companion, its slots spent, with the goblin beside it and the fighter player on 6,6. */
private fun theEvokerCompanion() = theCompanionAmong(
    aCompanion(pregen = SRD_CLERIC, build = aClericTurnedEvoker().build, spent = slotsSpent(1 to 4, 2 to 2)),
    aGoblin() to Square(5, 4),
    playerAt = Square(6, 6),
)

private val SACRED_FLAME_AT_THE_GOBLIN = TurnChoice.Cast(SACRED_FLAME.id, TurnChoice.Cast.Aim.At(GOBLIN, TurnChoice.Use.Looks.HitPoints(10)))

class PotentSaveTest {
    @Test
    fun `a goblin saving against the evoker's sacred flame takes half the d8`() {
        // Given
        val expected = listOf(THE_ACTION_SPENT, theGoblinSaving(18), theGoblinTaking(2))

        // When
        val actual = theCasterBesideAGoblin().calling(5, 18)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `half of a 1 is nothing`() {
        // Given
        val expected = listOf(THE_ACTION_SPENT, theGoblinSaving(18))

        // When
        val actual = theCasterBesideAGoblin().calling(1, 18)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin failing takes the whole d8`() {
        // Given
        val expected = listOf(THE_ACTION_SPENT, theGoblinSaving(2), theGoblinTaking(5))

        // When
        val actual = theCasterBesideAGoblin().calling(5, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin saving against a cleric without it takes nothing`() {
        // Given
        val expected = listOf(THE_ACTION_SPENT, theGoblinSaving(18, dc = 13))

        // When
        val actual = theCasterBesideAGoblin(aCleric(1)).calling(5, 18)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the half on a save is in what the companion's sacred flame is worth`() {
        // Given
        val fight = theEvokerCompanion()
        val expected = 0.6334453125

        // When
        val actual = fight.worthOfTheTurns(SACRED_FLAME_AT_THE_GOBLIN)

        // Then
        assertEquals(expected, actual)
    }
}
