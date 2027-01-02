package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.DWARF
import com.yonatankarp.reroll.dnd.creature.Senses
import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.state.Actor
import kotlin.test.Test
import kotlin.test.assertEquals

// What a character keeps of its own in a form, and what it takes of the form's (#238 SH3, the validator's findings),
// as `FormFixture.kt` tells of the druid and its forms.

private val THE_RING = SrdItems.ringOfProtection

class FormKeptTest {
    @Test
    fun `a druid in a wolf's form keeping its mind and not its proficiencies checks wisdom with its own wisdom`() {
        // Given: Wisdom 16's 3, not the wolf's Wisdom 12's 1.
        val druid = theDruidIn(WOLF_FORM, keeps = setOf(Kept.Mind, Kept.Features))
        val expected = 3

        // When
        val actual = druid.checkBonus(Ability.Wisdom, null, FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a wolf's form keeping no proficiencies checks athletics without its proficiency bonus`() {
        // Given: the wolf's Strength 14's 2, without the druid's proficiency bonus of 3 in Athletics.
        val druid = theDruidIn(WOLF_FORM, keeps = setOf(Kept.Mind, Kept.Features))
        val expected = 2

        // When
        val actual = druid.checkBonus(Ability.Strength, Skill.Athletics, FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a swarm's form rolls initiative with the swarm's lower dexterity`() {
        // Given: the swarm's Dexterity 11's 0, not the druid's Dexterity 12's 1.
        val druid = theDruidIn(SWARM_FORM)
        val expected = 0

        // When
        val actual = druid.initiativeBonus(THE_DRUID, FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a wolf's form saves on constitution with the wolf's lower constitution`() {
        // Given: the wolf's Constitution 12's 1, not the druid's Constitution 14's 2; proficient in neither.
        val druid = theDruidIn(WOLF_FORM)
        val expected = 1

        // When
        val actual = druid.saveBonus(Ability.Constitution, FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a wolf's form attuned to a ring of protection gets nothing from it`() {
        // Given: the wolf's Armor Class 12 and its Dexterity save of 2, the ring's 1 added to neither.
        val druid = theDruidIn(WOLF_FORM).copy(inventory = Actor.Inventory(listOf(THE_RING), emptyList()), attuned = listOf(THE_RING))
        val expected = 12 to 2

        // When
        val actual = druid.armorClass(FORMS_RULEBOOK) to druid.saveBonus(Ability.Dexterity, FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a wolf's form keeping its features and not its mind resists fire and has the wolf's intelligence`() {
        // Given
        val druid = theDruidIn(WOLF_FORM, keeps = setOf(Kept.Features))
        val expected = true to 3

        // When
        val actual = druid.damageResponse(FORMS_RULEBOOK).resistsOrIsImmuneTo(DamageType.Fire) to
            druid.numbers(FORMS_RULEBOOK).abilities[Ability.Intelligence].value

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a wolf's form keeping its mind and not its features does not resist fire`() {
        // Given
        val druid = theDruidIn(WOLF_FORM, keeps = setOf(Kept.Mind))
        val expected = false

        // When
        val actual = druid.damageResponse(FORMS_RULEBOOK).resistsOrIsImmuneTo(DamageType.Fire)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid whose feature sees 90 feet in the dark keeps that in a form printing darkvision 60 feet`() {
        // Given
        val druid = theDruidIn(DARK_SEEING_FORM, build = aDruid(darkvision = 90))
        val expected = Senses(90, 0, 0)

        // When
        val actual = druid.senses(FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in the form of a goblin resisting cold resists cold`() {
        // Given
        val druid = theDruidIn(FROST_SWIMMING_FORM)
        val expected = true

        // When
        val actual = druid.damageResponse(FORMS_RULEBOOK).resistsOrIsImmuneTo(DamageType.Cold)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in the form of a goblin swimming 30 feet swims 30 feet`() {
        // Given
        val druid = theDruidIn(FROST_SWIMMING_FORM)
        val expected = 30

        // When
        val actual = druid.swimSpeed(FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a wolf's form keeping its features can use its class feature and none of its dwarf traits`() {
        // Given
        val druid = theDruidIn(WOLF_FORM)
        val expected = true to false

        // When
        val features = druid.features.map { it.id }
        val actual = (hideOfEmbers().id in features) to DWARF.traits.any { it.id in features }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a wolf's form keeping no features can use none`() {
        // Given
        val druid = theDruidIn(WOLF_FORM, keeps = setOf(Kept.Mind, Kept.Proficiencies))
        val expected = emptyList<Any>()

        // When
        val actual = druid.features

        // Then
        assertEquals(expected, actual)
    }
}
