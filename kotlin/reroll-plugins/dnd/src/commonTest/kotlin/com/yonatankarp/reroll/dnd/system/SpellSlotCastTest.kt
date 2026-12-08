package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.FLAT_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.ODD_BOLT
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Casting a levelled spell spends the action, then the slot chosen or else the lowest left that will do; the attack
// is rolled with that slot, and a hit deals the slot's damage. The caster on 5,10, a goblin warrior with 40 Hit Points
// on 5,4, 30 feet off.

private val PLAYER = ActorId.PLAYER
private val THE_ACTION_SPENT: Occurrence<DndEvent> = Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Action))
private val UNHURT = TurnChoice.Use.Looks.Hurt(Wounds.Unhurt)

private fun facingATougherGoblin(caster: Actor): DndState =
    anArena(caster to Square(5, 10), aGoblin(hp = 40) to Square(5, 4))

private fun guidingBolt(slot: Int? = null) = TurnChoice.Use(CAST_GUIDING_BOLT, GOBLIN, UNHURT, slot?.let(Spell.Level::of))

private fun DndState.goblinHp(): Int = actors.getValue(GOBLIN).hp

private fun DndState.takingAlone(choice: TurnChoice.Use) = ARENA_RULES.runFrame(casting(choice), this, ScriptedDice(emptyList()))

class SpellSlotCastTest {
    @Test
    fun `casting guiding bolt spends the action, then a level 1 slot, the one slot of its turn`() {
        // Given
        val fight = facingATougherGoblin(aCleric(1))
        val expected = listOf(THE_ACTION_SPENT, slotSpent(1), THE_TURNS_SLOT)

        // When
        val actual = fight.takingAlone(guidingBolt()).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the higher slot chosen is the one spent`() {
        // Given
        val fight = facingATougherGoblin(aCleric(3))
        val expected = listOf(THE_ACTION_SPENT, slotSpent(2), THE_TURNS_SLOT)

        // When
        val actual = fight.takingAlone(guidingBolt(2)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its level 1 slots spent the cleric spends a level 2 slot`() {
        // Given
        val fight = facingATougherGoblin(aCleric(3, slotsSpent(1 to 4)))
        val expected = listOf(THE_ACTION_SPENT, slotSpent(2), THE_TURNS_SLOT)

        // When
        val actual = fight.takingAlone(guidingBolt()).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cantrip spends the action and no slot`() {
        // Given
        val fight = facingATougherGoblin(aWizard(5))
        val expected = listOf(THE_ACTION_SPENT)

        // When
        val actual = fight.takingAlone(TurnChoice.Use(CAST_FIRE_BOLT, GOBLIN, UNHURT)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the attack is rolled with the slot spent`() {
        // Given
        val fight = facingATougherGoblin(aCleric(3, slotsSpent(1 to 4)))
        val expected = DndFrame.AttackRoll(PLAYER, CAST_GUIDING_BOLT, GOBLIN, slot = Spell.Level.of(2))

        // When
        val actual = fight.takingAlone(guidingBolt()).framesRun().first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `guiding bolt cast with a level 1 slot deals 4d6`() {
        // Given
        val fight = facingATougherGoblin(aCleric(3))
        val expected = 30

        // When
        val actual = fight.played(casting(guidingBolt()), 12, 1, 2, 3, 4).state.goblinHp()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `guiding bolt cast with a level 2 slot deals 5d6`() {
        // Given
        val fight = facingATougherGoblin(aCleric(3))
        val expected = 25

        // When
        val actual = fight.played(casting(guidingBolt(2)), 12, 1, 2, 3, 4, 5).state.goblinHp()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cast with the level 2 slot it falls to once the level 1 slots are spent, guiding bolt deals 5d6`() {
        // Given
        val fight = facingATougherGoblin(aCleric(3, slotsSpent(1 to 4)))
        val expected = 25

        // When
        val actual = fight.played(casting(guidingBolt()), 12, 1, 2, 3, 4, 5).state.goblinHp()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical hit with a level 2 slot rolls every die of the 5d6 twice`() {
        // Given
        val fight = facingATougherGoblin(aCleric(3))
        val expected = 9

        // When
        val actual = fight.played(casting(guidingBolt(2)), 20, 1, 2, 3, 4, 5, 6, 1, 2, 3, 4).state.goblinHp()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a missed guiding bolt rerolled with heroic inspiration deals the damage of the slot spent on it`() {
        // Given
        val fight = facingATougherGoblin(aCleric(3, inspired = true))
        val missed = fight.played(casting(guidingBolt(2)), 2)
        val reroll = checkNotNull(missed.asked).answered(Option.Id("reroll"))
        val expected = 25

        // When
        val actual = missed.state.played(reroll, 15, 1, 2, 3, 4, 5).state.goblinHp()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `acid arrow cast with a level 3 slot deals 5d4`() {
        // Given
        val fight = facingATougherGoblin(aWizard(5))
        val choice = TurnChoice.Use(CAST_ACID_ARROW, GOBLIN, UNHURT, Spell.Level.of(3))
        val expected = 29

        // When
        val actual = fight.played(casting(choice), 15, 1, 2, 3, 4, 1).state.goblinHp()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `acid arrow cast with its own level of slot deals 4d4`() {
        // Given
        val fight = facingATougherGoblin(aWizard(5))
        val choice = TurnChoice.Use(CAST_ACID_ARROW, GOBLIN, UNHURT)
        val expected = 30

        // When
        val actual = fight.played(casting(choice), 15, 1, 2, 3, 4).state.goblinHp()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice of another die added for a higher slot add nothing`() {
        // Given
        val fight = facingATougherGoblin(aClericKnowing(ODD_BOLT, 3))
        val choice = TurnChoice.Use(KnownAction.Id.Cast(ODD_BOLT.id), GOBLIN, UNHURT, Spell.Level.of(2))
        val expected = 30

        // When
        val actual = fight.played(casting(choice), 12, 1, 2, 3, 4).state.goblinHp()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell no higher slot adds to deals its own dice when cast with a higher slot`() {
        // Given
        val fight = facingATougherGoblin(aClericKnowing(FLAT_BOLT, 3, slotsSpent(1 to 4)))
        val choice = TurnChoice.Use(KnownAction.Id.Cast(FLAT_BOLT.id), GOBLIN, UNHURT)
        val expected = 30

        // When
        val actual = fight.played(casting(choice), 12, 1, 2, 3, 4).state.goblinHp()

        // Then
        assertEquals(expected, actual)
    }
}
