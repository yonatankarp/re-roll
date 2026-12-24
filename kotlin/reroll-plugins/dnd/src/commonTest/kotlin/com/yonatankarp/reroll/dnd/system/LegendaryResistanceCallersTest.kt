package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Damages.Rider
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Every rule that makes a monster save hands on the use of Legendary Resistance it spends, after the roll that failed,
// and weighs what the failure would leave. Goblin warriors made up with it once a day (10 Hit Points, Strength -1,
// Dexterity +2, Constitution +0, Wisdom -1) beside the player on 5,5, on the faces given.

private val PLAYER = ActorId.PLAYER

/** The player on 5,5 and [goblin] beside it on 5,4. */
private fun beside(goblin: Actor, player: Actor = thePlayer(SRD_FIGHTER)): DndState =
    anArena(player to Square(5, 5), goblin to Square(5, 4))

private fun dice(vararg faces: Int) = ScriptedDice(faces.toList())

/** [goblin]'s save of [ability] against [dc], the d20 showing [natural] for a [total]. */
private fun save(ability: Ability, dc: Int, natural: Int, total: Int, goblin: ActorId = GOBLIN, setAside: Int? = null) = aSave(goblin, ability, dc, natural, total, setAside = setAside)

/** What holds a creature until it makes a Wisdom save against DC 13 at its turn's end, from [source], worse with [worse]. */
private fun aHold(source: String, condition: Condition = Condition.Charmed, worse: Condition? = null, onDamage: Boolean = false) = ActiveEffect(
    ActiveEffect.Source.of(source), PLAYER, ActiveEffect.What.Has(condition), ActiveEffect.Lasts.UntilEnded,
    repeats = ActiveEffect.RepeatedSave(Ability.Wisdom, Dc.of(13), worse), savesOnDamage = onDamage,
)

private fun ended(source: String) = DndEvent.EffectEnded(GOBLIN, ActiveEffect.Source.of(source), PLAYER)

