package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Where Chromatic Orb leaps from a goblin of 20 Hit Points it hit on 5,1, its d8s showing 2, 2 and 5 for 9: to the
// goblin nearest it within 30 feet, of those as near the one with the fewest Hit Points, then the first in the
// Initiative order. A leap's attack roll is a 14 and its dice 1, 2 and 3 for 6.

private val LEAPT_TO_GOBLIN_2 = listOf(orbRolled(GOBLIN, 15), orbDamaged(GOBLIN, 9), orbRolled(GOBLIN_2, 14), orbDamaged(GOBLIN_2, 6))

private val LEAPT_TO_GOBLIN_3 = listOf(orbRolled(GOBLIN, 15), orbDamaged(GOBLIN, 9), orbRolled(GOBLIN_3, 14), orbDamaged(GOBLIN_3, 6))

private val WENT_NO_FURTHER = listOf(orbRolled(GOBLIN, 15), orbDamaged(GOBLIN, 9))

/** The goblin hit on 5,1 among [others]. */
private fun hitAmong(vararg others: Pair<Actor, Square>, wizard: Actor = anOrbWizard()) =
    theOrbWizardAmong(aGoblin(hp = 20) to Square(5, 1), *others, wizard = wizard)

private fun goblin(id: ActorId, hp: Int = 20) = aGoblin(id, hp = hp)

class ChromaticOrbLeapTest {
    @Test
    fun `with no goblin within 30 feet of the one hit it goes no further`() {
        // Given
        val fight = hitAmong(goblin(GOBLIN_2) to Square(5, 15))

        // When
        val actual = fight.orbed(castingTheOrbAt(GOBLIN), 15, 2, 2, 5)

        // Then
        assertEquals(WENT_NO_FURTHER, actual)
    }

    @Test
    fun `a goblin exactly 30 feet off is in reach`() {
        // Given
        val fight = hitAmong(goblin(GOBLIN_2) to Square(11, 1))

        // When
        val actual = fight.orbed(castingTheOrbAt(GOBLIN), 15, 2, 2, 5, 14, 1, 2, 3)

        // Then
        assertEquals(LEAPT_TO_GOBLIN_2, actual)
    }

    @Test
    fun `it leaps to a goblin within 30 feet of the one hit though beyond the orb's 90 feet from the wizard`() {
        // Given: the goblin hit 85 feet from the wizard, the next 20 feet from it and 105 from the wizard, in the open
        val fight = theOrbWizardAmong(aGoblin(hp = 20) to Square(5, 22), goblin(GOBLIN_2) to Square(9, 26))

        // When
        val actual = fight.orbed(castingTheOrbAt(GOBLIN), 15, 2, 2, 5, 14, 1, 2, 3)

        // Then
        assertEquals(LEAPT_TO_GOBLIN_2, actual)
    }

    @Test
    fun `a goblin 35 feet off is out of reach`() {
        // Given
        val fight = hitAmong(goblin(GOBLIN_2) to Square(12, 1))

        // When
        val actual = fight.orbed(castingTheOrbAt(GOBLIN), 15, 2, 2, 5)

        // Then
        assertEquals(WENT_NO_FURTHER, actual)
    }

    @Test
    fun `of two as near it goes to the one with fewer hit points`() {
        // Given
        val fight = hitAmong(goblin(GOBLIN_2) to Square(7, 1), goblin(GOBLIN_3, hp = 8) to Square(3, 1))

        // When
        val actual = fight.orbed(castingTheOrbAt(GOBLIN), 15, 2, 2, 5, 14, 1, 2, 3)

        // Then
        assertEquals(LEAPT_TO_GOBLIN_3, actual)
    }

    @Test
    fun `of two alike it goes to the first in the initiative order`() {
        // Given
        val fight = hitAmong(goblin(GOBLIN_2) to Square(7, 1), goblin(GOBLIN_3) to Square(3, 1))

        // When
        val actual = fight.orbed(castingTheOrbAt(GOBLIN), 15, 2, 2, 5, 14, 1, 2, 3)

        // Then
        assertEquals(LEAPT_TO_GOBLIN_2, actual)
    }

    @Test
    fun `the nearer goblin is taken over one farther with fewer hit points`() {
        // Given
        val fight = hitAmong(goblin(GOBLIN_2, hp = 3) to Square(8, 1), goblin(GOBLIN_3) to Square(4, 1))

        // When
        val actual = fight.orbed(castingTheOrbAt(GOBLIN), 15, 2, 2, 5, 14, 1, 2, 3)

        // Then
        assertEquals(LEAPT_TO_GOBLIN_3, actual)
    }

    @Test
    fun `a goblin already down is passed over`() {
        // Given
        val fight = hitAmong(goblin(GOBLIN_2, hp = 0) to Square(6, 1), goblin(GOBLIN_3) to Square(8, 1))

        // When
        val actual = fight.orbed(castingTheOrbAt(GOBLIN), 15, 2, 2, 5, 14, 1, 2, 3)

        // Then
        assertEquals(LEAPT_TO_GOBLIN_3, actual)
    }

    @Test
    fun `a goblin that has the wizard charmed is passed over, as the charmed can't target their charmer`() {
        // Given
        val charmed = anOrbWizard().let { it.copy(effects = it.effects + given(Condition.Charmed, by = GOBLIN_2)) }
        val fight = hitAmong(goblin(GOBLIN_2) to Square(7, 1), goblin(GOBLIN_3) to Square(3, 1), wizard = charmed)

        // When
        val actual = fight.orbed(castingTheOrbAt(GOBLIN), 15, 2, 2, 5, 14, 1, 2, 3)

        // Then
        assertEquals(LEAPT_TO_GOBLIN_3, actual)
    }

    @Test
    fun `a leap that misses asks the inspired wizard to reroll it, keeping whom the orb struck`() {
        // Given
        val fight = hitAmong(goblin(GOBLIN_2) to Square(7, 1), wizard = anOrbWizard(inspired = true))
        val expected = MissedAttack(ActorId.PLAYER, THE_ORB, GOBLIN_2, slot = Spell.Level.of(1), leapt = listOf(GOBLIN), type = DamageType.Acid)

        // When
        val actual = fight.played(castingTheOrbAt(GOBLIN), 15, 2, 2, 5, 3, answering = BY_POLICY).asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rerolled leap that hits with matching dice goes no further from a level 1 slot`() {
        // Given
        val missed = hitAmong(goblin(GOBLIN_2) to Square(7, 1), goblin(GOBLIN_3) to Square(3, 1), wizard = anOrbWizard(inspired = true))
            .played(castingTheOrbAt(GOBLIN), 15, 2, 2, 5, 3, answering = BY_POLICY)
        val reroll = checkNotNull(missed.asked as? MissedAttack).answered(MissedAttack.REROLL.id)
        val expected = listOf(orbRolled(GOBLIN_2, 14), orbDamaged(GOBLIN_2, 9))

        // When
        val actual = missed.state.orbed(reroll, 14, 2, 2, 5, 14, 1, 2, 3)

        // Then
        assertEquals(expected, actual)
    }
}
