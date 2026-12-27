package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A creature immune to a condition is never given it by a Grapple, a Shove or a Topple: the save is made, and a failure
// leaves nothing. The fighter on 5,5 and a goblin warrior (Dexterity +2, Constitution +0) immune to the condition on
// 5,4; the Grapple's and the Shove's DC 13, the Topple's 13 (the fighter's Strength +3 and proficiency +2). A goblin's
// Grapple has DC 9 (its Strength -1 and proficiency +2), and the fighter saves Strength at +5.

private val PLAYER = ActorId.PLAYER

private val SPENT = Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Action))

private fun theFighterBesideAGoblinImmuneTo(condition: Condition) =
    anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin(statBlock = immuneTo(condition)) to Square(5, 4))

private fun dexterity(natural: Int, total: Int) = Occurrence.Own(aSave(GOBLIN, Ability.Dexterity, 13, natural, total))

class ConditionImmunityTacticsTest {
    @Test
    fun `a goblin immune to being grappled that fails its save is not grappled`() {
        // Given
        val fight = theFighterBesideAGoblinImmuneTo(Condition.Grappled)
        val expected = listOf(SPENT, dexterity(10, 12))

        // When
        val actual = ARENA_RULES.runFrame(
            DndFrame.TakeAction(PLAYER, TurnChoice.Grapple(GOBLIN, Dc.of(13))), fight, ScriptedDice(listOf(10)),
        ).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter failing its save against a goblin's grapple is grappled, as a character is immune to nothing`() {
        // Given
        val fight = theFighterBesideAGoblinImmuneTo(Condition.Grappled).atTurnOf(GOBLIN)
        val grappled = ActiveEffect(
            ActiveEffect.Source.of("tactic:grapple"), GOBLIN, ActiveEffect.What.Has(Condition.Grappled), ActiveEffect.Lasts.UntilEnded,
        )
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(GOBLIN, Actor.Budget.Part.Action)),
            Occurrence.Own(aSave(PLAYER, Ability.Strength, 9, 2, 7)),
            Occurrence.Own(DndEvent.EffectAdded(PLAYER, grappled)),
        )

        // When
        val actual = ARENA_RULES.runFrame(
            DndFrame.TakeAction(GOBLIN, TurnChoice.Grapple(PLAYER, Dc.of(9))), fight, ScriptedDice(listOf(2)),
        ).events.take(3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin immune to being prone that fails its save against a shove stays on its feet`() {
        // Given
        val fight = theFighterBesideAGoblinImmuneTo(Condition.Prone)
        val shove = TurnChoice.Shove(GOBLIN, TurnChoice.Shove.How.Prone, Dc.of(13))
        val expected = listOf(SPENT, dexterity(10, 12))

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.TakeAction(PLAYER, shove), fight, ScriptedDice(listOf(10))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin immune to being prone that fails its save against a topple stays on its feet`() {
        // Given
        val fight = aFighterWithA("maul", goblin = aGoblin(statBlock = immuneTo(Condition.Prone)))
        val expected = listOf(Occurrence.Own(aSave(GOBLIN, Ability.Constitution, 13, 12, 12)))

        // When
        val actual = fight.masteryOfTheHit(swinging("maul"), 7, 12).first

        // Then
        assertEquals(expected, actual)
    }
}
