package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The immunity a successful save against a stat block's action leaves (the gazers, SaverFixture): against that action,
// from the creature that forced it, or with kin from every creature of its stat block, checked before the save is
// forced again. A gazer on 5,1, its turn, round 1, a second on 7,1, and the fighter on 5,3.

private val GAZER = ActorId("gazer")
private val OTHER = ActorId("other-gazer")
private val PLAYER = ActorId.PLAYER

private fun aGazer(id: ActorId, statBlock: ContentId) = fighter(id, Actor.Side.Enemy, hp = 30, statBlock = statBlock)

private fun twoGazers(statBlock: ContentId = A_GAZER, other: ContentId = statBlock): DndState = anArena(
    aGazer(GAZER, statBlock) to Square(5, 1), aGazer(OTHER, other) to Square(7, 1), thePlayer(SRD_FIGHTER) to Square(5, 3),
)

private fun DndState.answering(answer: Option.Id, vararg faces: Int): List<Occurrence<DndEvent>> =
    played(requireNotNull(ARENA_RULES.nextDecision(this)).answered(answer), *faces).events

private val GAZE = Option.Id("monster:0|player")
private val STARE = Option.Id("monster:1|player")

private fun bonus() = thePlayer(SRD_FIGHTER).saveBonus(Ability.Wisdom, ARENA_RULEBOOK)

private fun mark(of: Modifier.ImmuneAfterSave.Of, place: Int = 0, runsOut: ActiveEffect.RunsOut? = null, hours: Int? = 24) = ActiveEffect(
    ActiveEffect.Source.ofPrinted(place), GAZER, ActiveEffect.What.Changes(Modifier.ImmuneAfterSave(of)), ActiveEffect.Lasts.UntilEnded,
    runsOut, lingers = hours?.let(ActiveEffect.Lingers::Lasting),
)

// The fight after the gazer's Gaze, the fighter saving on 20.
private fun DndState.gazedAt(): DndState = after(answering(GAZE, 20))

// The places of the save actions [actor] could force on the fighter now, its action still to spend.
private fun DndState.offeredTo(actor: ActorId): List<Int> =
    actors.getValue(actor).saveActions(this, ARENA_RULEBOOK).filter { it.target == PLAYER }.map { (it.action as KnownAction.Id.Printed).index }

class MonsterSaveImmunityTest {
    @Test
    fun `a success against the gaze leaves the fighter immune to this gazer's gaze for 24 hours`() {
        // Given
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(GAZER, Actor.Budget.Part.Action)),
            Occurrence.Own(aSave(PLAYER, Ability.Wisdom, 13, 20, 20 + bonus())),
            Occurrence.Own(DndEvent.EffectAdded(PLAYER, mark(Modifier.ImmuneAfterSave.Of.Giver(0)))),
        )

        // When
        val actual = twoGazers().answering(GAZE, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failure leaves the condition and no immunity`() {
        // Given
        val expected = false

        // When
        val failed = twoGazers().let { it.after(it.answering(GAZE, 2)) }
        val actual = failed.actors.getValue(PLAYER).effects.any { it.modifier is Modifier.ImmuneAfterSave }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a kin gazer's success leaves an immunity of its stat block`() {
        // Given
        val expected = DndEvent.EffectAdded(PLAYER, mark(Modifier.ImmuneAfterSave.Of.Kin(Monster.Id(A_KIN_GAZER), 0)))

        // When
        val actual = (twoGazers(A_KIN_GAZER).answering(GAZE, 20).last() as Occurrence.Own).event

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the gazer that was saved against is spared by its gaze no more, but not by its stare`() {
        // Given
        val expected = listOf(true, false)

        // When
        val spared = twoGazers().gazedAt()
        val fighter = spared.actors.getValue(PLAYER)
        val actual = listOf(0, 1).map { fighter.sparedFrom(spared.actors.getValue(GAZER), it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `another gazer of the same stat block still offers its gaze where the immunity is the giver's alone`() {
        // Given
        val expected = listOf(0, 1)

        // When
        val actual = twoGazers().gazedAt().offeredTo(OTHER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no gazer of the stat block offers its gaze where the immunity is its kin's, but another stat block's gazer does`() {
        // Given
        val expected = listOf(1) to listOf(0, 1)

        // When
        val actual = twoGazers(A_KIN_GAZER).gazedAt().offeredTo(OTHER) to twoGazers(A_KIN_GAZER, other = A_GAZER).gazedAt().offeredTo(OTHER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an immunity of a minute runs out after ten rounds and lingers no longer`() {
        // Given
        val expected = DndEvent.EffectAdded(
            PLAYER, mark(Modifier.ImmuneAfterSave.Of.Giver(1), place = 1, runsOut = ActiveEffect.RunsOut(GAZER, 11), hours = null),
        )

        // When
        val actual = (twoGazers().answering(STARE, 20).last() as Occurrence.Own).event

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the immunity outlasts the fight and ends once its 24 hours have passed`() {
        // Given
        val expected = listOf(true, true, false)

        // When
        val spared = twoGazers().let { it.after(it.answering(GAZE, 20)) }
        val immunity = spared.actors.getValue(PLAYER).effects.single { it.modifier is Modifier.ImmuneAfterSave }
        val immune = { state: DndState -> state.actors.getValue(PLAYER).effects.any { it.modifier is Modifier.ImmuneAfterSave } }
        val actual = listOf(
            spared.outlasts(immunity, spared.actors.getValue(PLAYER)),
            immune(spared.afterAll(DndEvent.TimePassed(23))),
            immune(spared.afterAll(DndEvent.TimePassed(24))),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a frightened fighter has no immunity after a failure, and the condition it was given is the gaze's`() {
        // Given
        val expected = true

        // When
        val failed = twoGazers().let { it.after(it.answering(GAZE, 2)) }
        val actual = failed.actors.getValue(PLAYER).has(Condition.Frightened)

        // Then
        assertEquals(expected, actual)
    }
}
