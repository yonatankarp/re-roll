package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.CHROMATIC_ORB
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// The wizard player on 5,5, alone on its side, weighing Chromatic Orb at a goblin: the share of the goblin's Hit Points
// its 3d8 likely take times what the goblin deals a round, less the slot's price; the leap is worth nothing. Goblins on
// 5,1 and 9,1.

private fun theOrbAt(target: ActorId, slot: Int? = null) =
    TurnChoice.Use(THE_ORB, target, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt), slot?.let(Spell.Level::of))

/** The wizard at [level] and [wizardHp], knowing Chromatic Orb, among goblins on 5,1 at [hp] and 9,1 at [secondHp]. */
private fun theOrbWizardBefore(level: Int = 1, wizardHp: Int = 8, hp: Int = 10, secondHp: Int = 10): DndState = anArena(
    thePlayer(SRD_WIZARD).copy(build = wizardPregen(level, levelled = listOf(CHROMATIC_ORB)).built(), hp = wizardHp) to Square(5, 5),
    aGoblin(hp = hp) to Square(5, 1), aGoblin(GOBLIN_2, hp = secondHp) to Square(9, 1),
)

class ChromaticOrbWorthTest {
    @Test
    fun `the orb at an unhurt goblin is worth its likely 3d8 less the slot`() {
        // Given
        val fight = theOrbWizardBefore()
        val expected = 2.8826195835937507

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(theOrbAt(GOBLIN)))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `at a goblin of 20 hit points the same dice are a smaller share of it`() {
        // Given
        val fight = theOrbWizardBefore(hp = 20, secondHp = 20)
        val expected = 1.4413097917968754

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(theOrbAt(GOBLIN)))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `at level 3 a level 2 slot adds a d8 and pays the higher slot's price`() {
        // Given
        val fight = theOrbWizardBefore(level = 3, wizardHp = 24)
        val expected = 3.4069035000000003

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(theOrbAt(GOBLIN, slot = 2)))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `at a goblin nearly dead the orb is worth only what is left of it`() {
        // Given
        val fight = theOrbWizardBefore(secondHp = 4)
        val expected = 3.6910389140625

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(theOrbAt(GOBLIN_2)))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `the wizard casts the orb at the first goblin of two alike`() {
        // Given
        val fight = theOrbWizardBefore()
        val expected = Option.Id("spell:srd52:spell/chromatic-orb|goblin")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at level 3 the wizard spends its level 2 slot on the orb`() {
        // Given
        val fight = theOrbWizardBefore(level = 3, wizardHp = 24)
        val expected = Option.Id("spell:srd52:spell/chromatic-orb|goblin|2")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with a goblin nearly dead the wizard casts the orb at it`() {
        // Given
        val fight = theOrbWizardBefore(secondHp = 4)
        val expected = Option.Id("spell:srd52:spell/chromatic-orb|goblin-2")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
