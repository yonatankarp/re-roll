package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A mark or a help counts wherever it lies among a creature's effects: after another effect, or between two, as well as
// first. Each effect besides it is a deafness, which changes nothing a fight reads. The fighter on 5,5 and a goblin
// warrior on 5,4, the first creature's turn.

private val PLAYER = ActorId.PLAYER

private fun after(effect: ActiveEffect) = listOf(aDeafness(), effect)

private fun between(effect: ActiveEffect) = listOf(aDeafness(), effect, aDeafness(ActorId("another-deafener")))

private fun theFighterWith(effects: List<ActiveEffect>) = thePlayer(SRD_FIGHTER, effects = effects)

private fun walkingAwayWith(effects: List<ActiveEffect>) =
    TACTIC_RULES.runFrame(
        DndFrame.Move(PLAYER, Square(5, 7)),
        anArena(theFighterWith(effects) to Square(5, 5), aGoblin() to Square(5, 4)),
        noDice(),
    ).let { it.events to it.next }

/** The fighter's walk from 5,5 to 5,7, provoking nothing. */
private val UNPROVOKED = emptyList<Occurrence<DndEvent>>() to
    listOf(Next.Run(DndFrame.FinishMove(PLAYER, Square(5, 7), 10, path = through("5,5 4,6 5,7"))), Next.Run(DndFrame.CheckCombatEnd))

private fun slashedAt(fighter: Actor) =
    attacked(anArena(aGoblin() to Square(5, 4), fighter to Square(5, 5)), GOBLIN, SCIMITAR, PLAYER, 18, 3)

private val SLASHED_AT_A_DODGER = Attacked(listOf(reported(GOBLIN, SCIMITAR, 3, 7, PLAYER, 19, A_MISS, setAside = 18)), listOf(18, 3))

private fun hitAtAGoblinWith(effects: List<ActiveEffect>) = attacked(
    anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin(effects = effects) to Square(5, 4), anAlly() to Square(5, 6)),
    PLAYER, LONGSWORD, GOBLIN, 3, 15,
)

private val HIT_AT_AN_OPENED_GOBLIN = Attacked(
    listOf(
        reported(PLAYER, LONGSWORD, 15, 20, GOBLIN, 15, A_HIT, setAside = 3),
        Occurrence.Own(DndEvent.EffectEnded(GOBLIN, ActiveEffect.Source.of("tactic:help"), ALLY)),
    ),
    listOf(3, 15),
)

private fun stabilisingWith(effects: List<ActiveEffect>) = TACTIC_RULES.runFrame(
    DndFrame.TakeAction(ALLY, TurnChoice.Stabilise(PLAYER)),
    anArena(
        anAlly().copy(effects = effects) to Square(5, 6), thePlayer(SRD_FIGHTER, hp = 0) to Square(5, 5),
        aGoblin() to Square(15, 15),
    ),
    ScriptedDice(listOf(3, 9)),
).events

private val STABILISED_WITH_HELP = listOf(
    Occurrence.Own(DndEvent.BudgetSpent(ALLY, Actor.Budget.Part.Action)),
    Occurrence.Own(
        DndEvent.RollReported(
            ALLY, face(9), 10, DndEvent.RollReported.Against.Check(Dc.of(10), DndEvent.RollReported.Against.Check.Made.WithSkill(Skill.Medicine)),
            face(3),
        ),
    ),
    Occurrence.Own(DndEvent.EffectEnded(ALLY, ActiveEffect.Source.of("tactic:help"), null)),
    Occurrence.Own(DndEvent.Stabilized(PLAYER)),
)

class MarksAmongOtherEffectsTest {
    @Test
    fun `a dodge after another effect still gives attackers disadvantage`() {
        // Given
        val expected = SLASHED_AT_A_DODGER

        // When
        val actual = slashedAt(theFighterWith(after(tookThe(Tactic.Dodge, by = PLAYER))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dodge between two other effects still gives attackers disadvantage`() {
        // Given
        val expected = SLASHED_AT_A_DODGER

        // When
        val actual = slashedAt(theFighterWith(between(tookThe(Tactic.Dodge, by = PLAYER))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a disengage after another effect still provokes nothing`() {
        // Given
        val expected = UNPROVOKED

        // When
        val actual = walkingAwayWith(after(tookThe(Tactic.Disengage, by = PLAYER)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a disengage between two other effects still provokes nothing`() {
        // Given
        val expected = UNPROVOKED

        // When
        val actual = walkingAwayWith(between(tookThe(Tactic.Disengage, by = PLAYER)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hidden mark between two other effects still provokes nothing`() {
        // Given
        val expected = UNPROVOKED

        // When
        val actual = walkingAwayWith(between(hiding(PLAYER).last()))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hidden mark between two other effects is still given away by attacking`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_ROGUE, effects = between(hiding(PLAYER).last())) to Square(5, 5), aGoblin() to Square(5, 4),
        )
        val expected = Attacked(
            listOf(
                lightAttack(PLAYER, SHORTSWORD),
                reported(PLAYER, SHORTSWORD, 12, 17, GOBLIN, 15, A_HIT),
                Occurrence.Own(DndEvent.EffectEnded(PLAYER, ActiveEffect.Source.of("tactic:hide"), null)),
            ),
            listOf(12),
        )

        // When
        val actual = attacked(fight, PLAYER, SHORTSWORD, GOBLIN, 12, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin opened after another effect is still hit with advantage, which ends only the help`() {
        // Given
        val expected = HIT_AT_AN_OPENED_GOBLIN

        // When
        val actual = hitAtAGoblinWith(after(openedBy(ALLY)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin opened between two other effects is still hit with advantage, which ends only the help`() {
        // Given
        val expected = HIT_AT_AN_OPENED_GOBLIN

        // When
        val actual = hitAtAGoblinWith(between(openedBy(ALLY)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `help with checks after another effect still gives advantage and ends`() {
        // Given
        val expected = STABILISED_WITH_HELP

        // When
        val actual = stabilisingWith(after(helpedWithChecksBy(ActorId("helper"))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `help with checks between two other effects still gives advantage and ends`() {
        // Given
        val expected = STABILISED_WITH_HELP

        // When
        val actual = stabilisingWith(between(helpedWithChecksBy(ActorId("helper"))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dash between two other effects still doubles the movement`() {
        // Given
        val dashed = theFighterWith(between(tookThe(Tactic.Dash, by = PLAYER))).copy(budget = ACTION_SPENT)
        val fight = anArena(dashed to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = listOf(SECOND_WIND_OPTION, moveOption(60), TurnChoice.Pass.option)

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }
}
