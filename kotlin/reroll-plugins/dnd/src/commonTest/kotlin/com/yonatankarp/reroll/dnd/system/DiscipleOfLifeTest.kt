package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.LIFE_DOMAIN
import com.yonatankarp.reroll.dnd.character.Subclass
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.spellcasting.HEALING_WORD
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Disciple of Life: a healing spell cast with a slot heals 2 more and the slot's level. Divine Spark is no spell and
// gets nothing from it. The level 3 Life cleric pregen on 5,5 at 1 Hit Point of its 24 (or a cleric of no domain), a
// fighter ally beside it on 6,5 and a goblin on 5,3, on dice showing the faces given; Wisdom adds 3.

private val PLAYER = ActorId.PLAYER

private fun theClericAtOne(domain: Subclass? = LIFE_DOMAIN) =
    anArena(theClericAt(3, domain, hp = 1) to Square(5, 5), anAlly(hp = 3) to Square(6, 5), aGoblin() to Square(5, 3))

/** What [frame] heals, by whom and how much. */
private fun DndState.healedBy(frame: DndFrame, vararg faces: Int) =
    ARENA_RULES.runFrame(frame, this, ScriptedDice(faces.toList())).events
        .filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }.filterIsInstance<DndEvent.Healed>()

class DiscipleOfLifeTest {
    @Test
    fun `cure wounds with a level 1 slot heals 3 more`() {
        // Given: 3 and 4 on the d8s, and 3 for Wisdom
        val expected = listOf(DndEvent.Healed(PLAYER, 13))

        // When
        val actual = theClericAtOne().healedBy(castingAt(CURE_WOUNDS.id, PLAYER), 3, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cure wounds with a level 2 slot heals 4 more`() {
        // Given: 1 on each of four d8s
        val expected = listOf(DndEvent.Healed(PLAYER, 11))

        // When
        val actual = theClericAtOne().healedBy(castingAt(CURE_WOUNDS.id, PLAYER, slot = 2), 1, 1, 1, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing word heals 3 more too`() {
        // Given
        val expected = listOf(DndEvent.Healed(PLAYER, 13))

        // When
        val actual = theClericAtOne().healedBy(castingAt(HEALING_WORD.id, PLAYER), 3, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric of no domain heals by the dice and its wisdom alone`() {
        // Given
        val expected = listOf(DndEvent.Healed(PLAYER, 10))

        // When
        val actual = theClericAtOne(domain = null).healedBy(castingAt(CURE_WOUNDS.id, PLAYER), 3, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `divine spark gets nothing from it`() {
        // Given
        val expected = listOf(DndEvent.Healed(ALLY, 8))

        // When
        val actual = theClericAtOne().healedBy(usingDivineSpark(ALLY), 5)

        // Then
        assertEquals(expected, actual)
    }
}
