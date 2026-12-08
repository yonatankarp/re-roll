package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Casting Bless: the action and a slot are spent, the cleric begins to concentrate on it (ending any Concentration it
// had, and what that kept up), and each creature picked adds 1d4 to its attack rolls and saving throws while it lasts.
// The cleric on 5,5, its ally on 6,5, a goblin warrior on 5,4.

private val PLAYER = ActorId.PLAYER
private val THE_ACTION_SPENT: Occurrence<DndEvent> = Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Action))

private fun theClericBesideItsAlly(cleric: Actor = aCleric(1), ally: Actor = anAlly()) =
    anArena(cleric to Square(5, 5), ally to Square(6, 5), aGoblin() to Square(5, 4))

private fun blessingOf(picked: List<ActorId>, slot: Int? = null) =
    DndFrame.CastAt(PLAYER, BLESS_ID, slot?.let(Spell.Level::of), picked)

private fun DndState.taking(frame: DndFrame) = ARENA_RULES.runFrame(frame, this, ScriptedDice(emptyList()))

private val CONCENTRATING: Occurrence<DndEvent> = Occurrence.Own(DndEvent.ConcentrationStarted(PLAYER, BLESSING))

private fun blessed(who: ActorId): List<Occurrence<DndEvent>> =
    blessedBy(PLAYER).map { Occurrence.Own(DndEvent.EffectAdded(who, it)) }

class BlessCastTest {
    @Test
    fun `blessing the cleric and its ally spends the action and a slot, then begins concentration and blesses each`() {
        // Given
        val fight = theClericBesideItsAlly()
        val expected = listOf(THE_ACTION_SPENT, slotSpent(1), THE_TURNS_SLOT, CONCENTRATING) + blessed(PLAYER) + blessed(ALLY) to
            listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.AfterAction(PLAYER)))

        // When
        val result = fight.taking(blessingOf(listOf(PLAYER, ALLY)))
        val actual = result.events to result.next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cast with a level 2 slot it spends that slot`() {
        // Given
        val fight = theClericBesideItsAlly(aCleric(3))
        val expected = listOf(THE_ACTION_SPENT, slotSpent(2), THE_TURNS_SLOT, CONCENTRATING) + blessed(PLAYER) + blessed(ALLY)

        // When
        val actual = fight.taking(blessingOf(listOf(PLAYER, ALLY), slot = 2)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `casting it gives the cleric's hiding away before it begins to concentrate`() {
        // Given
        val fight = theClericBesideItsAlly(aCleric(1).copy(effects = hiding(PLAYER)))
        val gaveAway = Occurrence.Own(DndEvent.EffectEnded(PLAYER, ActiveEffect.Source.of("tactic:hide"), null))
        val expected = listOf(THE_ACTION_SPENT, slotSpent(1), THE_TURNS_SLOT, gaveAway, CONCENTRATING) + blessed(ALLY)

        // When
        val actual = fight.taking(blessingOf(listOf(ALLY))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `blessing again ends the concentration the cleric had before beginning anew`() {
        // Given
        val fight = theClericBesideItsAlly(
            aCleric(1).copy(concentratingOn = BLESSING),
            anAlly().copy(effects = blessedBy(PLAYER)),
        )
        val ended = Occurrence.Own(DndEvent.ConcentrationEnded(PLAYER))
        val expected = listOf(THE_ACTION_SPENT, slotSpent(1), THE_TURNS_SLOT, ended, CONCENTRATING) + blessed(PLAYER)

        // When
        val actual = fight.taking(blessingOf(listOf(PLAYER))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `blessing again takes bless from the ally no longer picked`() {
        // Given
        val fight = theClericBesideItsAlly(
            aCleric(1).copy(concentratingOn = BLESSING),
            anAlly().copy(effects = blessedBy(PLAYER)),
        )
        val expected = emptyList<ActiveEffect>() to blessedBy(PLAYER)

        // When
        val after = fight.played(blessingOf(listOf(PLAYER))).state
        val actual = after.actors.getValue(ALLY).effects to after.actors.getValue(PLAYER).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once cast the cleric concentrates on bless`() {
        // Given
        val fight = theClericBesideItsAlly()
        val expected = BLESSING

        // When
        val actual = fight.played(blessingOf(listOf(ALLY))).state.actors.getValue(PLAYER).concentratingOn

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `magic missile cast while concentrating leaves the concentration and what it keeps up`() {
        // Given
        val wizard = aWizard(1).copy(concentratingOn = BLESSING)
        val fight = anArena(wizard to Square(5, 5), anAlly().copy(effects = blessedBy(PLAYER)) to Square(6, 5), aGoblin() to Square(5, 4))
        val atTheGoblin = TurnChoice.Cast.Aim.At(GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt))
        val expected = listOf(THE_ACTION_SPENT, slotSpent(1), THE_TURNS_SLOT)

        // When
        val actual = fight.taking(castingSpell(MAGIC_MISSILE_ID, atTheGoblin)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the end of the fight ends the cleric's concentration`() {
        // Given
        val fight = theClericBesideItsAlly(aCleric(1).copy(concentratingOn = BLESSING))
        val expected: ActiveEffect.Source? = null

        // When
        val actual = fight.apply(DndEvent.CombatEnded).actors.getValue(PLAYER).concentratingOn

        // Then
        assertEquals(expected, actual)
    }
}
