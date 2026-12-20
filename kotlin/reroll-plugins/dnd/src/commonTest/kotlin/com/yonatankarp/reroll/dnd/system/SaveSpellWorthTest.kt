package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.DISSONANT_WHISPERS
import com.yonatankarp.reroll.dnd.spellcasting.INFLICT_WOUNDS
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// The wizard player on 5,5, alone on its side, weighing a save spell at one goblin that takes half on a success: the
// share of the goblin's Hit Points it likely loses (all of the dice on a failed save, half on a success) times what it
// deals a round, less the slot's price; fleeing from Dissonant Whispers is worth nothing. Goblins on 5,1 and 9,1, or for
// Inflict Wounds on 5,4, beside the wizard, and 5,3.

/** The wizard pregen as the player at [level] and [hp], knowing [spell] as its only levelled spell, having spent [spent]. */
private fun aWizardKnowing(spell: Spell, level: Int = 1, hp: Int = 8, spent: Actor.Spent = Actor.Spent.Nothing) =
    thePlayer(SRD_WIZARD).copy(build = wizardPregen(level, levelled = listOf(spell)).built(), hp = hp, spent = spent)

/** The [wizard] knowing Dissonant Whispers among goblins on 5,1 at [hp] and 9,1 at [secondHp]. */
private fun theWhispererAmong(wizard: Actor = aWizardKnowing(DISSONANT_WHISPERS), hp: Int = 10, secondHp: Int = 10): DndState =
    anArena(wizard to Square(5, 5), aGoblin(hp = hp) to Square(5, 1), aGoblin(GOBLIN_2, hp = secondHp) to Square(9, 1))

/** The wizard knowing Inflict Wounds beside a goblin on [hp], another behind it. */
private fun theToucherBeside(hp: Int = 10): DndState = anArena(
    aWizardKnowing(INFLICT_WOUNDS) to Square(5, 5), aGoblin(hp = hp) to Square(5, 4), aGoblin(GOBLIN_2) to Square(5, 3),
)

/** Casting [spell] at [target], with a higher [slot] when one is named. */
private fun castingAtThe(spell: Spell, target: ActorId = GOBLIN, slot: Int? = null) = TurnChoice.Cast(
    spell.id, TurnChoice.Cast.Aim.At(target, TurnChoice.Use.Looks.HitPoints(0)), slot?.let(Spell.Level::of),
)

/** The damage a round the player is likely to deal, as the party's judge weighs it. */
private fun DndState.theWizardsThreat(): Double = threat(actors.getValue(ActorId.PLAYER), PARTY_RULEBOOK)

class SaveSpellWorthTest {
    @Test
    fun `dissonant whispers at an unhurt goblin is worth the share of it likely lost, less the slot`() {
        // Given
        val fight = theWhispererAmong()
        val expected = 3.2029106484375

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(castingAtThe(DISSONANT_WHISPERS)))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `at level 3 a level 1 slot is worth less, the wizard's hit points making the fight easier`() {
        // Given
        val fight = theWhispererAmong(aWizardKnowing(DISSONANT_WHISPERS, level = 3, hp = 24))
        val expected = 2.980712109375

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(castingAtThe(DISSONANT_WHISPERS)))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `a level 2 slot adds a die`() {
        // Given
        val fight = theWhispererAmong(aWizardKnowing(DISSONANT_WHISPERS, level = 3, hp = 24))
        val expected = 3.2118023437500005

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(castingAtThe(DISSONANT_WHISPERS, slot = 2)))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `a goblin on 4 hit points is worth more, being nearer to dropping`() {
        // Given
        val fight = theWhispererAmong(hp = 4)
        val expected = 3.6840710156250003

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(castingAtThe(DISSONANT_WHISPERS)))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `an unhurt goblin beside one on 4 hit points is worth less, the foes' hit points being fewer`() {
        // Given
        val fight = theWhispererAmong(hp = 4)
        val expected = 3.182006953125

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(castingAtThe(DISSONANT_WHISPERS, GOBLIN_2)))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `a goblin with no reaction left is worth the same, as fleeing is worth nothing`() {
        // Given
        val spent = aGoblin().copy(budget = Actor.Budget(action = true, bonusAction = true, reaction = false))
        val fight = anArena(aWizardKnowing(DISSONANT_WHISPERS) to Square(5, 5), spent to Square(5, 1), aGoblin(GOBLIN_2) to Square(9, 1))
        val expected = 3.2029106484375

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(castingAtThe(DISSONANT_WHISPERS)))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `inflict wounds at the goblin beside the wizard is worth what it likely takes, less the slot`() {
        // Given
        val fight = theToucherBeside()
        val expected = 3.2537505000000007

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(castingAtThe(INFLICT_WOUNDS)))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `a wizard knowing dissonant whispers threatens its dice each round`() {
        // Given
        val fight = theWhispererAmong()
        val expected = 8.6625

        // When
        val actual = fight.theWizardsThreat()

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `a wizard knowing inflict wounds threatens its dice each round`() {
        // Given
        val fight = theToucherBeside()
        val expected = 8.8

        // When
        val actual = fight.theWizardsThreat()

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `with its slots spent the wizard threatens no more than its cantrips`() {
        // Given
        val fight = theWhispererAmong(aWizardKnowing(DISSONANT_WHISPERS, spent = slotsSpent(1 to 2)))
        val expected = 3.1762500000000005

        // When
        val actual = fight.theWizardsThreat()

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `the wizard whispers at the first of two unhurt goblins`() {
        // Given
        val fight = theWhispererAmong()
        val expected = Option.Id("$DISSONANT_WHISPERS_KEY|goblin")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard whispers at the goblin on 4 hit points`() {
        // Given
        val fight = theWhispererAmong(secondHp = 4)
        val expected = Option.Id("$DISSONANT_WHISPERS_KEY|goblin-2")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its slots spent the wizard shoots fire bolt`() {
        // Given
        val fight = theWhispererAmong(aWizardKnowing(DISSONANT_WHISPERS, spent = slotsSpent(1 to 2)))
        val expected = Option.Id("spell:srd52:spell/fire-bolt|goblin")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard touches even a goblin on 3 hit points with inflict wounds`() {
        // Given
        val fight = theToucherBeside(hp = 3)
        val expected = Option.Id("spell:srd52:spell/inflict-wounds|goblin")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
