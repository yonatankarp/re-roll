package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Escaping a grapple spends the action: an Athletics or Acrobatics check, whichever the creature adds more to (Athletics
// on a tie), against 8, the grappler's Strength modifier and its proficiency bonus (10 with the grappler gone); a
// success ends the grapple. The grappled creature on 5,5 and its grappler beside it.

private val PLAYER = ActorId.PLAYER
private val GRAPPLE = ActiveEffect.Source.of("tactic:grapple")

private fun DndState.escaping(escaper: ActorId, grappler: ActorId, vararg faces: Int) = TACTIC_RULES.runFrame(
    DndFrame.TakeAction(escaper, TurnChoice.Escape(grappler, GRAPPLE, Dc.of(1), present = grappler in actors)), this, ScriptedDice(faces.toList()),
).let { it.events to it.next }

private fun escapeCheck(by: ActorId, skill: Skill, dc: Int, natural: Int, total: Int, freedFrom: ActorId?) = listOfNotNull(
    Occurrence.Own(DndEvent.BudgetSpent(by, Actor.Budget.Part.Action)),
    Occurrence.Own(
        DndEvent.RollReported(
            by, face(natural), total, DndEvent.RollReported.Against.Check(Dc.of(dc), DndEvent.RollReported.Against.Check.Made.ToEscape(skill)),
        ),
    ),
    freedFrom?.let { Occurrence.Own(DndEvent.EffectEnded(by, GRAPPLE, it)) },
) to listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.AfterAction(by)))

private fun thePlayerHeldBy(grappler: Actor, pregen: Pregen = SRD_FIGHTER) =
    anArena(thePlayer(pregen, effects = listOf(grappledBy(grappler.id))) to Square(5, 5), grappler to Square(5, 4))

class EscapeTest {
    @Test
    fun `the fighter's athletics beating the goblin's dc frees it`() {
        // Given
        val expected = escapeCheck(PLAYER, Skill.Athletics, 9, 5, 10, freedFrom = GOBLIN)

        // When
        val actual = thePlayerHeldBy(aGoblin()).escaping(PLAYER, GOBLIN, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter meeting the dc exactly is freed`() {
        // Given
        val expected = escapeCheck(PLAYER, Skill.Athletics, 9, 4, 9, freedFrom = GOBLIN)

        // When
        val actual = thePlayerHeldBy(aGoblin()).escaping(PLAYER, GOBLIN, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue falling short with its acrobatics stays held`() {
        // Given
        val expected = escapeCheck(PLAYER, Skill.Acrobatics, 9, 3, 8, freedFrom = null)

        // When
        val actual = thePlayerHeldBy(aGoblin(), SRD_ROGUE).escaping(PLAYER, GOBLIN, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin escapes the fighter with its acrobatics against the fighter's dc`() {
        // Given
        val fight = anArena(aGoblin(effects = listOf(grappledBy(PLAYER))) to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = escapeCheck(GOBLIN, Skill.Acrobatics, 13, 11, 13, freedFrom = PLAYER)

        // When
        val actual = fight.escaping(GOBLIN, PLAYER, 11)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin one short of the fighter's dc stays held`() {
        // Given
        val fight = anArena(aGoblin(effects = listOf(grappledBy(PLAYER))) to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = escapeCheck(GOBLIN, Skill.Acrobatics, 13, 10, 12, freedFrom = null)

        // When
        val actual = fight.escaping(GOBLIN, PLAYER, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin chief's grapple is escaped against its own dc`() {
        // Given
        val expected = escapeCheck(PLAYER, Skill.Athletics, 10, 7, 12, freedFrom = REARGUARD_CHIEF)

        // When
        val actual = thePlayerHeldBy(aGoblin(REARGUARD_CHIEF, statBlock = GOBLIN_CHIEF)).escaping(PLAYER, REARGUARD_CHIEF, 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grapple whose grappler is gone is escaped against dc 10`() {
        // Given
        val held = thePlayer(SRD_FIGHTER, effects = listOf(grappledBy(ActorId("ghost"))))
        val fight = anArena(held to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = escapeCheck(PLAYER, Skill.Athletics, 10, 9, 14, freedFrom = ActorId("ghost"))

        // When
        val actual = fight.escaping(PLAYER, ActorId("ghost"), 9)

        // Then
        assertEquals(expected, actual)
    }
}
