package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Where Uncanny Dodge (DodgeFixture) is offered and what it halves: not for a hit whose attack leaps or deals nothing,
// nor to a hero at 0 Hit Points; the attack's own damage halved over its sum, the point over going to its first odd
// part, and a favor on the attacker dealt whole beside it.

private val PLAYER = ActorId.PLAYER

private fun part(type: DamageType, amount: Int) = Trigger.DamageRolled.Part(type, amount)

/** The goblin's scimitar damage rolled as [parts], leaping on or not. */
private fun rolled(vararg parts: Map<DamageType, Int>, leaps: Boolean = false) = RolledHit(emptyList(), parts.toList(), 0, leaps)

/** A favor of 1d4 Radiant on the ally's weapon attacks, as Divine Favor gives. */
private val A_FAVOR = ActiveEffect(
    ActiveEffect.Source.of("test:favor"), ALLY,
    ActiveEffect.What.Changes(Modifier.Favored(DiceExpression.of("1d4"), DamageType.Radiant)), ActiveEffect.Lasts.UntilEnded,
)

class DodgeEdgesTest {
    @Test
    fun `a hit whose attack leaps on is not offered to be dodged`() {
        // Given
        val fight = theGoblinStriking(aDodger())
        val expected = null

        // When
        val actual = fight.dodgeOffer(theScimitarHitting(), rolled(mapOf(DamageType.Acid to 6), leaps = true), RIDER_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit whose damage rolled is nothing is not offered to be dodged`() {
        // Given
        val fight = theGoblinStriking(aDodger())
        val expected = null

        // When
        val actual = fight.dodgeOffer(theScimitarHitting(), rolled(mapOf(DamageType.Slashing to 0)), RIDER_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero at 0 hit points with no condition is dealt the hit at once`() {
        // Given
        val fight = theGoblinStriking(aDodger(hp = 0))
        val expected = listOf(6 to DamageType.Slashing)

        // When
        val actual = fight.dodging(theScimitarHitting(), 4).dealt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an uneven attack's point over goes to its first odd part, past an even one`() {
        // Given: 4 Slashing, 5 Fire and 3 Cold, 12 in all, halved to 6: 2, 2 and 1, and the point over to the Fire
        val fight = theGoblinStriking(aDodger())
        val dodged = Trigger.DamageRolled(PLAYER, GOBLIN, listOf(part(DamageType.Slashing, 4), part(DamageType.Fire, 5), part(DamageType.Cold, 3)), theScimitarHitting())
        val expected = listOf(2 to DamageType.Slashing, 3 to DamageType.Fire, 1 to DamageType.Cold)

        // When
        val actual = fight.dodging(DndFrame.React(PLAYER, Reaction.Feature(UNCANNY_DODGE), dodged)).dealt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a favor on the attacker is dealt whole beside the halved longsword`() {
        // Given: the ally's longsword for 6 Slashing and its favor for 3 Radiant
        val fight = anArena(aCompanion(effects = listOf(A_FAVOR)) to Square(5, 4), aDodger() to Square(5, 5))
        val hit = DndFrame.ApplyHit(ALLY, LONGSWORD, PLAYER, false, Edge.None)
        val dodged = Trigger.DamageRolled(PLAYER, ALLY, listOf(part(DamageType.Slashing, 6), part(DamageType.Radiant, 3)), hit)
        val expected = listOf(3 to DamageType.Slashing, 3 to DamageType.Radiant)

        // When
        val actual = fight.dodging(DndFrame.React(PLAYER, Reaction.Feature(UNCANNY_DODGE), dodged)).dealt

        // Then
        assertEquals(expected, actual)
    }
}
