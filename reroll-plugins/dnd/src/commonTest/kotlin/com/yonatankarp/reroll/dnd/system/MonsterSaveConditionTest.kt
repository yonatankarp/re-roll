package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's save action that gives conditions on a failure (the glarer, SaverFixture): each condition given after
// the damage, for as long as its stat block prints, by the action's place. The glarer on 5,1, its turn, round 1, and
// the fighter 5 feet south on 5,2 unless a test puts it elsewhere.

private val GLARER = ActorId("glarer")
private val PLAYER = ActorId.PLAYER
private val POISON_PROOF = ActorId("ally")

private fun answer(place: Int, target: ActorId = PLAYER) = Option.Id("monster:$place|${target.value}")

private fun theGlarer() = fighter(GLARER, Actor.Side.Enemy, hp = 30, statBlock = A_GLARER)

private fun theGlarerFacing(vararg others: Pair<Actor, Square>): DndState =
    anArena(theGlarer() to Square(5, 1), *others.ifEmpty { arrayOf(thePlayer(SRD_FIGHTER) to Square(5, 2)) })

// A goblin of the party immune to Poisoned, as a companion stat block may be.
private fun aPoisonProofAlly() = Actor(
    POISON_PROOF, Actor.Side.Party, 10, 0, Actor.DeathSaves(0, 0), emptyList(), Actor.Exhaustion.of(0), Actor.Budget.Whole,
    emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()), build = null, heroicInspiration = false,
    monster = Monster.Id(immuneTo(Condition.Poisoned)),
)

private fun DndState.answering(answer: Option.Id, vararg faces: Int): List<Occurrence<DndEvent>> =
    played(requireNotNull(ARENA_RULES.nextDecision(this)).answered(answer), *faces).events

private fun DndState.offered(): List<String> =
    requireNotNull(ARENA_RULES.nextDecision(this)).options.map { it.id.value }.filter { it.startsWith("monster:") }

private fun bonus(ability: Ability) = thePlayer(SRD_FIGHTER).saveBonus(ability, ARENA_RULEBOOK)

private fun own(event: DndEvent): Occurrence<DndEvent> = Occurrence.Own(event)

private val SPENT = own(DndEvent.BudgetSpent(GLARER, Actor.Budget.Part.Action))

private fun given(place: Int, condition: Condition, lasts: ActiveEffect.Lasts, runsOut: ActiveEffect.RunsOut? = null) =
    ActiveEffect(ActiveEffect.Source.ofPrinted(place), GLARER, ActiveEffect.What.Has(condition), lasts, runsOut)

