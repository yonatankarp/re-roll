package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregen
import com.yonatankarp.reroll.dnd.character.srdSpecies
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.testSpellId
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Sleep spares creatures that don't sleep, such as elves, and those immune to Exhaustion: one caught in it succeeds on
// its save without a roll, and only the others roll. An undead or a character of another people rolls as any other. A
// made-up sleep sparing constructs and undead spares creatures of those types, a character by its species'. Two foes on
// 5,1 and 6,1, the sphere aimed at 5,1.

private val THE_FOES = Square(5, 1)

/** An elf of the fighter's build fighting for the other side. */
private val AN_ELF = Species(srdSpecies("elf"), 30)

/** A human of the fighter's build fighting for the other side. */
private val A_HUMAN = Species(srdSpecies("human"), 30)

/** A made-up people of constructs. */
private val AUTOMATONS = Species(srdSpecies("made-up-automaton"), 30, creatureType = CreatureType.Construct)

/** A made-up level 1 sleep as Sleep, but sparing constructs and undead rather than elves and the tireless. */
private val A_SLEEP_SPARING_CONSTRUCTS_AND_UNDEAD = Spell(
    testSpellId("sleep-sparing-constructs-and-undead"), Spell.Level.of(1), 60,
    Spell.Resolution.Save(
        Ability.Wisdom,
        Spell.Resolution.Save.OnFail.Afflicts(
            listOf(Condition.Incapacitated), Condition.Unconscious, endsOnDamage = true, shaken = true,
            sparedTypes = setOf(CreatureType.Construct, CreatureType.Undead),
        ),
        Spell.Resolution.Save.Sphere(5, chosen = true),
    ),
    concentration = 1,
)

/** A foe on the other side played as a character of [species], under [id]. */
private fun aFoeOf(species: Species, id: ActorId = GOBLIN): Actor = Actor(
    id, Actor.Side.Enemy, 12, 0, Actor.DeathSaves(0, 0), emptyList(), Actor.Exhaustion.of(0), Actor.Budget.Whole,
    emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()),
    build = fighterPregen(1, species).built(), heroicInspiration = false, monster = null,
)

/** Who rolls a saving throw as the player casts the made-up sleep at [goblin] and the goblin beside it, the d20 on 3s. */
private fun whoSavesAgainstTheMadeUpSleep(goblin: Actor): List<ActorId> =
    theWizardFacingTheSleepyGoblins(wizard = aWizardKnowingOnly(A_SLEEP_SPARING_CONSTRUCTS_AND_UNDEAD), goblin = goblin)
        .played(DndFrame.CastInArea(ActorId.PLAYER, A_SLEEP_SPARING_CONSTRUCTS_AND_UNDEAD.id, null, THE_FOES), 3, 3).saversOf()

/** Who rolled a saving throw among the events of [this] turn. */
private fun Played.saversOf(): List<ActorId> = events.mapNotNull { occurrence ->
    ((occurrence as? Occurrence.Own)?.event as? DndEvent.RollReported)?.takeIf { it.against is DndEvent.RollReported.Against.Save }?.actor
}

class SleepSparedTest {
    @Test
    fun `an undead foe rolls its save as any other`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins(goblin = aGoblin(statBlock = testMonster("undead")))
        val expected = SLEEP_PAID + CONCENTRATING_ON_SLEEP + aGoblinSavingAgainstSleep(GOBLIN, 3, 2) + fallingAsleep(GOBLIN) +
            aGoblinSavingAgainstSleep(GOBLIN_2, 4, 3) + fallingAsleep(GOBLIN_2)

        // When
        val actual = fight.played(sleepAimedAt(THE_FOES), 3, 4).events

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
    fun `a goblin immune to exhaustion makes no roll and only the goblin beside it falls asleep`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins(goblin = aGoblin(statBlock = testMonster("tireless")))
        val expected = SLEEP_PAID + CONCENTRATING_ON_SLEEP + aGoblinSavingAgainstSleep(GOBLIN_2, 3, 2) + fallingAsleep(GOBLIN_2)

        // When
        val actual = fight.played(sleepAimedAt(THE_FOES), 3).events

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
    fun `a human foe rolls its save as the goblin beside it does`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins(goblin = aFoeOf(A_HUMAN))
        val expected = listOf(GOBLIN, GOBLIN_2)

        // When
        val actual = fight.played(sleepAimedAt(THE_FOES), 3, 3).saversOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sleep sparing the undead spares an undead goblin`() {
        // Given
        val undead = aGoblin(statBlock = testMonster("undead"))
        val expected = listOf(GOBLIN_2)

        // When
        val actual = whoSavesAgainstTheMadeUpSleep(undead)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sleep sparing constructs spares a foe of a people of constructs`() {
        // Given
        val automaton = aFoeOf(AUTOMATONS)
        val expected = listOf(GOBLIN_2)

        // When
        val actual = whoSavesAgainstTheMadeUpSleep(automaton)

        // Then
        assertEquals(expected, actual)
    }
}
