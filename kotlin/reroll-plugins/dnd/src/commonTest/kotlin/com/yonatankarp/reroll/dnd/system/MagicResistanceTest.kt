package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Magic Resistance gives Advantage on saves against spells: two d20s, the higher counting. A goblin warrior made up with
// it (Constitution +0, Wisdom -1) beside the level 1 wizard (spell save DC 13) or facing the cleric and the wizard's
// spells, against a plain goblin warrior, on the faces given.

private val PLAYER = ActorId.PLAYER

/** The wizard on 5,5 and [goblin] beside it on 5,4. */
private fun besideTheWizard(goblin: Actor): DndState = anArena(aWizard(1) to Square(5, 5), goblin to Square(5, 4))

private fun dice(vararg faces: Int) = ScriptedDice(faces.toList())

/** [goblin]'s save of [ability] against DC 13, the d20 that counted showing [natural] for a [total]. */
private fun save(ability: Ability, natural: Int, total: Int, goblin: ActorId = GOBLIN) = aSave(goblin, ability, 13, natural, total)

/** [goblin]'s Constitution save against the wizard's 8 Fire damage, halved on a success, from [spell] or from none. */
private fun DndState.burned(goblin: ActorId = GOBLIN, spell: String? = "fire-bolt", vararg faces: Int): List<Occurrence<DndEvent>> =
    savedAgainst(
        actors.getValue(PLAYER), Ability.Constitution, mapOf(DamageType.Fire to 8), SavedDamage.Half, goblin, ARENA_RULEBOOK,
        dice(*faces), spell?.let(::spellId),
    ).events

private fun burnt(amount: Int) = DndEvent.Damaged(GOBLIN, amount, false, false, DamageType.Fire)

/** What holds a creature until it makes a Wisdom save against DC 13 at its turn's end, from [source]. */
private fun aHold(source: ActiveEffect.Source) = ActiveEffect(
    source, PLAYER, ActiveEffect.What.Has(Condition.Charmed), ActiveEffect.Lasts.UntilEnded,
    repeats = ActiveEffect.RepeatedSave(Ability.Wisdom, Dc.of(13), null),
)

private val HELD_BY_A_SPELL = ActiveEffect.Source.ofSpell(spellId("hold-person"))

private val HELD_BY_NO_SPELL = ActiveEffect.Source.of("test:hold")

class MagicResistanceTest {
    @Test
    fun `a magic resistant goblin saves against a damaging spell with advantage, the higher d20 counting`() {
        // Given
        val expected = listOf(save(Ability.Constitution, 15, 15), burnt(4)).map { Occurrence.Own(it) }

        // When
        val actual = besideTheWizard(aMagicResistantGoblin()).burned(faces = intArrayOf(5, 15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic resistant goblin saves against damage from no spell without advantage`() {
        // Given
        val expected = listOf(save(Ability.Constitution, 5, 5), burnt(8)).map { Occurrence.Own(it) }

        // When
        val actual = besideTheWizard(aMagicResistantGoblin()).burned(spell = null, faces = intArrayOf(5, 15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin without magic resistance saves against a damaging spell without advantage`() {
        // Given
        val expected = listOf(save(Ability.Constitution, 5, 5), burnt(8)).map { Occurrence.Own(it) }

        // When
        val actual = besideTheWizard(aGoblin()).burned(faces = intArrayOf(5, 15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic resistant goblin saves against sleep with advantage while the plain goblin beside it does not`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins(goblin = aMagicResistantGoblin())
        val expected = SLEEP_PAID + CONCENTRATING_ON_SLEEP + aGoblinSavingAgainstSleep(GOBLIN, 15, 14) +
            aGoblinSavingAgainstSleep(GOBLIN_2, 3, 2) + fallingAsleep(GOBLIN_2)

        // When
        val actual = fight.played(sleepAimedAt(Square(5, 1)), 3, 15, 3, 15).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic resistant goblin saves against command with advantage, leaving the cleric nothing to pick`() {
        // Given
        val fight = theClericFacingAGoblin(goblin = aMagicResistantGoblin())
        val expected = COMMAND_PAID + theGoblinSavingAgainstCommand(15, 14) to null

        // When
        val actual = fight.played(COMMAND_AT_THE_GOBLIN, 3, 15).let { it.events to it.asked }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic resistant goblin saves again at its turn's end against a spell with advantage, which ends what holds it`() {
        // Given
        val goblin = aMagicResistantGoblin().copy(effects = listOf(aHold(HELD_BY_A_SPELL)))
        val expected = listOf(save(Ability.Wisdom, 15, 14), DndEvent.EffectEnded(GOBLIN, HELD_BY_A_SPELL, PLAYER))

        // When
        val actual = besideTheWizard(goblin).savedAgain(goblin, ARENA_RULEBOOK, dice(5, 15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic resistant goblin saves again at its turn's end against no spell without advantage`() {
        // Given
        val goblin = aMagicResistantGoblin().copy(effects = listOf(aHold(HELD_BY_NO_SPELL)))
        val expected = listOf(save(Ability.Wisdom, 5, 4))

        // When
        val actual = besideTheWizard(goblin).savedAgain(goblin, ARENA_RULEBOOK, dice(5, 15))

        // Then
        assertEquals(expected, actual)
    }
}
