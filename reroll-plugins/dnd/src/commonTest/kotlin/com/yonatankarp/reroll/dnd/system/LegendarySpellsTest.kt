package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A Legendary Action that casts a spell its stat block prints plays as that spell does on the monster's turn: the
// jolting drake's Jolt forces its Mind Needle's save on one foe it sees within 120 feet, and the raying drake's Rays
// throw each of its Fire Rays' three rays as an attack roll. The drake on 5,4, a fighter of 12 Hit Points on 5,5, whose
// turn just ended.

private val FIRE_RAYS = KnownAction.Id.Printed(1)

/** What the moment after the fighter's turn gives with [drake] on 5,4 and the fighter on [at], on dice showing [faces]. */
private fun momentWith(drake: Actor, vararg faces: Int, at: Square = Square(5, 5), fighter: Actor = anAlly()): Pair<List<DndEvent>, List<Next<DndFrame, DndResume>>> {
    val fight: DndState = anArena(fighter to at, drake to Square(5, 4))
    val result = LEGENDARY_RULES.runFrame(DndFrame.LegendaryMoment(ALLY), fight, ScriptedDice(faces.toList()))
    return result.events.mapNotNull { (it as? Occurrence.Own)?.event } to result.next
}

private fun aJoltingDrake(effects: List<ActiveEffect> = emptyList(), joltSpent: Boolean = false) = aDrake(
    statBlock = JOLTING_DRAKE, effects = effects, spent = if (joltSpent) mapOf(legendaryOption(0) to 1) else emptyMap(),
)

private fun anEffectOn(what: ActiveEffect.What) = ActiveEffect(ActiveEffect.Source.of("test:effect"), ALLY, what, ActiveEffect.Lasts.UntilEnded)

private val NOTHING_TAKEN = emptyList<DndEvent>() to emptyList<Next<DndFrame, DndResume>>()

class LegendarySpellsTest {
    @Test
    fun `the jolting drake's jolt forces its mind needle's save, and the fighter failing it takes all the damage`() {
        // Given: 3 and 4 on the damage, 2 on the save
        val wisdom = anAlly().saveBonus(Ability.Wisdom, LEGENDARY_RULEBOOK)
        val expected = legendarySpent(place = 0) + listOf(
            aSave(ALLY, Ability.Wisdom, 13, 2, 2 + wisdom),
            DndEvent.Damaged(ALLY, 7, false, false, DamageType.Psychic),
        ) to listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.LegendaryMoment(DRAKE)))

        // When
        val actual = momentWith(aJoltingDrake(), 3, 4, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter saving against the jolt takes half the damage`() {
        // Given: 3 and 4 on the damage, 20 on the save
        val wisdom = anAlly().saveBonus(Ability.Wisdom, LEGENDARY_RULEBOOK)
        val expected = legendarySpent(place = 0) + listOf(
            aSave(ALLY, Ability.Wisdom, 13, 20, 20 + wisdom),
            DndEvent.Damaged(ALLY, 3, false, false, DamageType.Psychic),
        )

        // When
        val actual = momentWith(aJoltingDrake(), 3, 4, 20).first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a jolt taken once before the drake's turn is not taken again`() {
        // Given
        val expected = NOTHING_TAKEN

        // When
        val actual = momentWith(aJoltingDrake(joltSpent = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a jolting drake barred from spells does not jolt`() {
        // Given
        val expected = NOTHING_TAKEN

        // When
        val actual = momentWith(aJoltingDrake(effects = listOf(anEffectOn(ActiveEffect.What.Changes(Modifier.NoSpells)))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the drake does not jolt a fighter a save against its needle spares, as its turn would not`() {
        // Given: the immunity a success against this drake's Mind Needle, its action at place 1, leaves (#277 S5)
        val spared = anAlly().copy(
            effects = listOf(
                ActiveEffect(
                    ActiveEffect.Source.ofPrinted(1), DRAKE, ActiveEffect.What.Changes(Modifier.ImmuneAfterSave(Modifier.ImmuneAfterSave.Of.Giver(1))),
                    ActiveEffect.Lasts.UntilEnded, lingers = ActiveEffect.Lingers.Lasting(24),
                ),
            ),
        )
        val expected = NOTHING_TAKEN

        // When
        val actual = momentWith(aJoltingDrake(), fighter = spared)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the drake does not jolt a fighter it cannot see`() {
        // Given
        val unseen = anAlly().copy(effects = listOf(anEffectOn(ActiveEffect.What.Has(Condition.Invisible))))
        val expected = NOTHING_TAKEN

        // When
        val actual = momentWith(aJoltingDrake(), fighter = unseen)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a drake whose mind needle prints no sight of its target jolts a fighter it cannot see`() {
        // Given: 3 and 4 on the damage, 2 on the save
        val unseen = anAlly().copy(effects = listOf(anEffectOn(ActiveEffect.What.Has(Condition.Invisible))))
        val wisdom = unseen.saveBonus(Ability.Wisdom, LEGENDARY_RULEBOOK)
        val expected = legendarySpent(place = 0) + listOf(
            aSave(ALLY, Ability.Wisdom, 13, 2, 2 + wisdom),
            DndEvent.Damaged(ALLY, 7, false, false, DamageType.Psychic),
        ) to listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.LegendaryMoment(DRAKE)))

        // When
        val actual = momentWith(aDrake(statBlock = SIGHTLESS_JOLTING_DRAKE), 3, 4, 2, fighter = unseen)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the drake does not jolt a fighter past the needle's 120 feet`() {
        // Given: 125 feet south of the drake
        val expected = NOTHING_TAKEN

        // When
        val actual = momentWith(aJoltingDrake(), at = Square(5, 29))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a jolting drake on the party's side forces no save on the drake whose turn just ended`() {
        // Given: as a party-side stat block forces no printed save on its own turn either
        val fight = anArena(aDrake(DRAKE_2) to Square(5, 5), aDrake(statBlock = JOLTING_DRAKE, side = Actor.Side.Party) to Square(5, 4))
        val expected = emptyList<Occurrence<DndEvent>>() to emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = LEGENDARY_RULES.runFrame(DndFrame.LegendaryMoment(DRAKE_2), fight, noDice()).let { it.events to it.next }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a jolt written to move first does not walk the drake into the needle's reach`() {
        // Given: 125 feet south of the drake, within 120 feet after a walk of 15
        val expected = NOTHING_TAKEN

        // When
        val actual = momentWith(aDrake(statBlock = STRIDING_JOLTING_DRAKE), at = Square(5, 29))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the raying drake throws its three rays at the fighter, each its own attack roll`() {
        // Given
        val ray = Next.Run(DndFrame.AttackRoll(DRAKE, FIRE_RAYS, ALLY))
        val expected = legendarySpent(place = 0) to listOf(ray, ray, ray, Next.Run(DndFrame.LegendaryMoment(DRAKE)))

        // When
        val actual = momentWith(aDrake(statBlock = RAYING_DRAKE))

        // Then
        assertEquals(expected, actual)
    }
}
