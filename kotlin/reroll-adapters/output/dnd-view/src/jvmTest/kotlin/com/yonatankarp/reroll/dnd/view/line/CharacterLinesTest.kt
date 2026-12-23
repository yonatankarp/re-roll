package com.yonatankarp.reroll.dnd.view.line

import com.yonatankarp.reroll.dnd.character.ELF
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregen
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.SRD_WIZARD
import com.yonatankarp.reroll.dnd.system.aNewRun
import com.yonatankarp.reroll.dnd.system.pregen
import com.yonatankarp.reroll.dnd.system.rulebookOf
import com.yonatankarp.reroll.dnd.view.DndView
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.SHIPPED_NAMES
import com.yonatankarp.reroll.dnd.view.WordsOf
import com.yonatankarp.reroll.dnd.view.told
import com.yonatankarp.reroll.dnd.view.withHollis
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// What the player is told of the character: choosing it, its experience, rests, what it spends and its levels.

/** The fighter's first level as an elf, which no shipped pregen is. */
private val AN_ELF_FIGHTER = fighterPregen(1, species = ELF).built()

/** A made-up pregen of the elf fighter. */
private val ELORA = pregen("elora", "Elf Fighter", AN_ELF_FIGHTER, "longsword")

class CharacterLinesTest {
    @Test
    fun `choosing the fighter pregen names its hero and what it is`() {
        // Given
        val choice = DndEvent.CharacterChosen(
            ActorId.PLAYER, SRD_FIGHTER.build, SRD_FIGHTER.equipment, 12, SRD_FIGHTER.id, "Hollis Brand",
        )
        val expected = "You are playing Hollis Brand, a Human Fighter."

        // When
        val actual = told(choice, aNewRun())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero chosen under a name typed is told by that name and what it is`() {
        // Given
        val choice = DndEvent.CharacterChosen(ActorId.PLAYER, AN_ELF_FIGHTER, SRD_FIGHTER.equipment, 12, name = "Ash")
        val expected = "You are playing Ash, an Elf Fighter."

        // When
        val actual = told(choice, aNewRun())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in a save from before names were kept the fighter pregen is told by its hero`() {
        // Given
        val choice = DndEvent.CharacterChosen(ActorId.PLAYER, SRD_FIGHTER.build, SRD_FIGHTER.equipment, 12, SRD_FIGHTER.id)
        val expected = "You are playing Hollis Brand, a Human Fighter."

        // When
        val actual = told(choice, aNewRun())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character that is no pregens is played as what it is`() {
        // Given
        val choice = DndEvent.CharacterChosen(ActorId.PLAYER, AN_ELF_FIGHTER, SRD_FIGHTER.equipment, 12)
        val expected = "You are playing the Elf Fighter."

        // When
        val actual = told(choice, aNewRun())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero who is an elf is called an elf`() {
        // Given
        val choice = DndEvent.CharacterChosen(ActorId.PLAYER, AN_ELF_FIGHTER, SRD_FIGHTER.equipment, 12, name = "Elora")
        val view = DndView(rulebookOf(ELORA), WordsOf(SHIPPED_NAMES))
        val expected = "You are playing Elora, an Elf Fighter."

        // When
        val actual = view.line(Occurrence.Own(choice), aNewRun())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in a save from before names were kept a pregen that names no hero is played under its own name`() {
        // Given
        val choice = DndEvent.CharacterChosen(ActorId.PLAYER, AN_ELF_FIGHTER, SRD_FIGHTER.equipment, 12, ELORA.id)
        val view = DndView(rulebookOf(ELORA), WordsOf(SHIPPED_NAMES))
        val expected = "You are playing the Elf Fighter."

        // When
        val actual = view.line(Occurrence.Own(choice), aNewRun())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `experience earned is the partys`() {
        // Given
        val award = DndEvent.XpAwarded(50)
        val expected = "The party earns 50 XP."

        // When
        val actual = told(award, HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short rest finished is told`() {
        // Given
        val rest = DndEvent.Rested(ActorId.PLAYER, Rest.Short, 12, Actor.Spent.Nothing, 0, 0)
        val expected = "Hollis Brand finishes a short rest."

        // When
        val actual = told(rest, HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest finished is told`() {
        // Given
        val rest = DndEvent.Rested(ActorId.PLAYER, Rest.Long, 12, Actor.Spent.Nothing, 0, 0)
        val expected = "Hollis Brand finishes a long rest."

        // When
        val actual = told(rest, HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell slot spent is told by its level`() {
        // Given
        val spent = DndEvent.ResourceSpent(ActorId.PLAYER, Actor.Resource.SpellSlot(2), 1)
        val expected = "Hollis Brand spends a level 2 spell slot."

        // When
        val actual = told(spent, HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit die spent is told`() {
        // Given
        val spent = DndEvent.ResourceSpent(ActorId.PLAYER, Actor.Resource.HitDice, 1)
        val expected = "Hollis Brand spends a Hit Die."

        // When
        val actual = told(spent, HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pool used is told by its name in words`() {
        // Given
        val spent = DndEvent.ResourceSpent(ActorId.PLAYER, Actor.Resource.of("channel-divinity"), 1)
        val expected = "Hollis Brand uses channel divinity."

        // When
        val actual = told(spent, HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pool named with an underscore and a colon is told in words`() {
        // Given
        val spent = DndEvent.ResourceSpent(ActorId.PLAYER, Actor.Resource.of("second_wind:uses"), 1)
        val expected = "Hollis Brand uses second wind uses."

        // When
        val actual = told(spent, HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `heroic inspiration gained is told`() {
        // Given
        val inspired = DndEvent.InspirationGranted(ActorId.PLAYER)
        val expected = "Hollis Brand gains Heroic Inspiration."

        // When
        val actual = told(inspired, HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level gained is told with the level reached and the hit points`() {
        // Given
        val gained = NarrativeEvent.LevelGained(ActorId.PLAYER)
        val expected = "Hollis Brand reaches level 1, with 12 HP."

        // When
        val actual = told(gained, HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero saved before its pregen was kept and grown to its third level is still the pregens hero`() {
        // Given
        val gained = NarrativeEvent.LevelGained(ActorId.PLAYER)
        val third = HOLLIS_CHOSEN.withHollis(build = fighterPregen(3).built(), pregen = null)
        val expected = "Hollis Brand reaches level 3, with 12 HP."

        // When
        val actual = told(gained, third)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster gaining a level reaches a new level`() {
        // Given
        val gained = NarrativeEvent.LevelGained(ROADSIDE_GOBLIN_1)
        val expected = "Goblin Warrior 1 reaches a new level, with 10 HP."

        // When
        val actual = told(gained)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level taken is not told until it is gained`() {
        // Given
        val advanced = DndEvent.CharacterAdvanced(ActorId.PLAYER, SRD_FIGHTER.build.levels.first(), 20)

        // When
        val actual = told(advanced, HOLLIS_CHOSEN)

        // Then
        assertNull(actual)
    }

    @Test
    fun `choosing the last pregen names its hero`() {
        // Given
        val choice = DndEvent.CharacterChosen(ActorId.PLAYER, SRD_WIZARD.build, SRD_WIZARD.equipment, 6, SRD_WIZARD.id)
        val expected = "You are playing Corin Vale, a Human Wizard."

        // When
        val actual = told(choice, aNewRun())

        // Then
        assertEquals(expected, actual)
    }
}
