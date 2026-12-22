package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.testSpellId
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The type Chromatic Orb deals: of Acid, Cold, Fire, Lightning, Poison and Thunder, the one the target takes the most
// from, the first written of equals. The wizard on 5,5 casting at a goblin warrior made up immune to Acid on 5,1.

private val ACID_IMMUNE = testMonster("acid-immune")
private val UNDEFENDED = testMonster("dexterity-saving")

/** A made-up level 1 spell attack of 2d8 of Acid or Cold, whichever the target takes the most from, half on a miss. */
private val A_HALVING_ORB = Spell(
    testSpellId("halving-orb"), Spell.Level.of(1), 90,
    Spell.Resolution.Attack(
        DiceExpression.of("2d8"), DamageType.Acid, null, halvesOnAMiss = true, types = listOf(DamageType.Acid, DamageType.Cold),
    ),
)

private fun theOrbAtTheGoblin() = TurnChoice.Use(THE_ORB, GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt))

class ChromaticOrbTypeTest {
    @Test
    fun `a goblin immune to acid takes the orb as cold`() {
        // Given
        val fight = theOrbWizardAmong(aGoblin(hp = 20, statBlock = ACID_IMMUNE) to Square(5, 1))
        val expected = listOf(orbRolled(GOBLIN, 15), orbDamaged(GOBLIN, 6, type = DamageType.Cold))

        // When
        val actual = fight.orbed(castingTheOrbAt(GOBLIN), 15, 1, 2, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin resisting all six and vulnerable to fire takes the orb as fire, halved then doubled`() {
        // Given
        val fight = theOrbWizardAmong(aGoblin(hp = 20, statBlock = testMonster("orb-resistant-fire-vulnerable")) to Square(5, 1))
        val expected = listOf(orbRolled(GOBLIN, 15), orbDamaged(GOBLIN, 6, type = DamageType.Fire))

        // When
        val actual = fight.orbed(castingTheOrbAt(GOBLIN), 15, 1, 2, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the leap picks its type afresh for the goblin it goes to`() {
        // Given
        val fight = theOrbWizardAmong(aGoblin(hp = 20) to Square(5, 1), aGoblin(GOBLIN_2, hp = 20, statBlock = ACID_IMMUNE) to Square(7, 1))
        val expected = listOf(orbRolled(GOBLIN, 15), orbDamaged(GOBLIN, 9), orbRolled(GOBLIN_2, 14), orbDamaged(GOBLIN_2, 6, type = DamageType.Cold))

        // When
        val actual = fight.orbed(castingTheOrbAt(GOBLIN), 15, 2, 2, 5, 14, 1, 2, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a miss that deals half deals it of the type picked`() {
        // Given
        val wizard = thePlayer(SRD_WIZARD).copy(build = wizardPregen(1, levelled = listOf(A_HALVING_ORB)).built())
        val fight = theOrbWizardAmong(aGoblin(hp = 20, statBlock = ACID_IMMUNE) to Square(5, 1), wizard = wizard)
        val miss = DndFrame.ApplyMiss(ActorId.PLAYER, KnownAction.Id.Cast(A_HALVING_ORB.id), GOBLIN, Spell.Level.of(1))
        val expected = listOf(orbDamaged(GOBLIN, 4, type = DamageType.Cold))

        // When
        val actual = fight.orbed(miss, 3, 6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `against a goblin immune to acid the orb is worth what it is against one with no defences, as it deals cold`() {
        // Given
        val undefended = theOrbWizardAmong(aGoblin(hp = 20, statBlock = UNDEFENDED) to Square(5, 1))
        val expected = Judge(undefended, undefended.actors.getValue(ActorId.PLAYER), ARENA_RULEBOOK)
            .let { it.worth(undefended.actors.getValue(ActorId.PLAYER), theOrbAtTheGoblin()) }
        val immune = theOrbWizardAmong(aGoblin(hp = 20, statBlock = ACID_IMMUNE) to Square(5, 1))

        // When
        val actual = Judge(immune, immune.actors.getValue(ActorId.PLAYER), ARENA_RULEBOOK)
            .let { it.worth(immune.actors.getValue(ActorId.PLAYER), theOrbAtTheGoblin()) }

        // Then
        assertEquals(expected, actual)
    }
}
