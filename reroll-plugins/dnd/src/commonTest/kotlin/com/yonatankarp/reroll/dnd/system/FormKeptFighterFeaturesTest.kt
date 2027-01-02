package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.DWARF
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// What a fighter's later features still do in a form, by what the form keeps: Heroic Warrior's Heroic Inspiration as a
// turn starts, and Studied Attacks' learning from a miss. The druid of the forms' fixtures, given either as a class
// feature or, for Studied Attacks, as a trait of a made-up dwarf, in the SRD wolf's form, keeping what Wild Shape keeps
// (its mind, features and proficiencies) or its mind and proficiencies alone; at its own maximum Hit Points, above the
// wolf's 11, so Bloodied in neither.

private val KEEPING_NO_FEATURES = setOf(Kept.Mind, Kept.Proficiencies)

/** A dwarf whose traits study its misses, as Studied Attacks does. */
private val A_STUDIOUS_DWARF = Species(DWARF.id, DWARF.speed, DWARF.traits + STUDIED_ATTACKS, DWARF.choices)

/** The druid in the wolf's form, with no Heroic Inspiration, its class giving Heroic Warrior, keeping [keeps]. */
private fun theHeroicDruidKeeping(keeps: Set<Kept>) =
    theDruidIn(WOLF_FORM, keeps = keeps, build = aDruid(others = listOf(HEROIC_WARRIOR))).copy(heroicInspiration = false)

class FormKeptFighterFeaturesTest {
    @Test
    fun `the druid wild shaped into a wolf gains heroic inspiration from its class's heroic warrior as its turn starts`() {
        // Given
        val expected = listOf<DndEvent>(DndEvent.InspirationGranted(ActorId.PLAYER))

        // When
        val actual = theHeroicDruidKeeping(WILD_SHAPED).turnStartFeatures(FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the druid in a wolf's form keeping no features gains no heroic inspiration as its turn starts`() {
        // Given
        val expected = emptyList<DndEvent>()

        // When
        val actual = theHeroicDruidKeeping(KEEPING_NO_FEATURES).turnStartFeatures(FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the druid wild shaped into a wolf studies its misses by its class's studied attacks`() {
        // Given
        val druid = theDruidIn(WOLF_FORM, keeps = WILD_SHAPED, build = aDruid(others = listOf(STUDIED_ATTACKS)))
        val expected = true

        // When
        val actual = druid.studiesItsMisses

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the druid in a wolf's form keeping no features studies no misses by its class's studied attacks`() {
        // Given
        val druid = theDruidIn(WOLF_FORM, keeps = KEEPING_NO_FEATURES, build = aDruid(others = listOf(STUDIED_ATTACKS)))
        val expected = false

        // When
        val actual = druid.studiesItsMisses

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the druid wild shaped into a wolf studies no misses by its species' trait`() {
        // Given
        val druid = theDruidIn(WOLF_FORM, keeps = WILD_SHAPED, build = aDruid(species = A_STUDIOUS_DWARF))
        val expected = false

        // When
        val actual = druid.studiesItsMisses

        // Then
        assertEquals(expected, actual)
    }
}
