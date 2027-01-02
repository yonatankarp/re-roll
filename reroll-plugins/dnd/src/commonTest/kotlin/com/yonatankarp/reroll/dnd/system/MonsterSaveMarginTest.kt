package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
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

// A stat block's save that gives a worse condition on a failure by 5 or more (the stinger, SaverFixture, as the SRD
// pseudodragon's Sting): Poisoned for an hour on any failure, and Unconscious while so Poisoned on a failure by 5 or
// more, ended by damage or a shake. The stinger on 5,1, its turn, round 1, and the fighter 5 feet south on 5,2.

private val STINGER = ActorId("stinger")
private val PLAYER = ActorId.PLAYER
private val POISON_PROOF = ActorId("ally")
private val STING = Option.Id("monster:0|${PLAYER.value}")
private val SOURCE = ActiveEffect.Source.ofPrinted(0)

private fun theStingerFacing(vararg others: Pair<Actor, Square>): DndState = anArena(
    fighter(STINGER, Actor.Side.Enemy, hp = 30, statBlock = A_STINGER) to Square(5, 1),
    *others.ifEmpty { arrayOf(thePlayer(SRD_FIGHTER) to Square(5, 2)) },
)

private fun DndState.stung(answer: Option.Id, vararg faces: Int): List<DndEvent> =
    played(requireNotNull(ARENA_RULES.nextDecision(this)).answered(answer), *faces).events.map { (it as Occurrence.Own).event }

private val CON = thePlayer(SRD_FIGHTER).saveBonus(Ability.Constitution, ARENA_RULEBOOK)

// The d20 face that makes the fighter's Constitution save total [total].
private fun faceFor(total: Int) = total - CON

private val POISONED = ActiveEffect(
    SOURCE, STINGER, ActiveEffect.What.Has(Condition.Poisoned), ActiveEffect.Lasts.UntilEnded, ActiveEffect.RunsOut(STINGER, 601),
    lingers = ActiveEffect.Lingers.Hours(1),
)

private val ASLEEP = ActiveEffect(
    SOURCE, STINGER, ActiveEffect.What.Has(Condition.Unconscious), ActiveEffect.Lasts.UntilEnded, ActiveEffect.RunsOut(STINGER, 601),
    endsOnDamage = true, shaken = true, endsWith = Condition.Poisoned,
)

private fun given(events: List<DndEvent>) = events.filterIsInstance<DndEvent.EffectAdded>().map { it.effect }

class MonsterSaveMarginTest {
    @Test
    fun `a failure by exactly 5 poisons, then knocks out while poisoned, ended by damage or a shake, lingering past no fight`() {
        // Given
        val expected = listOf(POISONED, ASLEEP)

        // When
        val actual = given(theStingerFacing().stung(STING, 3, faceFor(7)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failure by 4 poisons alone`() {
        // Given
        val expected = listOf(POISONED)

        // When
        val actual = given(theStingerFacing().stung(STING, 3, faceFor(8)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a success leaves nothing`() {
        // Given
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = given(theStingerFacing().stung(STING, 3, faceFor(12)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the knock out comes after the damage and the poison, so the sting's own damage does not wake it`() {
        // Given
        val expected = listOf(DndEvent.Damaged(PLAYER, 3, false, false, DamageType.Poison), DndEvent.EffectAdded(PLAYER, POISONED), DndEvent.EffectAdded(PLAYER, ASLEEP))

        // When
        val actual = theStingerFacing().stung(STING, 3, faceFor(7)).takeLast(3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage wakes the fighter, and it stays poisoned`() {
        // Given
        val fight = theStingerFacing()
        val stung = fight.after(fight.stung(STING, 3, faceFor(7)).map { Occurrence.Own(it) })
        val expected = listOf(true to true, false to true)

        // When
        val woken = stung.after(stung.dealt(PLAYER, null, mapOf(DamageType.Piercing to 1), false, ARENA_RULEBOOK, ScriptedDice(emptyList())))
        val actual = listOf(stung, woken).map { state -> state.actors.getValue(PLAYER).let { it.has(Condition.Unconscious) to it.has(Condition.Poisoned) } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a paralyzed fighter that fails a Dexterity sting with no roll is poisoned alone, failing by no margin`() {
        // Given
        val expected = listOf(POISONED)
        val paralyzed = thePlayer(SRD_FIGHTER).copy(effects = listOf(given(Condition.Paralyzed, PLAYER)))

        // When
        val fight = anArena(fighter(STINGER, Actor.Side.Enemy, hp = 30, statBlock = A_DEX_STINGER) to Square(5, 1), paralyzed to Square(5, 2))
        val actual = given(fight.stung(STING, 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature immune to Poisoned is knocked out by no failure, however far it fails`() {
        // Given
        val expected = emptyList<ActiveEffect>()

        // When
        val ally = Actor(
            POISON_PROOF, Actor.Side.Party, 10, 0, Actor.DeathSaves(0, 0), emptyList(), Actor.Exhaustion.of(0), Actor.Budget.Whole,
            emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()), build = null, heroicInspiration = false,
            monster = Monster.Id(immuneTo(Condition.Poisoned)),
        )
        val actual = given(
            theStingerFacing(ally to Square(5, 2), thePlayer(SRD_FIGHTER) to Square(29, 29)).stung(Option.Id("monster:0|${POISON_PROOF.value}"), 3, 1),
        )

        // Then
        assertEquals(expected, actual)
    }
}