class MonsterSaveConditionTest {
    @Test
    fun `a condition held with Concentration lingers past no fight, and one of 90 minutes lingers 1 hour, rounded down`() {
        // Given
        val expected = listOf(null, ActiveEffect.Lingers.Hours(1))

        // When
        val lingerer = fighter(GLARER, Actor.Side.Enemy, hp = 30, statBlock = A_LINGERER)
        val actual = listOf(0, 1).map { place ->
            val fight = anArena(lingerer to Square(5, 1), thePlayer(SRD_FIGHTER) to Square(5, 2))
            fight.answering(answer(place), 2).map { (it as Occurrence.Own).event }.filterIsInstance<DndEvent.EffectAdded>().single().effect.lingers
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failed glare frightens the fighter until the end of the glarer's next turn`() {
        // Given
        val expected = listOf(
            SPENT,
            own(aSave(PLAYER, Ability.Wisdom, 13, 2, 2 + bonus(Ability.Wisdom))),
            own(DndEvent.EffectAdded(PLAYER, given(0, Condition.Frightened, ActiveEffect.Lasts.UntilCastersNextTurnEnds))),
        )

        // When
        val actual = theGlarerFacing().answering(answer(0), 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a successful save against the glare leaves nothing`() {
        // Given
        val expected = listOf(SPENT, own(aSave(PLAYER, Ability.Wisdom, 13, 20, 20 + bonus(Ability.Wisdom))))

        // When
        val actual = theGlarerFacing().answering(answer(0), 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failed reek poisons the fighter until the start of the glarer's next turn`() {
        // Given
        val expected = own(DndEvent.EffectAdded(PLAYER, given(4, Condition.Poisoned, ActiveEffect.Lasts.UntilCastersNextTurn)))

        // When
        val actual = theGlarerFacing().answering(answer(4), 2).last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failed hold paralyses with the glarer's concentration for ten rounds, saved against again each turn`() {
        // Given
        val held = given(1, Condition.Paralyzed, ActiveEffect.Lasts.WhileConcentrating, ActiveEffect.RunsOut(GLARER, 11))
            .copy(repeats = ActiveEffect.RepeatedSave(Ability.Wisdom, Dc.of(15)))
        val expected = listOf(
            SPENT,
            own(DndEvent.ConcentrationStarted(GLARER, ActiveEffect.Source.ofPrinted(1))),
            own(aSave(PLAYER, Ability.Wisdom, 15, 2, 2 + bonus(Ability.Wisdom))),
            own(DndEvent.EffectAdded(PLAYER, held)),
        )

        // When
        val actual = theGlarerFacing().answering(answer(1), 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the glarer's concentration ending ends the paralysis`() {
        // Given
        val fight = theGlarerFacing()
        val held = fight.after(fight.answering(answer(1), 2))

        // When
        val actual = held.afterAll(DndEvent.ConcentrationEnded(GLARER)).actors.getValue(PLAYER).has(Condition.Paralyzed)

        // Then
        assertEquals(true to false, held.actors.getValue(PLAYER).has(Condition.Paralyzed) to actual)
    }

    @Test
    fun `a success on the save again at the end of its turn ends the paralysis`() {
        // Given
        val fight = theGlarerFacing()
        val held = fight.after(fight.answering(answer(1), 2))
        val expected = listOf(
            aSave(PLAYER, Ability.Wisdom, 15, 20, 20 + bonus(Ability.Wisdom)),
            DndEvent.EffectEnded(PLAYER, ActiveEffect.Source.ofPrinted(1), GLARER),
        )

        // When
        val actual = held.savedAgain(held.actors.getValue(PLAYER), ARENA_RULEBOOK, ScriptedDice(listOf(20)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failed sting takes its damage, then poisons for an hour that outlasts the fight`() {
        // Given
        val poisoned = given(2, Condition.Poisoned, ActiveEffect.Lasts.UntilEnded, ActiveEffect.RunsOut(GLARER, 601))
            .copy(lingers = ActiveEffect.Lingers.Hours(1))
        val expected = listOf(
            SPENT,
            own(aSave(PLAYER, Ability.Constitution, 12, 1, 1 + bonus(Ability.Constitution))),
            own(DndEvent.Damaged(PLAYER, 3, false, false, DamageType.Poison)),
            own(DndEvent.EffectAdded(PLAYER, poisoned)),
        )

        // When
        val actual = theGlarerFacing().answering(answer(2), 3, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failed spit blinds until the end of the fighter's own next turn, or until it takes damage`() {
        // Given
        val blinded = given(3, Condition.Blinded, ActiveEffect.Lasts.UntilEnded, ActiveEffect.RunsOut(PLAYER, 1, atItsTurnEnd = true))
            .copy(endsOnDamage = true)
        val expected = own(DndEvent.EffectAdded(PLAYER, blinded))

        // When
        val actual = theGlarerFacing(thePlayer(SRD_FIGHTER) to Square(5, 5)).answering(answer(3), 2).last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature immune to the condition takes the sting's damage and is not poisoned`() {
        // Given
        val expected = DndEvent.Damaged(POISON_PROOF, 3, false, false, DamageType.Poison)

        // When
        val events = theGlarerFacing(aPoisonProofAlly() to Square(5, 2), thePlayer(SRD_FIGHTER) to Square(29, 29)).answering(answer(2, POISON_PROOF), 3, 1)
        val actual = (events.last() as Occurrence.Own).event

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save dealing no damage is not offered at a creature immune to every condition it gives`() {
        // Given
        val expected = listOf("monster:0|ally", "monster:1|ally", "monster:2|ally", "monster:3|ally")

        // When
        val actual = theGlarerFacing(aPoisonProofAlly() to Square(5, 2), thePlayer(SRD_FIGHTER) to Square(29, 29)).offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what a stat block's save leaves names its place and no content`() {
        // Given
        val expected = 3 to ActiveEffect.Source.Origin.Unnamed

        // When
        val source = ActiveEffect.Source.ofPrinted(3)
        val actual = source.printedPlace to source.origin

        // Then
        assertEquals(expected, actual)
    }
}
