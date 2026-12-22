package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregen
import com.yonatankarp.reroll.dnd.character.srdSpecies
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Sleep spares creatures that don't sleep: a construct, an undead or an elf caught in it succeeds on its save without a
// roll, and only the others roll. Two foes on 5,1 and 6,1, the sphere aimed at 5,1.

private val THE_FOES = Square(5, 1)

/** An elf of the fighter's build fighting for the other side. */
private val AN_ELF = Species(srdSpecies("elf"), 30)

/** A made-up people of constructs. */
private val AUTOMATONS = Species(srdSpecies("made-up-automaton"), 30, creatureType = CreatureType.Construct)

/** A foe on the other side played as a character of [species], under [id]. */
private fun aFoeOf(species: Species, id: ActorId = GOBLIN): Actor = Actor(
    id, Actor.Side.Enemy, 12, 0, Actor.DeathSaves(0, 0), emptyList(), Actor.Exhaustion.of(0), Actor.Budget.Whole,
    emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()),
    build = fighterPregen(1, species).built(), heroicInspiration = false, monster = null,
)

class SleepSparedTest {
    @Test
    fun `an undead foe makes no roll and only the goblin beside it falls asleep`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins(goblin = aGoblin(statBlock = testMonster("undead")))
        val expected = SLEEP_PAID + CONCENTRATING_ON_SLEEP + aGoblinSavingAgainstSleep(GOBLIN_2, 3, 2) + fallingAsleep(GOBLIN_2)

        // When
        val actual = fight.played(sleepAimedAt(THE_FOES), 3).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin of no creature type rolls its save as any other`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins(goblin = aGoblin(statBlock = testMonster("untyped")))
        val expected = SLEEP_PAID + CONCENTRATING_ON_SLEEP + aGoblinSavingAgainstSleep(GOBLIN, 3, 2) + fallingAsleep(GOBLIN) +
            aGoblinSavingAgainstSleep(GOBLIN_2, 4, 3) + fallingAsleep(GOBLIN_2)

        // When
        val actual = fight.played(sleepAimedAt(THE_FOES), 3, 4).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an elf foe makes no roll`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins(goblin = aFoeOf(AN_ELF))
        val expected = SLEEP_PAID + CONCENTRATING_ON_SLEEP + aGoblinSavingAgainstSleep(GOBLIN_2, 3, 2) + fallingAsleep(GOBLIN_2)

        // When
        val actual = fight.played(sleepAimedAt(THE_FOES), 3).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a foe of a people of constructs makes no roll`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins(goblin = aFoeOf(AUTOMATONS))
        val expected = SLEEP_PAID + CONCENTRATING_ON_SLEEP + aGoblinSavingAgainstSleep(GOBLIN_2, 3, 2) + fallingAsleep(GOBLIN_2)

        // When
        val actual = fight.played(sleepAimedAt(THE_FOES), 3).events

        // Then
        assertEquals(expected, actual)
    }
}
