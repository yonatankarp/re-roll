package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.INFERNAL_LEGACY
import com.yonatankarp.reroll.dnd.character.TIEFLING
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.lineage
import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.state.Actor
import kotlin.test.Test
import kotlin.test.assertEquals

// What a character's features still do in a form, by what the form keeps: Alert's proficiency bonus to Initiative, a
// class feature's bonus to checks, and never a species' lineage. The fighter pregen (Alert, proficiency bonus 2) in
// the wolf's form (Dexterity 15, +2); the druid of the forms' fixtures (Intelligence 10, Wisdom 16) with a made-up
// class feature adding its Wisdom modifier to Nature checks, as Magician does; a tiefling fighter of the Infernal
// Legacy.

private val THE_FIGHTER = thePlayer(SRD_FIGHTER)
private val THE_FIGHTERS_BUILD = requireNotNull(THE_FIGHTER.build)

/** A druid's class feature adding its Wisdom modifier, at least 1, to Nature checks. */
private val NATURE_LORE = Feature(
    featureId("test-nature-lore"), "Nature Lore",
    listOf(Passive.CheckBonus(Skill.Nature, Formula(0, listOf(Formula.Term.AbilityMod(Ability.Wisdom)), 1))), null, emptyList(),
)

class FormKeptFeaturesTest {
    @Test
    fun `the fighter in a wolf's form adds alert's proficiency bonus to initiative keeping its features and not keeping none`() {
        // Given: the wolf's Dexterity modifier 2, and Alert's 2 where the features are kept
        val expected = listOf(4, 2)

        // When
        val actual = listOf(setOf(Kept.Features), emptySet()).map { THE_FIGHTER.inAWolfsForm(it).initiativeBonus(THE_FIGHTERS_BUILD, FORMS_RULEBOOK) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter in a wolf's form with a level of exhaustion rolls initiative 2 lower`() {
        // Given: the wolf's Dexterity modifier 2, less 2 for the level of Exhaustion
        val fighter = THE_FIGHTER.copy(exhaustion = Actor.Exhaustion.of(1)).inAWolfsForm(emptySet())
        val expected = 0

        // When
        val actual = fighter.initiativeBonus(THE_FIGHTERS_BUILD, FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the druid in a wolf's form keeping its mind and features adds its class feature's bonus to a nature check`() {
        // Given: its own Intelligence 10's 0 and, with no proficiencies kept, its Wisdom 16's 3 from the feature
        val druid = theDruidIn(WOLF_FORM, keeps = setOf(Kept.Mind, Kept.Features), build = aDruid(others = listOf(NATURE_LORE)))
        val expected = 3

        // When
        val actual = druid.checkBonus(Ability.Intelligence, Skill.Nature, FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tiefling's infernal legacy is its feature out of a form and not in a wolf's form keeping its features`() {
        // Given
        val tiefling = THE_FIGHTER.copy(build = buildOf(levels = listOf(level(FIGHTER, lineage(INFERNAL_LEGACY))), species = TIEFLING).built())
        val expected = listOf(true, false)

        // When
        val actual = listOf(tiefling, tiefling.inAWolfsForm(setOf(Kept.Features))).map { actor -> INFERNAL_LEGACY.id in actor.features.map { it.id } }

        // Then
        assertEquals(expected, actual)
    }
}