class LegendaryResistanceCallersTest {
    @Test
    fun `a legendary goblin resists a save at its turn's end, which ends what holds it`() {
        // Given
        val goblin = aLegendaryGoblin().copy(effects = listOf(aHold("test:hold")))
        val expected = listOf(save(Ability.Wisdom, 13, 5, 4), aResistanceSpent(), ended("test:hold"))

        // When
        val actual = beside(goblin).savedAgain(goblin, ARENA_RULEBOOK, dice(5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a legendary goblin with one use failing two saves at its turn's end resists only the first`() {
        // Given
        val goblin = aLegendaryGoblin().copy(effects = listOf(aHold("test:hold"), aHold("test:charm")))
        val expected = listOf(save(Ability.Wisdom, 13, 5, 4), aResistanceSpent(), ended("test:hold"), save(Ability.Wisdom, 13, 6, 5))

        // When
        val actual = beside(goblin).savedAgain(goblin, ARENA_RULEBOOK, dice(5, 6))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a legendary goblin spends nothing on a save whose failure leaves a worse condition it is immune to`() {
        // Given
        val goblin = aLegendaryGoblin(statBlock = legendaryImmuneTo(Condition.Prone))
            .copy(effects = listOf(aHold("test:hold", worse = Condition.Prone)))
        val expected = listOf(save(Ability.Wisdom, 13, 5, 4), ended("test:hold"))

        // When
        val actual = beside(goblin).savedAgain(goblin, ARENA_RULEBOOK, dice(5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a legendary goblin with one use failing two saves that damage gives resists only the first`() {
        // Given
        val goblin = aLegendaryGoblin().copy(effects = listOf(aHold("test:hold", onDamage = true), aHold("test:charm", onDamage = true)))
        val expected = listOf(save(Ability.Wisdom, 13, 5, 4, setAside = 1), aResistanceSpent(), ended("test:hold"), save(Ability.Wisdom, 13, 6, 5, setAside = 1))

        // When
        val actual = beside(goblin).savedOnDamage(goblin, ARENA_RULEBOOK, dice(5, 1, 6, 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a concentrating legendary goblin resists losing its concentration`() {
        // Given
        val fight = beside(aLegendaryGoblin().copy(concentratingOn = ActiveEffect.Source.of("test:spell")))
        val expected = listOf(save(Ability.Constitution, 10, 5, 5), aResistanceSpent()).map { Occurrence.Own(it) }

        // When
        val actual = fight.concentrationSaved(DndFrame.ConcentrationSave(GOBLIN, Dc.of(10)), ARENA_RULEBOOK, dice(5)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a legendary goblin resists being grappled`() {
        // Given
        val expected = listOf(save(Ability.Dexterity, 15, 3, 5), aResistanceSpent()).map { Occurrence.Own(it) }

        // When
        val actual = beside(aLegendaryGoblin()).grappled(PLAYER, GOBLIN, Dc.of(15), ARENA_RULEBOOK, dice(3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a legendary goblin immune to being grappled spends nothing on a grapple`() {
        // Given
        val expected = listOf(Occurrence.Own(save(Ability.Dexterity, 15, 3, 5)))

        // When
        val actual = beside(aLegendaryGoblin(statBlock = legendaryImmuneTo(Condition.Grappled)))
            .grappled(PLAYER, GOBLIN, Dc.of(15), ARENA_RULEBOOK, dice(3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a legendary goblin resists being shoved prone`() {
        // Given
        val expected = listOf(save(Ability.Dexterity, 15, 3, 5), aResistanceSpent()).map { Occurrence.Own(it) }

        // When
        val actual = beside(aLegendaryGoblin()).shoved(PLAYER, GOBLIN, TurnChoice.Shove.How.Prone, Dc.of(15), ARENA_RULEBOOK, dice(3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a legendary goblin immune to prone spends nothing on a shove to knock it prone`() {
        // Given
        val expected = listOf(Occurrence.Own(save(Ability.Dexterity, 15, 3, 5)))

        // When
        val actual = beside(aLegendaryGoblin(statBlock = legendaryImmuneTo(Condition.Prone)))
            .shoved(PLAYER, GOBLIN, TurnChoice.Shove.How.Prone, Dc.of(15), ARENA_RULEBOOK, dice(3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a legendary goblin resists a topple`() {
        // Given
        val expected = listOf(save(Ability.Constitution, 13, 12, 12), aResistanceSpent()).map { Occurrence.Own(it) } to emptyList<Nothing>()

        // When
        val actual = aFighterWithA("maul", aLegendaryGoblin()).masteryOfTheHit(swinging("maul"), 7, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a legendary goblin immune to prone spends nothing on a topple`() {
        // Given
        val expected = listOf(Occurrence.Own(save(Ability.Constitution, 13, 12, 12))) to emptyList<Nothing>()

        // When
        val actual = aFighterWithA("maul", aLegendaryGoblin(statBlock = legendaryImmuneTo(Condition.Prone)))
            .masteryOfTheHit(swinging("maul"), 7, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a legendary goblin resists a damaging save that would drop it, taking half`() {
        // Given
        val wizard = aWizard(1)
        val expected = listOf(
            save(Ability.Constitution, 13, 5, 5), aResistanceSpent(), DndEvent.Damaged(GOBLIN, 6, false, false, DamageType.Fire),
        ).map { Occurrence.Own(it) }

        // When
        val actual = beside(aLegendaryGoblin(), wizard)
            .savedAgainst(wizard, Ability.Constitution, mapOf(DamageType.Fire to 12), SavedDamage.Half, GOBLIN, ARENA_RULEBOOK, dice(5))
            .events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a legendary goblin keeps its use through a damaging save that leaves it standing`() {
        // Given
        val wizard = aWizard(1)
        val expected = listOf(save(Ability.Constitution, 13, 5, 5), DndEvent.Damaged(GOBLIN, 8, false, false, DamageType.Fire))
            .map { Occurrence.Own(it) }

        // When
        val actual = beside(aLegendaryGoblin(), wizard)
            .savedAgainst(wizard, Ability.Constitution, mapOf(DamageType.Fire to 8), SavedDamage.Half, GOBLIN, ARENA_RULEBOOK, dice(5))
            .events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a legendary goblin resists a damaging spell whose push would follow, though the damage leaves it standing`() {
        // Given
        val wizard = aWizard(1)
        val expected = listOf(
            save(Ability.Constitution, 13, 5, 5), aResistanceSpent(), DndEvent.Damaged(GOBLIN, 4, false, false, DamageType.Thunder),
        ).map { Occurrence.Own(it) }

        // When
        val actual = beside(aLegendaryGoblin(), wizard)
            .savedAgainst(
                wizard, Ability.Constitution, mapOf(DamageType.Thunder to 8), SavedDamage.Half, GOBLIN, ARENA_RULEBOOK, dice(5),
                spellId("thunderwave"), Rider.PushedAway(10),
            )
            .events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a legendary goblin that spent its use on a damaging save fails the save the damage then gives`() {
        // Given
        val wizard = aWizard(1)
        val goblin = aLegendaryGoblin().copy(effects = listOf(aHold("test:hold", onDamage = true)))
        val expected = listOf(
            save(Ability.Constitution, 13, 5, 5), aResistanceSpent(), DndEvent.Damaged(GOBLIN, 6, false, false, DamageType.Fire),
            save(Ability.Wisdom, 13, 4, 3, setAside = 1),
        ).map { Occurrence.Own(it) }

        // When
        val actual = beside(goblin, wizard)
            .savedAgainst(wizard, Ability.Constitution, mapOf(DamageType.Fire to 12), SavedDamage.Half, GOBLIN, ARENA_RULEBOOK, dice(5, 4, 1))
            .events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a legendary goblin resists command, leaving the cleric nothing to pick`() {
        // Given
        val fight = theClericFacingAGoblin(goblin = aLegendaryGoblin())
        val expected = COMMAND_PAID + theGoblinSavingAgainstCommand(3, 2) + aResistanceUsed() to null

        // When
        val actual = fight.played(COMMAND_AT_THE_GOBLIN, 3).let { it.events to it.asked }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a legendary goblin resists sleep`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins(goblin = aLegendaryGoblin())
        val expected = SLEEP_PAID + CONCENTRATING_ON_SLEEP + aGoblinSavingAgainstSleep(GOBLIN, 3, 2) + aResistanceUsed() +
            aGoblinSavingAgainstSleep(GOBLIN_2, 15, 14)

        // When
        val actual = fight.played(sleepAimedAt(Square(5, 1)), 3, 15).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a legendary goblin immune to being incapacitated spends nothing on sleep`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins(goblin = aLegendaryGoblin(statBlock = legendaryImmuneTo(Condition.Incapacitated)))
        val expected = SLEEP_PAID + CONCENTRATING_ON_SLEEP + aGoblinSavingAgainstSleep(GOBLIN, 3, 2) +
            aGoblinSavingAgainstSleep(GOBLIN_2, 15, 14)

        // When
        val actual = fight.played(sleepAimedAt(Square(5, 1)), 3, 15).events

        // Then
        assertEquals(expected, actual)
    }
}
