package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A Reaction taken is cast only while it is still the ward the rules would offer at that hit, by the creature hit. A save is read before its
// state is known, so a damaged one can hold an offer its reactor could never take: that plays as the hit let pass, and
// never throws. The goblin's scimitar hit (14) on the wizard (Armor Class 12) on 5,9 from 5,8.

private val PLAYER = ActorId.PLAYER
private val NOBODY = ActorId("nobody")

private fun theGoblinBeside(wizard: Actor = aWizard(1)): DndState = anArena(wizard to Square(5, 9), aGoblin() to Square(5, 8))

private val THE_HIT = DndFrame.ApplyHit(GOBLIN, SCIMITAR, PLAYER, critical = false, edge = Edge.None)

private val AT_THE_HIT = Trigger.Hit(THE_HIT, 14, 12)

private val LET_PASS = emptyList<Occurrence<DndEvent>>() to listOf<Next<DndFrame, DndResume>>(Next.Run(THE_HIT))

private val NOTHING = emptyList<Occurrence<DndEvent>>() to emptyList<Next<DndFrame, DndResume>>()

class ReactionTakenCheckedTest {
    @Test
    fun `a reaction the rules would not offer at that hit is let pass, and nothing when the attacker or target is gone`() {
        // Given
        val cases = mapOf(
            "shield as offered" to (theGoblinBeside() to DndFrame.React(PLAYER, castingShield(), AT_THE_HIT)),
            "shield unknown to the wizard" to
                (theGoblinBeside(aWizardOnlyKnowing(MAGIC_MISSILE, 1, 8)) to DndFrame.React(PLAYER, castingShield(), AT_THE_HIT)),
            "fire bolt" to (theGoblinBeside() to DndFrame.React(PLAYER, Reaction.Cast(FIRE_BOLT.id, Spell.Level.of(0)), AT_THE_HIT)),
            "shield with a slot below its level" to
                (theGoblinBeside() to DndFrame.React(PLAYER, Reaction.Cast(SHIELD.id, Spell.Level.of(0)), AT_THE_HIT)),
            "shield with no slot left" to (theGoblinBeside(aWizard(1, slotsSpent(1 to 2))) to DndFrame.React(PLAYER, castingShield(), AT_THE_HIT)),
            "shield with the reaction spent" to
                (theGoblinBeside(aWizard(1).copy(budget = REACTION_SPENT)) to DndFrame.React(PLAYER, castingShield(), AT_THE_HIT)),
            "shield while incapacitated" to (
                theGoblinBeside(aWizard(1).copy(effects = listOf(given(Condition.Incapacitated, GOBLIN)))) to
                    DndFrame.React(PLAYER, castingShield(), AT_THE_HIT)
                ),
            "shield by someone not in the fight" to (theGoblinBeside() to DndFrame.React(NOBODY, castingShield(), AT_THE_HIT)),
            "shield by an ally the hit is not on" to
                (theGoblinBeside().withOutsider(asACompanion(aWizard(1)), Square(5, 7)) to DndFrame.React(ALLY, castingShield(), AT_THE_HIT)),
            "shield at a hit by someone not in the fight" to
                (theGoblinBeside() to DndFrame.React(PLAYER, castingShield(), AT_THE_HIT.copy(hit = THE_HIT.copy(attacker = NOBODY)))),
            "shield at a hit on someone not in the fight" to
                (theGoblinBeside() to DndFrame.React(PLAYER, castingShield(), AT_THE_HIT.copy(hit = THE_HIT.copy(target = NOBODY)))),
        )
        val expected = mapOf(
            "shield as offered" to (shieldTaken() to emptyList()),
            "shield unknown to the wizard" to LET_PASS, "fire bolt" to LET_PASS, "shield with a slot below its level" to LET_PASS,
            "shield with no slot left" to LET_PASS, "shield with the reaction spent" to LET_PASS, "shield while incapacitated" to LET_PASS,
            "shield by someone not in the fight" to LET_PASS, "shield by an ally the hit is not on" to LET_PASS,
            "shield at a hit by someone not in the fight" to NOTHING, "shield at a hit on someone not in the fight" to NOTHING,
        )

        // When
        val actual = cases.mapValues { (_, case) -> ARENA_RULES.runFrame(case.second, case.first, noDice()).let { it.events to it.next } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an offer of no reaction at all is refused`() {
        // Given
        val expected = "A Reaction offer offers at least one Reaction"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { ReactionOffer(PLAYER, AT_THE_HIT, emptyList()) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `shield cast at a thrown dagger's hit turns it to a miss, then the dagger lands`() {
        // Given
        val foe = asACompanion(aWizard(1), side = Actor.Side.Enemy)
        val fight = anArena(thePlayer(SRD_WIZARD) to Square(5, 5)).withOutsider(foe, Square(5, 9))
        val thrown = DndFrame.ApplyHit(PLAYER, THROWN_DAGGER, ALLY, critical = false, edge = Edge.None)
        val expected = listOf<Next<DndFrame, DndResume>>(Next.Run(DndFrame.ThrowWeapon(PLAYER, srdItem("dagger"), ALLY)))

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.React(ALLY, castingShield(), Trigger.Hit(thrown, 14, 12)), fight, noDice()).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a thrown dagger's hit let pass is dealt, then the dagger lands`() {
        // Given
        val thrown = DndFrame.ApplyHit(GOBLIN, THROWN_DAGGER, PLAYER, critical = false, edge = Edge.None)
        val expected = listOf<Next<DndFrame, DndResume>>(Next.Run(thrown), Next.Run(DndFrame.ThrowWeapon(GOBLIN, srdItem("dagger"), PLAYER)))

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.LetPass(PLAYER, Trigger.Hit(thrown, 14, 12)), theGoblinBeside(), noDice()).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a foe warding itself from the wizard's thrown dagger at once has the dagger land once, after the miss`() {
        // Given
        val foe = asACompanion(aWizard(1), side = Actor.Side.Enemy)
        val fight = anArena(thePlayer(SRD_WIZARD) to Square(5, 5)).withOutsider(foe, Square(5, 9))
        val shieldCast: Occurrence<DndEvent> = Occurrence.Own(DndEvent.BudgetSpent(ALLY, Actor.Budget.Part.Reaction, SHIELD.id))
        val expected = true to listOf<Next<DndFrame, DndResume>>(Next.Run(DndFrame.ThrowWeapon(PLAYER, srdItem("dagger"), ALLY)))

        // When
        val result = ARENA_RULES.runFrame(DndFrame.AttackRoll(PLAYER, THROWN_DAGGER, ALLY), fight, ScriptedDice(listOf(9)))
        val actual = (shieldCast in result.events) to result.next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard asked whether to ward itself from a thrown dagger has nothing run until it answers`() {
        // Given
        val thrower = asACompanion(aWizard(1), side = Actor.Side.Enemy)
        val fight = anArena(aWizard(1) to Square(5, 5)).withOutsider(thrower, Square(5, 9))
        val expected = emptyList<Next.Run<DndFrame>>()

        // When
        val next = ARENA_RULES.runFrame(DndFrame.AttackRoll(ALLY, THROWN_DAGGER, PLAYER), fight, ScriptedDice(listOf(9))).next
        val actual = next.filterIsInstance<Next.Run<DndFrame>>()

        // Then
        assertEquals(expected, actual)
    }
}
