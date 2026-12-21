package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.spellcasting.HEALING_WORD
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Casting Cure Wounds (2d8, the action) and Healing Word (2d4, the Bonus Action): the part of the turn and a slot are
// spent, then the dice and the cleric's Wisdom modifier (3) are healed, no more than the room left under the maximum.
// The cleric on 5,5, its ally (12 Hit Points at most) on 6,5, a goblin warrior on 5,4.

private val PLAYER = ActorId.PLAYER
private val THE_ACTION_SPENT: Occurrence<DndEvent> = Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Action))
private val THE_BONUS_ACTION_SPENT: Occurrence<DndEvent> =
    Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.BonusAction))

private fun theClericBeside(ally: Actor, cleric: Actor = aCleric(1)) =
    anArena(cleric to Square(5, 5), ally to Square(6, 5), aGoblin() to Square(5, 4))

private fun DndState.healing(frame: DndFrame, vararg faces: Int) =
    ARENA_RULES.runFrame(frame, this, ScriptedDice(faces.toList())).events

private fun theAllyHealed(amount: Int): Occurrence<DndEvent> = Occurrence.Own(DndEvent.Healed(ALLY, amount))

class HealingSpellCastTest {
    @Test
    fun `cure wounds heals the hurt ally by 2d8 and the cleric's wisdom modifier`() {
        // Given
        val fight = theClericBeside(anAlly(hp = 3))
        val expected = listOf(THE_ACTION_SPENT, slotSpent(1), THE_TURNS_SLOT, theAllyHealed(8))

        // When
        val actual = fight.healing(castingAt(CURE_WOUNDS.id, ALLY), 2, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing past the ally's maximum is lost`() {
        // Given
        val fight = theClericBeside(anAlly(hp = 10))
        val expected = listOf(THE_ACTION_SPENT, slotSpent(1), THE_TURNS_SLOT, theAllyHealed(2))

        // When
        val actual = fight.healing(castingAt(CURE_WOUNDS.id, ALLY), 8, 8)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing an ally at its maximum is reported as none regained`() {
        // Given
        val fight = theClericBeside(anAlly())
        val expected = listOf(THE_ACTION_SPENT, slotSpent(1), THE_TURNS_SLOT, theAllyHealed(0))

        // When
        val actual = fight.healing(castingAt(CURE_WOUNDS.id, ALLY), 8, 8)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cast with a level 2 slot cure wounds rolls 4d8`() {
        // Given
        val fight = theClericBeside(anAlly(hp = 1), aCleric(3))
        val expected = listOf(THE_ACTION_SPENT, slotSpent(2), THE_TURNS_SLOT, theAllyHealed(11))

        // When
        val actual = fight.healing(castingAt(CURE_WOUNDS.id, ALLY, slot = 2), 1, 2, 3, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying ally is healed from 0`() {
        // Given
        val fight = theClericBeside(fighter(ALLY, hp = 0, successes = 1, failures = 2))
        val expected = listOf(THE_ACTION_SPENT, slotSpent(1), THE_TURNS_SLOT, theAllyHealed(5))

        // When
        val actual = fight.healing(castingAt(CURE_WOUNDS.id, ALLY), 1, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying ally healed is up again with its death saving throws cleared`() {
        // Given
        val fight = theClericBeside(fighter(ALLY, hp = 0, successes = 1, failures = 2))
        val expected = 5 to Actor.DeathSaves.None

        // When
        val healed = fight.after(fight.healing(castingAt(CURE_WOUNDS.id, ALLY), 1, 1)).actors.getValue(ALLY)
        val actual = healed.hp to healed.deathSaves

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric heals itself`() {
        // Given
        val fight = theClericBeside(anAlly(), aCleric(1).copy(hp = 4))
        val expected = listOf(THE_ACTION_SPENT, slotSpent(1), THE_TURNS_SLOT, Occurrence.Own(DndEvent.Healed(PLAYER, 6)))

        // When
        val actual = fight.healing(castingAt(CURE_WOUNDS.id, PLAYER), 2, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally that can't regain hit points is healed nothing, and no dice are rolled`() {
        // Given
        val unhealing = ActiveEffect(
            ActiveEffect.Source.of("test:effect"), GOBLIN, ActiveEffect.What.Changes(Modifier.NoHealing),
            ActiveEffect.Lasts.UntilEnded,
        )
        val fight = theClericBeside(fighter(ALLY, hp = 3, effects = listOf(unhealing)))
        val expected = listOf(THE_ACTION_SPENT, slotSpent(1), THE_TURNS_SLOT)

        // When
        val actual = fight.healing(castingAt(CURE_WOUNDS.id, ALLY))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing word spends the bonus action and a slot, and heals 2d4 and the wisdom modifier`() {
        // Given
        val fight = theClericBeside(anAlly(hp = 3))
        val expected = listOf(THE_BONUS_ACTION_SPENT, slotSpent(1), THE_TURNS_SLOT, theAllyHealed(8))

        // When
        val actual = fight.healing(castingAt(HEALING_WORD.id, ALLY), 2, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cast with a level 2 slot healing word rolls 4d4`() {
        // Given
        val fight = theClericBeside(anAlly(hp = 1), aCleric(3))
        val expected = listOf(THE_BONUS_ACTION_SPENT, slotSpent(2), THE_TURNS_SLOT, theAllyHealed(11))

        // When
        val actual = fight.healing(castingAt(HEALING_WORD.id, ALLY, slot = 2), 1, 2, 3, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `casting it gives the cleric's hiding away before the healing`() {
        // Given
        val fight = theClericBeside(anAlly(hp = 3), aCleric(1).copy(effects = hiding(PLAYER)))
        val gaveAway = Occurrence.Own(DndEvent.EffectEnded(PLAYER, ActiveEffect.Source.of("tactic:hide"), null))
        val expected = listOf(THE_BONUS_ACTION_SPENT, slotSpent(1), THE_TURNS_SLOT, gaveAway, theAllyHealed(8))

        // When
        val actual = fight.healing(castingAt(HEALING_WORD.id, ALLY), 2, 3)

        // Then
        assertEquals(expected, actual)
    }
}
