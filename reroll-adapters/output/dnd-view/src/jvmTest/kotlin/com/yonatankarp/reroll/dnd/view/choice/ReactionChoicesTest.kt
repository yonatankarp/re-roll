package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_2
import com.yonatankarp.reroll.dnd.system.Reaction
import com.yonatankarp.reroll.dnd.system.ReactionOffer
import com.yonatankarp.reroll.dnd.system.Trigger
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// The player asked whether to use its Reaction on a goblin's hit at the roadside: Shield named with its slot, then
// taking the hit; and on the goblin's damage: Hellish Rebuke named with the goblin it strikes and its slot, then letting
// it pass; on the goblin's Magic Missile, Shield named with its slot, then letting it pass; and on a hit, Shield and then
// a feature making the goblin roll again, then taking the hit; and on its damage rolled, a feature halving it, then
// taking the damage. Asked of the hero,
// the options stand under no heading; asked about a hit on anyone else, under that one's name.

private val SHIELD = spellId("shield")

private val THE_HIT = Trigger.Hit(DndFrame.ApplyHit(ROADSIDE_GOBLIN_1, KnownAction.Id.Printed(0), ActorId.PLAYER, false, Edge.None), 14, 12)

private val HELLISH_REBUKE = spellId("hellish-rebuke")

private val SECOND_CHANCE = Feature.Id(requireNotNull(ContentId.parse("test:feature/second-chance")))

/** The goblin's hit as [THE_HIT], landing on the second goblin instead. */
private val THE_HIT_ON_THE_OTHER_GOBLIN = Trigger.Hit(THE_HIT.hit.copy(target = ROADSIDE_GOBLIN_2), 14, 12)

private val THE_DAMAGE = Trigger.Damaged(ActorId.PLAYER, ROADSIDE_GOBLIN_1, 5)

private val THE_SPELL = Trigger.Targeted(ActorId.PLAYER, ROADSIDE_GOBLIN_1, spellId("magic-missile"))

private val UNCANNY_DODGE = Feature.Id(requireNotNull(ContentId.parse("srd52:feature/uncanny-dodge")))

private val DEFLECT_ATTACKS = Feature.Id(requireNotNull(ContentId.parse("srd52:feature/deflect-attacks")))

private val THE_DAMAGE_ROLLED = Trigger.DamageRolled(
    ActorId.PLAYER, ROADSIDE_GOBLIN_1, listOf(Trigger.DamageRolled.Part(DamageType.Slashing, 6)), THE_HIT.hit,
)

private fun asked(offer: ReactionOffer) = Pending.OfSystem(
    Decision<DndFrame, DndResume>("dnd5.5e:reaction:player:hit", offer.reactor, "An attack roll of 14 hits you (AC 12). Use your Reaction?", offer.options, offer),
)

class ReactionChoicesTest {
    @Test
    fun `shield is named with the slot it is cast with, then the hit is taken`() {
        // Given
        val offer = ReactionOffer(ActorId.PLAYER, THE_HIT, listOf(Reaction.Cast(SHIELD, Spell.Level.of(2))))
        val expected = listOf("cast:$SHIELD" to "Cast Shield (level 2 slot)", "decline" to "Take the hit")

        // When
        val actual = THE_VIEW.choices(asked(offer), THE_ROADSIDE).labels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `shield against a spell that targets the hero is named with its slot alone, then the spell is let pass`() {
        // Given
        val offer = ReactionOffer(ActorId.PLAYER, THE_SPELL, listOf(Reaction.Cast(SHIELD, Spell.Level.of(1))))
        val expected = listOf("cast:$SHIELD" to "Cast Shield (level 1 slot)", "decline" to "Let it pass")

        // When
        val actual = THE_VIEW.choices(asked(offer), THE_ROADSIDE).labels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hellish rebuke is named with the goblin it strikes and its slot, then the damage is let pass`() {
        // Given
        val offer = ReactionOffer(ActorId.PLAYER, THE_DAMAGE, listOf(Reaction.Cast(HELLISH_REBUKE, Spell.Level.of(1))))
        val expected = listOf("cast:$HELLISH_REBUKE" to "Cast Hellish Rebuke at Goblin Warrior 1 (level 1 slot)", "decline" to "Let it pass")

        // When
        val actual = THE_VIEW.choices(asked(offer), THE_ROADSIDE).labels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature making the goblin roll again is named with the goblin, after shield`() {
        // Given
        val offer = ReactionOffer(ActorId.PLAYER, THE_HIT, listOf(Reaction.Cast(SHIELD, Spell.Level.of(1)), Reaction.Feature(SECOND_CHANCE)))
        val expected = listOf(
            "cast:$SHIELD" to "Cast Shield (level 1 slot)", "feature:$SECOND_CHANCE" to "Use Second Chance: Goblin Warrior 1 rolls again",
            "decline" to "Take the hit",
        )

        // When
        val actual = THE_VIEW.choices(asked(offer), THE_ROADSIDE).labels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `uncanny dodge and deflect attacks are each named on the damage, then the damage is taken`() {
        // Given
        val offer = ReactionOffer(ActorId.PLAYER, THE_DAMAGE_ROLLED, listOf(Reaction.Feature(UNCANNY_DODGE), Reaction.Feature(DEFLECT_ATTACKS)))
        val expected = listOf(
            "feature:$UNCANNY_DODGE" to "Use Uncanny Dodge on the damage", "feature:$DEFLECT_ATTACKS" to "Use Deflect Attacks on the damage",
            "decline" to "Take the damage",
        )

        // When
        val actual = THE_VIEW.choices(asked(offer), THE_ROADSIDE).labels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `shield asked of the hero stands under no heading`() {
        // Given
        val offer = ReactionOffer(ActorId.PLAYER, THE_HIT, listOf(Reaction.Cast(SHIELD, Spell.Level.of(1))))
        val expected = listOf<String?>(null)

        // When
        val actual = THE_VIEW.choices(asked(offer), THE_ROADSIDE).map { it.title }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `shield asked about a hit on the other goblin stands under its name`() {
        // Given
        val offer = ReactionOffer(ROADSIDE_GOBLIN_2, THE_HIT_ON_THE_OTHER_GOBLIN, listOf(Reaction.Cast(SHIELD, Spell.Level.of(1))))
        val expected = listOf("Goblin Warrior 2 is hit" to listOf("Cast Shield (level 1 slot)", "Take the hit"))

        // When
        val actual = THE_VIEW.choices(asked(offer), THE_ROADSIDE).map { group -> group.title to group.choices.map { it.label } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reaction to the goblin's damage stands under no heading`() {
        // Given
        val offer = ReactionOffer(ActorId.PLAYER, THE_DAMAGE, listOf(Reaction.Cast(HELLISH_REBUKE, Spell.Level.of(1))))
        val expected = listOf<String?>(null)

        // When
        val actual = THE_VIEW.choices(asked(offer), THE_ROADSIDE).map { it.title }

        // Then
        assertEquals(expected, actual)
    }
}
