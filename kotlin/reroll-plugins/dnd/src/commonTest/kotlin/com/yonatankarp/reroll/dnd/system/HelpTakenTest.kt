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

// Helping spends the action: help against a foe opens it to the next attack, help for an ally gives Advantage on its
// checks, both until the helper's next turn; stabilising a dying ally is a Wisdom (Medicine) check against DC 10. Either
// way the helper is done with its action. The player on 5,5, an ally on 5,6 and a goblin warrior on 5,4.

private val PLAYER = ActorId.PLAYER
private val MEDICINE_DC = Dc.of(10)

private fun doneActing(actor: ActorId) =
    listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.AfterAction(actor)))

private fun spentItsAction(actor: ActorId) = Occurrence.Own(DndEvent.BudgetSpent(actor, Actor.Budget.Part.Action))

private fun medicine(by: ActorId, natural: Int, total: Int, setAside: Int? = null) =
    Occurrence.Own(DndEvent.RollReported(by, face(natural), total, DndEvent.RollReported.Against.Check(MEDICINE_DC, WITH_MEDICINE), setAside?.let(::face)))

private val WITH_MEDICINE = DndEvent.RollReported.Against.Check.Made.WithSkill(Skill.Medicine)

private fun DndState.taking(actor: ActorId, choice: TurnChoice, vararg faces: Int) =
    TACTIC_RULES.runFrame(DndFrame.TakeAction(actor, choice), this, ScriptedDice(faces.toList())).let { it.events to it.next }

private fun aDyingAllyBeside(pregen: Pregen) =
    anArena(thePlayer(pregen) to Square(5, 5), anAlly(hp = 0) to Square(5, 6), aGoblin() to Square(5, 4))

class HelpTakenTest {
    @Test
    fun `helping against the goblin opens it to the next attack until the fighter's next turn`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), anAlly() to Square(5, 6), aGoblin() to Square(5, 4))
        val expected =
            listOf(spentItsAction(PLAYER), Occurrence.Own(DndEvent.EffectAdded(GOBLIN, openedBy(PLAYER)))) to doneActing(PLAYER)

        // When
        val actual = fight.taking(PLAYER, TurnChoice.HelpAttack(GOBLIN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `helping the ally gives it advantage on its checks until the fighter's next turn`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), anAlly() to Square(5, 6), aGoblin() to Square(5, 4))
        val expected = listOf(spentItsAction(PLAYER), Occurrence.Own(DndEvent.EffectAdded(ALLY, helpedWithChecksBy(PLAYER)))) to
            doneActing(PLAYER)

        // When
        val actual = fight.taking(PLAYER, TurnChoice.HelpCheck(ALLY))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter meeting dc 10 exactly makes the dying ally stable`() {
        // Given
        val expected = listOf(spentItsAction(PLAYER), medicine(PLAYER, 9, 10), Occurrence.Own(DndEvent.Stabilized(ALLY))) to
            doneActing(PLAYER)

        // When
        val actual = aDyingAllyBeside(SRD_FIGHTER).taking(PLAYER, TurnChoice.Stabilise(ALLY), 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter falling short leaves the ally dying, its action spent all the same`() {
        // Given
        val expected = listOf(spentItsAction(PLAYER), medicine(PLAYER, 2, 3)) to doneActing(PLAYER)

        // When
        val actual = aDyingAllyBeside(SRD_FIGHTER).taking(PLAYER, TurnChoice.Stabilise(ALLY), 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric's wisdom and medicine make the ally stable on an 8`() {
        // Given
        val expected = listOf(spentItsAction(PLAYER), medicine(PLAYER, 8, 13), Occurrence.Own(DndEvent.Stabilized(ALLY))) to
            doneActing(PLAYER)

        // When
        val actual = aDyingAllyBeside(SRD_CLERIC).taking(PLAYER, TurnChoice.Stabilise(ALLY), 8)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard falls short on an 8`() {
        // Given
        val expected = listOf(spentItsAction(PLAYER), medicine(PLAYER, 8, 9)) to doneActing(PLAYER)

        // When
        val actual = aDyingAllyBeside(SRD_WIZARD).taking(PLAYER, TurnChoice.Stabilise(ALLY), 8)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a helped ally stabilises the dying player with advantage, which ends the help`() {
        // Given
        val helped = anAlly().copy(effects = listOf(helpedWithChecksBy(ActorId("helper"))))
        val fight = anArena(
            helped to Square(5, 6), thePlayer(SRD_FIGHTER, hp = 0) to Square(5, 5), aGoblin() to Square(15, 15),
        )
        val expected = listOf(
            spentItsAction(ALLY), medicine(ALLY, 9, 10, setAside = 3),
            Occurrence.Own(DndEvent.EffectEnded(ALLY, ActiveEffect.Source.of("tactic:help"), null)),
            Occurrence.Own(DndEvent.Stabilized(PLAYER)),
        ) to doneActing(ALLY)

        // When
        val actual = fight.taking(ALLY, TurnChoice.Stabilise(PLAYER), 3, 9)

        // Then
        assertEquals(expected, actual)
    }
}
