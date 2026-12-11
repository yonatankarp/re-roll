package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A goblin following the cleric's command on its turn: halted it may only end its turn, the halt's end is told as that
// turn ends, and a grovelling goblin stays Prone after it, until it stands, as the rule has it: the command is
// followed, and the Prone it fell into is a condition like any other.

class CommandedTest {
    @Test
    fun `a halted goblin may only end its turn`() {
        // Given
        val fight = theClericFacingAGoblin(goblin = aGoblin(effects = listOf(halted())), whose = GOBLIN)
        val expected = listOf(TurnChoice.Pass.option)

        // When
        val actual = checkNotNull(ARENA_RULES.nextDecision(fight)).options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grovelling goblin may neither stand nor do anything but end its turn`() {
        // Given
        val fight = theClericFacingAGoblin(goblin = aGoblin(effects = listOf(GROVELLING, halted())), whose = GOBLIN)
        val expected = listOf(TurnChoice.Pass.option)

        // When
        val actual = checkNotNull(ARENA_RULES.nextDecision(fight)).options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin held in place by the cleric's spell but not halted may still shoot`() {
        // Given
        val heldInPlace = ActiveEffect(
            COMMANDING, ActorId.PLAYER, ActiveEffect.What.Changes(Modifier.CannotMove), ActiveEffect.Lasts.UntilEnded,
        )
        val fight = theClericFacingAGoblin(goblin = aGoblin(effects = listOf(heldInPlace)), whose = GOBLIN)
        val expected = listOf(attackOption("monster:1", ActorId.PLAYER, "10 HP"))

        // When
        val actual = checkNotNull(ARENA_RULES.nextDecision(fight)).options.filter { it.id.value.startsWith("monster:") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin ending its turn ends its halt, then the turn passes`() {
        // Given
        val fight = theClericFacingAGoblin(goblin = aGoblin(effects = listOf(halted())), whose = GOBLIN)
        val expected = listOf(THE_HALT_ENDED, Occurrence.Own(DndEvent.TurnAdvanced))

        // When
        val actual = fight.played(DndFrame.EndTurn).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin halted until next round's turn ends this round's turn still halted`() {
        // Given
        val fight = theClericFacingAGoblin(goblin = aGoblin(effects = listOf(halted(round = 2))), whose = GOBLIN)
        val expected = listOf(Occurrence.Own(DndEvent.TurnAdvanced))

        // When
        val actual = fight.played(DndFrame.EndTurn).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin whose halted turn was passed over ends the halt with its next turn`() {
        // Given
        val fight = theClericFacingAGoblin(goblin = aGoblin(effects = listOf(halted(round = 1)))).atTurnOf(GOBLIN, round = 2)
        val expected = listOf(THE_HALT_ENDED, Occurrence.Own(DndEvent.TurnAdvanced))

        // When
        val actual = fight.played(DndFrame.EndTurn).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the halt's end frees the goblin`() {
        // Given
        val fight = theClericFacingAGoblin(goblin = aGoblin(effects = listOf(halted())), whose = GOBLIN)
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = fight.after(listOf(THE_HALT_ENDED)).actors.getValue(GOBLIN).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grovelling goblin stays prone once its halt ends`() {
        // Given
        val fight = theClericFacingAGoblin(goblin = aGoblin(effects = listOf(GROVELLING, halted())), whose = GOBLIN)
        val expected = listOf(GROVELLING)

        // When
        val actual = fight.after(listOf(THE_HALT_ENDED)).actors.getValue(GOBLIN).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the end of the cleric's halt leaves another caster's halt on the goblin`() {
        // Given
        val othersHalt = halted().copy(caster = GOBLIN_2)
        val fight = theClericFacingAGoblin(goblin = aGoblin(effects = listOf(halted(), othersHalt)), whose = GOBLIN)
        val expected = listOf(othersHalt)

        // When
        val actual = fight.after(listOf(THE_HALT_ENDED)).actors.getValue(GOBLIN).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the halt holds as the turn passes on until its end is told`() {
        // Given
        val fight = theClericFacingAGoblin(goblin = aGoblin(effects = listOf(halted())), whose = GOBLIN)
        val expected = listOf(halted())

        // When
        val actual = ARENA_RULES.applyEvent(fight, DndEvent.TurnAdvanced).actors.getValue(GOBLIN).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the halt holds as the cleric's turn passes to the goblin`() {
        // Given
        val fight = theClericFacingAGoblin(goblin = aGoblin(effects = listOf(halted())))
        val expected = listOf(halted())

        // When
        val actual = ARENA_RULES.applyEvent(fight, DndEvent.TurnAdvanced).actors.getValue(GOBLIN).effects

        // Then
        assertEquals(expected, actual)
    }
}
