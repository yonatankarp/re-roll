package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A hold, as Hold Person's and Hold Monster's, made up at level 1 so the wizard pregen at level 1 knows it: a foe within
// 90 feet makes a Wisdom save against DC 13 (a goblin warrior adds -1) or is Paralyzed while the wizard concentrates, a
// minute at most, saving again at the end of each of its turns, a success ending it; nothing else ends it. It spares
// no one: a goblin immune to Exhaustion is held as any other. The wizard on 5,5, a goblin on 5,1 and another on 9,1.

private val A_HOLD = Spell(
    spellId("made-up-hold"), Spell.Level.of(1), 90,
    Spell.Resolution.Save(Ability.Wisdom, Spell.Resolution.Save.OnFail.Afflicts(listOf(Condition.Paralyzed))),
    concentration = 1,
)

private const val A_HOLD_KEY = "spell:srd52:spell/made-up-hold"

private val HOLDING: ActiveEffect.Source = ActiveEffect.Source.of(A_HOLD_KEY)

/** The paralysis the hold leaves on a goblin failing its save in the first round. */
private val PARALYZED = ActiveEffect(
    HOLDING, ActorId.PLAYER, ActiveEffect.What.Has(Condition.Paralyzed), ActiveEffect.Lasts.WhileConcentrating,
    ActiveEffect.RunsOut(ActorId.PLAYER, 11), repeats = ActiveEffect.RepeatedSave(Ability.Wisdom, Dc.of(13)),
)

/** The wizard knowing the hold before the goblins, the [goblin] first, on [whose] turn. */
private fun theHolderFacing(goblin: Actor = aGoblin(), whose: ActorId = ActorId.PLAYER): DndState =
    anArena(
        thePlayer(SRD_WIZARD).copy(build = wizardPregen(1, levelled = listOf(A_HOLD)).built()) to Square(5, 5),
        goblin to Square(5, 1), aGoblin(GOBLIN_2) to Square(9, 1),
    ).atTurnOf(whose)

/** The goblin's Wisdom save against the hold, rolled [natural] for a [total]. */
private fun theGoblinSaving(natural: Int, total: Int): Occurrence<DndEvent> = Occurrence.Own(aSave(GOBLIN, Ability.Wisdom, 13, natural, total))

private val CONCENTRATING: Occurrence<DndEvent> = Occurrence.Own(DndEvent.ConcentrationStarted(ActorId.PLAYER, HOLDING))

private val THE_HOLD_ENDING: Occurrence<DndEvent> = Occurrence.Own(DndEvent.EffectEnded(GOBLIN, HOLDING, ActorId.PLAYER))

private val THE_TURN_PASSES: Occurrence<DndEvent> = Occurrence.Own(DndEvent.TurnAdvanced)

private val HOLDING_THE_GOBLIN = TurnChoice.Cast(A_HOLD.id, TurnChoice.Cast.Aim.At(GOBLIN, TurnChoice.Use.Looks.HitPoints(0)))

class HoldTest {
    @Test
    fun `a goblin immune to exhaustion failing its save is paralyzed all the same`() {
        // Given
        val expected = SLEEP_PAID + CONCENTRATING + theGoblinSaving(2, 1) + Occurrence.Own(DndEvent.EffectAdded(GOBLIN, PARALYZED))

        // When
        val actual = theHolderFacing(aGoblin(statBlock = testMonster("tireless"))).played(castingAt(A_HOLD.id, GOBLIN), 2).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin failing its save is paralyzed while the wizard concentrates`() {
        // Given
        val expected = SLEEP_PAID + CONCENTRATING + theGoblinSaving(2, 1) + Occurrence.Own(DndEvent.EffectAdded(GOBLIN, PARALYZED))

        // When
        val actual = theHolderFacing().played(castingAt(A_HOLD.id, GOBLIN), 2).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin reaching the dc exactly is not held`() {
        // Given
        val expected = SLEEP_PAID + CONCENTRATING + theGoblinSaving(14, 13)

        // When
        val actual = theHolderFacing().played(castingAt(A_HOLD.id, GOBLIN), 14).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a held goblin failing its save at the end of its turn stays held`() {
        // Given
        val fight = theHolderFacing(aGoblin(effects = listOf(PARALYZED)), whose = GOBLIN)
        val expected = listOf(theGoblinSaving(5, 4), THE_TURN_PASSES)

        // When
        val actual = fight.played(DndFrame.EndTurn, 5).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a held goblin saving at the end of its turn is free`() {
        // Given
        val fight = theHolderFacing(aGoblin(effects = listOf(PARALYZED)), whose = GOBLIN)
        val expected = listOf(theGoblinSaving(15, 14), THE_HOLD_ENDING, THE_TURN_PASSES)

        // When
        val actual = fight.played(DndFrame.EndTurn, 15).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage gives a held goblin no save`() {
        // Given
        val fight = theHolderFacing(aGoblin(effects = listOf(PARALYZED)))
        val expected = listOf(Occurrence.Own(DndEvent.Damaged(GOBLIN, 5, false, false, DamageType.Piercing)))

        // When
        val actual = fight.played(THE_DAGGER_HITS_THE_GOBLIN, 3).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hold at an unhurt goblin is worth its paralysis for the rounds its saves likely take, less the slot`() {
        // Given
        val expected = 2.0556064546875

        // When
        val actual = checkNotNull(theHolderFacing().worthOfTheTurns(HOLDING_THE_GOBLIN))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `the wizard holds the first goblin`() {
        // Given
        val expected = Option.Id("$A_HOLD_KEY|goblin")

        // When
        val actual = theHolderFacing().partyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
