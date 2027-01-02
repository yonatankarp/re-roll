package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.characterClass
import com.yonatankarp.reroll.dnd.character.monkPregen
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.MARTIAL_ARTS
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// A level 1 monk of Dexterity 16 with Deflect Attacks (a made-up copy of the feature, granted at its first level), hit
// by the goblin's scimitar (DodgeFixture): taking its Reaction cuts the attack's total damage by 1d10 plus its
// Dexterity modifier, 3, and its Monk level, 1, when the damage includes Bludgeoning, Piercing or Slashing.

private val PLAYER = ActorId.PLAYER

private val DEFLECT_ATTACKS: Feature.Id = featureId("deflect-attacks")

private val MONK: ContentId = requireNotNull(ContentId.parse("srd52:class/monk"))

private val THE_CUT = Amount(
    Amount.Rolled(DiceExpression.of("1d10"), null),
    Formula(0, listOf(Formula.Term.AbilityMod(Ability.Dexterity), Formula.Term.ClassLevel(MONK, Formula.Term.ClassLevel.Portion.Whole, 1)), null),
)

private val DEFLECTING = Feature(
    DEFLECT_ATTACKS, DEFLECT_ATTACKS.toString(),
    listOf(Passive.CutsAHit(THE_CUT, setOf(DamageType.Bludgeoning, DamageType.Piercing, DamageType.Slashing))), null, emptyList(),
)

private val A_DEFLECTING_MONK = characterClass(MONK.toString(), grants = mapOf(Level.of(1) to listOf(MARTIAL_ARTS, DEFLECTING)))

private fun theMonkStruck() = theGoblinStriking(thePlayerPlaying(monkPregen(characterClass = A_DEFLECTING_MONK).built()).copy(hp = 12))

private fun part(type: DamageType, amount: Int) = Trigger.DamageRolled.Part(type, amount)

private fun rolled(vararg parts: Trigger.DamageRolled.Part) = Trigger.DamageRolled(PLAYER, GOBLIN, parts.toList(), theScimitarHitting())

private fun deflecting(trigger: Trigger.DamageRolled) = DndFrame.React(PLAYER, Reaction.Feature(DEFLECT_ATTACKS), trigger)

class DeflectAttacksTest {
    @Test
    fun `the scimitar's slashing damage rolled is offered to be deflected`() {
        // Given: a 4, so 6 Slashing
        val expected = DndFrame.OfferReaction(rolled(part(DamageType.Slashing, 6)))

        // When
        val actual = theMonkStruck().dodging(theScimitarHitting(), 4).ran

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `deflecting cuts the damage by the d10 plus the dexterity modifier and monk level`() {
        // Given: 12 Slashing, cut by 3 on the d10, 3 and 1
        val expected = listOf(5 to DamageType.Slashing)

        // When
        val actual = theMonkStruck().dodging(deflecting(rolled(part(DamageType.Slashing, 12))), 3).dealt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `deflecting spends the monk's reaction`() {
        // Given
        val expected = listOf(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Reaction))

        // When
        val actual = theMonkStruck().dodging(deflecting(rolled(part(DamageType.Slashing, 12))), 3).own
            .filterIsInstance<DndEvent.BudgetSpent>()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cut larger than the damage leaves none of it to deal`() {
        // Given: 6 Slashing, cut by 10, 3 and 1
        val expected = 0

        // When
        val actual = theMonkStruck().dodging(deflecting(rolled(part(DamageType.Slashing, 6))), 10).dealt.sumOf { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cut comes off the attack's slashing first, then the mark's force`() {
        // Given: 6 Slashing and 4 Force, cut by 4, 3 and 1
        val expected = 2

        // When
        val actual = theMonkStruck().dodging(deflecting(rolled(part(DamageType.Slashing, 6), part(DamageType.Force, 4))), 4).dealt
            .filter { it.second == DamageType.Force }.sumOf { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit of fire damage alone is not offered to be deflected and lands as rolled`() {
        // Given
        val expected = listOf(6 to DamageType.Fire)

        // When
        val actual = theMonkStruck().dodging(DndFrame.OfferReaction(rolled(part(DamageType.Fire, 6)))).dealt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a slashing part that deals nothing does not make a force hit one to deflect`() {
        // Given
        val expected = listOf(5 to DamageType.Force)

        // When
        val actual = theMonkStruck().dodging(DndFrame.OfferReaction(rolled(part(DamageType.Slashing, 0), part(DamageType.Force, 5)))).dealt

        // Then
        assertEquals(expected, actual)
    }
}
