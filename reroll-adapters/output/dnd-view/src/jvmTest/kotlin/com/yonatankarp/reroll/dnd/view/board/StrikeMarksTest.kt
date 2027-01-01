package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_2
import com.yonatankarp.reroll.dnd.system.Reaction
import com.yonatankarp.reroll.dnd.system.ReactionOffer
import com.yonatankarp.reroll.dnd.system.Trigger
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.TurnOf
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// The roadside board while Hollis Brand is asked whether to cast Shield: the goblin whose attack hits marked as making
// it and the one it hits marked as hit, the other goblin not; and nothing marked once the offer is answered and the next
// thing asked is a turn, nor while the goblin's damage, not its hit, is what a Reaction answers.

private val SHIELD = Reaction.Cast(spellId("shield"), Spell.Level.of(1))

/** The first goblin's attack hitting [target], an attack roll of 14 against AC 12. */
private fun theHitOn(target: ActorId) =
    Trigger.Hit(DndFrame.ApplyHit(ROADSIDE_GOBLIN_1, KnownAction.Id.Printed(0), target, false, Edge.None), 14, 12)

/** The roadside board while [resume] is asked of [actor]. */
private fun theBoardWhile(resume: DndResume, actor: ActorId = ActorId.PLAYER): Combat? {
    val options = when (resume) {
        is ReactionOffer -> resume.options
        is TurnOf -> resume.choices.map { it.option }
        else -> error("Not asked in these tests: $resume")
    }
    return THE_VIEW.combat(Pending.OfSystem(Decision<DndFrame, DndResume>("dnd5.5e:test", actor, "Asked", options, resume)), THE_ROADSIDE)
}

/** Each fighter's part in the attack asked about, by its id. */
private fun Combat?.strikes(): Map<ActorId, Combat.Fighter.Strike?> = this?.fighters.orEmpty().associate { it.id to it.strike }

class StrikeMarksTest {
    @Test
    fun `while shield is asked the goblin attacking and hollis hit are marked, the other goblin not`() {
        // Given
        val offer = ReactionOffer(ActorId.PLAYER, theHitOn(ActorId.PLAYER), listOf(SHIELD))
        val expected = mapOf(
            ActorId.PLAYER to Combat.Fighter.Strike.Target,
            ROADSIDE_GOBLIN_1 to Combat.Fighter.Strike.Attacker,
            ROADSIDE_GOBLIN_2 to null,
        )

        // When
        val actual = theBoardWhile(offer).strikes()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while the hit asked about is on the other goblin, that goblin is the one marked hit`() {
        // Given
        val offer = ReactionOffer(ROADSIDE_GOBLIN_2, theHitOn(ROADSIDE_GOBLIN_2), listOf(SHIELD))
        val expected = mapOf(
            ActorId.PLAYER to null,
            ROADSIDE_GOBLIN_1 to Combat.Fighter.Strike.Attacker,
            ROADSIDE_GOBLIN_2 to Combat.Fighter.Strike.Target,
        )

        // When
        val actual = theBoardWhile(offer, ROADSIDE_GOBLIN_2).strikes()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once the offer is answered and a turn is asked, no one is marked`() {
        // Given
        val turn = TurnOf(ActorId.PLAYER, listOf(TurnChoice.Pass))
        val expected = mapOf<ActorId, Combat.Fighter.Strike?>(ActorId.PLAYER to null, ROADSIDE_GOBLIN_1 to null, ROADSIDE_GOBLIN_2 to null)

        // When
        val actual = theBoardWhile(turn).strikes()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while the story asks its own choice, no one is marked`() {
        // Given
        val expected = mapOf<ActorId, Combat.Fighter.Strike?>(ActorId.PLAYER to null, ROADSIDE_GOBLIN_1 to null, ROADSIDE_GOBLIN_2 to null)

        // When
        val actual = theFightAt(THE_ROADSIDE).strikes()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while a reaction to the goblin's damage is asked, no one is marked`() {
        // Given
        val offer = ReactionOffer(ActorId.PLAYER, Trigger.Damaged(ActorId.PLAYER, ROADSIDE_GOBLIN_1, 5), listOf(Reaction.Cast(spellId("hellish-rebuke"), Spell.Level.of(1))))
        val expected = mapOf<ActorId, Combat.Fighter.Strike?>(ActorId.PLAYER to null, ROADSIDE_GOBLIN_1 to null, ROADSIDE_GOBLIN_2 to null)

        // When
        val actual = theBoardWhile(offer).strikes()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while shield is asked against the goblin's magic missile, no one is marked`() {
        // Given
        val offer = ReactionOffer(ActorId.PLAYER, Trigger.Targeted(ActorId.PLAYER, ROADSIDE_GOBLIN_1, spellId("magic-missile")), listOf(Reaction.Cast(spellId("shield"), Spell.Level.of(1))))
        val expected = mapOf<ActorId, Combat.Fighter.Strike?>(ActorId.PLAYER to null, ROADSIDE_GOBLIN_1 to null, ROADSIDE_GOBLIN_2 to null)

        // When
        val actual = theBoardWhile(offer).strikes()

        // Then
        assertEquals(expected, actual)
    }
}
