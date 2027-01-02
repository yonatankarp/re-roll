package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.BURNING_HANDS
import com.yonatankarp.reroll.dnd.spellcasting.LIGHTNING_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A hero Charmed by a goblin casting a spell that fills an area: the Charmed can't target their charmer with damaging or
// magical effects.

private val PLAYER = ActorId.PLAYER

/** A wizard of a level that knows [spell], Charmed by the goblin. */
private fun aCharmedWizardKnowing(spell: Spell): Actor =
    aWizardOnlyKnowing(spell, spell.level.value * 2 - 1, 30).copy(effects = listOf(given(Condition.Charmed, by = GOBLIN)))

/** The squares the player is offered to aim its [spell] at, with whom each catches, the best first. */
private fun DndState.aimsOffered(spell: Spell): List<AimArea.Aim> =
    (askedBy(DndFrame.AimingArea(PLAYER, spell.id, null)).resume as AimArea).squares

class CharmedAimTest {
    @Test
    fun `an area from the caster is offered only where it leaves its charmer out`() {
        // Given: the charmer one square east of the wizard, and a second goblin two squares south
        val fight = anArena(
            aCharmedWizardKnowing(BURNING_HANDS) to Square(5, 5),
            aGoblin() to Square(6, 5), aGoblin(GOBLIN_2) to Square(5, 7),
        )
        val expected = setOf(listOf(GOBLIN_2), emptyList())

        // When
        val actual = fight.aimsOffered(BURNING_HANDS).map { it.caught }.toSet()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an area of the caster's choice leaves its charmer out and catches the foe beside it`() {
        // Given: both goblins within 5 feet of the charmer's square
        val fight = anArena(aCharmedWizardKnowing(SLEEP) to Square(5, 9), aGoblin() to Square(5, 1), aGoblin(GOBLIN_2) to Square(6, 1))
        val expected = listOf(GOBLIN_2)

        // When
        val actual = fight.aimsOffered(SLEEP).single { it.square == Square(5, 1) }.caught

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a charmer out of the party's sight takes nothing from an area that reaches it`() {
        // Given: in the dark room, a goblin the wizard sees four squares south and the charmer, unseen, just past it; 8d6
        // showing 1 each, and the seen goblin's save 1, with no die for another's
        val fight = aFoggedFight(
            aCharmedWizardKnowing(LIGHTNING_BOLT) to Square(2, 0), aGoblin(GOBLIN_2) to Square(2, 4), aGoblin() to Square(2, 5), rows = THE_DARK_ROOM,
        )
        val expected = listOf(GOBLIN_2) to listOf(GOBLIN_2)

        // When
        val offered = fight.aimsOffered(LIGHTNING_BOLT).single { it.square == Square(2, 1) }.caught
        val struck = fight.played(DndFrame.CastInArea(PLAYER, LIGHTNING_BOLT.id, null, Square(2, 1)), 1, 1, 1, 1, 1, 1, 1, 1, 1)
            .events.mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.Damaged)?.actor }
        val actual = offered to struck

        // Then
        assertEquals(expected, actual)
    }
}
