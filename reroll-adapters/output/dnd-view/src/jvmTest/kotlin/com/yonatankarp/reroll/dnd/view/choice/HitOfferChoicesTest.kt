package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.HitOffer
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// The hero asked, once its hit on a goblin at the roadside lands, whether to use a goliath's Fire's Burn or Hill's
// Tumble on it: each named with the goblin, then going on with the hit.

private fun ancestry(giant: String) = Feature.Id(requireNotNull(ContentId.parse("srd52:feature/goliath-$giant-giant-ancestry")))

private val THE_OFFER = HitOffer(
    ActorId.PLAYER, DndFrame.ApplyHit(ActorId.PLAYER, KnownAction.Id.Wielded(srdItem("shortsword")), ROADSIDE_GOBLIN_1, false, Edge.None), listOf(ancestry("fire"), ancestry("hill")),
)

private const val ASKED = "Your attack hits. Use a feature on the hit?"

private val THE_QUESTION = Pending.OfSystem(Decision<DndFrame, DndResume>("dnd5.5e:hit:player:ride", ActorId.PLAYER, ASKED, THE_OFFER.options, THE_OFFER))

class HitOfferChoicesTest {
    @Test
    fun `each feature is named with the goblin it is used on, then the hit goes on`() {
        // Given
        val expected = listOf(
            "feature:${ancestry("fire")}" to "Use Fire’s Burn on Goblin Warrior 1",
            "feature:${ancestry("hill")}" to "Use Hill’s Tumble on Goblin Warrior 1",
            "decline" to "Go on with the hit",
        )

        // When
        val actual = THE_VIEW.choices(THE_QUESTION, THE_ROADSIDE).labels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero is asked in the rules' own words, which name no armour class`() {
        // Given: no words of the view's own in place of the rules'
        val expected: String? = null

        // When
        val actual = THE_VIEW.prompt(THE_QUESTION, THE_ROADSIDE)

        // Then
        assertEquals(expected, actual)
    }
}
