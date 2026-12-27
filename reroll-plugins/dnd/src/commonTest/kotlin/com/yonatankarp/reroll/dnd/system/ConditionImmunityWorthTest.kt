package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.WIZARD_LEVELLED
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.RAY_OF_SICKNESS
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import kotlin.test.Test
import kotlin.test.assertEquals

// The party's judge counts nothing for a condition its target is immune to: Ray of Sickness at a goblin immune to being
// Poisoned is worth its damage alone, a command to grovel at a goblin immune to being Prone only the halt, and Sleep at
// a lone goblin immune to being Incapacitated nothing. The companion on 5,5, the goblin 20 feet north on 5,1, the player
// far off on 20,20 (the cleric before the ray, the fighter otherwise).

private val G1 = goblinNumbered(1)

private fun aGoblinImmuneTo(condition: Condition) = aGoblin(G1, statBlock = immuneTo(condition)) to Square(5, 1)

/** Command with grovelling its only command, so the cleric would pick it. */
private val GROVEL_ONLY = Spell(
    spellId("command"), Spell.Level.of(1), 60,
    Spell.Resolution.Save(Ability.Wisdom, Spell.Resolution.Save.OnFail.Commanded(listOf(GROVEL))),
)

class ConditionImmunityWorthTest {
    @Test
    fun `the ray at a goblin immune to being poisoned is worth its damage alone`() {
        // Given
        val wizard = aCompanion(pregen = SRD_WIZARD, build = wizardPregen(1, WIZARD_LEVELLED + RAY_OF_SICKNESS).built())
        val fight = anArena(wizard to Square(5, 5), aGoblinImmuneTo(Condition.Poisoned), thePlayer(SRD_CLERIC) to Square(20, 20))
        val ray = TurnChoice.Use(KnownAction.Id.Cast(RAY_OF_SICKNESS.id), G1, TurnChoice.Use.Looks.HitPoints(0))
        val expected = 0.8170903125000004

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(ray))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `a command to grovel at a goblin immune to being prone is worth only the halt`() {
        // Given
        val cleric = aCompanion(pregen = SRD_CLERIC, build = clericPregen(1, levelled = listOf(GROVEL_ONLY, BLESS)).built())
        val fight = theCompanionAmong(cleric, aGoblinImmuneTo(Condition.Prone))
        val command = TurnChoice.Cast(GROVEL_ONLY.id, TurnChoice.Cast.Aim.At(G1, TurnChoice.Use.Looks.HitPoints(0)))
        val expected = 0.686165930419922

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(command))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `sleep at a lone goblin immune to being incapacitated is worth nothing`() {
        // Given
        val wizard = aCompanion(pregen = SRD_WIZARD, build = wizardPregen(1).built())
        val fight = theCompanionAmong(wizard, aGoblinImmuneTo(Condition.Incapacitated))
        val expected = 0.0

        // When
        val actual = fight.worthOfTheTurns(TurnChoice.Cast(SLEEP.id, TurnChoice.Cast.Aim.Area))

        // Then
        assertEquals(expected, actual)
    }
}
