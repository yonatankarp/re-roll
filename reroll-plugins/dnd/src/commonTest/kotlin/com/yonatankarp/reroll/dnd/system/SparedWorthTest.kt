package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.WIZARD_LEVELLED
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import kotlin.test.Test
import kotlin.test.assertEquals

// The party's judge counts nothing for an affliction its target is spared: Sleep at a lone goblin immune to Exhaustion,
// and a made-up hold that spares the undead at one, are worth nothing, as is a hold sparing those immune to Exhaustion
// at one that is. The wizard companion on 5,5, the goblin 20 feet north on 5,1, the fighter player far off on 20,20.

private val G1 = goblinNumbered(1)

/** A made-up level 1 hold: a foe within 60 feet makes a Wisdom save or is Paralyzed; the undead succeed without a roll. */
private val A_HOLD_SPARING_THE_UNDEAD = Spell(
    spellId("made-up-hold"), Spell.Level.of(1), 60,
    Spell.Resolution.Save(
        Ability.Wisdom,
        Spell.Resolution.Save.OnFail.Afflicts(listOf(Condition.Paralyzed), sparedTypes = setOf(CreatureType.Undead)),
    ),
    concentration = 1,
)

/** A made-up level 1 hold as [A_HOLD_SPARING_THE_UNDEAD], but those immune to Exhaustion succeed without a roll. */
private val A_HOLD_SPARING_THE_TIRELESS = Spell(
    spellId("made-up-tireless-hold"), Spell.Level.of(1), 60,
    Spell.Resolution.Save(
        Ability.Wisdom,
        Spell.Resolution.Save.OnFail.Afflicts(listOf(Condition.Paralyzed), sparesExhaustionImmune = true),
    ),
    concentration = 1,
)

private fun anUndeadGoblin() = aGoblin(G1, statBlock = UNDEAD_SWORDSMAN) to Square(5, 1)

class SparedWorthTest {
    @Test
    fun `sleep at a lone goblin immune to exhaustion is worth nothing`() {
        // Given
        val wizard = aCompanion(pregen = SRD_WIZARD, build = wizardPregen(1).built())
        val fight = theCompanionAmong(wizard, aGoblin(G1, statBlock = TIRELESS_SWORDSMAN) to Square(5, 1))
        val expected = 0.0

        // When
        val actual = fight.worthOfTheTurns(TurnChoice.Cast(SLEEP.id, TurnChoice.Cast.Aim.Area))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hold sparing the undead at an undead goblin is worth nothing`() {
        // Given
        val wizard = aCompanion(pregen = SRD_WIZARD, build = wizardPregen(1, WIZARD_LEVELLED + A_HOLD_SPARING_THE_UNDEAD).built())
        val fight = theCompanionAmong(wizard, anUndeadGoblin())
        val hold = TurnChoice.Cast(A_HOLD_SPARING_THE_UNDEAD.id, TurnChoice.Cast.Aim.At(G1, TurnChoice.Use.Looks.HitPoints(0)))
        val expected = 0.0

        // When
        val actual = fight.worthOfTheTurns(hold)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hold sparing those immune to exhaustion is worth nothing at a goblin immune to it and something at one that is not`() {
        // Given
        val wizard = aCompanion(pregen = SRD_WIZARD, build = wizardPregen(1, WIZARD_LEVELLED + A_HOLD_SPARING_THE_TIRELESS).built())
        val hold = TurnChoice.Cast(A_HOLD_SPARING_THE_TIRELESS.id, TurnChoice.Cast.Aim.At(G1, TurnChoice.Use.Looks.HitPoints(0)))
        val expected = listOf(true, false)

        // When
        val actual = listOf(TIRELESS_SWORDSMAN, UNDEAD_SWORDSMAN).map { statBlock ->
            theCompanionAmong(wizard, aGoblin(G1, statBlock = statBlock) to Square(5, 1)).worthOfTheTurns(hold) == 0.0
        }

        // Then
        assertEquals(expected, actual)
    }
}
