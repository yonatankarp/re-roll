package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The SRD oni (119 Hit Points) regains 10 Hit Points at the start of each of its turns if it has at least 1 Hit Point,
// never above its maximum. The fighter on 5,5, whose turn it is, and the oni 20 feet north on 5,1, whose turn the
// fighter's ending starts. Regeneration rolls no dice. One at 0 Hit Points never regenerates: an enemy's turn is
// passed over, and a party-side one dying takes its turn without it; a party-side one standing regenerates, and so
// does a goblin warrior in the oni's form.

private val ONI = ActorId("oni")
private val PLAYER = ActorId.PLAYER

private fun anOni(hp: Int, effects: List<ActiveEffect> = emptyList()) =
    fighter(ONI, Actor.Side.Enemy, hp = hp, effects = effects, statBlock = SRD_ONI)

private fun theFighterFacing(foe: Actor): DndState = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), foe to Square(5, 1))

/** The turn of [actor] ends, on no dice: what happened. */
private fun DndState.theTurnOfEnds(actor: ActorId): List<Occurrence<DndEvent>> =
    ARENA_RULES.runFrame(DndFrame.EndTurn, atTurnOf(actor), ScriptedDice(emptyList())).events

private val THE_TURN_PASSES: Occurrence<DndEvent> = Occurrence.Own(DndEvent.TurnAdvanced)

private fun theOniRegains(amount: Int): Occurrence<DndEvent> = Occurrence.Own(DndEvent.Healed(ONI, amount))

private val UNHEALABLE = ActiveEffect(ActiveEffect.Source.of("test:x"), PLAYER, ActiveEffect.What.Changes(Modifier.NoHealing), ActiveEffect.Lasts.UntilEnded)

class RegenerationTest {
    @Test
    fun `the oni at 100 hit points regains 10 as its turn starts`() {
        // Given
        val expected = listOf(THE_TURN_PASSES, theOniRegains(10))

        // When
        val actual = theFighterFacing(anOni(hp = 100)).theTurnOfEnds(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the oni at 115 hit points regains only the 4 up to its maximum`() {
        // Given
        val expected = listOf(THE_TURN_PASSES, theOniRegains(4))

        // When
        val actual = theFighterFacing(anOni(hp = 115)).theTurnOfEnds(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the oni at its maximum regains nothing`() {
        // Given
        val expected = listOf(THE_TURN_PASSES)

        // When
        val actual = theFighterFacing(anOni(hp = 119)).theTurnOfEnds(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the oni at 1 hit point regains 10`() {
        // Given
        val expected = listOf(THE_TURN_PASSES, theOniRegains(10))

        // When
        val actual = theFighterFacing(anOni(hp = 1)).theTurnOfEnds(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the oni at 0 hit points does not regenerate, its turn passed over`() {
        // Given
        val expected = listOf(THE_TURN_PASSES)

        // When
        val actual = theFighterFacing(anOni(hp = 0)).theTurnOfEnds(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the oni kept from regaining hit points regains nothing`() {
        // Given
        val expected = listOf(THE_TURN_PASSES)

        // When
        val actual = theFighterFacing(anOni(hp = 100, effects = listOf(UNHEALABLE))).theTurnOfEnds(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the oni's own turn ending regains it nothing`() {
        // Given
        val expected = listOf(THE_TURN_PASSES)

        // When
        val actual = theFighterFacing(anOni(hp = 100)).theTurnOfEnds(ONI)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin warrior regains nothing as its turn starts`() {
        // Given
        val expected = listOf(THE_TURN_PASSES)

        // When
        val actual = theFighterFacing(aGoblin(hp = 5)).theTurnOfEnds(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party-side oni dying at 0 hit points, its turn not passed over, does not regenerate`() {
        // Given
        val dying = aStatBlockCreature(ONI, SRD_ONI, Actor.Side.Party, hp = 0)
        val expected = listOf(THE_TURN_PASSES)

        // When
        val actual = theFighterFacing(dying).theTurnOfEnds(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party-side oni at 100 hit points regains 10 as its turn starts`() {
        // Given
        val ally = aStatBlockCreature(ONI, SRD_ONI, Actor.Side.Party, hp = 100)
        val expected = listOf(THE_TURN_PASSES, theOniRegains(10))

        // When
        val actual = theFighterFacing(ally).theTurnOfEnds(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin warrior in the oni's form regenerates up to its own maximum`() {
        // Given: the form's stat block prints Regeneration of 10; the goblin keeps its own 10 Hit Points' maximum, so
        // from 3 it regains 7
        val inForm = ActiveEffect(
            ActiveEffect.Source.of("test:form"), PLAYER, ActiveEffect.What.Changes(Modifier.Form(Monster.Id(SRD_ONI), emptySet())), ActiveEffect.Lasts.UntilEnded,
        )
        val expected = listOf(THE_TURN_PASSES, Occurrence.Own(DndEvent.Healed(GOBLIN, 7)))

        // When
        val actual = theFighterFacing(aGoblin(hp = 3, effects = listOf(inForm))).theTurnOfEnds(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the oni in a giant fly's form regains nothing`() {
        // Given: the form's statistics replace the oni's own, and the fly's stat block prints no Regeneration
        val inForm = ActiveEffect(
            ActiveEffect.Source.of("test:form"), PLAYER, ActiveEffect.What.Changes(Modifier.Form(Monster.Id(GIANT_FLY), emptySet())), ActiveEffect.Lasts.UntilEnded,
        )
        val expected = listOf(THE_TURN_PASSES)

        // When
        val actual = theFighterFacing(anOni(hp = 100, effects = listOf(inForm))).theTurnOfEnds(PLAYER)

        // Then
        assertEquals(expected, actual)
    }
}
