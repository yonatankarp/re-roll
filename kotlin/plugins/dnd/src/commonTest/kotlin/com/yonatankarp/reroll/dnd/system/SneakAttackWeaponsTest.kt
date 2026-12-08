package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The weapons Sneak Attack is dealt with: those with the Finesse or the Ammunition property, thrown or not, and no
// other. The rogue, carrying only the weapon named, hits the goblin beside it with Advantage, 3 on the first die and 5
// and 6 on the next two.

private val PLAYER = ActorId.PLAYER

/** The rogue's hit with Advantage with [action], carrying only [weapon]. */
private fun hitWith(weapon: String, action: KnownAction.Id) =
    sneakingIn(aGoblinBesideTheRogue(aRogueWith(weapon)), action, 3, 5, 6, edge = Edge.Advantage)

/** A hit that dealt Sneak Attack: 3 on its die and the higher of 5 and 6 on the weapon's, with the modifier of 3. */
private val SNEAKED =
    Dealt(listOf(sneakAttackUsed(), savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 12, DamageType.Piercing)), listOf(3, 5, 6))

/**
 * A hit with a d6 weapon dealing [type] that dealt no Sneak Attack: the higher of 3 and 5, less 1 for the rogue's
 * Strength.
 */
private fun notSneaked(type: DamageType) = Dealt(listOf(savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 4, type)), listOf(3, 5))

class SneakAttackWeaponsTest {
    @Test
    fun `the shortbow's ammunition carries sneak attack`() {
        // Given
        val expected = SNEAKED

        // When
        val actual = hitWith("shortbow", SHORTBOW)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a light crossbow's ammunition carries sneak attack`() {
        // Given
        val expected = SNEAKED

        // When
        val actual = hitWith("light-crossbow", LIGHT_CROSSBOW)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a finesse rapier carries sneak attack`() {
        // Given
        val expected = SNEAKED

        // When
        val actual = hitWith("rapier", RAPIER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a thrown finesse dagger carries sneak attack`() {
        // Given: 3 on the Sneak Attack die, then the higher of 2 and 4 on the dagger's d4, and 3
        val expected = Dealt(listOf(sneakAttackUsed(), savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 10, DamageType.Piercing)), listOf(3, 2, 4))

        // When
        val actual = sneakingIn(aGoblinBesideTheRogue(aRogueWith("dagger")), THROWN_DAGGER, 3, 2, 4, edge = Edge.Advantage)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a thrown javelin carries no sneak attack though it hits from afar`() {
        // Given
        val expected = notSneaked(DamageType.Piercing)

        // When
        val actual = hitWith("javelin", THROWN_JAVELIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a javelin in hand carries no sneak attack`() {
        // Given
        val expected = notSneaked(DamageType.Piercing)

        // When
        val actual = hitWith("javelin", JAVELIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a light handaxe carries no sneak attack`() {
        // Given
        val expected = notSneaked(DamageType.Slashing)

        // When
        val actual = hitWith("handaxe", HANDAXE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a versatile quarterstaff carries no sneak attack`() {
        // Given
        val expected = notSneaked(DamageType.Bludgeoning)

        // When
        val actual = hitWith("quarterstaff", QUARTERSTAFF)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unarmed strike carries no sneak attack`() {
        // Given: 1 less the rogue's Strength of -1 deals nothing
        val expected = Dealt(listOf(savageAttackerUsed(PLAYER)), emptyList())

        // When
        val actual = hitWith("shortsword", UNARMED_STRIKE)

        // Then
        assertEquals(expected, actual)
    }
}
