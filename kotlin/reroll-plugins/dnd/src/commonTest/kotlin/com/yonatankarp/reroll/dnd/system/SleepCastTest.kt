package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.marked
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.testSpellId
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Casting Sleep with its area aimed at a square: what it spends, its Concentration, and who it catches there.

private val THE_GOBLINS = Square(5, 1)

/** Sleep made up with a sphere of 20 feet, wide enough for a wall to stand inside it: Sleep's own 5 feet leaves no room. */
private val WIDE_SLEEP = Spell(
    testSpellId("wide-sleep"), SLEEP.level, SLEEP.range,
    (SLEEP.resolves as Spell.Resolution.Save).let { Spell.Resolution.Save(it.ability, it.onFail, Spell.Resolution.Save.Sphere(20, chosen = true)) },
    concentration = 1,
)

class SleepCastTest {
    @Test
    fun `aimed at the goblins one falls asleep and the other saves`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins()
        val expected = SLEEP_PAID + CONCENTRATING_ON_SLEEP + aGoblinSavingAgainstSleep(GOBLIN, 3, 2) + fallingAsleep(GOBLIN) +
            aGoblinSavingAgainstSleep(GOBLIN_2, 15, 14)

        // When
        val actual = fight.played(sleepAimedAt(THE_GOBLINS), 3, 15).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a friend in the sphere is spared, as the wizard chooses whom it catches`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins(other = anAlly() to Square(6, 1))
        val expected = SLEEP_PAID + CONCENTRATING_ON_SLEEP + aGoblinSavingAgainstSleep(GOBLIN, 3, 2) + fallingAsleep(GOBLIN)

        // When
        val actual = fight.played(sleepAimedAt(THE_GOBLINS), 3).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `aimed beside the second goblin it catches only that one`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins()
        val expected = SLEEP_PAID + CONCENTRATING_ON_SLEEP + aGoblinSavingAgainstSleep(GOBLIN_2, 3, 2) + fallingAsleep(GOBLIN_2)

        // When
        val actual = fight.played(sleepAimedAt(Square(7, 1)), 3).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `aimed where no foe stands it spends the slot and begins concentration all the same`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins()
        val expected = SLEEP_PAID + CONCENTRATING_ON_SLEEP

        // When
        val actual = fight.played(sleepAimedAt(Square(20, 1))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard already concentrating ends that first`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins(wizard = aWizard(1).copy(concentratingOn = ActiveEffect.Source.of("spell:srd52:spell/test")))
        val expected = SLEEP_PAID + Occurrence.Own(DndEvent.ConcentrationEnded(ActorId.PLAYER)) + CONCENTRATING_ON_SLEEP +
            aGoblinSavingAgainstSleep(GOBLIN, 3, 2) + fallingAsleep(GOBLIN) + aGoblinSavingAgainstSleep(GOBLIN_2, 15, 14)

        // When
        val actual = fight.played(sleepAimedAt(THE_GOBLINS), 3, 15).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin in the sphere walled off from the square aimed at is spared`() {
        // Given
        val walls = terrainOf(List(30) { ".".repeat(30) }.marked('#', Square(7, 0), Square(7, 1), Square(7, 2)))
        val fight = theWizardFacingTheSleepyGoblins(other = aGoblin(GOBLIN_2) to Square(8, 1), terrain = walls)
        val sphere = (WIDE_SLEEP.resolves as Spell.Resolution.Save).area!!
        val expected = listOf(GOBLIN)

        // When
        val actual = fight.caughtBy(fight.actors.getValue(ActorId.PLAYER), WIDE_SLEEP, sphere, THE_GOBLINS, ARENA_RULEBOOK).map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin walled off from the wizard is caught from the centre of the sphere`() {
        // Given
        val walls = terrainOf(List(30) { ".".repeat(30) }.marked('#', Square(6, 2), Square(7, 2), Square(8, 2)))
        val fight = theWizardFacingTheSleepyGoblins(other = aGoblin(GOBLIN_2) to Square(7, 1), terrain = walls)
        val expected = SLEEP_PAID + CONCENTRATING_ON_SLEEP + aGoblinSavingAgainstSleep(GOBLIN, 3, 2) + fallingAsleep(GOBLIN) +
            aGoblinSavingAgainstSleep(GOBLIN_2, 4, 3) + fallingAsleep(GOBLIN_2)

        // When
        val actual = fight.played(sleepAimedAt(Square(6, 1)), 3, 4).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead goblin in the area makes no save`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins(other = aGoblin(GOBLIN_2, hp = 0) to Square(6, 1))
        val expected = SLEEP_PAID + CONCENTRATING_ON_SLEEP + aGoblinSavingAgainstSleep(GOBLIN, 3, 2) + fallingAsleep(GOBLIN)

        // When
        val actual = fight.played(sleepAimedAt(THE_GOBLINS), 3, 15).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cast in the third round it runs out a minute on, as the wizards turn in the thirteenth starts`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins(round = 3)
        val expected = fallingAsleep(GOBLIN, ActiveEffect.RunsOut(ActorId.PLAYER, 13))

        // When
        val actual = fight.played(sleepAimedAt(THE_GOBLINS), 3, 15).events.single {
            it is Occurrence.Own && it.event is DndEvent.EffectAdded
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin unseen in the dark is caught all the same`() {
        // Given
        val fight = aFoggedFight(aWizard(1) to Square(2, 0), aGoblin() to Square(2, 4), aGoblin(GOBLIN_2) to Square(2, 5), rows = THE_DARK_ROOM)
        val expected = SLEEP_PAID + CONCENTRATING_ON_SLEEP + aGoblinSavingAgainstSleep(GOBLIN, 3, 2) + fallingAsleep(GOBLIN) +
            aGoblinSavingAgainstSleep(GOBLIN_2, 15, 14)

        // When
        val actual = fight.played(sleepAimedAt(Square(2, 4)), 3, 15).events.filterNot {
            it is Occurrence.Own && it.event is DndEvent.SquaresSeen
        }

        // Then
        assertEquals(expected, actual)
    }
}
