package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.BANE
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Bane, known by the wizard pregen at level 1 (spell save DC 13): a foe within 30 feet makes a Charisma save (a goblin
// warrior adds -1), and one that fails subtracts 1d4, rolled after the d20, from its attack rolls and saving throws while
// the wizard concentrates, a minute at most. The wizard on 5,5, a goblin on 5,4 (scimitar +4 at the wizard's Armor
// Class) and another on 9,1.

private val BANING: ActiveEffect.Source = ActiveEffect.Source.ofSpell(BANE.id)

/** What Bane leaves on a goblin failing its save in the first round: a d4 off its rolls of [roll]. */
private fun baned(roll: RollBonus.Roll) = ActiveEffect(
    BANING, ActorId.PLAYER, ActiveEffect.What.Changes(Modifier.Adds(RollBonus(roll, DiceExpression.of("1d4"), subtracts = true))),
    ActiveEffect.Lasts.WhileConcentrating, ActiveEffect.RunsOut(ActorId.PLAYER, 11),
)

private val BANED = listOf(baned(RollBonus.Roll.AttackRolls), baned(RollBonus.Roll.SavingThrows))

private val THE_WIZARD = thePlayer(SRD_WIZARD).copy(build = wizardPregen(1, levelled = listOf(BANE)).built())

/** The wizard knowing Bane beside the [goblin], with [another] farther off, the wizard's turn first. */
private fun theBanerFacing(goblin: Actor = aGoblin(), another: Actor = aGoblin(GOBLIN_2)): DndState =
    anArena(THE_WIZARD to Square(5, 5), goblin to Square(5, 4), another to Square(9, 1))

/** The goblin's Charisma save against Bane, rolled [natural] for a [total]. */
private fun theGoblinSaving(natural: Int, total: Int): Occurrence<DndEvent> = Occurrence.Own(aSave(GOBLIN, Ability.Charisma, 13, natural, total))

private val CONCENTRATING: Occurrence<DndEvent> = Occurrence.Own(DndEvent.ConcentrationStarted(ActorId.PLAYER, BANING))

/** The wizard casting Bane, with its level 1 slot, at the creatures [picked]. */
private fun baning(picked: List<ActorId>) = DndFrame.CastAt(ActorId.PLAYER, BANE.id, null, picked)

private val BANING_THE_GOBLINS = TurnChoice.Cast(BANE.id, TurnChoice.Cast.Aim.Choose(Spell.Targets.Creatures(3)))

class BaneTest {
    @Test
    fun `a goblin failing its save takes a d4 off its attack rolls and saves while the wizard concentrates`() {
        // Given
        val expected = SLEEP_PAID + CONCENTRATING + theGoblinSaving(2, 1) + BANED.map { Occurrence.Own(DndEvent.EffectAdded(GOBLIN, it)) }

        // When
        val actual = theBanerFacing().played(baning(listOf(GOBLIN)), 2).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin reaching the dc exactly is left nothing`() {
        // Given
        val expected = SLEEP_PAID + CONCENTRATING + theGoblinSaving(14, 13)

        // When
        val actual = theBanerFacing().played(baning(listOf(GOBLIN)), 14).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of two goblins picked only the one failing its save is baned`() {
        // Given
        val expected = SLEEP_PAID + CONCENTRATING + theGoblinSaving(14, 13) +
            Occurrence.Own(aSave(GOBLIN_2, Ability.Charisma, 13, 2, 1)) +
            BANED.map { Occurrence.Own(DndEvent.EffectAdded(GOBLIN_2, it)) }

        // When
        val actual = theBanerFacing().played(baning(listOf(GOBLIN, GOBLIN_2)), 14, 2).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a baned goblin subtracts the d4 rolled after the d20 from its attack roll, a hit turned to a miss`() {
        // Given
        val fight = theBanerFacing(aGoblin(effects = BANED))
        val armorClass = 12
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 9, 10, ActorId.PLAYER, armorClass, A_MISS)), listOf(9, 3))

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, ActorId.PLAYER, 9, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a baned goblin subtracts the d4 from its saving throw, a success turned to a failure`() {
        // Given
        val expected = Saved(false, aSave(GOBLIN, Ability.Constitution, 10, 11, 9), listOf(11, 2))

        // When
        val actual = saving(aGoblin(effects = BANED), Ability.Constitution, 10, 11, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin baned only on its attack rolls subtracts nothing from a save`() {
        // Given
        val expected = Saved(true, aSave(GOBLIN, Ability.Constitution, 10, 11, 11), listOf(11))

        // When
        val actual = saving(aGoblin(effects = BANED.take(1)), Ability.Constitution, 10, 11, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bane and bless on one goblin each roll their d4, the one added and the other taken off`() {
        // Given
        val expected = Saved(true, aSave(GOBLIN, Ability.Constitution, 10, 9, 10), listOf(9, 4, 3))

        // When
        val actual = saving(aGoblin(effects = blessedBy(GOBLIN_2) + BANED), Ability.Constitution, 10, 9, 4, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bane leaves the goblin when the wizard's concentration ends`() {
        // Given
        val fight = theBanerFacing(aGoblin(effects = BANED))
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = ARENA_RULES.applyEvent(fight, DndEvent.ConcentrationEnded(ActorId.PLAYER)).actors.getValue(GOBLIN).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once the wizard's concentration ends the goblin's attack roll loses no d4`() {
        // Given
        val fight = ARENA_RULES.applyEvent(theBanerFacing(aGoblin(effects = BANED)), DndEvent.ConcentrationEnded(ActorId.PLAYER))
        val armorClass = 12
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 9, 13, ActorId.PLAYER, armorClass, A_HIT)), listOf(9))

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, ActorId.PLAYER, 9, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bane at goblins already baned goes unweighed, as the wizard would pick neither`() {
        // Given
        val expected: Double? = null

        // When
        val actual = theBanerFacing(aGoblin(effects = BANED), aGoblin(GOBLIN_2, effects = BANED)).worthOfTheTurns(BANING_THE_GOBLINS)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bane at two unbaned goblins is worth its d4 off each kind of roll for the chance each fails, less the slot`() {
        // Given
        val expected = 1.144565296875

        // When
        val actual = checkNotNull(theBanerFacing().worthOfTheTurns(BANING_THE_GOBLINS))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `bane at a baned goblin and an unbaned one is worth the unbaned one's d4s alone, less the slot`() {
        // Given
        val expected = 0.5589802968750001

        // When
        val actual = checkNotNull(theBanerFacing(aGoblin(effects = BANED)).worthOfTheTurns(BANING_THE_GOBLINS))

        // Then
        assertEquals(expected, actual, 1e-9)
    }
}
