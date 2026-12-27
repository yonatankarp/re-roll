package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Casting Chromatic Orb at a goblin of 20 Hit Points on 5,1, with goblin-2 10 feet past it on 7,1 and goblin-3 far
// south on 5,8. A hit whose dice show the same number twice leaps on to the nearest goblin within 30 feet.

private fun threeGoblins(firstHp: Int = 20) = theOrbWizardAmong(
    aGoblin(hp = firstHp) to Square(5, 1), aGoblin(GOBLIN_2, hp = 20) to Square(7, 1), aGoblin(GOBLIN_3, hp = 20) to Square(5, 8),
)

class ChromaticOrbCastTest {
    @Test
    fun `a hit whose dice all differ deals its 3d8 and goes no further`() {
        // Given
        val fight = threeGoblins()
        val expected = listOf(orbRolled(GOBLIN, 15), orbDamaged(GOBLIN, 6))

        // When
        val actual = fight.orbed(castingTheOrbAt(GOBLIN), 15, 1, 2, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two dice alike leap to the goblin 10 feet away with a new attack roll and new damage`() {
        // Given
        val fight = threeGoblins()
        val expected = listOf(orbRolled(GOBLIN, 15), orbDamaged(GOBLIN, 9), orbRolled(GOBLIN_2, 14), orbDamaged(GOBLIN_2, 13))

        // When
        val actual = fight.orbed(castingTheOrbAt(GOBLIN), 15, 2, 2, 5, 14, 3, 4, 6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `three dice alike leap as two do`() {
        // Given
        val fight = threeGoblins()
        val expected = listOf(orbRolled(GOBLIN, 15), orbDamaged(GOBLIN, 12), orbRolled(GOBLIN_2, 14), orbDamaged(GOBLIN_2, 6))

        // When
        val actual = fight.orbed(castingTheOrbAt(GOBLIN), 15, 4, 4, 4, 14, 1, 2, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cast with a level 1 slot it leaps once, however the second hit's dice fall`() {
        // Given
        val fight = threeGoblins()
        val expected = listOf(orbRolled(GOBLIN, 15), orbDamaged(GOBLIN, 9), orbRolled(GOBLIN_2, 14), orbDamaged(GOBLIN_2, 18))

        // When
        val actual = fight.orbed(castingTheOrbAt(GOBLIN), 15, 2, 2, 5, 14, 6, 6, 6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a miss goes nowhere`() {
        // Given
        val fight = threeGoblins()
        val expected = listOf(orbRolled(GOBLIN, 3))

        // When
        val actual = fight.orbed(castingTheOrbAt(GOBLIN), 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a leap that misses deals nothing`() {
        // Given
        val fight = threeGoblins()
        val expected = listOf(orbRolled(GOBLIN, 15), orbDamaged(GOBLIN, 9), orbRolled(GOBLIN_2, 3))

        // When
        val actual = fight.orbed(castingTheOrbAt(GOBLIN), 15, 2, 2, 5, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical hit's six dice leap when any two of them match`() {
        // Given
        val fight = threeGoblins()
        val expected = listOf(
            orbRolled(GOBLIN, 20, critical = true), orbDamaged(GOBLIN, 16, critical = true), orbRolled(GOBLIN_2, 14), orbDamaged(GOBLIN_2, 6),
        )

        // When
        val actual = fight.orbed(castingTheOrbAt(GOBLIN), 20, 1, 2, 3, 4, 5, 1, 14, 1, 2, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin the orb drops still sends it on from its square`() {
        // Given
        val fight = threeGoblins(firstHp = 5)
        val expected = listOf(
            orbRolled(GOBLIN, 15), orbDamaged(GOBLIN, 9), Occurrence.Told(NarrativeEvent.ActorDefeated(GOBLIN)), orbRolled(GOBLIN_2, 14),
            orbDamaged(GOBLIN_2, 6),
        )

        // When
        val actual = fight.played(castingTheOrbAt(GOBLIN), 15, 2, 2, 5, 14, 1, 2, 3, answering = BY_POLICY).events.filter {
            it is Occurrence.Told || it is Occurrence.Own && (it.event is DndEvent.RollReported || it.event is DndEvent.Damaged)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cast with a level 2 slot it rolls 4d8 and leaps twice, then no more`() {
        // Given
        val fight = theOrbWizardAmong(
            aGoblin(hp = 20) to Square(5, 1), aGoblin(GOBLIN_2, hp = 20) to Square(7, 1), aGoblin(GOBLIN_3, hp = 20) to Square(9, 1),
            wizard = anOrbWizard(level = 3),
        )
        val expected = listOf(
            orbRolled(GOBLIN, 15), orbDamaged(GOBLIN, 15), orbRolled(GOBLIN_2, 14), orbDamaged(GOBLIN_2, 9), orbRolled(GOBLIN_3, 14),
            orbDamaged(GOBLIN_3, 11),
        )

        // When
        val actual = fight.orbed(castingTheOrbAt(GOBLIN, slot = 2), 15, 2, 2, 5, 6, 14, 3, 3, 1, 2, 14, 4, 4, 1, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `it never leaps back to a goblin it struck`() {
        // Given
        val fight = theOrbWizardAmong(aGoblin(hp = 20) to Square(5, 1), aGoblin(GOBLIN_2, hp = 20) to Square(6, 1), wizard = anOrbWizard(level = 3))
        val expected = listOf(orbRolled(GOBLIN, 15), orbDamaged(GOBLIN, 15), orbRolled(GOBLIN_2, 14), orbDamaged(GOBLIN_2, 9))

        // When
        val actual = fight.orbed(castingTheOrbAt(GOBLIN, slot = 2), 15, 2, 2, 5, 6, 14, 3, 3, 1, 2)

        // Then
        assertEquals(expected, actual)
    }
}
