package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// Uncanny Dodge (DodgeFixture): once a hit's damage is rolled and before any of it is dealt, its target may take its
// Reaction to halve the attack's damage, rounded down; the player is asked, a companion takes it at once.

private val PLAYER = ActorId.PLAYER

private val NO_REACTION = Actor.Budget(action = true, bonusAction = true, reaction = false)

private fun slashing(amount: Int) = Trigger.DamageRolled.Part(DamageType.Slashing, amount)

private fun rolledAgainst(bearer: ActorId, vararg parts: Trigger.DamageRolled.Part) =
    Trigger.DamageRolled(bearer, GOBLIN, parts.toList(), theScimitarHitting(bearer))

class UncannyDodgeTest {
    @Test
    fun `the scimitar's damage rolled is offered to be dodged before any of it is dealt`() {
        // Given: a 4, so 6 Slashing
        val fight = theGoblinStriking(aDodger())
        val expected = DndFrame.OfferReaction(rolledAgainst(PLAYER, slashing(6)))

        // When
        val actual = fight.dodging(theScimitarHitting(), 4).ran

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing is dealt while the dodge is offered`() {
        // Given
        val fight = theGoblinStriking(aDodger())
        val expected = emptyList<Pair<Int, DamageType?>>()

        // When
        val actual = fight.dodging(theScimitarHitting(), 4).dealt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player is asked whether to dodge, told nothing of the goblin's roll`() {
        // Given
        val fight = theGoblinStriking(aDodger())
        val expected = Question(
            "dnd5.5e:reaction:player:damage", PLAYER, "An attack hits you. Use your Reaction?",
            listOf(Option(Option.Id("feature:$UNCANNY_DODGE"), "Use $UNCANNY_DODGE"), Option(Option.Id("decline"), "Take the damage")),
        )

        // When
        val actual = fight.dodging(DndFrame.OfferReaction(rolledAgainst(PLAYER, slashing(6)))).asked?.question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dodging deals half the damage rolled`() {
        // Given
        val fight = theGoblinStriking(aDodger())
        val expected = listOf(3 to DamageType.Slashing)

        // When
        val actual = fight.dodging(DndFrame.React(PLAYER, Reaction.Feature(UNCANNY_DODGE), rolledAgainst(PLAYER, slashing(6)))).dealt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an odd damage is halved rounded down`() {
        // Given
        val fight = theGoblinStriking(aDodger())
        val expected = listOf(3 to DamageType.Slashing)

        // When
        val actual = fight.dodging(DndFrame.React(PLAYER, Reaction.Feature(UNCANNY_DODGE), rolledAgainst(PLAYER, slashing(7)))).dealt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack of two odd parts is halved over their sum, the point over going to the first`() {
        // Given: 3 Slashing and 3 Fire, 6 in all, halved to 3
        val fight = theGoblinStriking(aDodger())
        val dodged = rolledAgainst(PLAYER, slashing(3), Trigger.DamageRolled.Part(DamageType.Fire, 3))
        val expected = listOf(2 to DamageType.Slashing, 1 to DamageType.Fire)

        // When
        val actual = fight.dodging(DndFrame.React(PLAYER, Reaction.Feature(UNCANNY_DODGE), dodged)).dealt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dodging spends the reaction before the damage is dealt`() {
        // Given
        val fight = theGoblinStriking(aDodger())
        val expected = DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Reaction)

        // When
        val actual = fight.dodging(DndFrame.React(PLAYER, Reaction.Feature(UNCANNY_DODGE), rolledAgainst(PLAYER, slashing(6)))).own.first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `taking the damage deals it all and spends nothing`() {
        // Given
        val fight = theGoblinStriking(aDodger())
        val expected = listOf<DndEvent>(DndEvent.Damaged(PLAYER, 6, false, false, DamageType.Slashing, null))

        // When
        val actual = fight.dodging(DndFrame.LetPass(PLAYER, rolledAgainst(PLAYER, slashing(6)))).own

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dodge whose reaction went meanwhile deals the damage as rolled`() {
        // Given
        val fight = theGoblinStriking(aDodger(budget = NO_REACTION))
        val expected = listOf<DndEvent>(DndEvent.Damaged(PLAYER, 6, false, false, DamageType.Slashing, null))

        // When
        val actual = fight.dodging(DndFrame.React(PLAYER, Reaction.Feature(UNCANNY_DODGE), rolledAgainst(PLAYER, slashing(6)))).own

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin's mark on the hit is dealt whole beside the halved scimitar`() {
        // Given: 6 Slashing and 5 Force
        val fight = theGoblinStriking(aDodger().copy(effects = listOf(THE_GOBLINS_MARK)))
        val dodged = rolledAgainst(PLAYER, slashing(6), Trigger.DamageRolled.Part(DamageType.Force, 5))
        val expected = listOf(3 to DamageType.Slashing, 5 to DamageType.Force)

        // When
        val actual = fight.dodging(DndFrame.React(PLAYER, Reaction.Feature(UNCANNY_DODGE), dodged)).dealt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the mark's damage is rolled after the scimitar's and offered with it`() {
        // Given: a 4 for the scimitar, then a 5 for the mark
        val fight = theGoblinStriking(aDodger().copy(effects = listOf(THE_GOBLINS_MARK)))
        val expected = DndFrame.OfferReaction(rolledAgainst(PLAYER, slashing(6), Trigger.DamageRolled.Part(DamageType.Force, 5)))

        // When
        val actual = fight.dodging(theScimitarHitting(), 4, 5).ran

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion dodges at once`() {
        // Given
        val fight = theGoblinStriking(aDodgingCompanion())
        val dodged = rolledAgainst(ALLY, slashing(6))
        val expected = DndFrame.React(ALLY, Reaction.Feature(UNCANNY_DODGE), dodged)

        // When
        val actual = fight.dodging(DndFrame.OfferReaction(dodged)).ran

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero without the feature is dealt the hit at once on the same dice`() {
        // Given
        val fight = theGoblinStriking(aDodger(dodges = false))
        val expected = listOf(6 to DamageType.Slashing)

        // When
        val actual = fight.dodging(theScimitarHitting(), 4).dealt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invisible goblin the hero can't see is not dodged`() {
        // Given
        val fight = theGoblinStriking(aDodger(), aGoblin(hp = 30, effects = listOf(given(Condition.Invisible, GOBLIN))))
        val expected = listOf(6 to DamageType.Slashing)

        // When
        val actual = fight.dodging(theScimitarHitting(), 4).dealt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero with no reaction left is dealt the hit at once`() {
        // Given
        val fight = theGoblinStriking(aDodger(budget = NO_REACTION))
        val expected = listOf(6 to DamageType.Slashing)

        // When
        val actual = fight.dodging(theScimitarHitting(), 4).dealt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an incapacitated hero is dealt the hit at once`() {
        // Given
        val fight = theGoblinStriking(aDodger().copy(effects = listOf(given(Condition.Incapacitated, GOBLIN))))
        val expected = listOf(6 to DamageType.Slashing)

        // When
        val actual = fight.dodging(theScimitarHitting(), 4).dealt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an offer the hero can no longer take deals the damage as rolled`() {
        // Given
        val fight = theGoblinStriking(aDodger(budget = NO_REACTION))
        val expected = listOf(6 to DamageType.Slashing)

        // When
        val actual = fight.dodging(DndFrame.OfferReaction(rolledAgainst(PLAYER, slashing(6)))).dealt

        // Then
        assertEquals(expected, actual)
    }
}
