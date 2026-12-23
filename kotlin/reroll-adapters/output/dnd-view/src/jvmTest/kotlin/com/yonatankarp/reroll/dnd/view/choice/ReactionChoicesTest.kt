package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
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
// it pass; and on a hit, Shield and then a feature making the goblin roll again, then taking the hit.

private val SHIELD = spellId("shield")

private val THE_HIT = Trigger.Hit(DndFrame.ApplyHit(ROADSIDE_GOBLIN_1, KnownAction.Id.Printed(0), ActorId.PLAYER, false, Edge.None), 14, 12)

private val HELLISH_REBUKE = spellId("hellish-rebuke")

private val SECOND_CHANCE = Feature.Id(requireNotNull(ContentId.parse("test:feature/second-chance")))

private val THE_DAMAGE = Trigger.Damaged(ActorId.PLAYER, ROADSIDE_GOBLIN_1, 5)

private fun asked(offer: ReactionOffer) = Pending.OfSystem(
    Decision<DndFrame, DndResume>("dnd5.5e:reaction:player:hit", ActorId.PLAYER, "An attack roll of 14 hits you (AC 12). Use your Reaction?", offer.options, offer),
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
}
