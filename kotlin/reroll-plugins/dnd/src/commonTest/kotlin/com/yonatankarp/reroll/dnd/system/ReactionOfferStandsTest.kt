package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A Reaction offer a save left waiting stands only while the one asked could take each Reaction it offers: a save is
// read before its state is known, so the rules check it against the fight it was taken up in. The goblin's scimitar
// hit on the wizard (Armor Class 12) on 5,9 from 5,8, as it asks.

private val PLAYER = ActorId.PLAYER

private fun theGoblinBeside(wizard: Actor = aWizard(1)): DndState = anArena(wizard to Square(5, 9), aGoblin() to Square(5, 8))

private val THE_HIT = Trigger.Hit(DndFrame.ApplyHit(GOBLIN, SCIMITAR, PLAYER, critical = false, edge = Edge.None), 14, 12)

/** The offer as the scimitar's hit asks it, offering [reactions] to [reactor] at [trigger] instead. */
private fun anOffer(reactions: List<Reaction>, reactor: ActorId = PLAYER, trigger: Trigger = THE_HIT): Decision<DndFrame, DndResume> {
    val asked = checkNotNull(ARENA_RULES.runFrame(DndFrame.AttackRoll(GOBLIN, SCIMITAR, PLAYER), theGoblinBeside(), ScriptedDice(listOf(10))).offer())
    return Decision(asked.id, reactor, asked.prompt, asked.options, ReactionOffer(reactor, trigger, reactions))
}

class ReactionOfferStandsTest {
    @Test
    fun `an offer stands only while the one asked could take each reaction it offers, at the fight it was saved in`() {
        // Given
        val fireBolt = Reaction.Cast(FIRE_BOLT.id, Spell.Level.of(0))
        val cases = mapOf(
            "shield as offered" to (theGoblinBeside() to anOffer(listOf(castingShield()))),
            "shield at a higher slot" to (theGoblinBeside(aWizard(3)) to anOffer(listOf(castingShield(2)))),
            "fire bolt, known but no reaction" to (theGoblinBeside() to anOffer(listOf(fireBolt))),
            "shield and fire bolt" to (theGoblinBeside() to anOffer(listOf(castingShield(), fireBolt))),
            "shield to a wizard who does not know it" to
                (theGoblinBeside(aWizardOnlyKnowing(MAGIC_MISSILE, 1, 8)) to anOffer(listOf(castingShield()))),
            "shield with no slot of its level" to (theGoblinBeside() to anOffer(listOf(Reaction.Cast(SHIELD.id, Spell.Level.of(0))))),
            "shield to someone not in the fight" to (theGoblinBeside() to anOffer(listOf(castingShield()), reactor = ActorId("nobody"))),
            "shield at a hit by someone not in the fight" to (
                theGoblinBeside() to anOffer(listOf(castingShield()), trigger = THE_HIT.copy(hit = THE_HIT.hit.copy(attacker = ActorId("nobody"))))
                ),
        )
        val expected = mapOf(
            "shield as offered" to true, "shield at a higher slot" to true, "fire bolt, known but no reaction" to false,
            "shield and fire bolt" to false, "shield to a wizard who does not know it" to false,
            "shield with no slot of its level" to false, "shield to someone not in the fight" to false,
            "shield at a hit by someone not in the fight" to false,
        )

        // When
        val actual = cases.mapValues { (_, case) -> ARENA_RULES.stands(case.second, case.first) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a decision other than a reaction offer stands as read`() {
        // Given
        val fight = theGoblinBeside()
        val turn = checkNotNull(ARENA_RULES.nextDecision(fight))

        // When
        val actual = ARENA_RULES.stands(turn, fight)

        // Then
        assertEquals(true, actual)
    }

    @Test
    fun `an offer of no reaction at all is refused`() {
        // Given
        val expected = "A Reaction offer offers at least one Reaction"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { ReactionOffer(PLAYER, THE_HIT, emptyList()) }.message

        // Then
        assertEquals(expected, actual)
    }
}
