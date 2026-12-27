package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.WIZARD_LEVELLED
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.RAY_OF_SICKNESS
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A creature immune to a condition is never given it by a spell: Ray of Sickness's hit still deals its 2d8 Poison to a
// goblin immune to being Poisoned, a grovelling goblin immune to being Prone is only halted, Sleep leaves nothing on a
// goblin immune to being Incapacitated, and a sleeper immune to being Unconscious that fails its save again is freed of
// the spell. The save is made all the same.

private val PLAYER = ActorId.PLAYER

private fun aGoblinImmuneTo(condition: Condition) = aGoblin(statBlock = immuneTo(condition))

class ConditionImmunityTest {
    @Test
    fun `ray of sickness deals its poison to a goblin immune to being poisoned and leaves it unpoisoned`() {
        // Given
        val wizard = thePlayer(SRD_WIZARD).copy(build = wizardPregen(1, WIZARD_LEVELLED + RAY_OF_SICKNESS).built())
        val fight = anArena(wizard to Square(5, 5), aGoblinImmuneTo(Condition.Poisoned) to Square(5, 1))
        val hit = DndFrame.ApplyHit(
            PLAYER, KnownAction.Id.Cast(RAY_OF_SICKNESS.id), GOBLIN, critical = false, edge = Edge.None, slot = Spell.Level.of(1),
        )
        val expected = listOf(Occurrence.Own(DndEvent.Damaged(GOBLIN, 7, false, false, DamageType.Poison)))

        // When
        val actual = ARENA_RULES.runFrame(hit, fight, ScriptedDice(listOf(3, 4))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin immune to being prone told to grovel is only halted`() {
        // Given
        val fight = theClericFacingAGoblin(goblin = aGoblinImmuneTo(Condition.Prone))
        val expected = listOf(Occurrence.Own(DndEvent.EffectAdded(GOBLIN, halted())))

        // When
        val actual = fight.played(theGoblinGiven(GROVEL)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sleep leaves nothing on a goblin immune to being incapacitated that fails its save`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins(goblin = aGoblinImmuneTo(Condition.Incapacitated))
        val expected = SLEEP_PAID + CONCENTRATING_ON_SLEEP + aGoblinSavingAgainstSleep(GOBLIN, 3, 2) +
            aGoblinSavingAgainstSleep(GOBLIN_2, 15, 14)

        // When
        val actual = fight.played(sleepAimedAt(Square(5, 1)), 3, 15).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sleeper immune to being unconscious failing its save again is freed of the spell`() {
        // Given
        val sleeper = aGoblin(effects = listOf(putToSleep()), statBlock = immuneTo(Condition.Unconscious))
        val fight = theWizardFacingTheSleepyGoblins(goblin = sleeper).atTurnOf(GOBLIN)
        val expected = listOf(
            aGoblinSavingAgainstSleep(GOBLIN, 13, 12), Occurrence.Own(DndEvent.EffectEnded(GOBLIN, SLEEPING, PLAYER)),
            Occurrence.Own(DndEvent.TurnAdvanced),
        )

        // When
        val actual = fight.played(DndFrame.EndTurn, 13).events

        // Then
        assertEquals(expected, actual)
    }
}
